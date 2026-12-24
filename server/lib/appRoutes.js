"use strict";

const { cleanString, safeColorHex, newId, newInviteCode, toSafeUser } = require("./security");
const { sendInviteEmail } = require("./brevo");
const { mintLiveKitToken, sanitizeRoomName } = require("./livekit");
const { ensurePublicProfile, isUserAdmin, isUserOwner } = require("./authRoutes");
const { buildInviteUrl, extractInviteCode } = require("./inviteLinks");
const { handleGroupAiMentionIfNeeded } = require("./aiRoutes");

function computeUnreadForViewer(conv, viewerUid) {
  if (!conv) return 0;
  if (conv.unreadByUid && typeof conv.unreadByUid === "object") {
    return Math.max(0, Number(conv.unreadByUid[viewerUid] || 0));
  }
  // Legacy records before per-user unreadByUid existed: never show unread for the sender's own last message
  if (conv.lastMessageSenderUid === viewerUid || conv.lastMessageSenderUid === "system") return 0;
  return Math.max(0, Number(conv.unreadCount || 0));
}

function serializeConvForViewer(conv, viewerUid) {
  if (!conv) return conv;
  const pickFlag = (map, legacy) =>
    map && typeof map === "object" && Object.prototype.hasOwnProperty.call(map, viewerUid)
      ? Boolean(map[viewerUid])
      : Boolean(legacy);
  return {
    ...conv,
    unreadCount: computeUnreadForViewer(conv, viewerUid),
    pinnedFlag: pickFlag(conv.pinnedByUid, conv.pinnedFlag),
    mutedFlag: pickFlag(conv.mutedByUid, conv.mutedFlag),
    archivedFlag: pickFlag(conv.archivedByUid, conv.archivedFlag),
    favoriteFlag: pickFlag(conv.favoriteByUid, conv.favoriteFlag),
    keepArchived: pickFlag(conv.keepArchivedByUid, conv.keepArchived),
    lockedFlag: pickFlag(conv.lockedByUid, false),
    inviteLink: conv.inviteCode ? buildInviteUrl("group", conv.inviteCode) : "",
  };
}

function serializeCommunity(comm) {
  if (!comm) return comm;
  return {
    ...comm,
    inviteLink: comm.inviteCode ? buildInviteUrl("community", comm.inviteCode) : "",
  };
}

