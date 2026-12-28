'use strict';

const express = require('express');
const { newId, newCode, sanitizeText, safetyFingerprint } = require('../lib/security');
const { requireAuth, sanitizeUser } = require('../lib/passport');
const { detectAiMention, generateAiReply } = require('../lib/ai');

function createSocialRouter({ store, realtime }) {
  const router = express.Router();
  const auth = requireAuth(store);

  function addSystemMessage(chat, text, meta = {}) {
    const messages = store.get('messages');
    const msg = {
      id: newId('msg'),
      chatId: chat.id,
      senderId: 'system',
      senderName: 'النظام',
      type: 'system',
      text,
      meta,
      status: 'delivered',
      deliveredTo: [...chat.memberIds],
      readBy: [],
      reactions: {},
      createdAt: Date.now()
    };
    messages.push(msg);
    store.save('messages', messages);
    chat.lastMessage = { id: msg.id, type: 'system', text, senderId: 'system', createdAt: msg.createdAt };
    chat.updatedAt = msg.createdAt;
    store.save('chats', store.get('chats'));
    realtime.emitToUsers(chat.memberIds, 'message', { chatId: chat.id, message: msg });
    return msg;
  }

  function formatChatForUser(chat, userId) {
    const users = store.get('users');
    const messages = store.get('messages');
    const userState = (chat.userStates && chat.userStates[userId]) || {};
    let title = chat.title || '';
    let avatarUrl = chat.avatarUrl || '';
    let peer = null;

    if (chat.type === 'direct') {
      const otherId = chat.memberIds.find((id) => id !== userId) || userId;
      const other = users.find((u) => u.id === otherId && !u.deleted);
      if (other) {
        peer = sanitizeUser(other, { realtime });
        title = otherId === userId ? 'أنت (ملاحظاتك)' : peer.displayName;
        avatarUrl = peer.avatarUrl;
      } else {
        title = 'مستخدم';
      }
    }

    const unreadCount = messages.filter((m) =>
      m.chatId === chat.id &&
      m.senderId !== userId &&
      m.type !== 'system' &&
      !(m.deletedFor || []).includes(userId) &&
      !(m.readBy || []).includes(userId)
    ).length;

    const pinnedMessages = messages
      .filter((m) => m.chatId === chat.id && m.pinned && !m.deletedForEveryone)
      .slice(-4)
      .map((m) => ({ id: m.id, text: m.text || m.type, senderName: m.senderName, pinnedUntil: m.pinnedUntil || null }));

    return {
      id: chat.id,
      type: chat.type,
      title,
      description: chat.description || '',
      avatarUrl,
      peer,
      memberIds: chat.memberIds,
      adminIds: chat.adminIds || [],
      ownerId: chat.ownerId || '',
      memberTags: chat.memberTags || {},
      permissions: chat.permissions || { sendMessages: 'all', editInfo: 'admins', pinMessages: 'admins', addMembers: 'all' },
      joinRequests: (chat.adminIds || []).includes(userId) ? (chat.joinRequests || []) : [],
      inviteCode: chat.inviteCode || '',
      disappearingSeconds: chat.disappearingSeconds || 0,
      advancedPrivacy: Boolean(chat.advancedPrivacy),
      lastMessage: chat.lastMessage || null,
      unreadCount: userState.markedUnread ? Math.max(1, unreadCount) : unreadCount,
      markedUnread: Boolean(userState.markedUnread),
      pinned: Boolean(userState.pinned),
      archived: Boolean(userState.archived),
      locked: Boolean(userState.locked),
      mutedUntil: userState.mutedUntil || 0,
      favorite: Boolean(userState.favorite),
      draft: userState.draft || '',
      pinnedMessages,
      safetyNumber: peer ? safetyFingerprint(userId, peer.id) : '',
      updatedAt: chat.updatedAt || chat.createdAt || 0,
      createdAt: chat.createdAt || 0
    };
  }

  function deliverMessageObject({ chat, sender, payload, skipAi = false }) {
    const messages = store.get('messages');
    const now = Date.now();
    const ttl = chat.disappearingSeconds ? chat.disappearingSeconds * 1000 : 0;
    const msg = {
      id: newId('msg'),
      chatId: chat.id,
      senderId: sender.id,
      senderName: sender.displayName || sender.username,
      senderAvatar: sender.avatarUrl || '',
      type: sanitizeText(payload.type || 'text', 32),
      text: sanitizeText(payload.text, store.get('config').maxMessageLength || 65536),
      mediaUrl: sanitizeText(payload.mediaUrl, 512),
      mediaName: sanitizeText(payload.mediaName, 160),
      mediaSize: Number(payload.mediaSize || 0),
      durationSec: Number(payload.durationSec || 0),
      caption: sanitizeText(payload.caption, store.get('config').maxCaptionLength || 1024),
      viewOnce: Boolean(payload.viewOnce),
      viewedBy: [],
      replyTo: payload.replyTo || null,
      forwarded: Boolean(payload.forwarded),
      forwardCount: Number(payload.forwardCount || 0),
      mentions: Array.isArray(payload.mentions) ? payload.mentions.slice(0, 50) : [],
      meta: payload.meta && typeof payload.meta === 'object' ? payload.meta : {},
      status: 'sent',
      deliveredTo: chat.memberIds.filter((id) => id !== sender.id && realtime.isOnline(id)),
      readBy: [sender.id],
      edited: false,
      deletedForEveryone: false,
      deletedFor: [],
      starredBy: [],
      pinned: false,
      pinnedUntil: null,
      kept: false,
      reactions: {},
      expiresAt: ttl > 0 ? now + ttl : null,
      createdAt: now
    };
    messages.push(msg);
    store.save('messages', messages);

    chat.lastMessage = {
      id: msg.id,
      type: msg.type,
      text: msg.text || msg.caption || typeLabel(msg.type),
      senderId: msg.senderId,
      senderName: msg.senderName,
      createdAt: now
    };
    chat.updatedAt = now;
    store.save('chats', store.get('chats'));

    realtime.emitToUsers(chat.memberIds, 'message', { chatId: chat.id, message: msg });

    // Trigger @ai inside ANY chat, group, or channel!
    if (!skipAi && msg.type === 'text' && store.get('config').aiEnabled && detectAiMention(msg.text)) {
      const recent = messages.filter((m) => m.chatId === chat.id && !m.deletedForEveryone && m.type === 'text').slice(-12);
      setImmediate(async () => {
        try {
          realtime.emitToUsers(chat.memberIds, 'typing', { chatId: chat.id, userId: 'ai_assistant', name: 'المساعد الذكي', typing: true });
          const reply = await generateAiReply({ prompt: msg.text, contextMessages: recent, chatTitle: chat.title || '' });
          const aiMsg = {
            id: newId('msg'),
            chatId: chat.id,
            senderId: 'ai_assistant',
            senderName: 'المساعد الذكي @ai',
            senderAvatar: '',
            type: 'ai',
            text: reply.text,
            replyTo: { id: msg.id, senderName: msg.senderName, text: msg.text.slice(0, 120) },
            status: 'delivered',
            deliveredTo: [...chat.memberIds],
            readBy: [],
            reactions: {},
            createdAt: Date.now()
          };
          const allMsgs = store.get('messages');
          allMsgs.push(aiMsg);
          store.save('messages', allMsgs);
          chat.lastMessage = { id: aiMsg.id, type: 'ai', text: aiMsg.text.slice(0, 140), senderId: 'ai_assistant', senderName: 'المساعد الذكي', createdAt: aiMsg.createdAt };
          chat.updatedAt = aiMsg.createdAt;
          store.save('chats', store.get('chats'));
          realtime.emitToUsers(chat.memberIds, 'typing', { chatId: chat.id, userId: 'ai_assistant', typing: false });
          realtime.emitToUsers(chat.memberIds, 'message', { chatId: chat.id, message: aiMsg });
        } catch {
          realtime.emitToUsers(chat.memberIds, 'typing', { chatId: chat.id, userId: 'ai_assistant', typing: false });
        }
      });
    }

    return msg;
  }

  // Contacts & Users directory
  router.get('/users', auth, (req, res) => {
    const q = sanitizeText(req.query.q, 64).toLowerCase();
    const users = store.get('users')
      .filter((u) => !u.deleted && u.status !== 'banned')
      .filter((u) => !q ||
        (u.displayName || '').toLowerCase().includes(q) ||
        (u.username || '').toLowerCase().includes(q) ||
        (u.email || '').toLowerCase() === q)
      .slice(0, 100)
      .map((u) => sanitizeUser(u, { realtime }));
    res.json({ users });
  });

  // Block / Unblock
  router.get('/blocks', auth, (req, res) => {
    const list = store.get('blocks').filter((b) => b.userId === req.user.id).map((b) => b.targetId);
    res.json({ blockedIds: list });
  });

  router.post('/blocks/:targetId', auth, (req, res) => {
    const blocks = store.get('blocks');
    if (!blocks.some((b) => b.userId === req.user.id && b.targetId === req.params.targetId)) {
      blocks.push({ userId: req.user.id, targetId: req.params.targetId, createdAt: Date.now() });
      store.save('blocks', blocks);
    }
    res.json({ ok: true });
  });

  router.delete('/blocks/:targetId', auth, (req, res) => {
    const next = store.get('blocks').filter((b) => !(b.userId === req.user.id && b.targetId === req.params.targetId));
    store.save('blocks', next);
    res.json({ ok: true });
  });

  // Chats List
  router.get('/chats', auth, (req, res) => {
    const chats = store.get('chats')
      .filter((c) => c.memberIds.includes(req.user.id))
      .map((c) => formatChatForUser(c, req.user.id))
      .sort((a, b) => (b.pinned - a.pinned) || (b.updatedAt - a.updatedAt));
    res.json({ chats });
  });

  // Create or get 1:1 Direct Chat (supports Message Yourself!)
  router.post('/chats/direct', auth, (req, res) => {
    const peerId = sanitizeText(req.body?.peerId, 64) || req.user.id;
    const users = store.get('users');
    if (!users.some((u) => u.id === peerId && !u.deleted)) {
      return res.status(404).json({ error: 'USER_NOT_FOUND', message: 'المستخدم غير موجود.' });
    }
    const chats = store.get('chats');
    let chat = chats.find((c) =>
      c.type === 'direct' &&
      ((peerId === req.user.id && c.memberIds.length === 1 && c.memberIds[0] === req.user.id) ||
       (peerId !== req.user.id && c.memberIds.length === 2 && c.memberIds.includes(req.user.id) && c.memberIds.includes(peerId)))
    );
    if (!chat) {
      chat = {
        id: newId('cht'),
        type: 'direct',
        title: '',
        avatarUrl: '',
        memberIds: peerId === req.user.id ? [req.user.id] : [req.user.id, peerId],
        adminIds: [req.user.id],
        ownerId: req.user.id,
        userStates: {},
        createdAt: Date.now(),
        updatedAt: Date.now()
      };
      chats.push(chat);
      store.save('chats', chats);
    }
    res.json({ chat: formatChatForUser(chat, req.user.id) });
  });

  // Create Group (up to 1024 members)
  router.post('/chats/group', auth, (req, res) => {
    const title = sanitizeText(req.body?.title, store.get('config').maxGroupNameLength || 100);
    const description = sanitizeText(req.body?.description, store.get('config').maxGroupDescriptionLength || 512);
    const rawMembers = Array.isArray(req.body?.memberIds) ? req.body.memberIds : [];
    const memberIds = [...new Set([req.user.id, ...rawMembers.map(String)])].slice(0, store.get('config').maxGroupMembers || 1024);

    if (title.length < 2) {
      return res.status(400).json({ error: 'INVALID_TITLE', message: 'أدخل اسم المجموعة (حرفين على الأقل).' });
    }
    const chat = {
      id: newId('grp'),
      type: 'group',
      title,
      description,
      avatarUrl: sanitizeText(req.body?.avatarUrl, 512),
      memberIds,
      adminIds: [req.user.id],
      ownerId: req.user.id,
      memberTags: {},
      permissions: { sendMessages: 'all', editInfo: 'admins', pinMessages: 'admins', addMembers: 'all', approvalRequired: false },
      joinRequests: [],
      inviteCode: newCode(8),
      userStates: {},
      createdAt: Date.now(),
      updatedAt: Date.now()
    };
    const chats = store.get('chats');
    chats.push(chat);
    store.save('chats', chats);
    addSystemMessage(chat, `أنشأ ${req.user.displayName} المجموعة «${title}»`);
    res.status(201).json({ chat: formatChatForUser(chat, req.user.id) });
  });

  // Update Group settings / permissions / disappearing timer / invite code
  router.patch('/chats/:chatId', auth, (req, res) => {
    const chat = store.get('chats').find((c) => c.id === req.params.chatId && c.memberIds.includes(req.user.id));
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND', message: 'المحادثة غير موجودة.' });
    const isAdmin = (chat.adminIds || []).includes(req.user.id) || chat.ownerId === req.user.id;

    // Per-user state toggles
    if (!chat.userStates) chat.userStates = {};
    const st = chat.userStates[req.user.id] || {};
    for (const k of ['pinned', 'archived', 'locked', 'favorite', 'markedUnread', 'draft', 'mutedUntil']) {
      if (req.body[k] !== undefined) st[k] = req.body[k];
    }
    chat.userStates[req.user.id] = st;

    if (req.body.disappearingSeconds !== undefined) {
      chat.disappearingSeconds = Number(req.body.disappearingSeconds) || 0;
      addSystemMessage(chat, chat.disappearingSeconds > 0
        ? `فعّل ${req.user.displayName} الرسائل المختفية`
        : `أوقف ${req.user.displayName} الرسائل المختفية`);
    }
    if (req.body.advancedPrivacy !== undefined) {
      chat.advancedPrivacy = Boolean(req.body.advancedPrivacy);
    }

    if (chat.type === 'group' && (req.body.title !== undefined || req.body.description !== undefined || req.body.permissions !== undefined)) {
      if (chat.permissions?.editInfo === 'admins' && !isAdmin) {
        return res.status(403).json({ error: 'ADMIN_ONLY', message: 'تعديل معلومات المجموعة متاح للمشرفين فقط.' });
      }
      if (req.body.title !== undefined) {
        chat.title = sanitizeText(req.body.title, 100);
        addSystemMessage(chat, `غيّر ${req.user.displayName} اسم المجموعة إلى «${chat.title}»`);
      }
      if (req.body.description !== undefined) {
        chat.description = sanitizeText(req.body.description, 512);
      }
      if (req.body.permissions && typeof req.body.permissions === 'object' && isAdmin) {
        chat.permissions = { ...(chat.permissions || {}), ...req.body.permissions };
        addSystemMessage(chat, `حدّث ${req.user.displayName} صلاحيات المجموعة`);
      }
    }
    chat.updatedAt = Date.now();
    store.save('chats', store.get('chats'));
    res.json({ chat: formatChatForUser(chat, req.user.id) });
  });

  // Group member management (add/remove/promote/demote/tag + share recent history 25–100)
  router.post('/chats/:chatId/members', auth, (req, res) => {
    const chat = store.get('chats').find((c) => c.id === req.params.chatId && c.type === 'group');
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND', message: 'المجموعة غير موجودة.' });
    const isAdmin = (chat.adminIds || []).includes(req.user.id);
    if (chat.permissions?.addMembers === 'admins' && !isAdmin) {
      return res.status(403).json({ error: 'ADMIN_ONLY', message: 'إضافة الأعضاء متاحة للمشرفين فقط.' });
    }
    const targetId = sanitizeText(req.body?.userId, 64);
    const action = sanitizeText(req.body?.action || 'add', 24);
    const targetUser = store.get('users').find((u) => u.id === targetId && !u.deleted);
    if (!targetUser) return res.status(404).json({ error: 'USER_NOT_FOUND', message: 'المستخدم غير موجود.' });

    if (action === 'add' && !chat.memberIds.includes(targetId)) {
      chat.memberIds.push(targetId);
      addSystemMessage(chat, `أضاف ${req.user.displayName} العضو ${targetUser.displayName}`);
      const shareCount = Math.min(100, Math.max(0, Number(req.body?.shareHistoryCount || 0)));
      if (shareCount > 0) {
        addSystemMessage(chat, `شارك ${req.user.displayName} آخر ${shareCount} رسالة مع ${targetUser.displayName}`);
      }
    } else if (action === 'remove') {
      if (!isAdmin && targetId !== req.user.id) return res.status(403).json({ error: 'ADMIN_ONLY', message: 'الإزالة متاحة للمشرفين فقط.' });
      chat.memberIds = chat.memberIds.filter((id) => id !== targetId);
      chat.adminIds = (chat.adminIds || []).filter((id) => id !== targetId);
      addSystemMessage(chat, targetId === req.user.id ? `غادر ${targetUser.displayName} المجموعة` : `أزال ${req.user.displayName} العضو ${targetUser.displayName}`);
    } else if (action === 'promote' && isAdmin) {
      if (!chat.adminIds.includes(targetId)) chat.adminIds.push(targetId);
      addSystemMessage(chat, `أصبح ${targetUser.displayName} مشرفًا`);
    } else if (action === 'demote' && isAdmin) {
      chat.adminIds = (chat.adminIds || []).filter((id) => id !== targetId);
      addSystemMessage(chat, `أُزيلت صلاحية الإشراف عن ${targetUser.displayName}`);
    } else if (action === 'tag') {
      if (!chat.memberTags) chat.memberTags = {};
      chat.memberTags[targetId] = sanitizeText(req.body?.tag, 32);
    }
    store.save('chats', store.get('chats'));
    res.json({ chat: formatChatForUser(chat, req.user.id) });
  });

  // Group Invite Link Preview
  router.get('/chats/invite/:code', auth, (req, res) => {
    const code = sanitizeText(req.params.code, 24).toUpperCase();
    const chat = store.get('chats').find((c) => c.type === 'group' && (c.inviteCode || '').toUpperCase() === code);
    if (!chat) return res.status(404).json({ error: 'INVALID_INVITE', message: 'رابط الدعوة غير صالح أو منتهي الصلاحية.' });
    const isMember = (chat.memberIds || []).includes(req.user.id);
    const hasPendingRequest = (chat.joinRequests || []).some((r) => r.userId === req.user.id);
    res.json({
      invite: {
        chatId: chat.id,
        title: chat.title,
        description: chat.description || '',
        avatarUrl: chat.avatarUrl || '',
        membersCount: (chat.memberIds || []).length,
        approvalRequired: Boolean(chat.permissions?.approvalRequired),
        isMember,
        hasPendingRequest,
        inviteCode: chat.inviteCode
      }
    });
  });

  // Join Group via Invite Link (supports approvalRequired join requests)
  router.post('/chats/invite/:code/join', auth, (req, res) => {
    const code = sanitizeText(req.params.code, 24).toUpperCase();
    const chats = store.get('chats');
    const chat = chats.find((c) => c.type === 'group' && (c.inviteCode || '').toUpperCase() === code);
    if (!chat) return res.status(404).json({ error: 'INVALID_INVITE', message: 'رابط الدعوة غير صالح أو منتهي الصلاحية.' });
    if ((chat.memberIds || []).includes(req.user.id)) {
      return res.json({ status: 'member', chat: formatChatForUser(chat, req.user.id) });
    }
    const maxMembers = store.get('config').maxGroupMembers || 1024;
    if ((chat.memberIds || []).length >= maxMembers) {
      return res.status(403).json({ error: 'GROUP_FULL', message: 'اكتمل الحد الأقصى لأعضاء المجموعة.' });
    }
    if (chat.permissions?.approvalRequired) {
      if (!Array.isArray(chat.joinRequests)) chat.joinRequests = [];
      if (!chat.joinRequests.some((r) => r.userId === req.user.id)) {
        chat.joinRequests.push({
          userId: req.user.id,
          displayName: req.user.displayName || req.user.username,
          username: req.user.username || '',
          avatarUrl: req.user.avatarUrl || '',
          requestedAt: Date.now()
        });
        store.save('chats', chats);
        realtime.emitToUsers(chat.adminIds || [], 'join_request', { chatId: chat.id, title: chat.title, requester: req.user.displayName });
      }
      return res.json({ status: 'pending', message: 'تم إرسال طلب الانضمام بانتظار موافقة المشرف.' });
    }
    chat.memberIds.push(req.user.id);
    chat.updatedAt = Date.now();
    store.save('chats', chats);
    addSystemMessage(chat, `انضم ${req.user.displayName} عبر رابط الدعوة`);
    res.json({ status: 'joined', chat: formatChatForUser(chat, req.user.id) });
  });

  // Reset Group Invite Link (admin only)
  router.post('/chats/:chatId/invite/reset', auth, (req, res) => {
    const chats = store.get('chats');
    const chat = chats.find((c) => c.id === req.params.chatId && c.type === 'group');
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND', message: 'المجموعة غير موجودة.' });
    const isAdmin = (chat.adminIds || []).includes(req.user.id) || chat.ownerId === req.user.id;
    if (!isAdmin) return res.status(403).json({ error: 'ADMIN_ONLY', message: 'إعادة توليد الرابط متاحة للمشرفين فقط.' });
    chat.inviteCode = newCode(8);
    chat.updatedAt = Date.now();
    store.save('chats', chats);
    addSystemMessage(chat, `أعاد ${req.user.displayName} تعيين رابط الدعوة`);
    res.json({ inviteCode: chat.inviteCode, chat: formatChatForUser(chat, req.user.id) });
  });

  // Approve or Reject Group Join Request (admin only)
  router.post('/chats/:chatId/join-requests/:userId', auth, (req, res) => {
    const chats = store.get('chats');
    const chat = chats.find((c) => c.id === req.params.chatId && c.type === 'group');
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND', message: 'المجموعة غير موجودة.' });
    const isAdmin = (chat.adminIds || []).includes(req.user.id) || chat.ownerId === req.user.id;
    if (!isAdmin) return res.status(403).json({ error: 'ADMIN_ONLY', message: 'إدارة طلبات الانضمام متاحة للمشرفين فقط.' });

    const action = sanitizeText(req.body?.action || 'approve', 16);
    const targetId = req.params.userId;
    const reqEntry = (chat.joinRequests || []).find((r) => r.userId === targetId);
    chat.joinRequests = (chat.joinRequests || []).filter((r) => r.userId !== targetId);

    if (action === 'approve') {
      if (!chat.memberIds.includes(targetId)) chat.memberIds.push(targetId);
      addSystemMessage(chat, `وافق ${req.user.displayName} على انضمام ${reqEntry?.displayName || 'عضو جديد'}`);
      realtime.emitToUsers([targetId], 'join_request_resolved', { chatId: chat.id, title: chat.title, approved: true });
    } else {
      realtime.emitToUsers([targetId], 'join_request_resolved', { chatId: chat.id, title: chat.title, approved: false });
    }
    chat.updatedAt = Date.now();
    store.save('chats', chats);
    res.json({ chat: formatChatForUser(chat, req.user.id) });
  });

  // Custom Lists (Filters)
  router.get('/lists', auth, (req, res) => {
    const lists = store.get('lists').filter((l) => l.userId === req.user.id);
    res.json({ lists });
  });

  router.post('/lists', auth, (req, res) => {
    const name = sanitizeText(req.body?.name, 40);
    if (!name) return res.status(400).json({ error: 'INVALID_NAME', message: 'أدخل اسم القائمة.' });
    const list = {
      id: newId('lst'),
      userId: req.user.id,
      name,
      chatIds: Array.isArray(req.body?.chatIds) ? req.body.chatIds.map(String) : [],
      createdAt: Date.now()
    };
    const lists = store.get('lists');
    lists.push(list);
    store.save('lists', lists);
    res.status(201).json({ list });
  });

  router.delete('/lists/:listId', auth, (req, res) => {
    const next = store.get('lists').filter((l) => !(l.id === req.params.listId && l.userId === req.user.id));
    store.save('lists', next);
    res.json({ ok: true });
  });

  // Messages GET
  router.get('/chats/:chatId/messages', auth, (req, res) => {
    const chat = store.get('chats').find((c) => c.id === req.params.chatId && c.memberIds.includes(req.user.id));
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND', message: 'المحادثة غير موجودة.' });
    const limit = Math.min(200, Math.max(1, Number(req.query.limit || 80)));
    const messages = store.get('messages')
      .filter((m) => m.chatId === chat.id && !(m.deletedFor || []).includes(req.user.id))
      .slice(-limit);
    res.json({ messages });
  });

  // Send message (all types + @ai + scheduled)
  router.post('/chats/:chatId/messages', auth, (req, res) => {
    const chat = store.get('chats').find((c) => c.id === req.params.chatId && c.memberIds.includes(req.user.id));
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND', message: 'المحادثة غير موجودة.' });

    const isAdmin = (chat.adminIds || []).includes(req.user.id);
    if (chat.type === 'group' && chat.permissions?.sendMessages === 'admins' && !isAdmin) {
      return res.status(403).json({ error: 'ADMINS_ONLY', message: 'الإرسال في هذه المجموعة متاح للمشرفين فقط.' });
    }

    // Optional Scheduled Message (10m – 14d lead time)
    if (req.body?.sendAt) {
      const sendAt = Number(req.body.sendAt);
      const now = Date.now();
      if (Number.isNaN(sendAt) || sendAt < now + 60_000) {
        return res.status(400).json({ error: 'INVALID_SCHEDULE_TIME', message: 'اختر وقتًا مستقبليًا لجدولة الرسالة.' });
      }
      const scheduled = store.get('scheduled');
      const item = {
        id: newId('sch'),
        chatId: chat.id,
        senderId: req.user.id,
        payload: {
          type: req.body.type || 'text',
          text: sanitizeText(req.body.text, 4096),
          caption: sanitizeText(req.body.caption, 1024),
          mediaUrl: sanitizeText(req.body.mediaUrl, 512)
        },
        sendAt,
        status: 'pending',
        createdAt: now
      };
      scheduled.push(item);
      store.save('scheduled', scheduled);
      return res.status(201).json({ scheduled: item });
    }

    const msg = deliverMessageObject({ chat, sender: req.user, payload: req.body || {} });
    res.status(201).json({ message: msg });
  });

  // Scheduled messages list/cancel
  router.get('/scheduled', auth, (req, res) => {
    const items = store.get('scheduled').filter((s) => s.senderId === req.user.id && s.status === 'pending');
    res.json({ scheduled: items });
  });

  router.delete('/scheduled/:id', auth, (req, res) => {
    const next = store.get('scheduled').filter((s) => !(s.id === req.params.id && s.senderId === req.user.id));
    store.save('scheduled', next);
    res.json({ ok: true });
  });

  // Typing indicator
  router.post('/chats/:chatId/typing', auth, (req, res) => {
    const chat = store.get('chats').find((c) => c.id === req.params.chatId && c.memberIds.includes(req.user.id));
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND' });
    realtime.emitToUsers(
      chat.memberIds.filter((id) => id !== req.user.id),
      'typing',
      { chatId: chat.id, userId: req.user.id, name: req.user.displayName, typing: Boolean(req.body?.typing) }
    );
    res.json({ ok: true });
  });

  // Mark read
  router.post('/chats/:chatId/read', auth, (req, res) => {
    const chat = store.get('chats').find((c) => c.id === req.params.chatId && c.memberIds.includes(req.user.id));
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND' });
    const messages = store.get('messages');
    let changed = false;
    for (const m of messages) {
      if (m.chatId === chat.id && m.senderId !== req.user.id && !(m.readBy || []).includes(req.user.id)) {
        m.readBy = [...(m.readBy || []), req.user.id];
        m.status = 'read';
        changed = true;
      }
    }
    if (chat.userStates?.[req.user.id]?.markedUnread) {
      chat.userStates[req.user.id].markedUnread = false;
      store.save('chats', store.get('chats'));
    }
    if (changed) {
      store.save('messages', messages);
      realtime.emitToUsers(chat.memberIds, 'read_receipt', { chatId: chat.id, userId: req.user.id, readAt: Date.now() });
    }
    res.json({ ok: true });
  });

  // Edit message (within 15 min)
  router.patch('/messages/:messageId', auth, (req, res) => {
    const messages = store.get('messages');
    const msg = messages.find((m) => m.id === req.params.messageId);
    if (!msg) return res.status(404).json({ error: 'NOT_FOUND', message: 'الرسالة غير موجودة.' });
    if (msg.senderId !== req.user.id) return res.status(403).json({ error: 'FORBIDDEN', message: 'لا يمكنك تعديل رسالة غيرك.' });
    const windowMs = store.get('config').editWindowMs || 15 * 60 * 1000;
    if (Date.now() - msg.createdAt > windowMs) {
      return res.status(400).json({ error: 'EDIT_WINDOW_EXPIRED', message: 'انتهت مدة تعديل الرسالة (15 دقيقة).' });
    }
    msg.text = sanitizeText(req.body?.text, 65536);
    msg.edited = true;
    msg.editedAt = Date.now();
    store.save('messages', messages);
    const chat = store.get('chats').find((c) => c.id === msg.chatId);
    if (chat) realtime.emitToUsers(chat.memberIds, 'message_updated', { chatId: chat.id, message: msg });
    res.json({ message: msg });
  });

  // Delete message (for me / for everyone within 2d12h or group admin)
  router.delete('/messages/:messageId', auth, (req, res) => {
    const everyone = String(req.query.everyone || req.body?.everyone) === 'true';
    const messages = store.get('messages');
    const msg = messages.find((m) => m.id === req.params.messageId);
    if (!msg) return res.status(404).json({ error: 'NOT_FOUND' });
    const chat = store.get('chats').find((c) => c.id === msg.chatId);
    const isAdmin = chat && (chat.adminIds || []).includes(req.user.id);

    if (everyone) {
      if (msg.senderId !== req.user.id && !isAdmin) {
        return res.status(403).json({ error: 'FORBIDDEN', message: 'لا يمكنك حذف هذه الرسالة للجميع.' });
      }
      const win = store.get('config').deleteForEveryoneWindowMs || (2 * 24 + 12) * 3600_000;
      if (!isAdmin && Date.now() - msg.createdAt > win) {
        return res.status(400).json({ error: 'DELETE_WINDOW_EXPIRED', message: 'انتهت مهلة الحذف للجميع.' });
      }
      msg.deletedForEveryone = true;
      msg.text = 'حُذفت هذه الرسالة';
      msg.mediaUrl = '';
      if (chat) realtime.emitToUsers(chat.memberIds, 'message_updated', { chatId: chat.id, message: msg });
    } else {
      msg.deletedFor = [...new Set([...(msg.deletedFor || []), req.user.id])];
    }
    store.save('messages', messages);
    res.json({ ok: true });
  });

  // Reactions / Star / Pin / Keep / View Once
  router.post('/messages/:messageId/react', auth, (req, res) => {
    const emoji = sanitizeText(req.body?.emoji, 16);
    const messages = store.get('messages');
    const msg = messages.find((m) => m.id === req.params.messageId);
    if (!msg) return res.status(404).json({ error: 'NOT_FOUND' });
    if (!msg.reactions) msg.reactions = {};
    const current = msg.reactions[emoji] || [];
    if (current.includes(req.user.id)) {
      msg.reactions[emoji] = current.filter((id) => id !== req.user.id);
      if (msg.reactions[emoji].length === 0) delete msg.reactions[emoji];
    } else {
      msg.reactions[emoji] = [...current, req.user.id];
    }
    store.save('messages', messages);
    const chat = store.get('chats').find((c) => c.id === msg.chatId);
    if (chat) realtime.emitToUsers(chat.memberIds, 'message_updated', { chatId: chat.id, message: msg });
    res.json({ message: msg });
  });

  router.post('/messages/:messageId/action', auth, (req, res) => {
    const action = sanitizeText(req.body?.action, 24);
    const messages = store.get('messages');
    const msg = messages.find((m) => m.id === req.params.messageId);
    if (!msg) return res.status(404).json({ error: 'NOT_FOUND' });
    const chat = store.get('chats').find((c) => c.id === msg.chatId);

    if (action === 'star') {
      const set = new Set(msg.starredBy || []);
      if (set.has(req.user.id)) set.delete(req.user.id); else set.add(req.user.id);
      msg.starredBy = [...set];
    } else if (action === 'pin') {
      msg.pinned = !msg.pinned;
      msg.pinnedUntil = req.body?.durationMs ? Date.now() + Number(req.body.durationMs) : null;
      if (chat && msg.pinned) addSystemMessage(chat, `ثبّت ${req.user.displayName} رسالة`);
    } else if (action === 'keep') {
      msg.kept = !msg.kept;
    } else if (action === 'view_once') {
      msg.viewedBy = [...new Set([...(msg.viewedBy || []), req.user.id])];
    }
    store.save('messages', messages);
    if (chat) realtime.emitToUsers(chat.memberIds, 'message_updated', { chatId: chat.id, message: msg });
    res.json({ message: msg });
  });

  // Starred messages global
  router.get('/starred', auth, (req, res) => {
    const messages = store.get('messages').filter((m) => (m.starredBy || []).includes(req.user.id));
    res.json({ messages });
  });

  // Polls create & vote
  router.post('/chats/:chatId/polls', auth, (req, res) => {
    const chat = store.get('chats').find((c) => c.id === req.params.chatId && c.memberIds.includes(req.user.id));
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND' });
    const question = sanitizeText(req.body?.question, 240);
    const options = (Array.isArray(req.body?.options) ? req.body.options : [])
      .map((o) => sanitizeText(o, 100)).filter(Boolean).slice(0, 12);
    if (!question || options.length < 2) {
      return res.status(400).json({ error: 'INVALID_POLL', message: 'أدخل سؤالًا وخيارين على الأقل.' });
    }
    const poll = {
      id: newId('pol'),
      chatId: chat.id,
      creatorId: req.user.id,
      question,
      allowMultiple: Boolean(req.body?.allowMultiple),
      anonymous: Boolean(req.body?.anonymous),
      options: options.map((text, idx) => ({ id: `opt_${idx}`, text, voterIds: [] })),
      createdAt: Date.now()
    };
    const polls = store.get('polls');
    polls.push(poll);
    store.save('polls', polls);
    const msg = deliverMessageObject({
      chat,
      sender: req.user,
      payload: { type: 'poll', text: question, meta: { pollId: poll.id, poll } },
      skipAi: true
    });
    res.status(201).json({ poll, message: msg });
  });

  router.post('/polls/:pollId/vote', auth, (req, res) => {
    const polls = store.get('polls');
    const poll = polls.find((p) => p.id === req.params.pollId);
    if (!poll) return res.status(404).json({ error: 'NOT_FOUND' });
    const optionIds = Array.isArray(req.body?.optionIds) ? req.body.optionIds.map(String) : [];
    for (const opt of poll.options) {
      opt.voterIds = opt.voterIds.filter((id) => id !== req.user.id);
    }
    const chosen = poll.allowMultiple ? optionIds : optionIds.slice(0, 1);
    for (const optId of chosen) {
      const opt = poll.options.find((o) => o.id === optId);
      if (opt) opt.voterIds.push(req.user.id);
    }
    store.save('polls', polls);
    const messages = store.get('messages');
    const msg = messages.find((m) => m.meta?.pollId === poll.id);
    if (msg) {
      msg.meta.poll = poll;
      store.save('messages', messages);
      const chat = store.get('chats').find((c) => c.id === msg.chatId);
      if (chat) realtime.emitToUsers(chat.memberIds, 'message_updated', { chatId: chat.id, message: msg });
    }
    res.json({ poll });
  });

  // Events create & RSVP
  router.post('/chats/:chatId/events', auth, (req, res) => {
    const chat = store.get('chats').find((c) => c.id === req.params.chatId && c.memberIds.includes(req.user.id));
    if (!chat) return res.status(404).json({ error: 'NOT_FOUND' });
    const title = sanitizeText(req.body?.title, 120);
    if (!title) return res.status(400).json({ error: 'INVALID_EVENT', message: 'أدخل عنوان الحدث.' });
    const ev = {
      id: newId('evt'),
      chatId: chat.id,
      creatorId: req.user.id,
      title,
      description: sanitizeText(req.body?.description, 500),
      location: sanitizeText(req.body?.location, 200),
      startsAt: Number(req.body?.startsAt || (Date.now() + 3600_000)),
      rsvp: { [req.user.id]: 'going' },
      createdAt: Date.now()
    };
    const events = store.get('events');
    events.push(ev);
    store.save('events', events);
    const msg = deliverMessageObject({
      chat,
      sender: req.user,
      payload: { type: 'event', text: title, meta: { eventId: ev.id, event: ev } },
      skipAi: true
    });
    res.status(201).json({ event: ev, message: msg });
  });

  router.post('/events/:eventId/rsvp', auth, (req, res) => {
    const events = store.get('events');
    const ev = events.find((e) => e.id === req.params.eventId);
    if (!ev) return res.status(404).json({ error: 'NOT_FOUND' });
    const status = ['going', 'maybe', 'cant'].includes(req.body?.status) ? req.body.status : 'going';
    ev.rsvp[req.user.id] = status;
    store.save('events', events);
    const messages = store.get('messages');
    const msg = messages.find((m) => m.meta?.eventId === ev.id);
    if (msg) {
      msg.meta.event = ev;
      store.save('messages', messages);
      const chat = store.get('chats').find((c) => c.id === msg.chatId);
      if (chat) realtime.emitToUsers(chat.memberIds, 'message_updated', { chatId: chat.id, message: msg });
    }
    res.json({ event: ev });
  });

  // Expose helper for scheduled delivery
  router.deliverScheduled = (item) => {
    const chat = store.get('chats').find((c) => c.id === item.chatId);
    const sender = store.get('users').find((u) => u.id === item.senderId);
    if (!chat || !sender) return;
    deliverMessageObject({ chat, sender, payload: item.payload });
  };

  return router;
}

function typeLabel(type) {
  const map = {
    image: 'صورة',
    video: 'فيديو',
    audio: 'رسالة صوتية',
    video_note: 'فيديو دائري',
    sticker: 'ملصق',
    gif: 'GIF',
    document: 'مستند',
    location: 'موقع',
    contact: 'جهة اتصال',
    poll: 'استطلاع',
    event: 'حدث',
    product: 'منتج من الكتالوج',
    catalog: 'كتالوج أعمال',
    view_once: 'عرض لمرة واحدة'
  };
  return map[type] || 'رسالة';
}

module.exports = { createSocialRouter };
