"use strict";

const crypto = require("crypto");
const { cleanString, newId, newInviteCode, toSafeUser, verifyPassword } = require("./security");
const { isUserAdmin } = require("./authRoutes");
const { buildInviteUrl } = require("./inviteLinks");

const TYPING_TTL_MS = 8_000;
const LINK_CHALLENGE_TTL_MS = 2 * 60 * 1000; // 2 minutes
const typingState = new Map(); // convId -> Map(uid -> { name, state, expiresAt })

async function addSystemMessage(store, conv, text) {
  const now = Date.now();
  const msg = {
    id: newId("msg"),
    conversationId: conv.id,
    senderUid: "system",
    senderName: "Digital Chat",
    memberUids: conv.memberUids || [],
    body: text,
    kind: "system",
    mediaUri: "",
    mediaId: "",
    replyToMessageId: "",
    replyToPreview: "",
    deliveryState: "sent",
    editedFlag: false,
    deletedForAll: false,
    pinnedFlag: false,
    reactions: {},
    readBy: {},
    deliveredTo: {},
    starredBy: [],
    keptBy: [],
    pollQuestion: "",
    pollOptions: [],
    pollVoterMap: {},
    createdAt: now,
    updatedAt: now,
  };
  await store.insert("messages", msg);
  await store.replace("conversations", conv.id, (prev) => ({
    ...prev,
    lastMessageText: text.slice(0, 120),
    lastMessageSenderUid: "system",
    lastMessageKind: "system",
    updatedAt: now,
  }));
  store.notify("messages", { conversationId: conv.id, targetUids: conv.memberUids });
  store.notify("conversations", { targetUids: conv.memberUids });
}

function generatePairingCode() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = crypto.randomBytes(6);
  let out = "";
  for (let i = 0; i < 6; i++) out += chars[bytes[i] % chars.length];
  return out;
}

