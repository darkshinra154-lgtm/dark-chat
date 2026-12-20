"use strict";

const fs = require("fs");
const path = require("path");
const { cleanString, newId, createRateLimiter, getClientIp } = require("./security");
const { isUserAdmin } = require("./authRoutes");

const MAX_UPLOAD_BYTES = Math.max(
  256 * 1024,
  Math.min(25 * 1024 * 1024, Number(process.env.MAX_UPLOAD_BYTES || 15 * 1024 * 1024))
);
const uploadLimiter = createRateLimiter({ windowMs: 10 * 60 * 1000, max: 60 });

const BLOCKED_EXTENSIONS = new Set([
  ".exe", ".bat", ".cmd", ".sh", ".msi", ".apk", ".dex", ".jar", ".so", ".dll",
  ".js", ".mjs", ".cjs", ".vbs", ".ps1", ".php", ".py", ".rb", ".html", ".htm", ".svg",
]);

function detectMimeFromMagic(buf, declaredMime = "", originalName = "") {
  if (!buf || buf.length < 4) return null;

  // JPEG: FF D8 FF
  if (buf[0] === 0xff && buf[1] === 0xd8 && buf[2] === 0xff) return { mime: "image/jpeg", kind: "image" };
  // PNG: 89 50 4E 47
  if (buf[0] === 0x89 && buf[1] === 0x50 && buf[2] === 0x4e && buf[3] === 0x47) return { mime: "image/png", kind: "image" };
  // GIF: GIF87a / GIF89a
  if (buf.slice(0, 4).toString("ascii") === "GIF8") return { mime: "image/gif", kind: "image" };
  // WebP: RIFF....WEBP
  if (buf.length >= 12 && buf.slice(0, 4).toString("ascii") === "RIFF" && buf.slice(8, 12).toString("ascii") === "WEBP") {
    return { mime: "image/webp", kind: "image" };
  }
  // PDF: %PDF-
  if (buf.slice(0, 5).toString("ascii") === "%PDF-") return { mime: "application/pdf", kind: "document" };
  // OGG: OggS
  if (buf.slice(0, 4).toString("ascii") === "OggS") return { mime: "audio/ogg", kind: "voice" };
  // WAV: RIFF....WAVE
  if (buf.length >= 12 && buf.slice(0, 4).toString("ascii") === "RIFF" && buf.slice(8, 12).toString("ascii") === "WAVE") {
    return { mime: "audio/wav", kind: "voice" };
  }
  // MP3: ID3 or FF FB / FF F3 / FF F2
  if (buf.slice(0, 3).toString("ascii") === "ID3" || (buf[0] === 0xff && (buf[1] & 0xe0) === 0xe0)) {
    return { mime: "audio/mpeg", kind: "voice" };
  }
  // ISO BMFF (MP4 / M4A / 3GP): ....ftyp
  if (buf.length >= 12 && buf.slice(4, 8).toString("ascii") === "ftyp") {
    const brand = buf.slice(8, 12).toString("ascii").toLowerCase();
    if (brand.startsWith("m4a") || declaredMime.startsWith("audio/")) {
      return { mime: "audio/mp4", kind: "voice" };
    }
    return { mime: "video/mp4", kind: "video" };
  }
  // WebM / Matroska: 1A 45 DF A3
  if (buf[0] === 0x1a && buf[1] === 0x45 && buf[2] === 0xdf && buf[3] === 0xa3) {
    return declaredMime.startsWith("audio/") ? { mime: "audio/webm", kind: "voice" } : { mime: "video/webm", kind: "video" };
  }
  // ZIP (also docx/xlsx/pptx): 50 4B 03 04
  if (buf[0] === 0x50 && buf[1] === 0x4b && (buf[2] === 0x03 || buf[2] === 0x05)) {
    const ext = path.extname(String(originalName || "")).toLowerCase();
    if (ext === ".apk" || ext === ".jar") return null; // explicitly block executable archives
    return { mime: "application/zip", kind: "document" };
  }

  // Plain text files only if declared text/plain and no null bytes
  if (declaredMime === "text/plain" && !buf.includes(0)) {
    return { mime: "text/plain", kind: "document" };
  }

  return null;
}

