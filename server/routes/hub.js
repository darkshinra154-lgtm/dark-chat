'use strict';

const express = require('express');
const fs = require('fs');
const path = require('path');
const { newId, newCode, sanitizeText, resolveConfinedPath } = require('../lib/security');
const { requireAuth } = require('../lib/passport');
const { isLiveKitConfigured, mintLiveKitToken } = require('../lib/livekit');
const { buildStickerSvg } = require('../lib/stickers');

function createHubRouter({ store, realtime }) {
  const router = express.Router();
  const auth = requireAuth(store);

  // ===== STATUSES (24h, viewers, likes, privacy, group status) =====
  router.get('/statuses', auth, (req, res) => {
    const now = Date.now();
    const statuses = store.get('statuses')
      .filter((s) => !s.expiresAt || s.expiresAt > now)
      .sort((a, b) => b.createdAt - a.createdAt);
    res.json({ statuses });
  });

  router.post('/statuses', auth, (req, res) => {
    const ttl = store.get('config').statusTtlMs || 24 * 60 * 60 * 1000;
    const status = {
      id: newId('sts'),
      userId: req.user.id,
      userName: req.user.displayName,
      userAvatar: req.user.avatarUrl || '',
      type: sanitizeText(req.body?.type || 'text', 16),
      text: sanitizeText(req.body?.text, 700),
      bgColor: sanitizeText(req.body?.bgColor || '#065F46', 16),
      mediaUrl: sanitizeText(req.body?.mediaUrl, 512),
      privacy: sanitizeText(req.body?.privacy || 'contacts', 24),
      groupId: sanitizeText(req.body?.groupId, 64),
      viewerIds: [],
      likedBy: [],
      createdAt: Date.now(),
      expiresAt: Date.now() + ttl
    };
    const statuses = store.get('statuses');
    statuses.unshift(status);
    store.save('statuses', statuses);
    realtime.broadcast('status_added', { status });
    res.status(201).json({ status });
  });

  router.post('/statuses/:id/view', auth, (req, res) => {
    const statuses = store.get('statuses');
    const st = statuses.find((s) => s.id === req.params.id);
    if (!st) return res.status(404).json({ error: 'NOT_FOUND' });
    if (st.userId !== req.user.id && !st.viewerIds.includes(req.user.id)) {
      st.viewerIds.push(req.user.id);
      store.save('statuses', statuses);
    }
    res.json({ status: st });
  });

  router.post('/statuses/:id/like', auth, (req, res) => {
    const statuses = store.get('statuses');
    const st = statuses.find((s) => s.id === req.params.id);
    if (!st) return res.status(404).json({ error: 'NOT_FOUND' });
    const liked = new Set(st.likedBy || []);
    if (liked.has(req.user.id)) liked.delete(req.user.id); else liked.add(req.user.id);
    st.likedBy = [...liked];
    store.save('statuses', statuses);
    res.json({ status: st });
  });

  router.delete('/statuses/:id', auth, (req, res) => {
    const next = store.get('statuses').filter((s) => !(s.id === req.params.id && s.userId === req.user.id));
    store.save('statuses', next);
    res.json({ ok: true });
  });

  // ===== COMMUNITIES (up to 2000 members, 100 groups) =====
  router.get('/communities', auth, (_req, res) => {
    res.json({ communities: store.get('communities') });
  });

  router.post('/communities', auth, (req, res) => {
    const name = sanitizeText(req.body?.name, 100);
    if (name.length < 2) return res.status(400).json({ error: 'INVALID_NAME', message: 'أدخل اسم المجتمع.' });
    const community = {
      id: newId('com'),
      name,
      description: sanitizeText(req.body?.description, 512),
      avatarUrl: sanitizeText(req.body?.avatarUrl, 512),
      ownerId: req.user.id,
      adminIds: [req.user.id],
      memberIds: [req.user.id],
      groupIds: Array.isArray(req.body?.groupIds) ? req.body.groupIds.map(String) : [],
      announcements: [],
      createdAt: Date.now()
    };
    const communities = store.get('communities');
    communities.unshift(community);
    store.save('communities', communities);
    res.status(201).json({ community });
  });

  router.post('/communities/:id/join', auth, (req, res) => {
    const communities = store.get('communities');
    const c = communities.find((x) => x.id === req.params.id);
    if (!c) return res.status(404).json({ error: 'NOT_FOUND' });
    if (!c.memberIds.includes(req.user.id)) c.memberIds.push(req.user.id);
    store.save('communities', communities);
    res.json({ community: c });
  });

  // ===== CHANNELS (directory, follow, posts, insights, reactions) =====
  router.get('/channels', auth, (req, res) => {
    const q = sanitizeText(req.query.q, 64).toLowerCase();
    const channels = store.get('channels')
      .filter((ch) => !q || ch.name.toLowerCase().includes(q) || (ch.handle || '').toLowerCase().includes(q))
      .map((ch) => ({
        ...ch,
        isFollowing: (ch.followerIds || []).includes(req.user.id),
        isAdmin: (ch.adminIds || []).includes(req.user.id),
        followersCount: (ch.followerIds || []).length
      }));
    res.json({ channels });
  });

  router.post('/channels', auth, (req, res) => {
    const name = sanitizeText(req.body?.name, 100);
    if (name.length < 2) return res.status(400).json({ error: 'INVALID_NAME', message: 'أدخل اسم القناة.' });
    const handle = sanitizeText(req.body?.handle || newCode(6).toLowerCase(), 32).replace(/[^a-z0-9_]/gi, '').toLowerCase();
    const channel = {
      id: newId('chn'),
      name,
      handle,
      description: sanitizeText(req.body?.description, 512),
      avatarUrl: sanitizeText(req.body?.avatarUrl, 512),
      verified: false,
      ownerId: req.user.id,
      adminIds: [req.user.id],
      followerIds: [req.user.id],
      viewsTotal: 0,
      inviteCode: newCode(8),
      createdAt: Date.now()
    };
    const channels = store.get('channels');
    channels.unshift(channel);
    store.save('channels', channels);
    res.status(201).json({ channel });
  });

  router.post('/channels/:id/follow', auth, (req, res) => {
    const channels = store.get('channels');
    const ch = channels.find((x) => x.id === req.params.id);
    if (!ch) return res.status(404).json({ error: 'NOT_FOUND' });
    const set = new Set(ch.followerIds || []);
    if (set.has(req.user.id)) set.delete(req.user.id); else set.add(req.user.id);
    ch.followerIds = [...set];
    store.save('channels', channels);
    res.json({ following: set.has(req.user.id), followersCount: ch.followerIds.length });
  });

  router.get('/channels/:id/posts', auth, (req, res) => {
    const posts = store.get('channel_posts').filter((p) => p.channelId === req.params.id);
    res.json({ posts });
  });

  router.post('/channels/:id/posts', auth, (req, res) => {
    const channels = store.get('channels');
    const ch = channels.find((x) => x.id === req.params.id);
    if (!ch) return res.status(404).json({ error: 'NOT_FOUND' });
    if (!(ch.adminIds || []).includes(req.user.id)) {
      return res.status(403).json({ error: 'ADMIN_ONLY', message: 'النشر متاح لمشرفي القناة فقط.' });
    }
    const post = {
      id: newId('pst'),
      channelId: ch.id,
      authorId: req.user.id,
      text: sanitizeText(req.body?.text, 4096),
      mediaUrl: sanitizeText(req.body?.mediaUrl, 512),
      views: 1,
      reactions: {},
      createdAt: Date.now()
    };
    const posts = store.get('channel_posts');
    posts.unshift(post);
    store.save('channel_posts', posts);
    ch.viewsTotal = (ch.viewsTotal || 0) + 1;
    store.save('channels', channels);
    realtime.emitToUsers(ch.followerIds, 'channel_post', { channelId: ch.id, post });
    res.status(201).json({ post });
  });

  // ===== BROADCAST LISTS (up to 256 recipients) =====
  router.get('/broadcasts', auth, (req, res) => {
    const list = store.get('broadcasts').filter((b) => b.ownerId === req.user.id);
    res.json({ broadcasts: list });
  });

  router.post('/broadcasts', auth, (req, res) => {
    const name = sanitizeText(req.body?.name, 80);
    const max = store.get('config').maxBroadcastRecipients || 256;
    const recipientIds = [...new Set((Array.isArray(req.body?.recipientIds) ? req.body.recipientIds : []).map(String))].slice(0, max);
    if (!name || recipientIds.length === 0) {
      return res.status(400).json({ error: 'INVALID_BROADCAST', message: 'اختر اسمًا ومستلمًا واحدًا على الأقل.' });
    }
    const b = { id: newId('brd'), ownerId: req.user.id, name, recipientIds, createdAt: Date.now() };
    const list = store.get('broadcasts');
    list.unshift(b);
    store.save('broadcasts', list);
    res.status(201).json({ broadcast: b });
  });

  // ===== CALLS & CALL LINKS (1:1 + Group up to 32 via LiveKit) =====
  router.get('/calls', auth, (req, res) => {
    const calls = store.get('calls')
      .filter((c) => c.callerId === req.user.id || (c.participantIds || []).includes(req.user.id))
      .sort((a, b) => b.createdAt - a.createdAt)
      .slice(0, 80);
    res.json({ calls, livekitConfigured: isLiveKitConfigured() });
  });

  router.post('/calls/start', auth, (req, res) => {
    const type = req.body?.type === 'video' ? 'video' : 'audio';
    const calleeIds = [...new Set((Array.isArray(req.body?.calleeIds) ? req.body.calleeIds : [req.body?.calleeId]).filter(Boolean).map(String))];
    const roomName = `dc_${newId('rm')}`;
    const call = {
      id: newId('cal'),
      roomName,
      type,
      callerId: req.user.id,
      callerName: req.user.displayName,
      participantIds: [...new Set([req.user.id, ...calleeIds])],
      status: 'ringing',
      waitingRoom: Boolean(req.body?.waitingRoom),
      createdAt: Date.now(),
      endedAt: null
    };
    const calls = store.get('calls');
    calls.unshift(call);
    store.save('calls', calls);

    const tokenInfo = mintLiveKitToken({ roomName, identity: req.user.id, name: req.user.displayName });
    realtime.emitToUsers(calleeIds, 'incoming_call', { call });
    res.status(201).json({
      call,
      livekitConfigured: Boolean(tokenInfo),
      livekit: tokenInfo
    });
  });

  router.post('/calls/:callId/signal', auth, (req, res) => {
    const calls = store.get('calls');
    const call = calls.find((c) => c.id === req.params.callId);
    if (!call) return res.status(404).json({ error: 'NOT_FOUND', message: 'المكالمة غير موجودة.' });
    const action = sanitizeText(req.body?.action, 24);
    if (['accept', 'reject', 'busy', 'end'].includes(action)) {
      call.status = action === 'accept' ? 'active' : (action === 'end' ? 'ended' : action);
      if (call.status === 'ended' || call.status === 'reject' || call.status === 'busy') {
        call.endedAt = Date.now();
      }
      store.save('calls', calls);
      realtime.emitToUsers(call.participantIds, 'call_signal', { callId: call.id, action, fromUserId: req.user.id, status: call.status });
    }
    const tokenInfo = action === 'accept'
      ? mintLiveKitToken({ roomName: call.roomName, identity: req.user.id, name: req.user.displayName })
      : null;
    res.json({ call, livekitConfigured: isLiveKitConfigured(), livekit: tokenInfo });
  });

  router.post('/calls/links', auth, (req, res) => {
    const code = newCode(8);
    const link = {
      id: newId('clk'),
      code,
      creatorId: req.user.id,
      type: req.body?.type === 'video' ? 'video' : 'audio',
      roomName: `dc_link_${code.toLowerCase()}`,
      waitingRoom: Boolean(req.body?.waitingRoom),
      createdAt: Date.now()
    };
    const links = store.get('call_links');
    links.unshift(link);
    store.save('call_links', links);
    const base = (process.env.PUBLIC_BASE_URL || `${req.protocol}://${req.get('host')}`).replace(/\/$/, '');
    res.status(201).json({ link, url: `${base}/call/${code}` });
  });

  // ===== REAL STICKERS (SVG/Image packs + custom sticker creation) =====
  router.get('/stickers', auth, (_req, res) => {
    res.json({ packs: store.get('stickers') });
  });

  router.post('/stickers/custom', auth, (req, res) => {
    const glyph = sanitizeText(req.body?.label || 'ملصق', 12);
    const sub = sanitizeText(req.body?.subtitle || req.user.displayName, 20);
    const bg = /^#[0-9a-fA-F]{6}$/.test(req.body?.bgColor || '') ? req.body.bgColor : '#065F46';
    const badge = /^#[0-9a-fA-F]{6}$/.test(req.body?.accentColor || '') ? req.body.accentColor : '#34D399';
    const id = newId('cst');
    const customDir = path.join(store.stickersDir, 'custom');
    fs.mkdirSync(customDir, { recursive: true });
    const fileName = `${id}.svg`;
    fs.writeFileSync(path.join(customDir, fileName), buildStickerSvg({ glyph, sub, bg, fg: '#FFFFFF', badge }), 'utf8');
    res.status(201).json({
      sticker: {
        id,
        label: glyph,
        imageUrl: `/stickers/custom/${fileName}`,
        mimeType: 'image/svg+xml'
      }
    });
  });

  // ===== MEDIA UPLOAD (confined strictly inside data/uploads/) =====
  router.post('/uploads', auth, (req, res) => {
    const base64 = String(req.body?.dataBase64 || '');
    const originalName = sanitizeText(req.body?.fileName || 'file.bin', 120).replace(/[^a-zA-Z0-9._-]/g, '_');
    const mimeType = sanitizeText(req.body?.mimeType || 'application/octet-stream', 80);
    if (!base64) return res.status(400).json({ error: 'EMPTY_FILE', message: 'الملف فارغ.' });
    const clean = base64.replace(/^data:[^;]+;base64,/, '');
    const buf = Buffer.from(clean, 'base64');
    const maxBytes = store.get('config').maxDocumentSizeBytes || 25 * 1024 * 1024;
    if (buf.length > maxBytes) {
      return res.status(413).json({ error: 'FILE_TOO_LARGE', message: 'حجم الملف أكبر من الحد المسموح.' });
    }
    const storedName = `${Date.now()}_${newCode(6)}_${originalName}`;
    const fullPath = resolveConfinedPath(store.uploadsDir, storedName);
    fs.writeFileSync(fullPath, buf);
    res.status(201).json({
      url: `/uploads/${storedName}`,
      fileName: originalName,
      size: buf.length,
      mimeType
    });
  });

  // ===== GLOBAL & IN-CHAT SEARCH =====
  router.get('/search', auth, (req, res) => {
    const q = sanitizeText(req.query.q, 80).toLowerCase();
    const chatId = sanitizeText(req.query.chatId, 64);
    if (!q) return res.json({ chats: [], messages: [], users: [], channels: [] });

    const myChatIds = new Set(store.get('chats').filter((c) => c.memberIds.includes(req.user.id)).map((c) => c.id));
    const messages = store.get('messages')
      .filter((m) => (chatId ? m.chatId === chatId : myChatIds.has(m.chatId)) && !m.deletedForEveryone && (m.text || '').toLowerCase().includes(q))
      .slice(-50);
    if (chatId) return res.json({ messages });

    const chats = store.get('chats')
      .filter((c) => myChatIds.has(c.id) && (c.title || '').toLowerCase().includes(q))
      .slice(0, 20);
    const users = store.get('users')
      .filter((u) => !u.deleted && ((u.displayName || '').toLowerCase().includes(q) || (u.username || '').toLowerCase().includes(q)))
      .slice(0, 20)
      .map((u) => ({ id: u.id, displayName: u.displayName, username: u.username, avatarUrl: u.avatarUrl }));
    const channels = store.get('channels')
      .filter((ch) => ch.name.toLowerCase().includes(q) || (ch.handle || '').toLowerCase().includes(q))
      .slice(0, 20);
    res.json({ chats, messages, users, channels });
  });

  // ===== REPORTS =====
  router.post('/reports', auth, (req, res) => {
    const report = {
      id: newId('rpt'),
      reporterId: req.user.id,
      reporterName: req.user.displayName,
      targetType: sanitizeText(req.body?.targetType || 'user', 24),
      targetId: sanitizeText(req.body?.targetId, 64),
      reason: sanitizeText(req.body?.reason, 120),
      details: sanitizeText(req.body?.details, 800),
      status: 'open',
      createdAt: Date.now()
    };
    const reports = store.get('reports');
    reports.unshift(report);
    store.save('reports', reports);
    res.status(201).json({ report, message: 'تم استلام البلاغ وسيراجعه فريق الإدارة.' });
  });

  // ===== EXPORT CHAT (.txt) =====
  router.get('/chats/:chatId/export', auth, (req, res) => {
    const chat = store.get('chats').find((c) => c.id === req.params.chatId && c.memberIds.includes(req.user.id));
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND' });
    if (chat.advancedPrivacy) {
      return res.status(403).json({ error: 'EXPORT_BLOCKED', message: 'تصدير هذه المحادثة معطّل بسبب الخصوصية المتقدمة.' });
    }
    const msgs = store.get('messages').filter((m) => m.chatId === chat.id && !(m.deletedFor || []).includes(req.user.id));
    const lines = msgs.map((m) => `[${new Date(m.createdAt).toISOString()}] ${m.senderName}: ${m.text || m.caption || m.type}`);
    res.setHeader('Content-Type', 'text/plain; charset=utf-8');
    res.send(lines.join('\n'));
  });

  return router;
}

module.exports = { createHubRouter };
