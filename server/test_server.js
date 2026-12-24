"use strict";

const assert = require("assert");
const fs = require("fs");
const os = require("os");
const path = require("path");
const crypto = require("crypto");
const { createDarkChatServer } = require("./server");

async function runTests() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "darkchat-test-"));
  const { server } = createDarkChatServer(tmpDir);

  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const port = server.address().port;
  const base = `http://127.0.0.1:${port}`;

  async function req(method, urlPath, { token, body } = {}) {
    const res = await fetch(`${base}${urlPath}`, {
      method,
      headers: {
        ...(body ? { "Content-Type": "application/json" } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: body ? JSON.stringify(body) : undefined,
    });
    const data = await res.json();
    return { status: res.status, data };
  }

  try {
    // 1. Health check
    const health = await req("GET", "/api/health");
    assert.strictEqual(health.status, 200);
    assert.strictEqual(health.data.ok, true);
    assert.strictEqual(health.data.storage, "json-files");
    assert.strictEqual(typeof health.data.brevoConfigured, "boolean");
    assert.strictEqual(typeof health.data.livekitConfigured, "boolean");
    assert.ok(!("brevoApiKey" in health.data) && !("livekitApiSecret" in health.data));

    // 2. Protected routes reject unauthenticated calls
    const unauth = await req("GET", "/api/conversations");
    assert.strictEqual(unauth.status, 401);

    // 3. Register Alice & duplicate rejection
    const reg = await req("POST", "/api/auth/register", {
      body: { email: "alice@example.com", password: "password123", displayName: "Alice" },
    });
    assert.strictEqual(reg.status, 201);
    const aliceToken = reg.data.token;
    assert.ok(aliceToken && reg.data.user.userId);

    const dup = await req("POST", "/api/auth/register", {
      body: { email: "alice@example.com", password: "password123", displayName: "Alice2" },
    });
    assert.strictEqual(dup.status, 409);

    // 4. Login works & wrong password fails
    const badLogin = await req("POST", "/api/auth/login", {
      body: { email: "alice@example.com", password: "wrong" },
    });
    assert.strictEqual(badLogin.status, 401);

    const goodLogin = await req("POST", "/api/auth/login", {
      body: { email: "alice@example.com", password: "password123" },
    });
    assert.strictEqual(goodLogin.status, 200);
    assert.ok(goodLogin.data.token);

    // 5. Non-admin cannot access admin endpoints
    const forbiddenAdmin = await req("GET", "/api/admin/reports", { token: aliceToken });
    assert.strictEqual(forbiddenAdmin.status, 403);

    // 6. Create group conversation + send message + poll + reaction
    const convRes = await req("POST", "/api/conversations", {
      token: aliceToken,
      body: { title: "Termux Devs", conversationType: "group", description: "Local JSON chat" },
    });
    assert.strictEqual(convRes.status, 201);
    const convId = convRes.data.item.id;
    assert.ok(convRes.data.item.inviteCode.startsWith("DC-"));

    const msgRes = await req("POST", `/api/conversations/${convId}/messages`, {
      token: aliceToken,
      body: { body: "Hello from JSON DB!", kind: "text" },
    });
    assert.strictEqual(msgRes.status, 201);
    const msgId = msgRes.data.item.id;

    const reactRes = await req("POST", `/api/conversations/${convId}/messages/${msgId}/react`, {
      token: aliceToken,
      body: { emoji: "🔥" },
    });
    assert.strictEqual(reactRes.status, 200);
    assert.strictEqual(reactRes.data.item.reactions[reg.data.user.userId], "🔥");

    const pollRes = await req("POST", `/api/conversations/${convId}/messages`, {
      token: aliceToken,
      body: { kind: "poll", pollQuestion: "Deploy host?", pollOptions: ["Render", "Railway"] },
    });
    assert.strictEqual(pollRes.status, 201);

    const voteRes = await req("POST", `/api/conversations/${convId}/messages/${pollRes.data.item.id}/vote`, {
      token: aliceToken,
      body: { optionIndex: 1 },
    });
    assert.strictEqual(voteRes.status, 200);
    assert.strictEqual(voteRes.data.item.pollVoterMap[reg.data.user.userId], "1");

    // 7. Community + channel + status + call + report
    const commRes = await req("POST", "/api/communities", {
      token: aliceToken,
      body: { name: "Dark Devs", description: "Main hub" },
    });
    assert.strictEqual(commRes.status, 201);

    const chRes = await req("POST", "/api/channels", {
      token: aliceToken,
      body: { name: "Announcements", category: "Tech" },
    });
    assert.strictEqual(chRes.status, 201);

    const postRes = await req("POST", `/api/channels/${chRes.data.item.id}/posts`, {
      token: aliceToken,
      body: { body: "Server v1 live!" },
    });
    assert.strictEqual(postRes.status, 201);

    const stRes = await req("POST", "/api/statuses", {
      token: aliceToken,
      body: { caption: "Testing on Termux", bgColorHex: "#0B3F36" },
    });
    assert.strictEqual(stRes.status, 201);

    const callRes = await req("POST", "/api/calls", {
      token: aliceToken,
      body: { peerName: "Bob", callType: "voice" },
    });
    assert.strictEqual(callRes.status, 201);

    const rptRes = await req("POST", "/api/reports", {
      token: aliceToken,
      body: { targetType: "user", targetId: "u2", targetLabel: "Spammer", reason: "spam" },
    });
    assert.strictEqual(rptRes.status, 201);

    // 7b. LiveKit token minting (using ephemeral test-only env vars)
    process.env.LIVEKIT_URL = "wss://test.livekit.cloud";
    process.env.LIVEKIT_API_KEY = "APITESTKEY123";
    process.env.LIVEKIT_API_SECRET = "TestOnlySecretValueForUnitTestVerification_123456";
    const lkRes = await req("POST", "/api/livekit-token", {
      token: aliceToken,
      body: { roomName: "test room!", callType: "video", peerName: "Bob" },
    });
    assert.strictEqual(lkRes.status, 200);
    assert.strictEqual(lkRes.data.ok, true);
    assert.strictEqual(lkRes.data.url, "wss://test.livekit.cloud");
    assert.strictEqual(lkRes.data.roomName, "test-room");
    const jwtParts = String(lkRes.data.token).split(".");
    assert.strictEqual(jwtParts.length, 3);
    const expectedSig = crypto
      .createHmac("sha256", process.env.LIVEKIT_API_SECRET)
      .update(`${jwtParts[0]}.${jwtParts[1]}`)
      .digest("base64")
      .replace(/\+/g, "-")
      .replace(/\//g, "_")
      .replace(/=+$/g, "");
    assert.strictEqual(jwtParts[2], expectedSig);
    const claims = JSON.parse(Buffer.from(jwtParts[1], "base64").toString("utf8"));
    assert.strictEqual(claims.iss, "APITESTKEY123");
    assert.strictEqual(claims.video.room, "test-room");
    assert.strictEqual(claims.video.roomJoin, true);

    // 7c. Password reset rejects invalid OTP
    const badReset = await req("POST", "/api/auth/password/reset", {
      body: { email: "alice@example.com", code: "000000", newPassword: "newpassword123" },
    });
    assert.strictEqual(badReset.status, 400);

    // 7d. Register Bob & test real multi-user features
    const bobReg = await req("POST", "/api/auth/register", {
      body: { email: "bob@example.com", password: "password123", displayName: "Bob" },
    });
    assert.strictEqual(bobReg.status, 201);
    const bobToken = bobReg.data.token;
    const bobUid = bobReg.data.user.userId;

    // 7e. Non-member cannot read Alice's group messages (404)
    const bobSneak = await req("GET", `/api/conversations/${convId}/messages`, { token: bobToken });
    assert.strictEqual(bobSneak.status, 404);

    // 7f. Require approval -> Bob invite join creates pending join request -> Alice approves
    const settingsRes = await req("PATCH", `/api/conversations/${convId}/settings`, {
      token: aliceToken,
      body: { requireApproval: true, disappearingHours: 24 },
    });
    assert.strictEqual(settingsRes.status, 200);
    const invJoin = await req("POST", "/api/invites/join", {
      token: bobToken,
      body: { code: convRes.data.item.inviteCode },
    });
    assert.strictEqual(invJoin.status, 202);
    assert.strictEqual(invJoin.data.pending, true);
    const pendingList = await req("GET", `/api/conversations/${convId}/join-requests`, { token: aliceToken });
    assert.strictEqual(pendingList.data.items.length, 1);
    const decideRes = await req("POST", `/api/conversations/${convId}/join-requests/${pendingList.data.items[0].id}/decide`, {
      token: aliceToken,
      body: { approve: true },
    });
    assert.strictEqual(decideRes.status, 200);

    // 7g. Member tag & role check (Bob non-admin cannot promote or rotate invite)
    const bobTag = await req("PUT", `/api/conversations/${convId}/members/me/tag`, {
      token: bobToken,
      body: { tag: "QA Tester" },
    });
    assert.strictEqual(bobTag.status, 200);
    const bobRotate = await req("POST", `/api/conversations/${convId}/invite/rotate`, { token: bobToken });
    assert.strictEqual(bobRotate.status, 403);
    const details = await req("GET", `/api/conversations/${convId}/details`, { token: aliceToken });
    assert.strictEqual(details.status, 200);
    assert.ok(details.data.members.some((m) => m.userId === bobUid && m.memberTag === "QA Tester"));

    // 7h. Message idempotency via clientMessageId
    const idem1 = await req("POST", `/api/conversations/${convId}/messages`, {
      token: aliceToken,
      body: { body: "Idempotent hello", clientMessageId: "cid-001" },
    });
    const idem2 = await req("POST", `/api/conversations/${convId}/messages`, {
      token: aliceToken,
      body: { body: "Idempotent hello", clientMessageId: "cid-001" },
    });
    assert.strictEqual(idem1.status, 201);
    assert.strictEqual(idem2.status, 200);
    assert.strictEqual(idem1.data.item.id, idem2.data.item.id);
    assert.strictEqual(idem2.data.deduplicated, true);

    // 7i. Anonymous poll strips voter identity from other members while keeping counts
    const anonPoll = await req("POST", `/api/conversations/${convId}/messages`, {
      token: aliceToken,
      body: { kind: "poll", pollQuestion: "Secret vote?", pollOptions: ["A", "B"], pollAnonymous: true, pollAllowMultiple: true },
    });
    assert.strictEqual(anonPoll.status, 201);
    await req("POST", `/api/conversations/${convId}/messages/${anonPoll.data.item.id}/vote`, {
      token: bobToken,
      body: { optionIndex: 0 },
    });
    const aliceViewMsgs = await req("GET", `/api/conversations/${convId}/messages`, { token: aliceToken });
    const seenAnon = aliceViewMsgs.data.items.find((m) => m.id === anonPoll.data.item.id);
    assert.ok(!seenAnon.pollVoterMap[bobUid], "Anonymous poll must not expose Bob UID to Alice");
    assert.strictEqual(seenAnon.pollOptionCounts["0"], 1);

    // 7j. Events & RSVPs
    const evtRes = await req("POST", `/api/conversations/${convId}/events`, {
      token: aliceToken,
      body: { title: "Launch Party", location: "Online", allowGuests: true },
    });
    assert.strictEqual(evtRes.status, 201);
    const rsvpRes = await req("POST", `/api/conversations/${convId}/events/${evtRes.data.item.id}/rsvp`, {
      token: bobToken,
      body: { status: "maybe" },
    });
    assert.strictEqual(rsvpRes.status, 200);
    assert.strictEqual(rsvpRes.data.item.rsvps[bobUid], "maybe");

    // 7k. Media upload: reject fake executable, accept real PNG + enforce view-once 410
    const badUpload = await fetch(`${base}/api/media/upload?fileName=evil.apk`, {
      method: "POST",
      headers: { Authorization: `Bearer ${aliceToken}`, "Content-Type": "application/octet-stream" },
      body: Buffer.from("PK\x03\x04fake"),
    });
    assert.strictEqual(badUpload.status, 400);

    const pngBytes = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0]);
    const okUpload = await fetch(`${base}/api/media/upload?fileName=pic.png&conversationId=${convId}&viewOnce=true`, {
      method: "POST",
      headers: { Authorization: `Bearer ${aliceToken}`, "Content-Type": "image/png" },
      body: pngBytes,
    });
    assert.strictEqual(okUpload.status, 201);
    const uploadedMeta = (await okUpload.json()).item;
    assert.strictEqual(uploadedMeta.mimeType, "image/png");
    const bobFirstOpen = await fetch(`${base}/api/media/${uploadedMeta.id}`, {
      headers: { Authorization: `Bearer ${bobToken}` },
    });
    assert.strictEqual(bobFirstOpen.status, 200);
    const bobSecondOpen = await fetch(`${base}/api/media/${uploadedMeta.id}`, {
      headers: { Authorization: `Bearer ${bobToken}` },
    });
    assert.strictEqual(bobSecondOpen.status, 410);

    // 7l. Call signaling & Voice chat
    const sigStart = await req("POST", "/api/calls/signal", {
      token: aliceToken,
      body: { action: "start", peerUid: bobUid, peerName: "Bob", callType: "video" },
    });
    assert.strictEqual(sigStart.status, 201);
    const sigAccept = await req("POST", "/api/calls/signal", {
      token: bobToken,
      body: { action: "accept", signalId: sigStart.data.item.id },
    });
    assert.strictEqual(sigAccept.data.item.status, "connected");
    const vcStart = await req("POST", `/api/conversations/${convId}/voice-chat/start`, { token: aliceToken });
    assert.strictEqual(vcStart.status, 201);
    const vcJoin = await req("POST", `/api/conversations/${convId}/voice-chat/join`, { token: bobToken });
    assert.strictEqual(vcJoin.data.item.participantUids.length, 2);

    // 7m. QR / Code Device Linking: challenge -> approve -> claim -> revoke
    const ch = await req("POST", "/api/devices/link/challenge", { token: aliceToken });
    assert.strictEqual(ch.status, 201);
    const approve = await req("POST", "/api/devices/link/approve", {
      token: aliceToken,
      body: { code: ch.data.item.qrPayload },
    });
    assert.strictEqual(approve.status, 200);
    const claim = await req("POST", "/api/devices/link/claim", {
      body: { code: ch.data.item.code, challengeToken: ch.data.item.challengeToken, deviceName: "Tablet" },
    });
    assert.strictEqual(claim.status, 200);
    assert.ok(claim.data.token);
    const devs = await req("GET", "/api/devices", { token: aliceToken });
    assert.ok(devs.data.items.length >= 1);
    await req("DELETE", `/api/devices/${devs.data.items[0].id}`, { token: aliceToken });
    const afterRevoke = await req("GET", "/api/me", { token: claim.data.token });
    assert.strictEqual(afterRevoke.status, 401);

    // 7n. Global search & Channel stats admin check & Export
    const searchRes = await req("GET", "/api/search?q=Launch", { token: aliceToken });
    assert.strictEqual(searchRes.status, 200);
    assert.strictEqual(searchRes.data.events.length, 1);
    const chStatsDenied = await req("GET", `/api/channels/${chRes.data.item.id}/stats`, { token: bobToken });
    assert.strictEqual(chStatsDenied.status, 403);
    const chStatsOk = await req("GET", `/api/channels/${chRes.data.item.id}/stats`, { token: aliceToken });
    assert.strictEqual(chStatsOk.status, 200);
    const exportRes = await req("GET", "/api/me/export", { token: aliceToken });
    assert.strictEqual(exportRes.status, 200);
    assert.ok(exportRes.data.profile && Array.isArray(exportRes.data.conversations));

    // 7o. Per-user unread count: sender sees 0, receiver sees >= 1, receiver read clears only theirs
    const aliceConvsAfter = await req("GET", "/api/conversations", { token: aliceToken });
    const bobConvsAfter = await req("GET", "/api/conversations", { token: bobToken });
    const aliceConvView = aliceConvsAfter.data.items.find((c) => c.id === convId);
    const bobConvView = bobConvsAfter.data.items.find((c) => c.id === convId);
    assert.strictEqual(aliceConvView.unreadCount, 0, "Sender must NEVER see unread count for own message");
    assert.ok(bobConvView.unreadCount >= 1, "Receiver should see unread messages");
    assert.ok(aliceConvView.inviteLink && aliceConvView.inviteLink.includes("/invite/group/"));

    await req("POST", `/api/conversations/${convId}/read`, { token: bobToken });
    const bobAfterRead = await req("GET", "/api/conversations", { token: bobToken });
    assert.strictEqual(bobAfterRead.data.items.find((c) => c.id === convId).unreadCount, 0);

    // 7p. Styled HTML invite landing page + full URL invite join
    const landingRes = await fetch(`${base}/invite/group/${convRes.data.item.inviteCode}`);
    assert.strictEqual(landingRes.status, 200);
    const landingHtml = await landingRes.text();
    assert.ok(landingHtml.includes("darkchat://invite/group/"));
    const joinFullUrl = await req("POST", "/api/invites/join", {
      token: aliceToken,
      body: { code: aliceConvView.inviteLink },
    });
    assert.strictEqual(joinFullUrl.status, 200);
    assert.strictEqual(joinFullUrl.data.targetId, convId);

    // 7q. Owner-only admin detection & delete channel/user
    const ownerReg = await req("POST", "/api/auth/register", {
      body: { email: "darkshinra154@gmail.com", password: "OwnerPassword123!", displayName: "Owner" },
    });
    assert.strictEqual(ownerReg.status, 201);
    assert.strictEqual(ownerReg.data.user.isOwner, true);
    assert.strictEqual(ownerReg.data.user.isAdmin, true);
    const ownerToken = ownerReg.data.token;

    const bobDeleteChDenied = await req("DELETE", `/api/admin/channels/${chRes.data.item.id}`, { token: bobToken });
    assert.strictEqual(bobDeleteChDenied.status, 403);
    const ownerDeleteCh = await req("DELETE", `/api/admin/channels/${chRes.data.item.id}`, { token: ownerToken });
    assert.strictEqual(ownerDeleteCh.status, 200);
    const ownerSelfDeleteDenied = await req("DELETE", `/api/admin/users/${ownerReg.data.user.userId}`, { token: ownerToken });
    assert.strictEqual(ownerSelfDeleteDenied.status, 403);

    // Built-in /admin fallback page + management APIs (full app is owner-admin-android/)
    const adminPage = await fetch(`${base}/admin`);
    assert.strictEqual(adminPage.status, 200);
    const adminHtml = await adminPage.text();
    assert.ok(adminHtml.includes("لوحة تحكم المالك — ديجيتال شات"));
    const ovDenied = await req("GET", "/api/admin/overview", { token: bobToken });
    assert.strictEqual(ovDenied.status, 403);
    const ovOk = await req("GET", "/api/admin/overview", { token: ownerToken });
    assert.strictEqual(ovOk.status, 200);
    assert.ok(ovOk.data.counts.users >= 3);
    const grpList = await req("GET", "/api/admin/groups", { token: ownerToken });
    assert.strictEqual(grpList.status, 200);
    assert.ok(grpList.data.items.some((g) => g.id === convId));
    const chList = await req("GET", "/api/admin/channels", { token: ownerToken });
    assert.strictEqual(chList.status, 200);
    const dmOwnerToBob = await req("POST", `/api/admin/users/${bobUid}/message`, {
      token: ownerToken,
      body: { body: "مرحبا من إدارة ديجيتال شات" },
    });
    assert.strictEqual(dmOwnerToBob.status, 201);
    assert.ok(dmOwnerToBob.data.conversationId);
    const bcastRes = await req("POST", "/api/admin/broadcast", {
      token: ownerToken,
      body: { target: "users", body: "تحديث رسمي" },
    });
    assert.strictEqual(bcastRes.status, 200);
    assert.ok(bcastRes.data.deliveredUsers >= 1);

    // Owner live chats, messages, group lock, member removal, and channel posts
    const chatsForbidden = await req("GET", "/api/admin/chats", { token: aliceToken });
    assert.strictEqual(chatsForbidden.status, 403);
    const adminChats = await req("GET", "/api/admin/chats", { token: ownerToken });
    assert.strictEqual(adminChats.status, 200);
    assert.ok(adminChats.data.items.some((c) => c.id === convId));
    const liveMsgs = await req("GET", `/api/admin/chats/${convId}/messages`, { token: ownerToken });
    assert.strictEqual(liveMsgs.status, 200);
    assert.ok(liveMsgs.data.items.length >= 1);
    const adminInject = await req("POST", `/api/admin/chats/${convId}/messages`, {
      token: ownerToken,
      body: { body: "تنبيه رسمي داخل المجموعة", asSystem: true },
    });
    assert.strictEqual(adminInject.status, 201);
    const injectedId = adminInject.data.item.id;
    const delInjected = await req("DELETE", `/api/admin/chats/${convId}/messages/${injectedId}`, { token: ownerToken });
    assert.strictEqual(delInjected.status, 200);
    const lockGrp = await req("PATCH", `/api/admin/groups/${convId}`, {
      token: ownerToken,
      body: { adminOnlyMessages: true },
    });
    assert.strictEqual(lockGrp.status, 200);
    assert.strictEqual(lockGrp.data.item.adminOnlyMessages, true);
    const rmMember = await req("POST", `/api/admin/groups/${convId}/members/${bobUid}/remove`, {
      token: ownerToken,
      body: { banUser: false },
    });
    assert.strictEqual(rmMember.status, 200);
    const ch2Res = await req("POST", "/api/channels", {
      token: aliceToken,
      body: { name: "Admin Channel Test", category: "News" },
    });
    assert.strictEqual(ch2Res.status, 201);
    const adminChPost = await req("POST", `/api/admin/channels/${ch2Res.data.item.id}/posts`, {
      token: ownerToken,
      body: { body: "منشور من تطبيق المالك", asOfficial: true },
    });
    assert.strictEqual(adminChPost.status, 201);
    const listChPosts = await req("GET", `/api/admin/channels/${ch2Res.data.item.id}/posts`, { token: ownerToken });
    assert.strictEqual(listChPosts.status, 200);
    assert.strictEqual(listChPosts.data.items.length, 1);
    const delChPost = await req("DELETE", `/api/admin/channels/${ch2Res.data.item.id}/posts/${adminChPost.data.item.id}`, { token: ownerToken });
    assert.strictEqual(delChPost.status, 200);

    // Banning returns structured 403 ACCOUNT_BANNED immediately
    const banBob = await req("PATCH", `/api/admin/users/${bobUid}/status`, {
      token: ownerToken,
      body: { accountStatus: "banned", reasonNote: "Test ban" },
    });
    assert.strictEqual(banBob.status, 200);
    const bobAfterBan = await req("GET", "/api/me", { token: bobToken });
    assert.strictEqual(bobAfterBan.status, 403);
    assert.strictEqual(bobAfterBan.data.code, "ACCOUNT_BANNED");

    const ownerDeleteBob = await req("DELETE", `/api/admin/users/${bobUid}`, { token: ownerToken });
    assert.strictEqual(ownerDeleteBob.status, 200);

    // 7r. Firebase-free AI proxy status, Call Links, Stickers, Guest Event RSVP, Sync feed, Keep Archived
    assert.strictEqual(health.data.firebaseRemoved, true);
    assert.strictEqual(health.data.aiProvider, "nodejs-gemini-proxy");
    const aiStatus = await req("GET", "/api/ai/status", { token: aliceToken });
    assert.strictEqual(aiStatus.status, 200);
    assert.strictEqual(aiStatus.data.provider, "nodejs-gemini-proxy");
    assert.strictEqual(aiStatus.data.textModel, "gemini-3.5-flash-lite");
    assert.strictEqual(aiStatus.data.apiMode, "interactions-v1beta");
    assert.ok(Array.isArray(aiStatus.data.features) && aiStatus.data.features.includes("rewrite"));

    const callLinkRes = await req("POST", "/api/call-links", {
      token: aliceToken,
      body: { title: "Team Sync", callType: "video" },
    });
    assert.strictEqual(callLinkRes.status, 201);
    const callPage = await fetch(`${base}/call/${callLinkRes.data.item.code}`);
    assert.strictEqual(callPage.status, 200);

    const packsRes = await req("GET", "/api/stickers/packs", { token: aliceToken });
    assert.strictEqual(packsRes.status, 200);
    assert.ok(packsRes.data.items.length >= 2);

    const evGuestRes = await req("POST", `/api/conversations/${convId}/events`, {
      token: aliceToken,
      body: { title: "Launch Meetup", allowGuests: true },
    });
    assert.strictEqual(evGuestRes.status, 201);
    const rsvpGuest = await req("POST", `/api/events/${evGuestRes.data.item.id}/guest-rsvp`, {
      body: { name: "Guest Sara", status: "going" },
    });
    assert.strictEqual(rsvpGuest.status, 201);
    const eventPage = await fetch(`${base}/event/${evGuestRes.data.item.id}`);
    assert.strictEqual(eventPage.status, 200);

    const syncRes = await req("GET", "/api/sync/notifications?since=0", { token: aliceToken });
    assert.strictEqual(syncRes.status, 200);
    assert.ok(Array.isArray(syncRes.data.unreadMessages));

    const archFlag = await req("PATCH", `/api/conversations/${convId}/flags`, {
      token: aliceToken,
      body: { archivedFlag: true, keepArchived: true },
    });
    assert.strictEqual(archFlag.status, 200);
    assert.strictEqual(archFlag.data.item.archivedFlag, true);
    assert.strictEqual(archFlag.data.item.keepArchived, true);

    // 7n. Ban/suspend returns structured 403 ACCOUNT_BANNED / ACCOUNT_SUSPENDED + appeal creates admin report
    const charlieReg = await req("POST", "/api/auth/register", {
      body: { email: "charlie@example.com", password: "password123", displayName: "Charlie" },
    });
    assert.strictEqual(charlieReg.status, 201);
    const charlieUid = charlieReg.data.user.userId;
    const charlieToken = charlieReg.data.token;

    const banStatusRes = await req("PATCH", `/api/admin/users/${charlieUid}/status`, {
      token: ownerToken,
      body: { accountStatus: "banned", reasonNote: "Spam test" },
    });
    assert.strictEqual(banStatusRes.status, 200);

    const charlieMe = await req("GET", "/api/me", { token: charlieToken });
    assert.strictEqual(charlieMe.status, 403);
    assert.strictEqual(charlieMe.data.code, "ACCOUNT_BANNED");
    assert.strictEqual(charlieMe.data.banReason, "Spam test");

    const charlieLogin = await req("POST", "/api/auth/login", {
      body: { email: "charlie@example.com", password: "password123" },
    });
    assert.strictEqual(charlieLogin.status, 403);
    assert.strictEqual(charlieLogin.data.code, "ACCOUNT_BANNED");

    const appealRes = await req("POST", "/api/auth/ban-appeal", {
      body: { email: "charlie@example.com", reason: "Please review my account, I followed all rules." },
    });
    assert.strictEqual(appealRes.status, 201);
    const reportsRes = await req("GET", "/api/admin/reports", { token: ownerToken });
    assert.ok(reportsRes.data.items.some((r) => r.targetType === "appeal" && r.targetId === charlieUid));
    await req("DELETE", `/api/admin/users/${charlieUid}`, { token: ownerToken });

    // 7o. @ai mention extraction + server-side group auto-reply (even without GEMINI_API_KEY, responds gracefully)
    const { extractAiMentionQuery } = require("./lib/aiRoutes");
    assert.strictEqual(extractAiMentionQuery("@ai ما هي عاصمة مصر؟"), "ما هي عاصمة مصر؟");
    assert.strictEqual(extractAiMentionQuery("يا شباب اسألوا @ai عن الموعد"), "يا شباب اسألوا عن الموعد");
    assert.strictEqual(extractAiMentionQuery("@ذكاء"), "");
    assert.strictEqual(extractAiMentionQuery("email@gmail.com"), null);
    assert.strictEqual(extractAiMentionQuery("hello @airline"), null);

    const mentionRes = await req("POST", `/api/conversations/${convId}/messages`, {
      token: aliceToken,
      body: { body: "يا شباب @ai ساعدنا نختار اسم جروب", kind: "text" },
    });
    assert.strictEqual(mentionRes.status, 201);
    let aiReplied = false;
    for (let attempt = 0; attempt < 15; attempt++) {
      await new Promise((r) => setTimeout(r, 80));
      const mList = await req("GET", `/api/conversations/${convId}/messages`, { token: aliceToken });
      if (mList.data.items && mList.data.items.some((m) => m.senderUid === "ai" && m.body.includes("Gemini AI"))) {
        aiReplied = true;
        break;
      }
    }
    assert.strictEqual(aiReplied, true, "Expected server-side AI reply in conversation after @ai mention");

    // 8. Logout revokes session token
    const logoutRes = await req("POST", "/api/auth/logout", { token: aliceToken });
    assert.strictEqual(logoutRes.status, 200);
    const afterLogout = await req("GET", "/api/me", { token: aliceToken });
    assert.strictEqual(afterLogout.status, 401);

    // 9. Verify JSON files actually persisted to disk
    assert.ok(fs.existsSync(path.join(tmpDir, "users.json")));
    assert.ok(fs.existsSync(path.join(tmpDir, "messages.json")));
    const persistedUsers = JSON.parse(fs.readFileSync(path.join(tmpDir, "users.json"), "utf8"));
    assert.strictEqual(persistedUsers.length, 2); // Alice + Owner (Bob & Charlie deleted by Owner)
    assert.ok(!("passwordHash" in (reg.data.user || {})));

    console.log("ALL DARK CHAT SERVER TESTS PASSED ✅");
  } finally {
    await new Promise((resolve) => server.close(resolve));
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
}

runTests().catch((err) => {
  console.error("TEST FAILED:", err);
  process.exit(1);
});
