"use strict";

const { cleanString, newId, newInviteCode } = require("./security");
const { getPublicBaseUrl } = require("./inviteLinks");

function escapeHtml(value) {
  return String(value || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function buildCallLinkUrl(code) {
  return `${getPublicBaseUrl()}/call/${encodeURIComponent(String(code || "").toUpperCase())}`;
}

function buildEventLinkUrl(eventId) {
  return `${getPublicBaseUrl()}/event/${encodeURIComponent(String(eventId || ""))}`;
}

const DEFAULT_STICKER_PACKS = [
  {
    id: "pack_digitalchat_classic",
    name: "Digital Chat Classics",
    author: "Digital Chat",
    official: true,
    stickers: [
      { id: "st_hi", emoji: "👋", label: "أهلاً" },
      { id: "st_ok", emoji: "✅", label: "تم" },
      { id: "st_fire", emoji: "🔥", label: "رائع" },
      { id: "st_love", emoji: "💚", label: "زمردي" },
      { id: "st_laugh", emoji: "😂", label: "هههه" },
      { id: "st_clap", emoji: "👏", label: "ممتاز" },
      { id: "st_lock", emoji: "🔒", label: "آمن" },
      { id: "st_star", emoji: "⭐", label: "نجمة" },
    ],
  },
  {
    id: "pack_arabic_vibes",
    name: "تحيات عربية",
    author: "Digital Chat",
    official: true,
    stickers: [
      { id: "st_ar_1", emoji: "🌙", label: "مساء الخير" },
      { id: "st_ar_2", emoji: "☀️", label: "صباح الخير" },
      { id: "st_ar_3", emoji: "☕", label: "قهوة؟" },
      { id: "st_ar_4", emoji: "🤲", label: "بإذن الله" },
      { id: "st_ar_5", emoji: "🎉", label: "مبروك" },
      { id: "st_ar_6", emoji: "💬", label: "كلّمني" },
    ],
  },
];

function renderCallGuestHtml({ callLink }) {
  const safeTitle = escapeHtml(callLink ? callLink.title || "مكالمة ديجيتال شات" : "رابط المكالمة غير متاح");
  const safeCode = escapeHtml(callLink ? callLink.code : "");
  const typeLabel = callLink && callLink.callType === "video" ? "مكالمة فيديو" : "مكالمة صوتية";
  const deepLink = callLink ? `darkchat://call/${encodeURIComponent(callLink.code)}` : "#";
  const statusNote = callLink
    ? "غرفة انتظار المكالمة جاهزة. افتح الرابط داخل تطبيق ديجيتال شات للانضمام المباشر."
    : "هذا الرابط منتهي الصلاحية أو غير موجود.";

  return `<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${safeTitle} — ديجيتال شات</title>
  <style>
    * { box-sizing: border-box; font-family: system-ui, -apple-system, sans-serif; }
    body { margin:0; min-height:100vh; display:flex; align-items:center; justify-content:center; background:radial-gradient(circle at top,#0E2F2A 0%,#0B141A 68%); color:#E9EDEF; padding:20px; }
    .card { width:100%; max-width:420px; background:#162229; border:1px solid #263942; border-radius:28px; padding:32px 24px; text-align:center; box-shadow:0 24px 60px rgba(0,0,0,.45); }
    .badge { display:inline-block; padding:5px 14px; border-radius:999px; background:rgba(0,168,132,.16); color:#25D366; font-size:12px; font-weight:700; margin-bottom:12px; }
    h1 { margin:0 0 8px; font-size:24px; }
    p { margin:0 0 18px; color:#9FB1BC; font-size:14px; line-height:1.6; }
    .btn { display:block; width:100%; padding:14px 20px; border-radius:999px; border:0; background:#00A884; color:#06211B; font-size:16px; font-weight:800; text-decoration:none; margin-bottom:10px; }
    .code { font-family:monospace; color:#8DD7C3; background:#0B141A; padding:10px; border-radius:12px; border:1px dashed #2A3F4A; direction:ltr; }
  </style>
</head>
<body>
  <main class="card">
    <div class="badge">${typeLabel}</div>
    <h1>${safeTitle}</h1>
    <p>${statusNote}</p>
    ${callLink ? `<a class="btn" href="${deepLink}">انضم في ديجيتال شات</a><div class="code">${safeCode}</div>` : ""}
  </main>
</body>
</html>`;
}

function renderEventGuestHtml({ event }) {
  if (!event) {
    return `<!DOCTYPE html><html lang="ar" dir="rtl"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/><title>حدث غير متاح — ديجيتال شات</title></head><body style="background:#0B141A;color:#E9EDEF;font-family:system-ui;display:flex;align-items:center;justify-content:center;min-height:100vh"><div style="text-align:center"><h2>الحدث غير موجود أو لا يقبل ضيوفاً</h2></div></body></html>`;
  }
  const safeTitle = escapeHtml(event.title);
  const safeDesc = escapeHtml(event.description || "فعالية عبر ديجيتال شات");
  const safeLoc = escapeHtml(event.location || "عبر الإنترنت");
  const dateStr = new Date(event.startsAt || Date.now()).toLocaleString("ar-EG");
  const goingCount = Object.values(event.rsvps || {}).filter((v) => v === "going").length +
    (event.guestRsvps || []).filter((g) => g.status === "going").length;

  return `<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${safeTitle} — ديجيتال شات</title>
  <style>
    * { box-sizing: border-box; font-family: system-ui, -apple-system, sans-serif; }
    body { margin:0; min-height:100vh; display:flex; align-items:center; justify-content:center; background:radial-gradient(circle at top,#0E2F2A 0%,#0B141A 68%); color:#E9EDEF; padding:20px; }
    .card { width:100%; max-width:440px; background:#162229; border:1px solid #263942; border-radius:28px; padding:28px 24px; box-shadow:0 24px 60px rgba(0,0,0,.45); }
    .badge { display:inline-block; padding:5px 12px; border-radius:999px; background:rgba(0,168,132,.16); color:#25D366; font-size:12px; font-weight:700; margin-bottom:10px; }
    h1 { margin:0 0 8px; font-size:23px; }
    p { margin:0 0 10px; color:#9FB1BC; font-size:14px; line-height:1.5; }
    .meta { background:#0B141A; padding:12px; border-radius:14px; margin:14px 0; font-size:13px; color:#CFE3DC; }
    input, select, button { width:100%; padding:12px 14px; border-radius:14px; margin-bottom:10px; font-size:15px; border:1px solid #2A3F4A; background:#101A20; color:#E9EDEF; }
    button { border:0; background:#00A884; color:#06211B; font-weight:800; cursor:pointer; }
    #msg { text-align:center; font-size:13px; color:#25D366; min-height:20px; }
  </style>
</head>
<body>
  <main class="card">
    <div class="badge">دعوة فعالية • ديجيتال شات</div>
    <h1>${safeTitle}</h1>
    <p>${safeDesc}</p>
    <div class="meta">
      <div>🕒 ${escapeHtml(dateStr)}</div>
      <div>📍 ${safeLoc}</div>
      <div>👥 الحاضرون: ${goingCount}</div>
    </div>
    <form onsubmit="submitRsvp(event)">
      <input id="guestName" required placeholder="اسمك الكامل" maxlength="60" />
      <select id="rsvpStatus">
        <option value="going">سأحضر ✅</option>
        <option value="maybe">ربما 🤔</option>
        <option value="not_going">لن أحضر ❌</option>
      </select>
      <button type="submit">تأكيد الرد</button>
    </form>
    <div id="msg"></div>
  </main>
  <script>
    async function submitRsvp(e) {
      e.preventDefault();
      const name = document.getElementById('guestName').value.trim();
      const status = document.getElementById('rsvpStatus').value;
      const msg = document.getElementById('msg');
      msg.innerText = 'جاري الإرسال...';
      try {
        const res = await fetch('/api/events/${encodeURIComponent(event.id)}/guest-rsvp', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ name, status })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'تعذر حفظ الرد');
        msg.innerText = 'تم تسجيل ردك بنجاح ✓';
      } catch (err) {
        msg.style.color = '#FF8A80';
        msg.innerText = err.message;
      }
    }
  </script>
</body>
</html>`;
}

async function handlePublicParityPages({ store, req, res, pathname }) {
  const callMatch = pathname.match(/^\/call\/([^/]+)$/);
  if (callMatch && req.method === "GET") {
    const code = decodeURIComponent(callMatch[1]).toUpperCase();
    const callLink = store.findOne("callLinks", (c) => c.code === code && c.active !== false);
    const html = renderCallGuestHtml({ callLink });
    res.writeHead(callLink ? 200 : 404, {
      "Content-Type": "text/html; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
    });
    res.end(html);
    return true;
  }

  const eventMatch = pathname.match(/^\/event\/([^/]+)$/);
  if (eventMatch && req.method === "GET") {
    const eventId = decodeURIComponent(eventMatch[1]);
    const ev = store.findById("events", eventId);
    const valid = ev && ev.allowGuests ? ev : null;
    const html = renderEventGuestHtml({ event: valid });
    res.writeHead(valid ? 200 : 404, {
      "Content-Type": "text/html; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
    });
    res.end(html);
    return true;
  }
  return false;
}

async function handleExtraParityRoutes({ store, req, res, pathname, readJson, sendJson, authCtx }) {
  // Public Guest Event RSVP (requires allowGuests=true)
  const guestRsvpMatch = pathname.match(/^\/api\/events\/([^/]+)\/guest-rsvp$/);
  if (guestRsvpMatch && req.method === "POST") {
    const eventId = decodeURIComponent(guestRsvpMatch[1]);
    const ev = store.findById("events", eventId);
    if (!ev || !ev.allowGuests) {
      sendJson(res, 404, { error: "الحدث غير متاح للضيوف." });
      return true;
    }
    const body = await readJson(req);
    const name = cleanString(body.name, 60, "");
    if (!name) {
      sendJson(res, 400, { error: "أدخل اسمك." });
      return true;
    }
    const status = ["going", "maybe", "not_going"].includes(body.status) ? body.status : "going";
    const guest = { id: newId("gst"), name, status, createdAt: Date.now() };
    const updated = await store.replace("events", eventId, (prev) => ({
      ...prev,
      guestRsvps: [...(prev.guestRsvps || []).slice(-199), guest],
      updatedAt: Date.now(),
    }));
    store.notify("events", { conversationId: ev.conversationId });
    sendJson(res, 201, { ok: true, guest, eventUrl: buildEventLinkUrl(eventId), totalGuests: (updated.guestRsvps || []).length });
    return true;
  }

  if (!authCtx) return false;
  const uid = authCtx.user.userId;

  // ---- Call Links ----
  if (pathname === "/api/call-links" && req.method === "GET") {
    const items = store
      .filter("callLinks", (c) => c.creatorUid === uid && c.active !== false)
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0))
      .map((c) => ({ ...c, url: buildCallLinkUrl(c.code) }));
    sendJson(res, 200, { items });
    return true;
  }

  if (pathname === "/api/call-links" && req.method === "POST") {
    const body = await readJson(req);
    const callType = body.callType === "video" ? "video" : "voice";
    const title = cleanString(body.title, 80, callType === "video" ? "مكالمة فيديو" : "مكالمة صوتية");
    const code = newInviteCode("CL");
    const now = Date.now();
    const item = {
      id: newId("clk"),
      code,
      roomName: `dc-link-${code.toLowerCase()}`,
      title,
      callType,
      creatorUid: uid,
      creatorName: authCtx.user.displayName || "User",
      allowGuests: body.allowGuests !== false,
      active: true,
      createdAt: now,
    };
    await store.insert("callLinks", item);
    sendJson(res, 201, { item: { ...item, url: buildCallLinkUrl(code) } });
    return true;
  }

  const callLinkDelMatch = pathname.match(/^\/api\/call-links\/([^/]+)$/);
  if (callLinkDelMatch && req.method === "DELETE") {
    const target = decodeURIComponent(callLinkDelMatch[1]).toUpperCase();
    await store.removeWhere("callLinks", (c) => c.creatorUid === uid && (c.code === target || c.id === target));
    sendJson(res, 200, { ok: true });
    return true;
  }

  // ---- Stickers & Packs ----
  if (pathname === "/api/stickers/packs" && req.method === "GET") {
    const userPacks = store.filter("stickerPacks", (p) => p.official || p.ownerUid === uid);
    sendJson(res, 200, { items: [...DEFAULT_STICKER_PACKS, ...userPacks] });
    return true;
  }

  if (pathname === "/api/stickers/packs" && req.method === "POST") {
    const body = await readJson(req);
    const name = cleanString(body.name, 50, "");
    const stickers = Array.isArray(body.stickers)
      ? body.stickers
          .slice(0, 30)
          .map((s) => ({
            id: newId("st"),
            emoji: cleanString(s && s.emoji, 12, "✨"),
            label: cleanString(s && s.label, 24, ""),
          }))
      : [];
    if (!name || stickers.length === 0) {
      sendJson(res, 400, { error: "أدخل اسم الحزمة وملصقاً واحداً على الأقل." });
      return true;
    }
    const pack = {
      id: newId("pack"),
      name,
      author: authCtx.user.displayName || "User",
      ownerUid: uid,
      official: false,
      stickers,
      createdAt: Date.now(),
    };
    await store.insert("stickerPacks", pack);
    sendJson(res, 201, { item: pack });
    return true;
  }

  // ---- FCM-free Background Sync Notifications Feed ----
  if (pathname === "/api/sync/notifications" && req.method === "GET") {
    const since = Number(req._url.searchParams.get("since") || 0) || 0;
    const myConvs = store.filter(
      "conversations",
      (c) => Array.isArray(c.memberUids) && c.memberUids.includes(uid)
    );
    const myConvMap = new Map(myConvs.map((c) => [c.id, c]));
    const unreadMessages = store
      .filter(
        "messages",
        (m) =>
          myConvMap.has(m.conversationId) &&
          m.senderUid !== uid &&
          m.senderUid !== "system" &&
          !m.deletedForAll &&
          (m.createdAt || 0) > since
      )
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0))
      .slice(0, 20)
      .map((m) => {
        const conv = myConvMap.get(m.conversationId);
        return {
          id: m.id,
          conversationId: m.conversationId,
          conversationTitle: conv ? conv.title : "ديجيتال شات",
          senderName: m.senderName || "User",
          preview: (m.viewOnce ? "① " : "") + (m.body || m.kind || "رسالة جديدة").slice(0, 120),
          createdAt: m.createdAt || 0,
          muted: Boolean(conv && ((conv.mutedByUid && conv.mutedByUid[uid]) || conv.mutedFlag)),
        };
      });

    const cutoff = Date.now() - 90_000;
    const ringingCalls = store
      .filter(
        "callSignals",
        (s) => s.calleeUid === uid && s.status === "ringing" && (s.createdAt || 0) > cutoff
      )
      .map((s) => ({
        id: s.id,
        callerName: s.callerName || "User",
        callType: s.callType || "voice",
        roomName: s.roomName || "",
        createdAt: s.createdAt || 0,
      }));

    sendJson(res, 200, {
      ok: true,
      serverTime: Date.now(),
      unreadMessages,
      ringingCalls,
    });
    return true;
  }

  return false;
}

module.exports = {
  handlePublicParityPages,
  handleExtraParityRoutes,
  buildCallLinkUrl,
  buildEventLinkUrl,
};