async function handleAppRoutes({ store, req, res, pathname, readJson, sendJson, authCtx }) {
  if (!authCtx) {
    return sendJson(res, 401, { error: "يجب تسجيل الدخول للوصول إلى هذه الخدمة." });
  }

  const uid = authCtx.user.userId;
  const userIsAdmin = isUserAdmin(authCtx.user);

  // ---- Profile & Privacy ----
  if (pathname === "/api/profile" && req.method === "PATCH") {
    const body = await readJson(req);
    const displayName = cleanString(body.displayName, 60, authCtx.user.displayName);
    const username = cleanString(body.username, 30, authCtx.user.username)
      .toLowerCase()
      .replace(/[^a-z0-9_.]/g, "");
    const bio = cleanString(body.bio, 180, authCtx.user.bio);
    const avatarColorHex = safeColorHex(body.avatarColorHex, authCtx.user.avatarColorHex || "#00A884");
    const now = Date.now();

    const updated = await store.replace("users", uid, (prev) => ({
      ...prev,
      displayName: displayName || prev.displayName,
      username: username || prev.username,
      bio,
      avatarColorHex,
      updatedAt: now,
    }));
    await ensurePublicProfile(store, updated);
    store.notify("profile", { targetUids: [uid] });
    store.notify("directory");
    return sendJson(res, 200, { user: { ...toSafeUser(updated), isAdmin: userIsAdmin } });
  }

  if (pathname === "/api/privacy" && req.method === "PATCH") {
    const body = await readJson(req);
    const allowed = new Set(["everyone", "contacts", "nobody"]);
    const pick = (v, fb) => (allowed.has(v) ? v : fb);
    const updated = await store.replace("users", uid, (prev) => ({
      ...prev,
      privacyLastSeen: pick(body.privacyLastSeen, prev.privacyLastSeen),
      privacyPhoto: pick(body.privacyPhoto, prev.privacyPhoto),
      privacyAbout: pick(body.privacyAbout, prev.privacyAbout),
      privacyGroups: pick(body.privacyGroups, prev.privacyGroups),
      privacyReadReceipts:
        typeof body.privacyReadReceipts === "boolean" ? body.privacyReadReceipts : prev.privacyReadReceipts,
      silenceUnknownCalls:
        typeof body.silenceUnknownCalls === "boolean" ? body.silenceUnknownCalls : prev.silenceUnknownCalls,
      discoverable: typeof body.discoverable === "boolean" ? body.discoverable : prev.discoverable,
      updatedAt: Date.now(),
    }));
    await ensurePublicProfile(store, updated);
    store.notify("profile", { targetUids: [uid] });
    store.notify("directory");
    return sendJson(res, 200, { user: { ...toSafeUser(updated), isAdmin: userIsAdmin } });
  }

  if (pathname === "/api/directory" && req.method === "GET") {
    const list = store
      .filter("publicProfiles", (p) => p.discoverable !== false)
      .sort((a, b) => String(a.displayName || "").localeCompare(String(b.displayName || "")));
    return sendJson(res, 200, { items: list });
  }

  // ---- Blocked Users ----
  if (pathname === "/api/blocked" && req.method === "GET") {
    const items = store
      .filter("blocked", (b) => b.ownerUid === uid)
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
    return sendJson(res, 200, { items });
  }

  if (pathname === "/api/blocked" && req.method === "POST") {
    const body = await readJson(req);
    const blockedUid = cleanString(body.blockedUid, 80, "");
    if (!blockedUid || blockedUid === uid) {
      return sendJson(res, 400, { error: "معرف المستخدم غير صالح." });
    }
    const item = await store.upsert(
      "blocked",
      (b) => b.ownerUid === uid && b.blockedUid === blockedUid,
      () => ({
        id: `${uid}__${blockedUid}`,
        ownerUid: uid,
        blockedUid,
        displayName: cleanString(body.displayName, 60, "User"),
        createdAt: Date.now(),
      })
    );
    store.notify("blocked", { targetUids: [uid] });
    return sendJson(res, 201, { item });
  }

  const blockedMatch = pathname.match(/^\/api\/blocked\/([^/]+)$/);
  if (blockedMatch && req.method === "DELETE") {
    const target = decodeURIComponent(blockedMatch[1]);
    await store.removeWhere("blocked", (b) => b.ownerUid === uid && (b.blockedUid === target || b.id === target));
    store.notify("blocked", { targetUids: [uid] });
    return sendJson(res, 200, { ok: true });
  }

  // ---- Linked Devices ----
  if (pathname === "/api/devices" && req.method === "GET") {
    const items = store
      .filter("devices", (d) => d.ownerUid === uid)
      .sort((a, b) => (b.lastActiveAt || 0) - (a.lastActiveAt || 0));
    return sendJson(res, 200, { items });
  }

  if (pathname === "/api/devices" && req.method === "POST") {
    const body = await readJson(req);
    const deviceName = cleanString(body.deviceName, 60, "");
    if (!deviceName) return sendJson(res, 400, { error: "أدخل اسم الجهاز." });
    const now = Date.now();
    const item = await store.insert("devices", {
      id: newId("dev"),
      ownerUid: uid,
      deviceName,
      platform: cleanString(body.platform, 30, "Android"),
      appVersion: cleanString(body.appVersion, 20, "2.0"),
      activeSession: true,
      createdAt: now,
      lastActiveAt: now,
    });
    store.notify("devices", { targetUids: [uid] });
    return sendJson(res, 201, { item });
  }

  const deviceMatch = pathname.match(/^\/api\/devices\/([^/]+)$/);
  if (deviceMatch && req.method === "DELETE") {
    const id = decodeURIComponent(deviceMatch[1]);
    const dev = store.findOne("devices", (d) => d.ownerUid === uid && d.id === id);
    if (dev && dev.sessionId) {
      await store.removeWhere("sessions", (s) => s.id === dev.sessionId && s.userId === uid);
    }
    await store.removeWhere("devices", (d) => d.ownerUid === uid && d.id === id);
    store.notify("devices", { targetUids: [uid] });
    return sendJson(res, 200, { ok: true });
  }

  // ---- Conversations ----
  if (pathname === "/api/conversations" && req.method === "GET") {
    const items = store
      .filter("conversations", (c) => Array.isArray(c.memberUids) && c.memberUids.includes(uid))
      .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
      .map((c) => serializeConvForViewer(c, uid));
    return sendJson(res, 200, { items });
  }

  if (pathname === "/api/conversations" && req.method === "POST") {
    const body = await readJson(req);
    const title = cleanString(body.title, 80, "");
    if (!title) return sendJson(res, 400, { error: "عنوان المحادثة مطلوب." });
    const type = ["direct", "group", "announcement"].includes(body.conversationType)
      ? body.conversationType
      : "direct";
    const extraMembers = Array.isArray(body.memberUids)
      ? body.memberUids.filter((m) => typeof m === "string" && m.trim()).map((m) => m.trim())
      : [];
    const memberUids = Array.from(new Set([...extraMembers, uid]));
    const inviteCode = type === "group" || type === "announcement" ? newInviteCode("DC") : "";
    const now = Date.now();
    const conv = {
      id: newId("cnv"),
      conversationType: type,
      title,
      description: cleanString(body.description, 240, ""),
      memberUids,
      adminUids: [uid],
      creatorUid: uid,
      inviteCode,
      communityId: cleanString(body.communityId, 80, ""),
      lastMessageText: "",
      lastMessageSenderUid: "",
      lastMessageKind: "text",
      pinnedFlag: false,
      mutedFlag: false,
      archivedFlag: false,
      favoriteFlag: false,
      unreadCount: 0,
      unreadByUid: Object.fromEntries(memberUids.map((m) => [m, 0])),
      onlyAdminsPost: false,
      disappearingHours: 0,
      avatarColorHex: safeColorHex(body.avatarColorHex, "#00A884"),
      createdAt: now,
      updatedAt: now,
    };
    await store.insert("conversations", conv);
    if (inviteCode) {
      await store.insert("inviteCodes", {
        id: inviteCode,
        code: inviteCode,
        targetType: "group",
        targetId: conv.id,
        creatorUid: uid,
        activeFlag: true,
        createdAt: now,
      });
    }
    store.notify("conversations", { targetUids: memberUids });
    return sendJson(res, 201, { item: serializeConvForViewer(conv, uid) });
  }

  const convFlagsMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/flags$/);
  if (convFlagsMatch && req.method === "PATCH") {
    const convId = decodeURIComponent(convFlagsMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const body = await readJson(req);
    const updated = await store.replace("conversations", convId, (prev) => {
      const next = { ...prev };
      const setPerUser = (mapKey, legacyKey, value) => {
        if (typeof value !== "boolean") return;
        next[mapKey] = { ...(prev[mapKey] || {}), [uid]: value };
        if (legacyKey) next[legacyKey] = value;
      };
      setPerUser("pinnedByUid", "pinnedFlag", body.pinnedFlag);
      setPerUser("mutedByUid", "mutedFlag", body.mutedFlag);
      setPerUser("archivedByUid", "archivedFlag", body.archivedFlag);
      setPerUser("favoriteByUid", "favoriteFlag", body.favoriteFlag);
      setPerUser("keepArchivedByUid", "keepArchived", body.keepArchived);
      setPerUser("lockedByUid", null, body.lockedFlag);
      return next;
    });
    store.notify("conversations", { targetUids: [uid] });
    return sendJson(res, 200, { item: serializeConvForViewer(updated, uid) });
  }

  const convSettingsMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/settings$/);
  if (convSettingsMatch && req.method === "PATCH") {
    const convId = decodeURIComponent(convSettingsMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    if (conv.conversationType !== "direct" && !conv.adminUids.includes(uid) && !userIsAdmin) {
      return sendJson(res, 403, { error: "هذه الإعدادات للمشرفين فقط." });
    }
    const body = await readJson(req);
    const updated = await store.replace("conversations", convId, (prev) => ({
      ...prev,
      title: typeof body.title === "string" && cleanString(body.title, 80, "") ? cleanString(body.title, 80, prev.title) : prev.title,
      disappearingHours: Number.isFinite(Number(body.disappearingHours))
        ? Math.max(0, Number(body.disappearingHours))
        : prev.disappearingHours,
      onlyAdminsPost:
        typeof body.onlyAdminsPost === "boolean" ? body.onlyAdminsPost : prev.onlyAdminsPost,
      onlyAdminsAddMembers:
        typeof body.onlyAdminsAddMembers === "boolean" ? body.onlyAdminsAddMembers : Boolean(prev.onlyAdminsAddMembers),
      requireApproval:
        typeof body.requireApproval === "boolean" ? body.requireApproval : Boolean(prev.requireApproval),
      allowAllMentionAdminsOnly:
        typeof body.allowAllMentionAdminsOnly === "boolean"
          ? body.allowAllMentionAdminsOnly
          : Boolean(prev.allowAllMentionAdminsOnly),
      description:
        typeof body.description === "string" ? cleanString(body.description, 240, "") : prev.description,
      updatedAt: Date.now(),
    }));
    store.notify("conversations", { targetUids: updated.memberUids });
    return sendJson(res, 200, { item: serializeConvForViewer(updated, uid) });
  }

  const convReadMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/read$/);
  if (convReadMatch && req.method === "POST") {
    const convId = decodeURIComponent(convReadMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const now = Date.now();
    await store.replace("conversations", convId, (prev) => ({
      ...prev,
      unreadCount: 0,
      unreadByUid: { ...(prev.unreadByUid || {}), [uid]: 0 },
    }));
    // Only record readBy timestamp if user has privacyReadReceipts enabled
    if (authCtx.user.privacyReadReceipts !== false) {
      let touched = false;
      for (const m of store.all("messages")) {
        if (m.conversationId === convId && m.senderUid !== uid && !(m.readBy && m.readBy[uid])) {
          m.readBy = { ...(m.readBy || {}), [uid]: now };
          touched = true;
        }
      }
      if (touched) {
        await store.saveAll("messages");
        store.notify("messages", { conversationId: convId, targetUids: conv.memberUids });
      }
    }
    store.notify("conversations", { targetUids: [uid] });
    return sendJson(res, 200, { ok: true });
  }

  const convDeleteMatch = pathname.match(/^\/api\/conversations\/([^/]+)$/);
  if (convDeleteMatch && req.method === "DELETE") {
    const convId = decodeURIComponent(convDeleteMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const members = conv.memberUids;
    await store.removeWhere("conversations", (c) => c.id === convId);
    await store.removeWhere("messages", (m) => m.conversationId === convId);
    store.notify("conversations", { targetUids: members });
    store.notify("messages", { conversationId: convId, targetUids: members });
    return sendJson(res, 200, { ok: true });
  }

  // ---- Messages (with Pagination, Idempotency, Media, ViewOnce, Receipts, Enhanced Polls) ----
  function sanitizeMessageForViewer(msg, viewerUid) {
    if (!msg) return msg;
    const isAdminOrSender = msg.senderUid === viewerUid || userIsAdmin;
    // Enforce anonymous polls: strip voter UIDs for others while preserving option counts
    let out = msg;
    if (msg.kind === "poll" && msg.pollAnonymous) {
      const counts = {};
      for (const v of Object.values(msg.pollVoterMap || {})) {
        for (const opt of String(v).split(",").filter(Boolean)) {
          counts[opt] = (counts[opt] || 0) + 1;
        }
      }
      const myVote = msg.pollVoterMap && msg.pollVoterMap[viewerUid] ? { [viewerUid]: msg.pollVoterMap[viewerUid] } : {};
      out = { ...out, pollVoterMap: myVote, pollOptionCounts: counts };
    }
    // Strip readBy entries for users who disabled read receipts (unless it's viewer's own entry)
    if (out.readBy && !isAdminOrSender) {
      const filteredReadBy = {};
      for (const [k, v] of Object.entries(out.readBy)) {
        if (k === viewerUid) {
          filteredReadBy[k] = v;
        } else {
          const u = store.findById("users", k);
          if (!u || u.privacyReadReceipts !== false) filteredReadBy[k] = v;
        }
      }
      out = { ...out, readBy: filteredReadBy };
    }
    return out;
  }

  const msgsMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/messages$/);
  if (msgsMatch && req.method === "GET") {
    const convId = decodeURIComponent(msgsMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const now = Date.now();
    const q = req._url.searchParams;
    const limit = Math.max(1, Math.min(200, Number(q.get("limit") || 120) || 120));
    const before = Number(q.get("before") || 0) || 0;
    const filtered = store
      .filter(
        "messages",
        (m) =>
          m.conversationId === convId &&
          (!m.expiresAtMillis || m.expiresAtMillis > now || (Array.isArray(m.keptBy) && m.keptBy.length > 0)) &&
          (!before || (m.createdAt || 0) < before)
      )
      .sort((a, b) => (a.createdAt || 0) - (b.createdAt || 0));
    const page = filtered.length > limit ? filtered.slice(filtered.length - limit) : filtered;
    const items = page.map((m) => sanitizeMessageForViewer(m, uid));
    return sendJson(res, 200, { items, hasMore: filtered.length > limit });
  }

  if (msgsMatch && req.method === "POST") {
    const convId = decodeURIComponent(msgsMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    if (conv.onlyAdminsPost && !conv.adminUids.includes(uid) && !userIsAdmin) {
      return sendJson(res, 403, { error: "المشرفون فقط يمكنهم الإرسال في هذه المحادثة." });
    }
    const body = await readJson(req);
    const clientMessageId = cleanString(body.clientMessageId, 80, "");
    if (clientMessageId) {
      const existing = store.findOne(
        "messages",
        (m) => m.conversationId === convId && m.senderUid === uid && m.clientMessageId === clientMessageId
      );
      if (existing) {
        return sendJson(res, 200, { item: sanitizeMessageForViewer(existing, uid), deduplicated: true });
      }
    }

    const kind = ["text", "poll", "image", "video", "audio", "voice", "document", "location", "contact", "sticker", "system"].includes(body.kind)
      ? body.kind
      : "text";
    const textBody = cleanString(kind === "poll" ? body.pollQuestion : body.body, 4000, "");
    if (
      conv.conversationType !== "direct" &&
      conv.allowAllMentionAdminsOnly &&
      /@all\b|@الكل\b/i.test(textBody) &&
      !(conv.adminUids || []).includes(uid) &&
      !userIsAdmin
    ) {
      return sendJson(res, 403, { error: "الإشارة إلى @all مسموحة للمشرفين فقط في هذه المجموعة." });
    }
    const mediaId = cleanString(body.mediaId, 80, "");
    if (!textBody && !mediaId) return sendJson(res, 400, { error: "الرسالة فارغة." });
    const pollOptions =
      kind === "poll" && Array.isArray(body.pollOptions)
        ? body.pollOptions.map((o) => cleanString(o, 120, "")).filter(Boolean).slice(0, 12)
        : [];
    if (kind === "poll" && pollOptions.length < 2) {
      return sendJson(res, 400, { error: "أضف خيارين على الأقل للاستطلاع." });
    }

    // Validate attached media ownership if supplied
    let mediaRecord = null;
    if (mediaId) {
      mediaRecord = store.findById("media", mediaId);
      if (!mediaRecord || mediaRecord.ownerUid !== uid) {
        return sendJson(res, 400, { error: "معرف الوسائط غير صالح." });
      }
      if (!mediaRecord.conversationId) {
        await store.replace("media", mediaId, (prev) => ({ ...prev, conversationId: convId }));
      }
    }

    const now = Date.now();
    const expiresAtMillis =
      conv.disappearingHours && Number(conv.disappearingHours) > 0
        ? now + Number(conv.disappearingHours) * 3_600_000
        : 0;
    const msg = {
      id: newId("msg"),
      clientMessageId,
      conversationId: convId,
      senderUid: uid,
      senderName: cleanString(body.senderName, 60, authCtx.user.displayName || "Digital Chat User"),
      memberUids: conv.memberUids,
      body: textBody || (mediaRecord ? mediaRecord.originalName : ""),
      kind,
      mediaUri: cleanString(body.mediaUri, 500, ""),
      mediaId,
      mediaMime: mediaRecord ? mediaRecord.mimeType : cleanString(body.mediaMime, 80, ""),
      mediaName: mediaRecord ? mediaRecord.originalName : cleanString(body.mediaName, 120, ""),
      mediaSize: mediaRecord ? mediaRecord.sizeBytes : Math.max(0, Number(body.mediaSize || 0) || 0),
      voiceDurationMs: Math.max(0, Number(body.voiceDurationMs || mediaRecord?.durationMs || 0) || 0),
      viewOnce: Boolean(body.viewOnce || mediaRecord?.viewOnce),
      viewOnceOpenedBy: {},
      forwarded: Boolean(body.forwarded),
      replyToMessageId: cleanString(body.replyToMessageId, 80, ""),
      replyToPreview: cleanString(body.replyToPreview, 140, ""),
      deliveryState: "delivered",
      readBy: { [uid]: now },
      starredBy: [],
      keptBy: [],
      editedFlag: false,
      deletedForAll: false,
      pinnedFlag: false,
      expiresAtMillis,
      reactions: {},
      pollQuestion: kind === "poll" ? textBody : "",
      pollOptions,
      pollAllowMultiple: kind === "poll" ? Boolean(body.pollAllowMultiple) : false,
      pollAnonymous: kind === "poll" ? Boolean(body.pollAnonymous) : false,
      pollExpiresAt: kind === "poll" && Number(body.pollExpiresAt) > now ? Number(body.pollExpiresAt) : 0,
      pollVoterMap: {},
      createdAt: now,
      updatedAt: now,
    };
    await store.insert("messages", msg);
    const preview = (msg.viewOnce ? "① " : "") + (msg.body || kind).slice(0, 120);
    await store.replace("conversations", convId, (prev) => {
      const nextUnread = { ...(prev.unreadByUid || {}) };
      const nextArchived = { ...(prev.archivedByUid || {}) };
      for (const mUid of prev.memberUids || []) {
        if (mUid === uid) {
          nextUnread[mUid] = 0;
        } else {
          nextUnread[mUid] = (Number(nextUnread[mUid] || 0)) + 1;
          // Preserve archive when user has keepArchived enabled (WhatsApp "Keep chats archived")
          const keep =
            (prev.keepArchivedByUid && prev.keepArchivedByUid[mUid] === true) ||
            prev.keepArchived === true;
          if (nextArchived[mUid] && !keep) {
            nextArchived[mUid] = false;
          }
        }
      }
      return {
        ...prev,
        lastMessageText: preview,
        lastMessageSenderUid: uid,
        lastMessageKind: kind,
        unreadCount: 0,
        unreadByUid: nextUnread,
        archivedByUid: nextArchived,
        updatedAt: now,
      };
    });
    store.notify("messages", { conversationId: convId, targetUids: conv.memberUids });
    store.notify("conversations", { targetUids: conv.memberUids });
    if (msg.kind === "text" && msg.body) {
      setImmediate(() => {
        handleGroupAiMentionIfNeeded({ store, convId, triggerMsg: msg }).catch((err) => {
          console.error("[AI mention] Failed:", err && err.message ? err.message : err);
        });
      });
    }
    return sendJson(res, 201, { item: sanitizeMessageForViewer(msg, uid) });
  }

  const msgPatchMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/messages\/([^/]+)$/);
  if (msgPatchMatch && req.method === "PATCH") {
    const convId = decodeURIComponent(msgPatchMatch[1]);
    const msgId = decodeURIComponent(msgPatchMatch[2]);
    const conv = store.findById("conversations", convId);
    const msg = store.findById("messages", msgId);
    if (!conv || !msg || msg.conversationId !== convId || !conv.memberUids.includes(uid)) {
      return sendJson(res, 404, { error: "الرسالة غير موجودة." });
    }
    const body = await readJson(req);
    const isOwnerOrAdmin = msg.senderUid === uid || conv.adminUids.includes(uid) || userIsAdmin;

    if (body.deletedForAll === true && !isOwnerOrAdmin) {
      return sendJson(res, 403, { error: "غير مسموح بحذف هذه الرسالة للجميع." });
    }
    if (typeof body.body === "string" && msg.senderUid !== uid) {
      return sendJson(res, 403, { error: "يمكنك تعديل رسائلك فقط." });
    }

    const updated = await store.replace("messages", msgId, (prev) => {
      const next = { ...prev, updatedAt: Date.now() };
      if (typeof body.pinnedFlag === "boolean") {
        next.pinnedFlag = body.pinnedFlag;
      }
      if (typeof body.starred === "boolean" && !prev.viewOnce) {
        const stars = new Set(prev.starredBy || []);
        if (body.starred) stars.add(uid);
        else stars.delete(uid);
        next.starredBy = Array.from(stars);
      }
      if (typeof body.kept === "boolean" && !prev.viewOnce) {
        const kept = new Set(prev.keptBy || []);
        if (body.kept) kept.add(uid);
        else kept.delete(uid);
        next.keptBy = Array.from(kept);
      }
      if (body.deletedForAll === true) {
        next.deletedForAll = true;
        next.body = "";
        next.mediaId = "";
      }
      if (typeof body.body === "string") {
        next.body = cleanString(body.body, 4000, prev.body);
        next.editedFlag = true;
        next.editedAt = Date.now();
      }
      return next;
    });
    store.notify("messages", { conversationId: convId, targetUids: conv.memberUids });
    return sendJson(res, 200, { item: sanitizeMessageForViewer(updated, uid) });
  }

  const msgPollEditMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/messages\/([^/]+)\/poll$/);
  if (msgPollEditMatch && req.method === "PATCH") {
    const convId = decodeURIComponent(msgPollEditMatch[1]);
    const msgId = decodeURIComponent(msgPollEditMatch[2]);
    const conv = store.findById("conversations", convId);
    const msg = store.findById("messages", msgId);
    if (!conv || !msg || msg.conversationId !== convId || msg.kind !== "poll") {
      return sendJson(res, 404, { error: "الاستطلاع غير موجود." });
    }
    if (msg.senderUid !== uid && !userIsAdmin) {
      return sendJson(res, 403, { error: "يمكن لمنشئ الاستطلاع فقط تعديله." });
    }
    if (Date.now() - (msg.createdAt || 0) > 15 * 60 * 1000) {
      return sendJson(res, 400, { error: "انتهت مهلة تعديل سؤال الاستطلاع (15 دقيقة)." });
    }
    const body = await readJson(req);
    const newQ = cleanString(body.pollQuestion, 300, msg.pollQuestion);
    const updated = await store.replace("messages", msgId, (prev) => ({
      ...prev,
      pollQuestion: newQ,
      body: newQ,
      editedFlag: true,
      editedAt: Date.now(),
      updatedAt: Date.now(),
    }));
    store.notify("messages", { conversationId: convId, targetUids: conv.memberUids });
    return sendJson(res, 200, { item: sanitizeMessageForViewer(updated, uid) });
  }

  const msgReactMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/messages\/([^/]+)\/react$/);
  if (msgReactMatch && req.method === "POST") {
    const convId = decodeURIComponent(msgReactMatch[1]);
    const msgId = decodeURIComponent(msgReactMatch[2]);
    const conv = store.findById("conversations", convId);
    const msg = store.findById("messages", msgId);
    if (!conv || !msg || msg.conversationId !== convId || !conv.memberUids.includes(uid)) {
      return sendJson(res, 404, { error: "الرسالة غير موجودة." });
    }
    const body = await readJson(req);
    const emoji = cleanString(body.emoji, 12, "");
    const updated = await store.replace("messages", msgId, (prev) => {
      const reactions = { ...(prev.reactions || {}) };
      if (!emoji || reactions[uid] === emoji) delete reactions[uid];
      else reactions[uid] = emoji;
      return { ...prev, reactions, updatedAt: Date.now() };
    });
    store.notify("messages", { conversationId: convId, targetUids: conv.memberUids });
    return sendJson(res, 200, { item: sanitizeMessageForViewer(updated, uid) });
  }

  const msgVoteMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/messages\/([^/]+)\/vote$/);
  if (msgVoteMatch && req.method === "POST") {
    const convId = decodeURIComponent(msgVoteMatch[1]);
    const msgId = decodeURIComponent(msgVoteMatch[2]);
    const conv = store.findById("conversations", convId);
    const msg = store.findById("messages", msgId);
    if (!conv || !msg || msg.conversationId !== convId || !conv.memberUids.includes(uid)) {
      return sendJson(res, 404, { error: "الاستطلاع غير موجود." });
    }
    if (msg.pollExpiresAt && Date.now() > msg.pollExpiresAt) {
      return sendJson(res, 400, { error: "انتهى وقت التصويت في هذا الاستطلاع." });
    }
    const body = await readJson(req);
    const optionIndex = Number(body.optionIndex);
    if (!Number.isInteger(optionIndex) || optionIndex < 0 || optionIndex >= (msg.pollOptions || []).length) {
      return sendJson(res, 400, { error: "خيار غير صالح." });
    }
    const optStr = String(optionIndex);
    const updated = await store.replace("messages", msgId, (prev) => {
      const voterMap = { ...(prev.pollVoterMap || {}) };
      if (prev.pollAllowMultiple) {
        const cur = new Set(String(voterMap[uid] || "").split(",").filter(Boolean));
        if (cur.has(optStr)) cur.delete(optStr);
        else cur.add(optStr);
        if (cur.size === 0) delete voterMap[uid];
        else voterMap[uid] = Array.from(cur).sort().join(",");
      } else {
        voterMap[uid] = optStr;
      }
      return { ...prev, pollVoterMap: voterMap, updatedAt: Date.now() };
    });
    store.notify("messages", { conversationId: convId, targetUids: conv.memberUids });
    return sendJson(res, 200, { item: sanitizeMessageForViewer(updated, uid) });
  }

  // ---- Invites ----
  if (pathname === "/api/invites/join" && req.method === "POST") {
    const body = await readJson(req);
    const code = extractInviteCode(cleanString(body.code, 260, ""));
    const inv = store.findOne("inviteCodes", (i) => i.code === code && i.activeFlag !== false);
    if (!inv) return sendJson(res, 404, { error: "رابط أو رمز الدعوة غير صحيح أو منتهي الصلاحية." });

    if (inv.targetType === "community") {
      const comm = await store.replace("communities", inv.targetId, (prev) => ({
        ...prev,
        memberUids: Array.from(new Set([...(prev.memberUids || []), uid])),
        updatedAt: Date.now(),
      }));
      if (!comm) return sendJson(res, 404, { error: "المجتمع غير موجود." });
      store.notify("communities", { targetUids: comm.memberUids });
      return sendJson(res, 200, { targetType: "community", targetId: comm.id });
    }

    const existingConv = store.findById("conversations", inv.targetId);
    if (!existingConv) return sendJson(res, 404, { error: "المجموعة غير موجودة." });
    if (existingConv.memberUids.includes(uid)) {
      return sendJson(res, 200, { targetType: "group", targetId: existingConv.id, pending: false });
    }
    if (existingConv.requireApproval && !userIsAdmin) {
      const jr = await store.upsert(
        "joinRequests",
        (r) => r.conversationId === existingConv.id && r.requesterUid === uid && r.status === "pending",
        () => ({
          id: newId("jreq"),
          conversationId: existingConv.id,
          requesterUid: uid,
          requesterName: authCtx.user.displayName || "User",
          status: "pending",
          createdAt: Date.now(),
        })
      );
      store.notify("conversations", { targetUids: existingConv.adminUids });
      return sendJson(res, 202, {
        targetType: "group",
        targetId: existingConv.id,
        pending: true,
        requestId: jr.id,
        message: "تم إرسال طلب الانضمام للمشرفين بانتظار الموافقة.",
      });
    }
    const conv = await store.replace("conversations", inv.targetId, (prev) => ({
      ...prev,
      memberUids: Array.from(new Set([...(prev.memberUids || []), uid])),
      updatedAt: Date.now(),
    }));
    store.notify("conversations", { targetUids: conv.memberUids });
    return sendJson(res, 200, { targetType: "group", targetId: conv.id, pending: false });
  }

  if (pathname === "/api/invites/email" && req.method === "POST") {
    const body = await readJson(req);
    await sendInviteEmail({
      to: body.toEmail,
      senderName: authCtx.user.displayName,
      inviteCode: body.inviteCode,
    });
    return sendJson(res, 200, { ok: true, message: "تم إرسال الدعوة البريدية بنجاح عبر Brevo." });
  }

  // ---- LiveKit Voice & Video Call Token ----
  if (pathname === "/api/livekit-token" && req.method === "POST") {
    const body = await readJson(req);
    const callType = body.callType === "video" ? "video" : "voice";
    const peerName = cleanString(body.peerName, 80, "Live Call");
    const peerUid = cleanString(body.peerUid, 80, "");
    const requestedRoom = cleanString(body.roomName, 80, "");
    const roomName = sanitizeRoomName(requestedRoom || `shinra-${uid.slice(-6)}-${Date.now().toString(36)}`);
    const tokenInfo = mintLiveKitToken({
      identity: uid,
      name: authCtx.user.displayName || authCtx.user.email || uid,
      roomName,
      ttlSeconds: 3600,
    });
    if (body.logCall !== false) {
      const call = {
        id: newId("cal"),
        userId: uid,
        peerName,
        peerUid,
        callType,
        direction: "outgoing",
        durationSeconds: 0,
        statusLabel: callType === "video" ? "مكالمة فيديو" : "مكالمة صوتية",
        createdAt: Date.now(),
      };
      await store.insert("calls", call);
      store.notify("calls", { targetUids: [uid] });
    }
    return sendJson(res, 200, { ok: true, ...tokenInfo, callType });
  }

  // ---- Communities ----
  if (pathname === "/api/communities" && req.method === "GET") {
    const items = store
      .filter("communities", (c) => Array.isArray(c.memberUids) && c.memberUids.includes(uid))
      .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
      .map((c) => serializeCommunity(c));
    return sendJson(res, 200, { items });
  }

  if (pathname === "/api/communities" && req.method === "POST") {
    const body = await readJson(req);
    const name = cleanString(body.name, 80, "");
    if (!name) return sendJson(res, 400, { error: "اسم المجتمع مطلوب." });
    const inviteCode = newInviteCode("CM");
    const now = Date.now();
    const comm = {
      id: newId("com"),
      name,
      description: cleanString(body.description, 240, ""),
      announcementText: cleanString(body.announcementText, 300, ""),
      creatorUid: uid,
      adminUids: [uid],
      memberUids: [uid],
      subGroupIds: [],
      inviteCode,
      avatarColorHex: safeColorHex(body.avatarColorHex, "#2B7DE9"),
      createdAt: now,
      updatedAt: now,
    };
    await store.insert("communities", comm);
    await store.insert("inviteCodes", {
      id: inviteCode,
      code: inviteCode,
      targetType: "community",
      targetId: comm.id,
      creatorUid: uid,
      activeFlag: true,
      createdAt: now,
    });
    store.notify("communities", { targetUids: [uid] });
    return sendJson(res, 201, { item: serializeCommunity(comm) });
  }

  const commAnnMatch = pathname.match(/^\/api\/communities\/([^/]+)\/announcement$/);
  if (commAnnMatch && req.method === "PATCH") {
    const id = decodeURIComponent(commAnnMatch[1]);
    const comm = store.findById("communities", id);
    if (!comm || (!comm.adminUids.includes(uid) && !userIsAdmin)) {
      return sendJson(res, 403, { error: "غير مسموح بتعديل إعلان هذا المجتمع." });
    }
    const body = await readJson(req);
    const updated = await store.replace("communities", id, (prev) => ({
      ...prev,
      announcementText: cleanString(body.announcementText, 300, ""),
      updatedAt: Date.now(),
    }));
    store.notify("communities", { targetUids: updated.memberUids });
    return sendJson(res, 200, { item: updated });
  }

  // ---- Channels & Posts ----
  if (pathname === "/api/channels" && req.method === "GET") {
    const items = store
      .filter("channels", (ch) => ch.publicFlag !== false || (ch.adminUids || []).includes(uid))
      .sort((a, b) => (b.followerCount || 0) - (a.followerCount || 0));
    return sendJson(res, 200, { items });
  }

  if (pathname === "/api/channels" && req.method === "POST") {
    const body = await readJson(req);
    const name = cleanString(body.name, 80, "");
    if (!name) return sendJson(res, 400, { error: "اسم القناة مطلوب." });
    const now = Date.now();
    const ch = {
      id: newId("chn"),
      name,
      description: cleanString(body.description, 240, ""),
      creatorUid: uid,
      adminUids: [uid],
      followerUids: [uid],
      followerCount: 1,
      publicFlag: true,
      verifiedFlag: false,
      category: cleanString(body.category, 40, "General"),
      avatarColorHex: safeColorHex(body.avatarColorHex, "#8B5CF6"),
      createdAt: now,
      updatedAt: now,
    };
    await store.insert("channels", ch);
    store.notify("channels");
    return sendJson(res, 201, { item: ch });
  }

  const chFollowMatch = pathname.match(/^\/api\/channels\/([^/]+)\/follow$/);
  if (chFollowMatch && req.method === "POST") {
    const id = decodeURIComponent(chFollowMatch[1]);
    const updated = await store.replace("channels", id, (prev) => {
      const followers = new Set(prev.followerUids || []);
      if (followers.has(uid)) followers.delete(uid);
      else followers.add(uid);
      const list = Array.from(followers);
      return { ...prev, followerUids: list, followerCount: list.length, updatedAt: Date.now() };
    });
    if (!updated) return sendJson(res, 404, { error: "القناة غير موجودة." });
    store.notify("channels");
    return sendJson(res, 200, { item: updated });
  }

  const chPostsMatch = pathname.match(/^\/api\/channels\/([^/]+)\/posts$/);
  if (chPostsMatch && req.method === "GET") {
    const chId = decodeURIComponent(chPostsMatch[1]);
    const items = store
      .filter("channelPosts", (p) => p.channelId === chId && p.publicFlag !== false)
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
    return sendJson(res, 200, { items });
  }

  if (chPostsMatch && req.method === "POST") {
    const chId = decodeURIComponent(chPostsMatch[1]);
    const ch = store.findById("channels", chId);
    if (!ch) return sendJson(res, 404, { error: "القناة غير موجودة." });
    if (!(ch.adminUids || []).includes(uid) && !userIsAdmin) {
      return sendJson(res, 403, { error: "مشرفو القناة فقط يمكنهم النشر." });
    }
    const body = await readJson(req);
    const textBody = cleanString(body.body, 2000, "");
    if (!textBody) return sendJson(res, 400, { error: "محتوى المنشور فارغ." });
    const now = Date.now();
    const post = {
      id: newId("pst"),
      channelId: chId,
      authorUid: uid,
      authorName: cleanString(body.authorName, 60, authCtx.user.displayName),
      body: textBody,
      kind: "text",
      mediaUri: "",
      pinnedFlag: false,
      reactionCount: 0,
      publicFlag: true,
      createdAt: now,
      updatedAt: now,
    };
    await store.insert("channelPosts", post);
    store.notify("channelPosts", { channelId: chId });
    return sendJson(res, 201, { item: post });
  }

  const chPostReactMatch = pathname.match(/^\/api\/channels\/([^/]+)\/posts\/([^/]+)\/react$/);
  if (chPostReactMatch && req.method === "POST") {
    const chId = decodeURIComponent(chPostReactMatch[1]);
    const postId = decodeURIComponent(chPostReactMatch[2]);
    const updated = await store.replace("channelPosts", postId, (prev) =>
      prev.channelId === chId ? { ...prev, reactionCount: (prev.reactionCount || 0) + 1 } : prev
    );
    if (!updated) return sendJson(res, 404, { error: "المنشور غير موجود." });
    store.notify("channelPosts", { channelId: chId });
    return sendJson(res, 200, { item: updated });
  }

  const chPostDeleteMatch = pathname.match(/^\/api\/channels\/([^/]+)\/posts\/([^/]+)$/);
  if (chPostDeleteMatch && req.method === "DELETE") {
    const chId = decodeURIComponent(chPostDeleteMatch[1]);
    const postId = decodeURIComponent(chPostDeleteMatch[2]);
    const post = store.findById("channelPosts", postId);
    const ch = store.findById("channels", chId);
    if (!post || !ch) return sendJson(res, 404, { error: "غير موجود." });
    if (post.authorUid !== uid && !(ch.adminUids || []).includes(uid) && !userIsAdmin) {
      return sendJson(res, 403, { error: "غير مسموح بحذف هذا المنشور." });
    }
    await store.removeWhere("channelPosts", (p) => p.id === postId);
    store.notify("channelPosts", { channelId: chId });
    return sendJson(res, 200, { ok: true });
  }

  // ---- Statuses (with expiry, group statuses, audience filtering & media) ----
  if (pathname === "/api/statuses" && req.method === "GET") {
    const now = Date.now();
    const myConvIds = new Set(
      store.filter("conversations", (c) => Array.isArray(c.memberUids) && c.memberUids.includes(uid)).map((c) => c.id)
    );
    const items = store
      .filter("statuses", (s) => {
        if (s.activeFlag === false) return false;
        if (s.expiresAtMillis && s.expiresAtMillis <= now) return false;
        if (s.authorUid === uid || userIsAdmin) return true;
        if (s.groupId) return myConvIds.has(s.groupId);
        if (s.privacy === "nobody") return false;
        if (Array.isArray(s.allowedUids) && s.allowedUids.length > 0 && !s.allowedUids.includes(uid)) return false;
        return true;
      })
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
    return sendJson(res, 200, { items });
  }

  if (pathname === "/api/statuses" && req.method === "POST") {
    const body = await readJson(req);
    const caption = cleanString(body.caption, 400, "");
    const mediaId = cleanString(body.mediaId, 80, "");
    if (!caption && !mediaId) return sendJson(res, 400, { error: "أدخل نص الحالة أو أرفق وسائط." });
    const groupId = cleanString(body.groupId, 80, "");
    if (groupId) {
      const g = store.findById("conversations", groupId);
      if (!g || !g.memberUids.includes(uid)) return sendJson(res, 403, { error: "غير عضو في هذه المجموعة." });
    }
    const now = Date.now();
    const status = {
      id: newId("sts"),
      authorUid: uid,
      authorName: cleanString(body.authorName, 60, authCtx.user.displayName),
      caption,
      mediaId,
      groupId,
      bgColorHex: safeColorHex(body.bgColorHex, "#0B3F36"),
      privacy: ["everyone", "contacts", "nobody", "only", "group"].includes(body.privacy) ? body.privacy : "contacts",
      allowedUids: Array.isArray(body.allowedUids) ? body.allowedUids.filter((x) => typeof x === "string") : [],
      viewerUids: [uid],
      reactionCount: 0,
      activeFlag: true,
      expiresAtMillis: now + 24 * 60 * 60 * 1000,
      createdAt: now,
      updatedAt: now,
    };
    await store.insert("statuses", status);
    if (mediaId) {
      await store.replace("media", mediaId, (prev) => ({ ...prev, statusId: status.id }));
    }
    store.notify("statuses");
    return sendJson(res, 201, { item: status });
  }

  const statusViewMatch = pathname.match(/^\/api\/statuses\/([^/]+)\/view$/);
  if (statusViewMatch && req.method === "POST") {
    const id = decodeURIComponent(statusViewMatch[1]);
    const body = await readJson(req);
    const updated = await store.replace("statuses", id, (prev) => ({
      ...prev,
      viewerUids: Array.from(new Set([...(prev.viewerUids || []), uid])),
      reactionCount: (prev.reactionCount || 0) + (body.addReaction ? 1 : 0),
      updatedAt: Date.now(),
    }));
    if (!updated) return sendJson(res, 404, { error: "الحالة غير موجودة." });
    store.notify("statuses");
    return sendJson(res, 200, { item: updated });
  }

  const statusDeleteMatch = pathname.match(/^\/api\/statuses\/([^/]+)$/);
  if (statusDeleteMatch && req.method === "DELETE") {
    const id = decodeURIComponent(statusDeleteMatch[1]);
    const existing = store.findById("statuses", id);
    if (!existing) return sendJson(res, 404, { error: "غير موجود." });
    if (existing.authorUid !== uid && !userIsAdmin) return sendJson(res, 403, { error: "غير مسموح." });
    await store.removeWhere("statuses", (s) => s.id === id);
    store.notify("statuses");
    return sendJson(res, 200, { ok: true });
  }

  // ---- Calls ----
  if (pathname === "/api/calls" && req.method === "GET") {
    const items = store
      .filter("calls", (c) => c.userId === uid)
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
    return sendJson(res, 200, { items });
  }

  if (pathname === "/api/calls" && req.method === "POST") {
    const body = await readJson(req);
    const now = Date.now();
    const call = {
      id: newId("cal"),
      userId: uid,
      peerName: cleanString(body.peerName, 80, "Contact"),
      peerUid: cleanString(body.peerUid, 80, ""),
      callType: body.callType === "video" ? "video" : "voice",
      direction: "outgoing",
      durationSeconds: 0,
      statusLabel: "Logged",
      createdAt: now,
    };
    await store.insert("calls", call);
    store.notify("calls", { targetUids: [uid] });
    return sendJson(res, 201, { item: call });
  }

  const callDeleteMatch = pathname.match(/^\/api\/calls\/([^/]+)$/);
  if (callDeleteMatch && req.method === "DELETE") {
    const id = decodeURIComponent(callDeleteMatch[1]);
    await store.removeWhere("calls", (c) => c.id === id && c.userId === uid);
    store.notify("calls", { targetUids: [uid] });
    return sendJson(res, 200, { ok: true });
  }

  // ---- Reports ----
  if (pathname === "/api/reports/mine" && req.method === "GET") {
    const items = store
      .filter("reports", (r) => r.reporterUid === uid)
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
    return sendJson(res, 200, { items });
  }

  if (pathname === "/api/reports" && req.method === "POST") {
    const body = await readJson(req);
    const now = Date.now();
    const report = {
      id: newId("rpt"),
      reporterUid: uid,
      reporterName: cleanString(body.reporterName, 60, authCtx.user.displayName),
      targetType: cleanString(body.targetType, 30, "user"),
      targetId: cleanString(body.targetId, 100, ""),
      targetLabel: cleanString(body.targetLabel, 80, ""),
      reason: cleanString(body.reason, 60, "spam"),
      details: cleanString(body.details, 500, ""),
      attachedSnippet: cleanString(body.attachedSnippet, 200, ""),
      reviewStatus: "open",
      decisionNote: "",
      reviewerUid: "",
      createdAt: now,
      updatedAt: now,
    };
    await store.insert("reports", report);
    store.notify("reports", { targetUids: [uid] });
    store.notify("admin", { adminOnly: true });
    return sendJson(res, 201, { item: report });
  }

  // ---- Admin Moderation Routes ----
  if (pathname.startsWith("/api/admin/")) {
    if (!userIsAdmin) return sendJson(res, 403, { error: "صلاحيات المشرف مطلوبة." });

    if (pathname === "/api/admin/reports" && req.method === "GET") {
      const items = [...store.all("reports")].sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
      return sendJson(res, 200, { items });
    }

    if (pathname === "/api/admin/users" && req.method === "GET") {
      const items = [...store.all("users")]
        .map((u) => toSafeUser(u))
        .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
      return sendJson(res, 200, { items });
    }

    if (pathname === "/api/admin/logs" && req.method === "GET") {
      const items = [...store.all("adminLogs")].sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
      return sendJson(res, 200, { items });
    }

    const rptPatch = pathname.match(/^\/api\/admin\/reports\/([^/]+)$/);
    if (rptPatch && req.method === "PATCH") {
      const id = decodeURIComponent(rptPatch[1]);
      const body = await readJson(req);
      const updated = await store.replace("reports", id, (prev) => ({
        ...prev,
        reviewStatus: cleanString(body.reviewStatus, 30, prev.reviewStatus),
        decisionNote: cleanString(body.decisionNote, 300, ""),
        reviewerUid: uid,
        updatedAt: Date.now(),
      }));
      if (!updated) return sendJson(res, 404, { error: "البلاغ غير موجود." });
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: `report:${updated.reviewStatus}`,
        targetType: "report",
        targetId: id,
        note: updated.decisionNote,
        createdAt: Date.now(),
      });
      store.notify("reports", { targetUids: [updated.reporterUid] });
      store.notify("admin", { adminOnly: true });
      return sendJson(res, 200, { item: updated });
    }

    const usrStatusPatch = pathname.match(/^\/api\/admin\/users\/([^/]+)\/status$/);
    if (usrStatusPatch && req.method === "PATCH") {
      const targetUid = decodeURIComponent(usrStatusPatch[1]);
      const body = await readJson(req);
      const newStatus = ["active", "suspended", "banned"].includes(body.accountStatus)
        ? body.accountStatus
        : "active";
      const reasonNote = cleanString(body.reasonNote, 300, "");
      const updated = await store.replace("users", targetUid, (prev) => ({
        ...prev,
        accountStatus: newStatus,
        banReason: newStatus === "active" ? "" : reasonNote,
        statusUpdatedAt: Date.now(),
        updatedAt: Date.now(),
      }));
      if (!updated) return sendJson(res, 404, { error: "المستخدم غير موجود." });
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: `user:${newStatus}`,
        targetType: "user",
        targetId: targetUid,
        note: reasonNote,
        createdAt: Date.now(),
      });
      store.notify("admin", { adminOnly: true });
      store.notify("profile", { targetUids: [targetUid] });
      store.notify("account_status", { targetUids: [targetUid] });
      if (newStatus === "banned" || newStatus === "suspended") {
        // Keep session briefly marked? No — remove after notifying SSE clients so active devices instantly re-check or get 403 on next request
        setTimeout(() => {
          store.removeWhere("sessions", (s) => s.userId === targetUid).catch(() => {});
        }, 400).unref();
      }
      return sendJson(res, 200, { item: toSafeUser(updated) });
    }

    const chVerifyPatch = pathname.match(/^\/api\/admin\/channels\/([^/]+)\/verify$/);
    if (chVerifyPatch && req.method === "PATCH") {
      const chId = decodeURIComponent(chVerifyPatch[1]);
      const body = await readJson(req);
      const verified = Boolean(body.verifiedFlag);
      const updated = await store.replace("channels", chId, (prev) => ({
        ...prev,
        verifiedFlag: verified,
        updatedAt: Date.now(),
      }));
      if (!updated) return sendJson(res, 404, { error: "القناة غير موجودة." });
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: `channel:verified=${verified}`,
        targetType: "channel",
        targetId: chId,
        note: "",
        createdAt: Date.now(),
      });
      store.notify("channels");
      store.notify("admin", { adminOnly: true });
      return sendJson(res, 200, { item: updated });
    }

    const chDelete = pathname.match(/^\/api\/admin\/channels\/([^/]+)$/);
    if (chDelete && req.method === "DELETE") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const chId = decodeURIComponent(chDelete[1]);
      const ch = store.findById("channels", chId);
      if (!ch) return sendJson(res, 404, { error: "القناة غير موجودة." });
      await store.removeWhere("channels", (c) => c.id === chId);
      await store.removeWhere("channelPosts", (p) => p.channelId === chId);
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: "channel:deleted",
        targetType: "channel",
        targetId: chId,
        note: ch.name || "",
        createdAt: Date.now(),
      });
      store.notify("channels");
      store.notify("channelPosts", { channelId: chId });
      store.notify("admin", { adminOnly: true });
      return sendJson(res, 200, { ok: true });
    }

    const usrDelete = pathname.match(/^\/api\/admin\/users\/([^/]+)$/);
    if (usrDelete && req.method === "DELETE") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const targetUid = decodeURIComponent(usrDelete[1]);
      const targetUser = store.findById("users", targetUid);
      if (!targetUser) return sendJson(res, 404, { error: "المستخدم غير موجود." });
      if (isUserOwner(targetUser)) {
        return sendJson(res, 403, { error: "لا يمكن حذف حساب مالك التطبيق." });
      }
      await store.removeWhere("sessions", (s) => s.userId === targetUid);
      await store.removeWhere("devices", (d) => d.ownerUid === targetUid);
      await store.removeWhere("publicProfiles", (p) => p.userId === targetUid);
      await store.removeWhere("users", (u) => u.id === targetUid);
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: "user:deleted",
        targetType: "user",
        targetId: targetUid,
        note: targetUser.email || targetUser.displayName || "",
        createdAt: Date.now(),
      });
      store.notify("directory");
      store.notify("admin", { adminOnly: true });
      return sendJson(res, 200, { ok: true });
    }

    if (pathname === "/api/admin/overview" && req.method === "GET") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const { isGeminiConfigured } = require("./aiRoutes");
      const { isBrevoConfigured } = require("./brevo");
      const { isLiveKitConfigured } = require("./livekit");
      const users = store.all("users");
      const convs = store.all("conversations");
      const channels = store.all("channels");
      const reports = store.all("reports");
      const messages = store.all("messages");
      const communities = store.all("communities");
      return sendJson(res, 200, {
        ok: true,
        uptimeSec: Math.floor(process.uptime()),
        counts: {
          users: users.length,
          activeUsers: users.filter((u) => (u.accountStatus || "active") === "active").length,
          suspendedUsers: users.filter((u) => u.accountStatus === "suspended").length,
          bannedUsers: users.filter((u) => u.accountStatus === "banned").length,
          groups: convs.filter((c) => c.conversationType === "group").length,
          directChats: convs.filter((c) => c.conversationType !== "group").length,
          channels: channels.length,
          communities: communities.length,
          messages: messages.length,
          openReports: reports.filter((r) => r.reviewStatus === "open" || r.reviewStatus === "reviewing").length,
        },
        services: {
          ai: isGeminiConfigured(),
          email: isBrevoConfigured(),
          calls: isLiveKitConfigured(),
        },
      });
    }

    if (pathname === "/api/admin/groups" && req.method === "GET") {
      const items = store.all("conversations")
        .filter((c) => c.conversationType === "group")
        .map((c) => ({
          id: c.id,
          title: c.title || "مجموعة",
          description: c.description || "",
          memberCount: Array.isArray(c.memberUids) ? c.memberUids.length : 0,
          adminCount: Array.isArray(c.adminUids) ? c.adminUids.length : 0,
          inviteCode: c.inviteCode || "",
          inviteLink: c.inviteCode ? buildInviteUrl("group", c.inviteCode) : "",
          lastMessageText: c.lastMessageText || "",
          updatedAt: c.updatedAt || c.createdAt || 0,
        }))
        .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
      return sendJson(res, 200, { items });
    }

    const grpDelete = pathname.match(/^\/api\/admin\/groups\/([^/]+)$/);
    if (grpDelete && req.method === "DELETE") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const grpId = decodeURIComponent(grpDelete[1]);
      const conv = store.findById("conversations", grpId);
      if (!conv) return sendJson(res, 404, { error: "المجموعة غير موجودة." });
      const members = Array.isArray(conv.memberUids) ? conv.memberUids : [];
      await store.removeWhere("messages", (m) => m.conversationId === grpId);
      await store.removeWhere("conversations", (c) => c.id === grpId);
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: "group:deleted",
        targetType: "group",
        targetId: grpId,
        note: conv.title || "",
        createdAt: Date.now(),
      });
      store.notify("conversations", { targetUids: members });
      store.notify("admin", { adminOnly: true });
      return sendJson(res, 200, { ok: true });
    }

    if (pathname === "/api/admin/channels" && req.method === "GET") {
      const items = [...store.all("channels")]
        .map((ch) => ({
          id: ch.id,
          name: ch.name || "",
          description: ch.description || "",
          category: ch.category || "General",
          followerCount: Array.isArray(ch.followerUids) ? ch.followerUids.length : Number(ch.followerCount || 0),
          verifiedFlag: Boolean(ch.verifiedFlag),
          updatedAt: ch.updatedAt || ch.createdAt || 0,
        }))
        .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
      return sendJson(res, 200, { items });
    }

    const usrMsgPost = pathname.match(/^\/api\/admin\/users\/([^/]+)\/message$/);
    if (usrMsgPost && req.method === "POST") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const targetUid = decodeURIComponent(usrMsgPost[1]);
      const targetUser = store.findById("users", targetUid);
      if (!targetUser) return sendJson(res, 404, { error: "المستخدم غير موجود." });
      const body = await readJson(req);
      const text = cleanString(body.body || body.message, 2000, "");
      if (!text) return sendJson(res, 400, { error: "نص الرسالة مطلوب." });

      let conv = store.findOne(
        "conversations",
        (c) =>
          c.conversationType === "direct" &&
          Array.isArray(c.memberUids) &&
          c.memberUids.includes(uid) &&
          c.memberUids.includes(targetUid)
      );
      const now = Date.now();
      if (!conv) {
        conv = {
          id: newId("conv"),
          conversationType: "direct",
          title: targetUser.displayName || targetUser.email || "مستخدم",
          description: "محادثة مباشرة من إدارة ديجيتال شات",
          memberUids: targetUid === uid ? [uid] : [uid, targetUid],
          adminUids: [uid],
          creatorUid: uid,
          inviteCode: "",
          communityId: "",
          lastMessageText: "",
          lastMessageSenderUid: uid,
          lastMessageKind: "text",
          unreadByUid: {},
          avatarColorHex: "#00A884",
          createdAt: now,
          updatedAt: now,
        };
        await store.insert("conversations", conv);
      }

      const msg = {
        id: newId("msg"),
        clientMessageId: newId("adm"),
        conversationId: conv.id,
        senderUid: uid,
        senderName: authCtx.user.displayName || "إدارة ديجيتال شات",
        body: text,
        kind: "text",
        readBy: { [uid]: now },
        reactions: {},
        createdAt: now,
        updatedAt: now,
      };
      await store.insert("messages", msg);
      await store.replace("conversations", conv.id, (prev) => ({
        ...prev,
        lastMessageText: text.slice(0, 120),
        lastMessageSenderUid: uid,
        lastMessageKind: "text",
        unreadByUid: {
          ...(prev.unreadByUid || {}),
          [uid]: 0,
          [targetUid]: Number((prev.unreadByUid && prev.unreadByUid[targetUid]) || 0) + 1,
        },
        updatedAt: now,
      }));
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: "user:message",
        targetType: "user",
        targetId: targetUid,
        note: text.slice(0, 120),
        createdAt: now,
      });
      store.notify("conversations", { targetUids: conv.memberUids });
      store.notify("messages", { conversationId: conv.id, targetUids: conv.memberUids });
      return sendJson(res, 201, { ok: true, conversationId: conv.id, message: msg });
    }

    if (pathname === "/api/admin/broadcast" && req.method === "POST") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const body = await readJson(req);
      const text = cleanString(body.body || body.message, 2000, "");
      const target = ["users", "channels", "all"].includes(body.target) ? body.target : "users";
      if (!text) return sendJson(res, 400, { error: "نص الإعلان مطلوب." });
      const now = Date.now();
      let deliveredUsers = 0;
      let deliveredChannels = 0;

      if (target === "users" || target === "all") {
        const users = store.all("users").filter((u) => u.userId !== uid && u.accountStatus !== "banned");
        for (const targetUser of users) {
          const targetUid = targetUser.userId || targetUser.id;
          let conv = store.findOne(
            "conversations",
            (c) =>
              c.conversationType === "direct" &&
              Array.isArray(c.memberUids) &&
              c.memberUids.includes(uid) &&
              c.memberUids.includes(targetUid)
          );
          if (!conv) {
            conv = {
              id: newId("conv"),
              conversationType: "direct",
              title: targetUser.displayName || targetUser.email || "مستخدم",
              description: "إعلانات إدارة ديجيتال شات",
              memberUids: [uid, targetUid],
              adminUids: [uid],
              creatorUid: uid,
              inviteCode: "",
              communityId: "",
              lastMessageText: "",
              lastMessageSenderUid: uid,
              lastMessageKind: "text",
              unreadByUid: {},
              avatarColorHex: "#00A884",
              createdAt: now,
              updatedAt: now,
            };
            await store.insert("conversations", conv);
          }
          const msg = {
            id: newId("msg"),
            clientMessageId: newId("bcast"),
            conversationId: conv.id,
            senderUid: uid,
            senderName: authCtx.user.displayName || "إدارة ديجيتال شات",
            body: `📢 ${text}`,
            kind: "text",
            readBy: { [uid]: now },
            reactions: {},
            createdAt: now,
            updatedAt: now,
          };
          await store.insert("messages", msg);
          await store.replace("conversations", conv.id, (prev) => ({
            ...prev,
            lastMessageText: `📢 ${text}`.slice(0, 120),
            lastMessageSenderUid: uid,
            lastMessageKind: "text",
            unreadByUid: {
              ...(prev.unreadByUid || {}),
              [uid]: 0,
              [targetUid]: Number((prev.unreadByUid && prev.unreadByUid[targetUid]) || 0) + 1,
            },
            updatedAt: now,
          }));
          deliveredUsers += 1;
        }
        store.notify("conversations");
        store.notify("messages");
      }

      if (target === "channels" || target === "all") {
        const channels = store.all("channels");
        for (const ch of channels) {
          await store.insert("channelPosts", {
            id: newId("post"),
            channelId: ch.id,
            authorUid: uid,
            authorName: authCtx.user.displayName || "إدارة ديجيتال شات",
            body: `📢 ${text}`,
            pinnedFlag: false,
            reactionCount: 0,
            reactedBy: [],
            createdAt: now,
            updatedAt: now,
          });
          deliveredChannels += 1;
        }
        store.notify("channels");
        store.notify("channelPosts");
      }

      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: `broadcast:${target}`,
        targetType: "broadcast",
        targetId: target,
        note: `${text.slice(0, 80)} (u:${deliveredUsers}, c:${deliveredChannels})`,
        createdAt: now,
      });
      store.notify("admin", { adminOnly: true });
      return sendJson(res, 200, { ok: true, deliveredUsers, deliveredChannels });
    }

    // ---- Full Owner Live Chats, Groups & Channels Control ----
    if (pathname === "/api/admin/chats" && req.method === "GET") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const usersById = new Map(store.all("users").map((u) => [u.userId || u.id, u]));
      const msgsByConv = new Map();
      for (const m of store.all("messages")) {
        msgsByConv.set(m.conversationId, (msgsByConv.get(m.conversationId) || 0) + 1);
      }
      const items = [...store.all("conversations")]
        .map((c) => {
          const memberUids = Array.isArray(c.memberUids) ? c.memberUids : [];
          const members = memberUids.map((mUid) => {
            const u = usersById.get(mUid);
            return {
              userId: mUid,
              displayName: u?.displayName || u?.email || mUid,
              email: u?.email || "",
              accountStatus: u?.accountStatus || "active",
              isAdmin: Array.isArray(c.adminUids) && c.adminUids.includes(mUid),
            };
          });
          return {
            id: c.id,
            conversationType: c.conversationType || "direct",
            title: c.title || (members.length > 0 ? members.map((m) => m.displayName).join(" • ") : "محادثة"),
            description: c.description || "",
            memberCount: memberUids.length,
            members,
            messageCount: msgsByConv.get(c.id) || 0,
            lastMessageText: c.lastMessageText || "",
            lastMessageSenderUid: c.lastMessageSenderUid || "",
            adminOnlyMessages: Boolean(c.adminOnlyMessages || c.onlyAdminsCanSend),
            updatedAt: c.updatedAt || c.createdAt || 0,
            createdAt: c.createdAt || 0,
          };
        })
        .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
      return sendJson(res, 200, { items });
    }

    const adminChatMsgsMatch = pathname.match(/^\/api\/admin\/chats\/([^/]+)\/messages$/);
    if (adminChatMsgsMatch && req.method === "GET") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const convId = decodeURIComponent(adminChatMsgsMatch[1]);
      const conv = store.findById("conversations", convId);
      if (!conv) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
      const afterTs = Number(req._url.searchParams.get("after") || 0) || 0;
      const usersById = new Map(store.all("users").map((u) => [u.userId || u.id, u]));
      const items = store
        .filter("messages", (m) => m.conversationId === convId && (m.createdAt || 0) > afterTs)
        .sort((a, b) => (a.createdAt || 0) - (b.createdAt || 0))
        .slice(-200)
        .map((m) => {
          const sender = usersById.get(m.senderUid);
          return {
            ...m,
            senderEmail: sender?.email || "",
            senderStatus: sender?.accountStatus || "active",
            senderName: m.senderName || sender?.displayName || sender?.email || "مستخدم",
          };
        });
      const memberUids = Array.isArray(conv.memberUids) ? conv.memberUids : [];
      const members = memberUids.map((mUid) => {
        const u = usersById.get(mUid);
        return {
          userId: mUid,
          displayName: u?.displayName || u?.email || mUid,
          email: u?.email || "",
          accountStatus: u?.accountStatus || "active",
          isAdmin: Array.isArray(conv.adminUids) && conv.adminUids.includes(mUid),
        };
      });
      return sendJson(res, 200, {
        ok: true,
        conversation: {
          id: conv.id,
          conversationType: conv.conversationType || "direct",
          title: conv.title || "محادثة",
          description: conv.description || "",
          adminOnlyMessages: Boolean(conv.adminOnlyMessages || conv.onlyAdminsCanSend),
          members,
        },
        items,
      });
    }

    if (adminChatMsgsMatch && req.method === "POST") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const convId = decodeURIComponent(adminChatMsgsMatch[1]);
      const conv = store.findById("conversations", convId);
      if (!conv) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
      const body = await readJson(req);
      const text = cleanString(body.body || body.message, 2000, "");
      if (!text) return sendJson(res, 400, { error: "نص الرسالة مطلوب." });
      const asSystem = Boolean(body.asSystem);
      const now = Date.now();
      const msg = {
        id: newId("msg"),
        clientMessageId: newId("admchat"),
        conversationId: convId,
        senderUid: asSystem ? "system" : uid,
        senderName: asSystem ? "إدارة ديجيتال شات" : (authCtx.user.displayName || "مالك التطبيق"),
        body: text,
        kind: asSystem ? "system" : "text",
        readBy: { [uid]: now },
        reactions: {},
        createdAt: now,
        updatedAt: now,
      };
      await store.insert("messages", msg);
      const memberUids = Array.isArray(conv.memberUids) ? conv.memberUids : [];
      await store.replace("conversations", convId, (prev) => {
        const nextUnread = { ...(prev.unreadByUid || {}) };
        for (const mUid of memberUids) {
          if (mUid !== uid) nextUnread[mUid] = Number(nextUnread[mUid] || 0) + 1;
        }
        return {
          ...prev,
          lastMessageText: text.slice(0, 120),
          lastMessageSenderUid: msg.senderUid,
          lastMessageKind: msg.kind,
          unreadByUid: nextUnread,
          updatedAt: now,
        };
      });
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: asSystem ? "chat:system_message" : "chat:admin_message",
        targetType: conv.conversationType || "direct",
        targetId: convId,
        note: text.slice(0, 120),
        createdAt: now,
      });
      store.notify("messages", { conversationId: convId, targetUids: memberUids });
      store.notify("conversations", { targetUids: memberUids });
      return sendJson(res, 201, { ok: true, item: msg });
    }

    const adminChatMsgDelete = pathname.match(/^\/api\/admin\/chats\/([^/]+)\/messages\/([^/]+)$/);
    if (adminChatMsgDelete && req.method === "DELETE") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const convId = decodeURIComponent(adminChatMsgDelete[1]);
      const msgId = decodeURIComponent(adminChatMsgDelete[2]);
      const conv = store.findById("conversations", convId);
      const msg = store.findById("messages", msgId);
      if (!msg || msg.conversationId !== convId) return sendJson(res, 404, { error: "الرسالة غير موجودة." });
      await store.removeWhere("messages", (m) => m.id === msgId);
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: "message:deleted",
        targetType: "message",
        targetId: msgId,
        note: `${convId}: ${(msg.body || "").slice(0, 80)}`,
        createdAt: Date.now(),
      });
      const memberUids = Array.isArray(conv?.memberUids) ? conv.memberUids : [];
      store.notify("messages", { conversationId: convId, targetUids: memberUids });
      return sendJson(res, 200, { ok: true });
    }

    const adminChatDelete = pathname.match(/^\/api\/admin\/chats\/([^/]+)$/);
    if (adminChatDelete && req.method === "DELETE") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const convId = decodeURIComponent(adminChatDelete[1]);
      const conv = store.findById("conversations", convId);
      if (!conv) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
      const memberUids = Array.isArray(conv.memberUids) ? conv.memberUids : [];
      await store.removeWhere("messages", (m) => m.conversationId === convId);
      await store.removeWhere("conversations", (c) => c.id === convId);
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: "chat:deleted",
        targetType: conv.conversationType || "direct",
        targetId: convId,
        note: conv.title || "",
        createdAt: Date.now(),
      });
      store.notify("conversations", { targetUids: memberUids });
      store.notify("admin", { adminOnly: true });
      return sendJson(res, 200, { ok: true });
    }

    const grpPatch = pathname.match(/^\/api\/admin\/groups\/([^/]+)$/);
    if (grpPatch && req.method === "PATCH") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const grpId = decodeURIComponent(grpPatch[1]);
      const body = await readJson(req);
      const updated = await store.replace("conversations", grpId, (prev) => ({
        ...prev,
        title: body.title !== undefined ? cleanString(body.title, 80, prev.title) : prev.title,
        description: body.description !== undefined ? cleanString(body.description, 400, prev.description) : prev.description,
        adminOnlyMessages: body.adminOnlyMessages !== undefined ? Boolean(body.adminOnlyMessages) : Boolean(prev.adminOnlyMessages),
        onlyAdminsCanSend: body.adminOnlyMessages !== undefined ? Boolean(body.adminOnlyMessages) : Boolean(prev.onlyAdminsCanSend),
        updatedAt: Date.now(),
      }));
      if (!updated) return sendJson(res, 404, { error: "المجموعة غير موجودة." });
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: "group:updated",
        targetType: "group",
        targetId: grpId,
        note: `${updated.title} (locked=${Boolean(updated.adminOnlyMessages)})`,
        createdAt: Date.now(),
      });
      store.notify("conversations", { targetUids: Array.isArray(updated.memberUids) ? updated.memberUids : [] });
      return sendJson(res, 200, { ok: true, item: updated });
    }

    const grpRemoveMember = pathname.match(/^\/api\/admin\/groups\/([^/]+)\/members\/([^/]+)\/remove$/);
    if (grpRemoveMember && req.method === "POST") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const grpId = decodeURIComponent(grpRemoveMember[1]);
      const memberUid = decodeURIComponent(grpRemoveMember[2]);
      const body = await readJson(req);
      const conv = store.findById("conversations", grpId);
      if (!conv) return sendJson(res, 404, { error: "المجموعة غير موجودة." });
      const banUser = Boolean(body.banUser);
      const targetUser = store.findById("users", memberUid);
      if (targetUser && isUserOwner(targetUser)) {
        return sendJson(res, 403, { error: "لا يمكن إزالة مالك التطبيق." });
      }
      const nextMembers = (Array.isArray(conv.memberUids) ? conv.memberUids : []).filter((m) => m !== memberUid);
      const nextAdmins = (Array.isArray(conv.adminUids) ? conv.adminUids : []).filter((m) => m !== memberUid);
      const updated = await store.replace("conversations", grpId, (prev) => ({
        ...prev,
        memberUids: nextMembers,
        adminUids: nextAdmins,
        updatedAt: Date.now(),
      }));
      if (banUser && targetUser) {
        await store.replace("users", memberUid, (prev) => ({
          ...prev,
          accountStatus: "banned",
          updatedAt: Date.now(),
        }));
        await store.removeWhere("sessions", (s) => s.userId === memberUid);
      }
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: banUser ? "group:member_removed_and_banned" : "group:member_removed",
        targetType: "group",
        targetId: grpId,
        note: memberUid,
        createdAt: Date.now(),
      });
      store.notify("conversations", { targetUids: [...nextMembers, memberUid] });
      store.notify("admin", { adminOnly: true });
      return sendJson(res, 200, { ok: true, item: updated });
    }

    const chPostsMatch = pathname.match(/^\/api\/admin\/channels\/([^/]+)\/posts$/);
    if (chPostsMatch && req.method === "GET") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const chId = decodeURIComponent(chPostsMatch[1]);
      const ch = store.findById("channels", chId);
      if (!ch) return sendJson(res, 404, { error: "القناة غير موجودة." });
      const items = store
        .filter("channelPosts", (p) => p.channelId === chId)
        .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
      return sendJson(res, 200, { ok: true, channel: ch, items });
    }

    if (chPostsMatch && req.method === "POST") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const chId = decodeURIComponent(chPostsMatch[1]);
      const ch = store.findById("channels", chId);
      if (!ch) return sendJson(res, 404, { error: "القناة غير موجودة." });
      const body = await readJson(req);
      const text = cleanString(body.body || body.message, 3000, "");
      if (!text) return sendJson(res, 400, { error: "نص المنشور مطلوب." });
      const now = Date.now();
      const post = {
        id: newId("post"),
        channelId: chId,
        authorUid: uid,
        authorName: body.asOfficial ? "إدارة ديجيتال شات" : (authCtx.user.displayName || "مالك التطبيق"),
        body: text,
        pinnedFlag: Boolean(body.pinnedFlag),
        reactionCount: 0,
        reactedBy: [],
        createdAt: now,
        updatedAt: now,
      };
      await store.insert("channelPosts", post);
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: "channel:post_created",
        targetType: "channel",
        targetId: chId,
        note: text.slice(0, 100),
        createdAt: now,
      });
      store.notify("channelPosts", { channelId: chId });
      store.notify("channels");
      return sendJson(res, 201, { ok: true, item: post });
    }

    const chPostDelete = pathname.match(/^\/api\/admin\/channels\/([^/]+)\/posts\/([^/]+)$/);
    if (chPostDelete && req.method === "DELETE") {
      if (!isUserOwner(authCtx.user)) return sendJson(res, 403, { error: "هذه العملية متاحة لمالك التطبيق فقط." });
      const chId = decodeURIComponent(chPostDelete[1]);
      const postId = decodeURIComponent(chPostDelete[2]);
      const post = store.findById("channelPosts", postId);
      if (!post || post.channelId !== chId) return sendJson(res, 404, { error: "المنشور غير موجود." });
      await store.removeWhere("channelPosts", (p) => p.id === postId);
      await store.insert("adminLogs", {
        id: newId("log"),
        actorUid: uid,
        actorEmail: authCtx.user.email,
        action: "channel:post_deleted",
        targetType: "channelPost",
        targetId: postId,
        note: chId,
        createdAt: Date.now(),
      });
      store.notify("channelPosts", { channelId: chId });
      return sendJson(res, 200, { ok: true });
    }
  }

  return sendJson(res, 404, { error: "المسار غير موجود." });
}

module.exports = { handleAppRoutes };