function readRawBody(req, maxBytes) {
  return new Promise((resolve, reject) => {
    let total = 0;
    const chunks = [];
    req.on("data", (chunk) => {
      total += chunk.length;
      if (total > maxBytes) {
        req.destroy();
        const err = new Error(`حجم الملف يتجاوز الحد المسموح (${Math.round(maxBytes / (1024 * 1024))}MB).`);
        err.status = 413;
        return reject(err);
      }
      chunks.push(chunk);
    });
    req.on("end", () => resolve(Buffer.concat(chunks)));
    req.on("error", reject);
  });
}

function resolveMediaPath(store, mediaId) {
  const safeId = String(mediaId || "").replace(/[^a-zA-Z0-9_-]/g, "");
  if (!safeId) return null;
  const full = path.resolve(store.uploadsDir, `${safeId}.bin`);
  if (!full.startsWith(store.uploadsDir + path.sep)) return null;
  return full;
}

function canReadMedia(store, media, uid, userIsAdmin) {
  if (!media) return false;
  if (media.ownerUid === uid || userIsAdmin) return true;
  if (media.conversationId) {
    const conv = store.findById("conversations", media.conversationId);
    if (conv && Array.isArray(conv.memberUids) && conv.memberUids.includes(uid)) return true;
  }
  if (media.channelId) {
    const ch = store.findById("channels", media.channelId);
    if (ch && (ch.publicFlag !== false || (ch.adminUids || []).includes(uid))) return true;
  }
  if (media.statusId) {
    const st = store.findById("statuses", media.statusId);
    if (st && st.activeFlag !== false) {
      if (st.privacy === "everyone" || st.privacy === "contacts") return true;
      if (Array.isArray(st.allowedUids) && st.allowedUids.includes(uid)) return true;
      if (st.groupId) {
        const g = store.findById("conversations", st.groupId);
        if (g && Array.isArray(g.memberUids) && g.memberUids.includes(uid)) return true;
      }
    }
  }
  return false;
}