async function handleGroupFeatureRoutes({ store, req, res, pathname, readJson, sendJson, authCtx }) {
  const uid = authCtx ? authCtx.user.userId : null;
  const userIsAdmin = authCtx ? isUserAdmin(authCtx.user) : false;

  // ---- Public Claim Endpoint for QR/Code Device Linking ----
  if (pathname === "/api/devices/link/claim" && req.method === "POST") {
    const body = await readJson(req);
    const code = cleanString(body.code, 16, "").toUpperCase();
    const challengeToken = cleanString(body.challengeToken, 120, "");
    const deviceName = cleanString(body.deviceName, 60, "Linked Device");
    const platform = cleanString(body.platform, 30, "Android");

    const ch = store.findOne(
      "linkChallenges",
      (c) => c.code === code && c.challengeToken === challengeToken
    );
    if (!ch) return sendJson(res, 404, { error: "رمز الربط غير صالح." });
    if (Date.now() > ch.expiresAt) {
      await store.removeWhere("linkChallenges", (c) => c.id === ch.id);
      return sendJson(res, 410, { error: "انتهت صلاحية رمز الربط. أنشئ رمزاً جديداً." });
    }
    if (ch.status !== "approved" || !ch.approvedByUid) {
      return sendJson(res, 202, { ok: false, pending: true, message: "في انتظار موافقة الجهاز الأساسي..." });
    }

    const user = store.findById("users", ch.approvedByUid);
    if (!user || user.accountStatus === "banned") {
      return sendJson(res, 403, { error: "الحساب غير متاح." });
    }

    const rawSessionToken = crypto.randomBytes(32).toString("base64url");
    const tokenHash = crypto.createHash("sha256").update(rawSessionToken).digest("hex");
    const now = Date.now();
    const sessionId = newId("ses");
    const deviceId = newId("dev");

    await store.insert("sessions", {
      id: sessionId,
      userId: user.userId,
      tokenHash,
      deviceName,
      deviceId,
      createdAt: now,
      lastActiveAt: now,
      expiresAt: now + 30 * 24 * 60 * 60 * 1000,
    });
    await store.insert("devices", {
      id: deviceId,
      sessionId,
      ownerUid: user.userId,
      deviceName,
      platform,
      appVersion: cleanString(body.appVersion, 20, "2.0"),
      activeSession: true,
      createdAt: now,
      lastActiveAt: now,
    });
    await store.removeWhere("linkChallenges", (c) => c.id === ch.id);
    store.notify("devices", { targetUids: [user.userId] });

    return sendJson(res, 200, {
      ok: true,
      token: rawSessionToken,
      user: { ...toSafeUser(user), isAdmin: isUserAdmin(user) },
    });
  }

  // All routes below require auth
  if (!authCtx) return false;

  // ---- QR / Pairing Code Device Linking (Authenticated) ----
  if (pathname === "/api/devices/link/challenge" && req.method === "POST") {
    const now = Date.now();
    await store.removeWhere("linkChallenges", (c) => now > c.expiresAt);
    const code = generatePairingCode();
    const challengeToken = crypto.randomBytes(24).toString("base64url");
    const item = {
      id: newId("lnk"),
      code,
      challengeToken,
      status: "pending",
      approvedByUid: "",
      createdAt: now,
      expiresAt: now + LINK_CHALLENGE_TTL_MS,
    };
    await store.insert("linkChallenges", item);
    return sendJson(res, 201, {
      item: {
        id: item.id,
        code: item.code,
        challengeToken: item.challengeToken,
        expiresAt: item.expiresAt,
        qrPayload: `darkchat-link://${item.code}:${item.challengeToken}`,
      },
    });
  }

  if (pathname === "/api/devices/link/approve" && req.method === "POST") {
    const body = await readJson(req);
    const rawCode = cleanString(body.code, 160, "").trim();
    const code = rawCode.startsWith("darkchat-link://")
      ? rawCode.slice("darkchat-link://".length).split(":")[0].toUpperCase()
      : rawCode.toUpperCase();
    const ch = store.findOne("linkChallenges", (c) => c.code === code);
    if (!ch) return sendJson(res, 404, { error: "رمز الربط غير موجود أو منتهي." });
    if (Date.now() > ch.expiresAt) {
      await store.removeWhere("linkChallenges", (c) => c.id === ch.id);
      return sendJson(res, 410, { error: "انتهت صلاحية رمز الربط." });
    }
    const updated = await store.replace("linkChallenges", ch.id, (prev) => ({
      ...prev,
      status: "approved",
      approvedByUid: uid,
    }));
    store.notify("devices", { targetUids: [uid] });
    return sendJson(res, 200, { ok: true, code: updated.code });
  }

  // ---- Global Search ----
  if (pathname === "/api/search" && req.method === "GET") {
    const q = cleanString(req._url.searchParams.get("q") || "", 80, "").toLowerCase();
    if (!q) return sendJson(res, 200, { conversations: [], messages: [], channels: [], events: [] });
    const myConvs = store.filter("conversations", (c) => Array.isArray(c.memberUids) && c.memberUids.includes(uid));
    const myConvIds = new Set(myConvs.map((c) => c.id));
    const now = Date.now();

    const conversations = myConvs
      .filter((c) => String(c.title || "").toLowerCase().includes(q) || String(c.description || "").toLowerCase().includes(q))
      .slice(0, 20);
    const messages = store
      .filter(
        "messages",
        (m) =>
          myConvIds.has(m.conversationId) &&
          !m.deletedForAll &&
          (!m.expiresAtMillis || m.expiresAtMillis > now) &&
          (String(m.body || "").toLowerCase().includes(q) || String(m.pollQuestion || "").toLowerCase().includes(q))
      )
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0))
      .slice(0, 30);
    const channels = store
      .filter(
        "channels",
        (ch) =>
          (ch.publicFlag !== false || (ch.adminUids || []).includes(uid)) &&
          (String(ch.name || "").toLowerCase().includes(q) || String(ch.description || "").toLowerCase().includes(q))
      )
      .slice(0, 15);
    const events = store
      .filter(
        "events",
        (ev) => myConvIds.has(ev.conversationId) && String(ev.title || "").toLowerCase().includes(q)
      )
      .slice(0, 15);

    return sendJson(res, 200, { conversations, messages, channels, events });
  }

  // ---- Presence & Typing ----
  if (pathname === "/api/presence/heartbeat" && req.method === "POST") {
    const now = Date.now();
    await store.upsert(
      "publicProfiles",
      (p) => p.userId === uid,
      (prev) => ({
        ...(prev || { id: uid, userId: uid, displayName: authCtx.user.displayName }),
        onlineState: "online",
        lastSeenAt: now,
        updatedAt: now,
      })
    );
    return sendJson(res, 200, { ok: true, serverTime: now });
  }

  const typingMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/typing$/);
  if (typingMatch && req.method === "POST") {
    const convId = decodeURIComponent(typingMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const body = await readJson(req);
    const state = ["typing", "recording", "idle"].includes(body.state) ? body.state : "idle";
    let map = typingState.get(convId);
    if (!map) {
      map = new Map();
      typingState.set(convId, map);
    }
    if (state === "idle") map.delete(uid);
    else map.set(uid, { userId: uid, name: authCtx.user.displayName || "User", state, expiresAt: Date.now() + TYPING_TTL_MS });
    store.notify("typing", { conversationId: convId, targetUids: conv.memberUids.filter((m) => m !== uid) });
    return sendJson(res, 200, { ok: true });
  }
  if (typingMatch && req.method === "GET") {
    const convId = decodeURIComponent(typingMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const now = Date.now();
    const map = typingState.get(convId);
    const active = [];
    if (map) {
      for (const [k, val] of map.entries()) {
        if (val.expiresAt < now) map.delete(k);
        else if (k !== uid) active.push({ userId: val.userId, name: val.name, state: val.state });
      }
    }
    return sendJson(res, 200, { items: active });
  }

  // ---- Group Details, Members, Roles, Tags, Invite Rotation, Join Requests ----
  const groupDetailsMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/details$/);
  if (groupDetailsMatch && req.method === "GET") {
    const convId = decodeURIComponent(groupDetailsMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const tags = store.filter("memberTags", (t) => t.conversationId === convId);
    const tagByUid = Object.fromEntries(tags.map((t) => [t.userId, t.tag]));
    const members = conv.memberUids.map((mUid) => {
      const pub = store.findOne("publicProfiles", (p) => p.userId === mUid);
      const usr = store.findById("users", mUid);
      return {
        userId: mUid,
        displayName: pub?.displayName || usr?.displayName || "User",
        username: pub?.username || usr?.username || "",
        avatarColorHex: pub?.avatarColorHex || usr?.avatarColorHex || "#00A884",
        isAdmin: (conv.adminUids || []).includes(mUid),
        isCreator: conv.creatorUid === mUid,
        memberTag: tagByUid[mUid] || "",
        onlineState: pub?.onlineState || "offline",
      };
    });
    const pendingRequestsCount =
      (conv.adminUids || []).includes(uid) || userIsAdmin
        ? store.filter("joinRequests", (r) => r.conversationId === convId && r.status === "pending").length
        : 0;
    return sendJson(res, 200, {
      conversation: { ...conv, inviteLink: conv.inviteCode ? buildInviteUrl("group", conv.inviteCode) : "" },
      members,
      pendingRequestsCount,
    });
  }

  const membersMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/members$/);
  if (membersMatch && req.method === "POST") {
    const convId = decodeURIComponent(membersMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const isAdmin = (conv.adminUids || []).includes(uid) || userIsAdmin;
    if (conv.onlyAdminsAddMembers && !isAdmin) {
      return sendJson(res, 403, { error: "المشرفون فقط يمكنهم إضافة أعضاء." });
    }
    const body = await readJson(req);
    const targetUid = cleanString(body.userId, 80, "");
    const targetUser = store.findById("users", targetUid);
    if (!targetUser) return sendJson(res, 404, { error: "المستخدم غير موجود." });
    if (targetUser.privacyGroups === "nobody" && !userIsAdmin) {
      return sendJson(res, 403, { error: "هذا المستخدم يمنع إضافته للمجموعات عبر إعدادات الخصوصية." });
    }
    const updated = await store.replace("conversations", convId, (prev) => ({
      ...prev,
      memberUids: Array.from(new Set([...(prev.memberUids || []), targetUid])),
      updatedAt: Date.now(),
    }));
    await addSystemMessage(store, updated, `أضاف ${authCtx.user.displayName} العضو ${targetUser.displayName}`);
    return sendJson(res, 200, { item: updated });
  }

  const memberTagMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/members\/me\/tag$/);
  if (memberTagMatch && (req.method === "PUT" || req.method === "PATCH")) {
    const convId = decodeURIComponent(memberTagMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const body = await readJson(req);
    const tag = cleanString(body.tag, 28, "");
    if (!tag) {
      await store.removeWhere("memberTags", (t) => t.conversationId === convId && t.userId === uid);
    } else {
      await store.upsert(
        "memberTags",
        (t) => t.conversationId === convId && t.userId === uid,
        () => ({ id: `${convId}__${uid}`, conversationId: convId, userId: uid, tag, updatedAt: Date.now() })
      );
    }
    store.notify("conversations", { targetUids: conv.memberUids });
    return sendJson(res, 200, { ok: true, tag });
  }

  const memberRoleMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/members\/([^/]+)\/role$/);
  if (memberRoleMatch && req.method === "PATCH") {
    const convId = decodeURIComponent(memberRoleMatch[1]);
    const targetUid = decodeURIComponent(memberRoleMatch[2]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    if (!(conv.adminUids || []).includes(uid) && !userIsAdmin) {
      return sendJson(res, 403, { error: "صلاحيات المشرف مطلوبة." });
    }
    if (!conv.memberUids.includes(targetUid)) return sendJson(res, 404, { error: "العضو غير موجود في المجموعة." });
    const body = await readJson(req);
    const makeAdmin = Boolean(body.isAdmin);
    const updated = await store.replace("conversations", convId, (prev) => {
      const admins = new Set(prev.adminUids || []);
      if (makeAdmin) admins.add(targetUid);
      else if (targetUid !== prev.creatorUid) admins.delete(targetUid);
      return { ...prev, adminUids: Array.from(admins), updatedAt: Date.now() };
    });
    const tUser = store.findById("users", targetUid);
    await addSystemMessage(
      store,
      updated,
      makeAdmin ? `تمت ترقية ${tUser?.displayName || "عضو"} إلى مشرف` : `تم سحب الإشراف من ${tUser?.displayName || "عضو"}`
    );
    return sendJson(res, 200, { item: updated });
  }

  const memberDeleteMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/members\/([^/]+)$/);
  if (memberDeleteMatch && req.method === "DELETE") {
    const convId = decodeURIComponent(memberDeleteMatch[1]);
    const targetUid = decodeURIComponent(memberDeleteMatch[2]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const isSelf = targetUid === uid;
    const isAdmin = (conv.adminUids || []).includes(uid) || userIsAdmin;
    if (!isSelf && !isAdmin) return sendJson(res, 403, { error: "المشرفون فقط يمكنهم إزالة أعضاء." });
    const targetUser = store.findById("users", targetUid);
    const prevMembers = [...conv.memberUids];
    const updated = await store.replace("conversations", convId, (prev) => ({
      ...prev,
      memberUids: prev.memberUids.filter((m) => m !== targetUid),
      adminUids: (prev.adminUids || []).filter((m) => m !== targetUid),
      updatedAt: Date.now(),
    }));
    await addSystemMessage(
      store,
      updated,
      isSelf ? `غادر ${authCtx.user.displayName} المجموعة` : `أُزيل ${targetUser?.displayName || "عضو"} من المجموعة`
    );
    store.notify("conversations", { targetUids: prevMembers });
    return sendJson(res, 200, { ok: true, item: updated });
  }

  const inviteRotateMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/invite\/rotate$/);
  if (inviteRotateMatch && req.method === "POST") {
    const convId = decodeURIComponent(inviteRotateMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    if (!(conv.adminUids || []).includes(uid) && !userIsAdmin) {
      return sendJson(res, 403, { error: "المشرفون فقط يمكنهم تغيير رمز الدعوة." });
    }
    if (conv.inviteCode) {
      await store.removeWhere("inviteCodes", (i) => i.code === conv.inviteCode);
    }
    const newCode = newInviteCode("DC");
    const now = Date.now();
    await store.insert("inviteCodes", {
      id: newCode,
      code: newCode,
      targetType: "group",
      targetId: conv.id,
      creatorUid: uid,
      activeFlag: true,
      createdAt: now,
    });
    const updated = await store.replace("conversations", convId, (prev) => ({
      ...prev,
      inviteCode: newCode,
      updatedAt: now,
    }));
    await addSystemMessage(store, updated, "تم إلغاء رابط الدعوة القديم وإنشاء رابط جديد.");
    const inviteLink = buildInviteUrl("group", newCode);
    return sendJson(res, 200, { item: { ...updated, inviteLink }, inviteCode: newCode, inviteLink });
  }

  const joinReqsMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/join-requests$/);
  if (joinReqsMatch && req.method === "GET") {
    const convId = decodeURIComponent(joinReqsMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || (!(conv.adminUids || []).includes(uid) && !userIsAdmin)) {
      return sendJson(res, 403, { error: "المشرفون فقط يمكنهم عرض طلبات الانضمام." });
    }
    const items = store.filter("joinRequests", (r) => r.conversationId === convId && r.status === "pending");
    return sendJson(res, 200, { items });
  }

  const joinDecideMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/join-requests\/([^/]+)\/decide$/);
  if (joinDecideMatch && req.method === "POST") {
    const convId = decodeURIComponent(joinDecideMatch[1]);
    const reqId = decodeURIComponent(joinDecideMatch[2]);
    const conv = store.findById("conversations", convId);
    if (!conv || (!(conv.adminUids || []).includes(uid) && !userIsAdmin)) {
      return sendJson(res, 403, { error: "المشرفون فقط يمكنهم البت في الطلبات." });
    }
    const jr = store.findById("joinRequests", reqId);
    if (!jr || jr.conversationId !== convId) return sendJson(res, 404, { error: "الطلب غير موجود." });
    const body = await readJson(req);
    const approve = Boolean(body.approve);
    await store.replace("joinRequests", reqId, (prev) => ({
      ...prev,
      status: approve ? "approved" : "rejected",
      decidedByUid: uid,
      decidedAt: Date.now(),
    }));
    if (approve) {
      const updated = await store.replace("conversations", convId, (prev) => ({
        ...prev,
        memberUids: Array.from(new Set([...(prev.memberUids || []), jr.requesterUid])),
        updatedAt: Date.now(),
      }));
      await addSystemMessage(store, updated, `وافق ${authCtx.user.displayName} على انضمام ${jr.requesterName}`);
    }
    store.notify("conversations", { targetUids: Array.from(new Set([...conv.memberUids, jr.requesterUid])) });
    return sendJson(res, 200, { ok: true, approved: approve });
  }

  // ---- Conversation Media/Links/Docs Gallery ----
  const convMediaMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/media$/);
  if (convMediaMatch && req.method === "GET") {
    const convId = decodeURIComponent(convMediaMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const now = Date.now();
    const msgs = store.filter(
      "messages",
      (m) => m.conversationId === convId && !m.deletedForAll && (!m.expiresAtMillis || m.expiresAtMillis > now)
    );
    const media = msgs
      .filter((m) => ["image", "video", "voice", "audio", "document"].includes(m.kind) && !m.viewOnce)
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
    const linkRegex = /https?:\/\/[^\s]+/i;
    const links = msgs
      .filter((m) => m.kind === "text" && linkRegex.test(String(m.body || "")))
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0))
      .map((m) => ({
        messageId: m.id,
        url: String(m.body || "").match(linkRegex)?.[0] || "",
        body: m.body,
        senderName: m.senderName,
        createdAt: m.createdAt,
      }));
    return sendJson(res, 200, { media, links });
  }

  // ---- Chat Events & RSVPs ----
  const eventsMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/events$/);
  if (eventsMatch && req.method === "GET") {
    const convId = decodeURIComponent(eventsMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const items = store
      .filter("events", (e) => e.conversationId === convId)
      .sort((a, b) => (a.startsAt || 0) - (b.startsAt || 0));
    return sendJson(res, 200, { items });
  }
  if (eventsMatch && req.method === "POST") {
    const convId = decodeURIComponent(eventsMatch[1]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const body = await readJson(req);
    const title = cleanString(body.title, 100, "");
    if (!title) return sendJson(res, 400, { error: "عنوان الحدث مطلوب." });
    const now = Date.now();
    const startsAt = Number(body.startsAt) > 0 ? Number(body.startsAt) : now + 3600_000;
    const ev = {
      id: newId("evt"),
      conversationId: convId,
      creatorUid: uid,
      creatorName: authCtx.user.displayName || "User",
      title,
      description: cleanString(body.description, 400, ""),
      location: cleanString(body.location, 140, ""),
      callLink: cleanString(body.callLink, 140, ""),
      allowGuests: Boolean(body.allowGuests),
      startsAt,
      endsAt: Number(body.endsAt) > startsAt ? Number(body.endsAt) : 0,
      rsvps: { [uid]: "going" },
      createdAt: now,
      updatedAt: now,
    };
    await store.insert("events", ev);
    await addSystemMessage(store, conv, `📅 حدث جديد: ${title}`);
    store.notify("events", { conversationId: convId, targetUids: conv.memberUids });
    return sendJson(res, 201, { item: ev });
  }

  const eventRsvpMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/events\/([^/]+)\/rsvp$/);
  if (eventRsvpMatch && req.method === "POST") {
    const convId = decodeURIComponent(eventRsvpMatch[1]);
    const eventId = decodeURIComponent(eventRsvpMatch[2]);
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });
    const body = await readJson(req);
    const status = ["going", "maybe", "not_going"].includes(body.status) ? body.status : "going";
    const updated = await store.replace("events", eventId, (prev) =>
      prev.conversationId === convId
        ? { ...prev, rsvps: { ...(prev.rsvps || {}), [uid]: status }, updatedAt: Date.now() }
        : prev
    );
    if (!updated) return sendJson(res, 404, { error: "الحدث غير موجود." });
    store.notify("events", { conversationId: convId, targetUids: conv.memberUids });
    return sendJson(res, 200, { item: updated });
  }

  const eventDeleteMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/events\/([^/]+)$/);
  if (eventDeleteMatch && req.method === "DELETE") {
    const convId = decodeURIComponent(eventDeleteMatch[1]);
    const eventId = decodeURIComponent(eventDeleteMatch[2]);
    const conv = store.findById("conversations", convId);
    const ev = store.findById("events", eventId);
    if (!conv || !ev || ev.conversationId !== convId) return sendJson(res, 404, { error: "الحدث غير موجود." });
    if (ev.creatorUid !== uid && !(conv.adminUids || []).includes(uid) && !userIsAdmin) {
      return sendJson(res, 403, { error: "غير مسموح بحذف هذا الحدث." });
    }
    await store.removeWhere("events", (e) => e.id === eventId);
    store.notify("events", { conversationId: convId, targetUids: conv.memberUids });
    return sendJson(res, 200, { ok: true });
  }

  // ---- Call Signaling & Group Voice Chats ----
  if (pathname === "/api/calls/signal" && req.method === "POST") {
    const body = await readJson(req);
    const action = ["start", "accept", "reject", "cancel", "end", "busy"].includes(body.action)
      ? body.action
      : "start";
    const now = Date.now();

    if (action === "start") {
      const peerUid = cleanString(body.peerUid, 80, "");
      if (!peerUid || peerUid === uid) return sendJson(res, 400, { error: "حدد مستقبِل المكالمة." });
      const callType = body.callType === "video" ? "video" : "voice";
      const roomName = cleanString(body.roomName, 64, `dc-${newId("").slice(0, 8)}`);
      const sig = {
        id: newId("sig"),
        callerUid: uid,
        callerName: authCtx.user.displayName || "User",
        calleeUid: peerUid,
        peerName: cleanString(body.peerName, 80, "User"),
        callType,
        roomName,
        status: "ringing",
        createdAt: now,
        answeredAt: 0,
        endedAt: 0,
      };
      await store.insert("callSignals", sig);
      store.notify("incoming_call", { targetUids: [peerUid, uid] });
      return sendJson(res, 201, { item: sig });
    }

    const signalId = cleanString(body.signalId, 80, "");
    const existing = store.findById("callSignals", signalId);
    if (!existing) return sendJson(res, 404, { error: "إشارة المكالمة غير موجودة." });
    if (existing.callerUid !== uid && existing.calleeUid !== uid) {
      return sendJson(res, 403, { error: "غير مسموح بالتحكم في هذه المكالمة." });
    }

    const nextStatus = {
      accept: "connected",
      reject: "rejected",
      cancel: "missed",
      end: "ended",
      busy: "busy",
    }[action];
    const updated = await store.replace("callSignals", signalId, (prev) => ({
      ...prev,
      status: nextStatus,
      answeredAt: action === "accept" ? now : prev.answeredAt,
      endedAt: ["reject", "cancel", "end", "busy"].includes(action) ? now : prev.endedAt,
    }));
    store.notify("incoming_call", { targetUids: [existing.callerUid, existing.calleeUid] });
    return sendJson(res, 200, { item: updated });
  }

  if (pathname === "/api/calls/active" && req.method === "GET") {
    const cutoff = Date.now() - 2 * 60 * 1000;
    const items = store.filter(
      "callSignals",
      (s) =>
        (s.callerUid === uid || s.calleeUid === uid) &&
        (s.status === "ringing" || s.status === "connected") &&
        s.createdAt > cutoff
    );
    return sendJson(res, 200, { items });
  }

  const vcMatch = pathname.match(/^\/api\/conversations\/([^/]+)\/voice-chat(?:\/(start|join|leave|end))?$/);
  if (vcMatch) {
    const convId = decodeURIComponent(vcMatch[1]);
    const action = vcMatch[2] || "";
    const conv = store.findById("conversations", convId);
    if (!conv || !conv.memberUids.includes(uid)) return sendJson(res, 404, { error: "المحادثة غير موجودة." });

    if (req.method === "GET" && !action) {
      const vc = store.findOne("voiceChats", (v) => v.conversationId === convId && v.active);
      return sendJson(res, 200, { item: vc });
    }
    if (req.method === "POST" && action === "start") {
      const existing = store.findOne("voiceChats", (v) => v.conversationId === convId && v.active);
      if (existing) return sendJson(res, 200, { item: existing });
      const now = Date.now();
      const vc = {
        id: newId("vc"),
        conversationId: convId,
        hostUid: uid,
        roomName: `vc-${convId.slice(-6)}-${now.toString(36)}`,
        participantUids: [uid],
        active: true,
        startedAt: now,
      };
      await store.insert("voiceChats", vc);
      await addSystemMessage(store, conv, `🎙 بدأت محادثة صوتية جماعية بواسطة ${authCtx.user.displayName}`);
      store.notify("voice_chat", { conversationId: convId, targetUids: conv.memberUids });
      return sendJson(res, 201, { item: vc });
    }
    if (req.method === "POST" && action === "join") {
      const vc = store.findOne("voiceChats", (v) => v.conversationId === convId && v.active);
      if (!vc) return sendJson(res, 404, { error: "لا توجد محادثة صوتية نشطة." });
      const updated = await store.replace("voiceChats", vc.id, (prev) => ({
        ...prev,
        participantUids: Array.from(new Set([...(prev.participantUids || []), uid])),
      }));
      store.notify("voice_chat", { conversationId: convId, targetUids: conv.memberUids });
      return sendJson(res, 200, { item: updated });
    }
    if (req.method === "POST" && (action === "leave" || action === "end")) {
      const vc = store.findOne("voiceChats", (v) => v.conversationId === convId && v.active);
      if (!vc) return sendJson(res, 200, { ok: true });
      const remaining = (vc.participantUids || []).filter((p) => p !== uid);
      const shouldEnd = action === "end" && (vc.hostUid === uid || userIsAdmin) || remaining.length === 0;
      const updated = await store.replace("voiceChats", vc.id, (prev) => ({
        ...prev,
        participantUids: shouldEnd ? [] : remaining,
        active: !shouldEnd,
        endedAt: shouldEnd ? Date.now() : 0,
      }));
      store.notify("voice_chat", { conversationId: convId, targetUids: conv.memberUids });
      return sendJson(res, 200, { item: updated });
    }
  }

  // ---- Channel Admin Stats (Zero Follower PII) & Pin Post ----
  const chStatsMatch = pathname.match(/^\/api\/channels\/([^/]+)\/stats$/);
  if (chStatsMatch && req.method === "GET") {
    const chId = decodeURIComponent(chStatsMatch[1]);
    const ch = store.findById("channels", chId);
    if (!ch) return sendJson(res, 404, { error: "القناة غير موجودة." });
    if (!(ch.adminUids || []).includes(uid) && !userIsAdmin) {
      return sendJson(res, 403, { error: "إحصاءات القناة للمشرفين فقط." });
    }
    const posts = store.filter("channelPosts", (p) => p.channelId === chId);
    const totalReactions = posts.reduce((acc, p) => acc + (p.reactionCount || 0), 0);
    return sendJson(res, 200, {
      channelId: chId,
      followerCount: ch.followerCount || 0,
      postCount: posts.length,
      pinnedPostCount: posts.filter((p) => p.pinnedFlag).length,
      totalReactions,
    });
  }

  const chPinMatch = pathname.match(/^\/api\/channels\/([^/]+)\/posts\/([^/]+)\/pin$/);
  if (chPinMatch && req.method === "PATCH") {
    const chId = decodeURIComponent(chPinMatch[1]);
    const postId = decodeURIComponent(chPinMatch[2]);
    const ch = store.findById("channels", chId);
    if (!ch || (!(ch.adminUids || []).includes(uid) && !userIsAdmin)) {
      return sendJson(res, 403, { error: "المشرفون فقط يمكنهم تثبيت المنشورات." });
    }
    const body = await readJson(req);
    const updated = await store.replace("channelPosts", postId, (prev) =>
      prev.channelId === chId ? { ...prev, pinnedFlag: Boolean(body.pinnedFlag), updatedAt: Date.now() } : prev
    );
    if (!updated) return sendJson(res, 404, { error: "المنشور غير موجود." });
    store.notify("channelPosts", { channelId: chId });
    return sendJson(res, 200, { item: updated });
  }

  // ---- Account Data Export & Deletion ----
  if (pathname === "/api/me/export" && req.method === "GET") {
    const myConvs = store.filter("conversations", (c) => Array.isArray(c.memberUids) && c.memberUids.includes(uid));
    const myConvIds = new Set(myConvs.map((c) => c.id));
    return sendJson(res, 200, {
      exportedAt: Date.now(),
      profile: toSafeUser(authCtx.user),
      conversations: myConvs,
      messages: store.filter("messages", (m) => myConvIds.has(m.conversationId) && !m.viewOnce),
      events: store.filter("events", (e) => myConvIds.has(e.conversationId)),
      blocked: store.filter("blocked", (b) => b.ownerUid === uid),
      devices: store.filter("devices", (d) => d.ownerUid === uid),
    });
  }

  if (pathname === "/api/me" && req.method === "DELETE") {
    const body = await readJson(req);
    if (authCtx.user.passwordHash) {
      const ok = await verifyPassword(String(body.password || ""), authCtx.user.passwordHash);
      if (!ok) return sendJson(res, 401, { error: "كلمة المرور غير صحيحة لتأكيد حذف الحساب." });
    }
    await store.removeWhere("sessions", (s) => s.userId === uid);
    await store.removeWhere("devices", (d) => d.ownerUid === uid);
    await store.removeWhere("blocked", (b) => b.ownerUid === uid);
    await store.replace("users", uid, (prev) => ({
      ...prev,
      displayName: "Deleted Account",
      username: `deleted_${uid.slice(-6)}`,
      bio: "",
      email: "",
      passwordHash: "",
      accountStatus: "banned",
      discoverable: false,
      updatedAt: Date.now(),
    }));
    await store.removeWhere("publicProfiles", (p) => p.userId === uid);
    return sendJson(res, 200, { ok: true, message: "تم حذف الحساب وإنهاء جميع الجلسات." });
  }

  return false;
}

module.exports = {
  handleGroupFeatureRoutes,
  addSystemMessage,
};
