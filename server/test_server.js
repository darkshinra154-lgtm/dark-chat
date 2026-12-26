'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { createApp } = require('./server');
const { detectAiMention } = require('./lib/ai');

async function runTests() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'dc-test-'));
  process.env.JWT_SECRET = 'test-secret-key-for-passport-jwt-12345';
  process.env.OWNER_EMAIL = 'darkshinra154@gmail.com';
  delete process.env.OWNER_PASSWORD;

  const { app, store, stopJobs } = createApp({ dataDir: tmpDir });
  const server = await new Promise((resolve) => {
    const s = app.listen(0, '127.0.0.1', () => resolve(s));
  });
  const base = `http://127.0.0.1:${server.address().port}/api`;

  async function req(method, p, body, token) {
    const res = await fetch(`${base}${p}`, {
      method,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      body: body ? JSON.stringify(body) : undefined
    });
    const data = await res.json().catch(() => ({}));
    return { status: res.status, data };
  }

  try {
    // 1) Health & Providers
    const health = await req('GET', '/health');
    assert.equal(health.status, 200);
    assert.equal(health.data.auth, 'passport.js');
    assert.equal(health.data.database, 'json-atomic');

    // 2) @ai mention detector
    assert.equal(detectAiMention('يا @ai لخص لي الرسائل'), true);
    assert.equal(detectAiMention('ممكن @مساعد تساعدني؟'), true);
    assert.equal(detectAiMention('email user@airmail.com'), false);

    // 3) Owner setup & login
    const ownerSetup = await req('POST', '/owner/setup', {
      email: 'darkshinra154@gmail.com',
      password: 'OwnerStrongPassword99!',
      displayName: 'المالك'
    });
    assert.equal(ownerSetup.status, 201);
    const ownerToken = ownerSetup.data.token;

    // 4) Register regular user with OPTIONAL empty phone
    const regUser = await req('POST', '/auth/register', {
      displayName: 'سارة أحمد',
      email: 'sara@example.com',
      password: 'Password123!',
      phone: ''
    });
    assert.equal(regUser.status, 201);
    const saraToken = regUser.data.token;
    const saraId = regUser.data.user.id;

    // 5) Login with Passport LocalStrategy
    const login = await req('POST', '/auth/login', {
      identifier: 'sara@example.com',
      password: 'Password123!'
    });
    assert.equal(login.status, 200);
    assert.ok(login.data.token);

    // 6) Real Stickers packs available
    const stickers = await req('GET', '/stickers', null, saraToken);
    assert.equal(stickers.status, 200);
    assert.ok(stickers.data.packs.length >= 2);
    assert.ok(stickers.data.packs[0].stickers[0].imageUrl.endsWith('.svg'));

    // 7) Create group + send message + @ai mention response
    const grp = await req('POST', '/chats/group', { title: 'فريق التصميم', description: 'مجموعة تجربة' }, saraToken);
    assert.equal(grp.status, 201);
    const chatId = grp.data.chat.id;

    const msg = await req('POST', `/chats/${chatId}/messages`, { type: 'text', text: 'مرحبًا يا @ai أريد فكرة' }, saraToken);
    assert.equal(msg.status, 201);
    await new Promise((r) => setTimeout(r, 150));
    const msgs = await req('GET', `/chats/${chatId}/messages`, null, saraToken);
    assert.ok(msgs.data.messages.some((m) => m.type === 'ai'));
    assert.ok(msgs.data.messages.some((m) => m.type === 'system'));

    // 8) Ban user from Owner Admin -> WhatsApp-style restricted status + Appeal flow!
    const ban = await req('POST', `/admin/users/${saraId}/status`, {
      status: 'banned',
      reason: 'مخالفة تجريبية'
    }, ownerToken);
    assert.equal(ban.status, 200);

    // Banned user blocked from chats with structured ACCOUNT_BANNED code
    const blockedChats = await req('GET', '/chats', null, saraToken);
    assert.equal(blockedChats.status, 403);
    assert.equal(blockedChats.data.error, 'ACCOUNT_BANNED');

    // Banned user CAN submit an Appeal!
    const appeal = await req('POST', '/appeals', { message: 'أرجو مراجعة الحظر، كان بالخطأ.' }, saraToken);
    assert.equal(appeal.status, 201);

    // Owner approves appeal -> User restored automatically!
    const review = await req('POST', `/admin/appeals/${appeal.data.appeal.id}/review`, {
      decision: 'approve',
      adminReply: 'تمت إعادة التفعيل'
    }, ownerToken);
    assert.equal(review.status, 200);

    const restoredChats = await req('GET', '/chats', null, saraToken);
    assert.equal(restoredChats.status, 200);

    // 9) Create status, poll, channel, community, call link
    const st = await req('POST', '/statuses', { type: 'text', text: 'حالة زمردية جديدة!' }, saraToken);
    assert.equal(st.status, 201);
    const poll = await req('POST', `/chats/${chatId}/polls`, { question: 'أفضل لون؟', options: ['زمردي', 'أزرق'] }, saraToken);
    assert.equal(poll.status, 201);
    const ch = await req('POST', '/channels', { name: 'أخبار التقنية', handle: 'tech_news' }, saraToken);
    assert.equal(ch.status, 201);
    const com = await req('POST', '/communities', { name: 'مجتمع المطورين' }, saraToken);
    assert.equal(com.status, 201);
    const clk = await req('POST', '/calls/links', { type: 'video' }, saraToken);
    assert.equal(clk.status, 201);

    // 10) Owner overview KPIs
    const overview = await req('GET', '/admin/overview', null, ownerToken);
    assert.equal(overview.status, 200);
    assert.equal(overview.data.stats.totalUsers, 2);

    await store.flushAll();
    console.log('ALL_SERVER_TESTS_PASSED (10/10)');
  } finally {
    stopJobs();
    server.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
}

runTests().catch((err) => {
  console.error('TEST_FAILED:', err);
  process.exit(1);
});
