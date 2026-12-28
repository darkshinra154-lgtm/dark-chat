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

  router.post('/channels/:id/posts/:postId/react', auth, (req, res) => {
    const emoji = sanitizeText(req.body?.emoji || '❤️', 16);
    const posts = store.get('channel_posts');
    const post = posts.find((p) => p.id === req.params.postId && p.channelId === req.params.id);
    if (!post) return res.status(404).json({ error: 'NOT_FOUND', message: 'المنشور غير موجود.' });
    if (!post.reactions) post.reactions = {};
    const cur = post.reactions[emoji] || [];
    if (cur.includes(req.user.id)) {
      post.reactions[emoji] = cur.filter((id) => id !== req.user.id);
      if (post.reactions[emoji].length === 0) delete post.reactions[emoji];
    } else {
      post.reactions[emoji] = [...cur, req.user.id];
    }
    store.save('channel_posts', posts);
    const ch = store.get('channels').find((x) => x.id === req.params.id);
    if (ch) realtime.emitToUsers(ch.followerIds, 'channel_post', { channelId: ch.id, post });
    res.json({ post });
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

  router.post('/broadcasts/:id/send', auth, (req, res) => {
    const text = sanitizeText(req.body?.text, 4096);
    if (!text) return res.status(400).json({ error: 'EMPTY_TEXT', message: 'اكتب نص رسالة البث أولًا.' });
    const b = store.get('broadcasts').find((x) => x.id === req.params.id && x.ownerId === req.user.id);
    if (!b) return res.status(404).json({ error: 'NOT_FOUND', message: 'قائمة البث غير موجودة.' });
    const chats = store.get('chats');
    const messages = store.get('messages');
    let sentCount = 0;
    const now = Date.now();
    for (const rid of b.recipientIds) {
      if (rid === req.user.id) continue;
      let chat = chats.find((c) => c.type === 'direct' && c.memberIds.length === 2 && c.memberIds.includes(req.user.id) && c.memberIds.includes(rid));
      if (!chat) {
        chat = {
          id: newId('cht'),
          type: 'direct',
          title: '',
          avatarUrl: '',
          memberIds: [req.user.id, rid],
          adminIds: [req.user.id],
          ownerId: req.user.id,
          userStates: {},
          createdAt: now,
          updatedAt: now
        };
        chats.push(chat);
      }
      const msg = {
        id: newId('msg'),
        chatId: chat.id,
        senderId: req.user.id,
        senderName: req.user.displayName || req.user.username,
        senderAvatar: req.user.avatarUrl || '',
        type: 'text',
        text,
        mediaUrl: '',
        mediaName: '',
        durationSec: 0,
        caption: '',
        viewOnce: false,
        viewedBy: [],
        replyTo: null,
        forwarded: false,
        meta: { broadcastId: b.id, broadcastName: b.name },
        status: 'sent',
        deliveredTo: realtime.isOnline(rid) ? [rid] : [],
        readBy: [req.user.id],
        edited: false,
        deletedForEveryone: false,
        deletedFor: [],
        starredBy: [],
        pinned: false,
        kept: false,
        reactions: {},
        createdAt: now
      };
      messages.push(msg);
      chat.lastMessage = { id: msg.id, type: 'text', text, senderId: msg.senderId, senderName: msg.senderName, createdAt: now };
      chat.updatedAt = now;
      realtime.emitToUsers(chat.memberIds, 'message', { chatId: chat.id, message: msg });
      sentCount += 1;
    }
    store.save('chats', chats);
    store.save('messages', messages);
    res.json({ ok: true, sentCount });
  });

  function buildIceServers() {
    const servers = [
      { urls: 'stun:stun.l.google.com:19302' },
      { urls: 'stun:stun1.l.google.com:19302' }
    ];
    if (process.env.TURN_URL) {
      servers.push({
        urls: process.env.TURN_URL,
        username: process.env.TURN_USERNAME || '',
        credential: process.env.TURN_CREDENTIAL || ''
      });
    }
    return servers;
  }

  // ===== CALLS & CALL LINKS (WebRTC P2P + optional LiveKit SFU up to 32) =====
  router.get('/calls/ice-servers', auth, (_req, res) => {
    res.json({ iceServers: buildIceServers(), webrtcSignaling: true, livekitConfigured: isLiveKitConfigured() });
  });

  router.get('/calls', auth, (req, res) => {
    const calls = store.get('calls')
      .filter((c) => c.callerId === req.user.id || (c.participantIds || []).includes(req.user.id))
      .sort((a, b) => b.createdAt - a.createdAt)
      .slice(0, 80);
    res.json({
      calls,
      webrtcSignaling: true,
      livekitConfigured: isLiveKitConfigured(),
      iceServers: buildIceServers()
    });
  });

  router.post('/calls/start', auth, (req, res) => {
    const cfg = store.get('config');
    if (cfg.callsEnabled === false) {
      return res.status(403).json({ error: 'CALLS_DISABLED', message: 'المكالمات متوقفة مؤقتًا من إدارة المنصة.' });
    }
    const type = req.body?.type === 'video' ? 'video' : 'audio';
    const calleeIds = [...new Set((Array.isArray(req.body?.calleeIds) ? req.body.calleeIds : [req.body?.calleeId]).filter(Boolean).map(String))]
      .filter((id) => id !== req.user.id);
    const totalInvited = calleeIds.length + 1;
    const meshLimit = Number(cfg.meshMaxParticipants || 4);
    const roomName = `dc_${newId('rm')}`;
    const livekitReady = isLiveKitConfigured();
    const requestedEngine = sanitizeText(req.body?.engine || '', 24);
    const useLiveKit = livekitReady && (requestedEngine === 'livekit' || totalInvited > meshLimit);
    const engine = useLiveKit ? 'livekit' : 'webrtc_mesh';

    const call = {
      id: newId('cal'),
      roomName,
      type,
      engine,
      callerId: req.user.id,
      callerName: req.user.displayName,
      participantIds: [...new Set([req.user.id, ...calleeIds])],
      activeParticipantIds: [req.user.id],
      status: 'ringing',
      waitingRoom: Boolean(req.body?.waitingRoom),
      meshLimit,
      createdAt: Date.now(),
      endedAt: null
    };
    const calls = store.get('calls');
    calls.unshift(call);
    store.save('calls', calls);

    const tokenInfo = useLiveKit ? mintLiveKitToken({ roomName, identity: req.user.id, name: req.user.displayName }) : null;
    realtime.emitToUsers(calleeIds, 'incoming_call', { call, iceServers: buildIceServers(), livekitConfigured: livekitReady });
    res.status(201).json({
      call,
      engine,
      meshLimit,
      suggestLiveKit: !useLiveKit && totalInvited > meshLimit && livekitReady,
      webrtcSignaling: true,
      iceServers: buildIceServers(),
      livekitConfigured: livekitReady,
      livekit: tokenInfo
    });
  });

  router.post('/calls/:callId/join', auth, (req, res) => {
    const calls = store.get('calls');
    const call = calls.find((c) => c.id === req.params.callId);
    if (!call || call.status === 'ended') {
      return res.status(404).json({ error: 'NOT_FOUND', message: 'المكالمة غير موجودة أو انتهت.' });
    }
    const cfg = store.get('config');
    const maxCall = Number(cfg.maxCallParticipants || 32);
    const active = new Set(call.activeParticipantIds || [call.callerId]);
    if (!active.has(req.user.id) && active.size >= maxCall) {
      return res.status(403).json({ error: 'CALL_FULL', message: 'وصلت المكالمة للحد الأقصى للمشاركين.' });
    }
    const participantIds = new Set(call.participantIds || []);
    participantIds.add(req.user.id);
    const existingPeers = [...active].filter((id) => id !== req.user.id);
    active.add(req.user.id);
    call.participantIds = [...participantIds];
    call.activeParticipantIds = [...active];
    call.status = 'active';
    if (!call.answeredAt) call.answeredAt = Date.now();
    store.save('calls', calls);

    const users = store.get('users');
    const peerProfiles = existingPeers.map((id) => {
      const u = users.find((x) => x.id === id);
      return { id, displayName: u?.displayName || 'مشارك', avatarUrl: u?.avatarUrl || '' };
    });

    realtime.emitToUsers(existingPeers, 'call_peer_joined', {
      callId: call.id,
      peerId: req.user.id,
      displayName: req.user.displayName,
      avatarUrl: req.user.avatarUrl || '',
      activeParticipantIds: call.activeParticipantIds,
      engine: call.engine || 'webrtc_mesh'
    });

    const tokenInfo = call.engine === 'livekit' && isLiveKitConfigured()
      ? mintLiveKitToken({ roomName: call.roomName, identity: req.user.id, name: req.user.displayName })
      : null;

    res.json({
      call,
      engine: call.engine || 'webrtc_mesh',
      meshLimit: Number(cfg.meshMaxParticipants || 4),
      suggestLiveKit: call.engine !== 'livekit' && active.size > Number(cfg.meshMaxParticipants || 4) && isLiveKitConfigured(),
      peers: peerProfiles,
      iceServers: buildIceServers(),
      livekitConfigured: isLiveKitConfigured(),
      livekit: tokenInfo
    });
  });

  router.post('/calls/:callId/leave', auth, (req, res) => {
    const calls = store.get('calls');
    const call = calls.find((c) => c.id === req.params.callId);
    if (!call) return res.status(404).json({ error: 'NOT_FOUND' });
    const remaining = (call.activeParticipantIds || []).filter((id) => id !== req.user.id);
    call.activeParticipantIds = remaining;
    if (remaining.length === 0) {
      call.status = 'ended';
      call.endedAt = Date.now();
    }
    store.save('calls', calls);
    realtime.emitToUsers(call.participantIds || [], 'call_peer_left', {
      callId: call.id,
      peerId: req.user.id,
      activeParticipantIds: remaining,
      callEnded: remaining.length === 0
    });
    res.json({ ok: true, call });
  });

  router.post('/calls/:callId/switch-engine', auth, (req, res) => {
    const calls = store.get('calls');
    const call = calls.find((c) => c.id === req.params.callId);
    if (!call) return res.status(404).json({ error: 'NOT_FOUND' });
    const targetEngine = req.body?.engine === 'livekit' ? 'livekit' : 'webrtc_mesh';
    if (targetEngine === 'livekit' && !isLiveKitConfigured()) {
      return res.status(400).json({ error: 'LIVEKIT_UNAVAILABLE', message: 'خادم LiveKit غير مضبوط على السيرفر حالياً.' });
    }
    call.engine = targetEngine;
    store.save('calls', calls);
    const tokenInfo = targetEngine === 'livekit'
      ? mintLiveKitToken({ roomName: call.roomName, identity: req.user.id, name: req.user.displayName })
      : null;
    realtime.emitToUsers(call.participantIds || [], 'call_engine_switched', {
      callId: call.id,
      engine: targetEngine
    });
    res.json({ ok: true, engine: targetEngine, livekit: tokenInfo, call });
  });

  router.post('/calls/:callId/signal', auth, (req, res) => {
    const calls = store.get('calls');
    const call = calls.find((c) => c.id === req.params.callId);
    if (!call) return res.status(404).json({ error: 'NOT_FOUND', message: 'المكالمة غير موجودة.' });
    if (!(call.participantIds || []).includes(req.user.id) && req.user.role !== 'owner') {
      return res.status(403).json({ error: 'FORBIDDEN', message: 'غير مصرح لك بإرسال إشارة لهذه المكالمة.' });
    }
    const action = sanitizeText(req.body?.action, 32);
    const others = (call.participantIds || []).filter((id) => id !== req.user.id);
    const targetUserId = sanitizeText(req.body?.targetUserId, 64);
    const targets = targetUserId && others.includes(targetUserId) ? [targetUserId] : others;

    if (['accept', 'reject', 'busy', 'end'].includes(action)) {
      call.status = action === 'accept' ? 'active' : (action === 'end' ? 'ended' : action);
      if (action === 'accept') {
        call.activeParticipantIds = [...new Set([...(call.activeParticipantIds || [call.callerId]), req.user.id])];
        if (!call.answeredAt) call.answeredAt = Date.now();
      }
      if (call.status === 'ended' || call.status === 'reject' || call.status === 'busy') {
        call.endedAt = Date.now();
        call.activeParticipantIds = [];
      }
      store.save('calls', calls);
      realtime.emitToUsers(call.participantIds, 'call_signal', {
        callId: call.id,
        action,
        fromUserId: req.user.id,
        status: call.status,
        engine: call.engine || 'webrtc_mesh'
      });
    } else if (['webrtc_offer', 'webrtc_answer', 'webrtc_ice', 'media_state'].includes(action)) {
      const payload = req.body?.payload && typeof req.body.payload === 'object' ? req.body.payload : {};
      realtime.emitToUsers(targets, 'webrtc_signal', {
        callId: call.id,
        action,
        fromUserId: req.user.id,
        fromName: req.user.displayName,
        payload
      });
      return res.json({ ok: true, relayedTo: targets.length });
    }
    const tokenInfo = action === 'accept' && call.engine === 'livekit' && isLiveKitConfigured()
      ? mintLiveKitToken({ roomName: call.roomName, identity: req.user.id, name: req.user.displayName })
      : null;
    res.json({
      call,
      webrtcSignaling: true,
      iceServers: buildIceServers(),
      livekitConfigured: isLiveKitConfigured(),
      livekit: tokenInfo
    });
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