async function handleMediaRoutes({ store, req, res, pathname, sendJson, authCtx }) {
  if (!authCtx) return sendJson(res, 401, { error: "يجب تسجيل الدخول للوصول إلى الوسائط." });
  const uid = authCtx.user.userId;
  const userIsAdmin = isUserAdmin(authCtx.user);

  // POST /api/media/upload (raw binary body + headers OR query params)
  if (pathname === "/api/media/upload" && req.method === "POST") {
    if (!uploadLimiter(getClientIp(req))) {
      return sendJson(res, 429, { error: "تم تجاوز حد رفع الملفات مؤقتاً. حاول لاحقاً." });
    }
    const q = req._url.searchParams;
    const rawName = cleanString(
      decodeSafe(req.headers["x-file-name"] || q.get("fileName") || "file"),
      120,
      "file"
    );
    const ext = path.extname(rawName).toLowerCase();
    if (BLOCKED_EXTENSIONS.has(ext)) {
      return sendJson(res, 400, { error: "نوع الملف غير مسموح به لأسباب أمنية." });
    }

    const declaredMime = cleanString(
      String(req.headers["x-mime-type"] || req.headers["content-type"] || q.get("mimeType") || ""),
      80,
      ""
    ).toLowerCase().split(";")[0].trim();

    const conversationId = cleanString(String(req.headers["x-conversation-id"] || q.get("conversationId") || ""), 80, "");
    const channelId = cleanString(String(req.headers["x-channel-id"] || q.get("channelId") || ""), 80, "");
    const viewOnce = String(req.headers["x-view-once"] || q.get("viewOnce") || "false") === "true";
    const durationMs = Math.max(0, Math.min(3_600_000, Number(req.headers["x-duration-ms"] || q.get("durationMs") || 0) || 0));

    if (conversationId) {
      const conv = store.findById("conversations", conversationId);
      if (!conv || !conv.memberUids.includes(uid)) {
        return sendJson(res, 403, { error: "غير مسموح برفع ملفات لهذه المحادثة." });
      }
    }
    if (channelId) {
      const ch = store.findById("channels", channelId);
      if (!ch || (!(ch.adminUids || []).includes(uid) && !userIsAdmin)) {
        return sendJson(res, 403, { error: "مشرفو القناة فقط يمكنهم رفع وسائط." });
      }
    }

    const buf = await readRawBody(req, MAX_UPLOAD_BYTES);
    if (!buf.length) return sendJson(res, 400, { error: "الملف فارغ." });

    const detected = detectMimeFromMagic(buf, declaredMime, rawName);
    if (!detected) {
      return sendJson(res, 415, { error: "صيغة الملف غير مدعومة أو توقيعه غير صالح." });
    }

    const mediaId = newId("med");
    const targetPath = resolveMediaPath(store, mediaId);
    await fs.promises.writeFile(targetPath, buf);

    const now = Date.now();
    const record = {
      id: mediaId,
      ownerUid: uid,
      conversationId,
      channelId,
      statusId: "",
      originalName: rawName.replace(/[\\/]/g, "_"),
      mimeType: detected.mime,
      kind: detected.kind,
      sizeBytes: buf.length,
      durationMs,
      viewOnce,
      openedBy: {},
      expiresAtMillis: viewOnce ? now + 7 * 24 * 60 * 60 * 1000 : 0,
      createdAt: now,
    };
    await store.insert("media", record);

    return sendJson(res, 201, {
      item: {
        ...record,
        downloadPath: `/api/media/${mediaId}`,
      },
    });
  }

  // GET /api/media/:id
  const mediaMatch = pathname.match(/^\/api\/media\/([^/]+)$/);
  if (mediaMatch && req.method === "GET") {
    const mediaId = decodeURIComponent(mediaMatch[1]);
    const media = store.findById("media", mediaId);
    if (!media) return sendJson(res, 404, { error: "الملف غير موجود." });
    if (!canReadMedia(store, media, uid, userIsAdmin)) {
      return sendJson(res, 403, { error: "ليس لديك صلاحية الوصول لهذا الملف." });
    }
    if (media.expiresAtMillis && Date.now() > media.expiresAtMillis) {
      await removeMediaBinary(store, mediaId);
      return sendJson(res, 410, { error: "انتهت صلاحية هذا الملف." });
    }
    if (media.viewOnce && media.ownerUid !== uid) {
      if (media.openedBy && media.openedBy[uid]) {
        return sendJson(res, 410, { error: "تم فتح هذه الوسائط لمرة واحدة مسبقاً ولا يمكن عرضها مجدداً." });
      }
      await store.replace("media", mediaId, (prev) => ({
        ...prev,
        openedBy: { ...(prev.openedBy || {}), [uid]: Date.now() },
      }));
      // Also reflect viewOnceOpenedBy on the linked message if present
      const linkedMsg = store.findOne("messages", (m) => m.mediaId === mediaId);
      if (linkedMsg) {
        await store.replace("messages", linkedMsg.id, (prev) => ({
          ...prev,
          viewOnceOpenedBy: { ...(prev.viewOnceOpenedBy || {}), [uid]: Date.now() },
          updatedAt: Date.now(),
        }));
        store.notify("messages", { conversationId: linkedMsg.conversationId, targetUids: linkedMsg.memberUids });
      }
    }

    const filePath = resolveMediaPath(store, mediaId);
    if (!filePath || !fs.existsSync(filePath)) {
      return sendJson(res, 404, { error: "ملف التخزين غير موجود على الخادم." });
    }

    res.writeHead(200, {
      "Content-Type": media.mimeType || "application/octet-stream",
      "Content-Length": media.sizeBytes || fs.statSync(filePath).size,
      "Cache-Control": media.viewOnce ? "no-store" : "private, max-age=300",
      "X-Content-Type-Options": "nosniff",
      "Content-Disposition": `inline; filename="${encodeURIComponent(media.originalName || "file")}"`,
    });
    fs.createReadStream(filePath).pipe(res);
    return;
  }

  // DELETE /api/media/:id
  if (mediaMatch && req.method === "DELETE") {
    const mediaId = decodeURIComponent(mediaMatch[1]);
    const media = store.findById("media", mediaId);
    if (!media) return sendJson(res, 404, { error: "الملف غير موجود." });
    if (media.ownerUid !== uid && !userIsAdmin) {
      return sendJson(res, 403, { error: "غير مسموح بحذف هذا الملف." });
    }
    await removeMediaBinary(store, mediaId);
    return sendJson(res, 200, { ok: true });
  }

  return sendJson(res, 404, { error: "مسار الوسائط غير موجود." });
}

async function removeMediaBinary(store, mediaId) {
  const filePath = resolveMediaPath(store, mediaId);
  if (filePath && fs.existsSync(filePath)) {
    try {
      await fs.promises.unlink(filePath);
    } catch {
      // Ignore missing binary
    }
  }
  await store.removeWhere("media", (m) => m.id === mediaId);
}

function decodeSafe(v) {
  try {
    return decodeURIComponent(String(v || ""));
  } catch {
    return String(v || "");
  }
}

module.exports = {
  handleMediaRoutes,
  removeMediaBinary,
  MAX_UPLOAD_BYTES,
};
