"use strict";

const assert = require("assert");
const fs = require("fs");
const os = require("os");
const path = require("path");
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

    // 8. Logout revokes session token
    const logoutRes = await req("POST", "/api/auth/logout", { token: aliceToken });
    assert.strictEqual(logoutRes.status, 200);
    const afterLogout = await req("GET", "/api/me", { token: aliceToken });
    assert.strictEqual(afterLogout.status, 401);

    // 9. Verify JSON files actually persisted to disk
    assert.ok(fs.existsSync(path.join(tmpDir, "users.json")));
    assert.ok(fs.existsSync(path.join(tmpDir, "messages.json")));
    const persistedUsers = JSON.parse(fs.readFileSync(path.join(tmpDir, "users.json"), "utf8"));
    assert.strictEqual(persistedUsers.length, 1);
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
