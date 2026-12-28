'use strict';

const express = require('express');
const { sanitizeText } = require('../lib/security');
const { requireOwner, sanitizeUser, isGoogleStrategyConfigured } = require('../lib/passport');
const { isAiConfigured } = require('../lib/ai');
const { isLiveKitConfigured } = require('../lib/livekit');

function createAdminRouter({ store, realtime }) {
  const router = express.Router();
  const ownerOnly = requireOwner(store);

  // Dashboard KPIs
  router.get('/admin/overview', ownerOnly, (_req, res) => {
    const users = store.get('users').filter((u) => !u.deleted);
    const chats = store.get('chats');
    const messages = store.get('messages');
    const appeals = store.get('appeals');
    const reports = store.get('reports');
    const calls = store.get('calls');
    res.json({
      stats: {
        totalUsers: users.length,
        activeUsers: users.filter((u) => u.status === 'active').length,
        bannedUsers: users.filter((u) => u.status === 'banned').length,
        suspendedUsers: users.filter((u) => u.status === 'suspended' || u.status === 'frozen').length,
        onlineNow: realtime.onlineCount(),
        totalChats: chats.length,
        groupsCount: chats.filter((c) => c.type === 'group').length,
        communitiesCount: store.get('communities').length,
        channelsCount: store.get('channels').length,
        messagesCount: messages.length,
        pendingAppeals: appeals.filter((a) => a.status === 'pending').length,
        openReports: reports.filter((r) => r.status === 'open').length,
        activeCalls: calls.filter((c) => c.status === 'active' || c.status === 'ringing').length,
        totalCalls: calls.length,
        broadcastsCount: store.get('broadcasts').length,
        statusesCount: store.get('statuses').length,
        scheduledCount: store.get('scheduled').filter((s) => s.status === 'pending').length
      },
      integrations: {
        passportGoogle: isGoogleStrategyConfigured(),
        geminiAi: isAiConfigured(),
        livekitCalls: isLiveKitConfigured(),
        webrtcSignaling: true,
        databaseEngine: 'JSON-Atomic'
      },
      config: store.get('config')
    });
  });

  // Users Management
  router.get('/admin/users', ownerOnly, (req, res) => {
    const q = sanitizeText(req.query.q, 80).toLowerCase();
    const status = sanitizeText(req.query.status, 24);
    const users = store.get('users')
      .filter((u) => !u.deleted)
      .filter((u) => !status || u.status === status)
      .filter((u) => !q ||
        (u.displayName || '').toLowerCase().includes(q) ||
        (u.email || '').toLowerCase().includes(q) ||
        (u.username || '').toLowerCase().includes(q) ||
        (u.phone || '').includes(q))
      .sort((a, b) => b.createdAt - a.createdAt)
      .map((u) => sanitizeUser(u, { includePrivate: true, realtime }));
    res.json({ users });
  });

  router.post('/admin/users/:userId/status', ownerOnly, (req, res) => {
    const users = store.get('users');
    const target = users.find((u) => u.id === req.params.userId && !u.deleted);
    if (!target) return res.status(404).json({ error: 'NOT_FOUND', message: 'المستخدم غير موجود.' });
    if (target.role === 'owner' && target.id !== req.user.id) {
      return res.status(403).json({ error: 'PROTECTED_OWNER', message: 'لا يمكن تقييد حساب المالك الرئيسي.' });
    }
    const nextStatus = ['active', 'suspended', 'frozen', 'banned'].includes(req.body?.status) ? req.body.status : 'active';
    const reason = sanitizeText(req.body?.reason, 300);
    const durationHours = Number(req.body?.durationHours || 0);

    target.status = nextStatus;
    target.banReason = nextStatus === 'active' ? '' : (reason || (nextStatus === 'banned' ? 'تم حظر الحساب لمخالفة السياسات.' : 'تم تجميد الحساب مؤقتًا للمراجعة.'));
    target.banUntil = (nextStatus !== 'active' && durationHours > 0) ? Date.now() + durationHours * 3600_000 : null;
    target.updatedAt = Date.now();
    store.save('users', users);

    if (nextStatus !== 'active') {
      // Immediately notify active SSE connections to transition smoothly to WhatsApp-style Restricted/Appeal Screen!
      realtime.disconnectUser(target.id, nextStatus === 'banned' ? 'ACCOUNT_BANNED' : 'ACCOUNT_SUSPENDED', {
        status: nextStatus,
        reason: target.banReason,
        until: target.banUntil
      });
    } else {
      realtime.emitToUser(target.id, 'account_restored', { status: 'active' });
    }

    store.addAudit({
      actorId: req.user.id,
      actorEmail: req.user.email,
      action: `user_status_${nextStatus}`,
      targetType: 'user',
      targetId: target.id,
      summary: `تغيير حالة ${target.displayName} إلى ${nextStatus}: ${target.banReason}`
    });
    res.json({ user: sanitizeUser(target, { includePrivate: true, realtime }) });
  });

  router.post('/admin/users/:userId/revoke-sessions', ownerOnly, (req, res) => {
    const sessions = store.get('sessions');
    let revoked = 0;
    for (const s of sessions) {
      if (s.userId === req.params.userId && !s.revoked) {
        s.revoked = true;
        revoked += 1;
      }
    }
    store.save('sessions', sessions);
    realtime.disconnectUser(req.params.userId, 'SESSION_REVOKED');
    res.json({ ok: true, revoked });
  });

  // Appeals Review Queue
  router.get('/admin/appeals', ownerOnly, (_req, res) => {
    const appeals = store.get('appeals').sort((a, b) => b.createdAt - a.createdAt);
    res.json({ appeals });
  });

  router.post('/admin/appeals/:appealId/review', ownerOnly, (req, res) => {
    const appeals = store.get('appeals');
    const appeal = appeals.find((a) => a.id === req.params.appealId);
    if (!appeal) return res.status(404).json({ error: 'NOT_FOUND', message: 'الطلب غير موجود.' });
    const decision = req.body?.decision === 'approve' ? 'approved' : 'rejected';
    const reply = sanitizeText(req.body?.adminReply, 500);
    appeal.status = decision;
    appeal.adminReply = reply || (decision === 'approved' ? 'تمت مراجعة طلبك وإعادة تفعيل حسابك.' : 'بعد المراجعة، تم الإبقاء على قرار التقييد.');
    appeal.reviewedAt = Date.now();
    appeal.reviewedBy = req.user.email;
    store.save('appeals', appeals);

    if (decision === 'approved') {
      const users = store.get('users');
      const user = users.find((u) => u.id === appeal.userId);
      if (user) {
        user.status = 'active';
        user.banReason = '';
        user.banUntil = null;
        store.save('users', users);
        realtime.emitToUser(user.id, 'account_restored', { status: 'active' });
      }
    }
    store.addAudit({
      actorId: req.user.id,
      actorEmail: req.user.email,
      action: `appeal_${decision}`,
      targetType: 'appeal',
      targetId: appeal.id,
      summary: `قرار المالك في طلب مراجعة ${appeal.userName}: ${decision}`
    });
    res.json({ appeal });
  });

  // Reports Queue
  router.get('/admin/reports', ownerOnly, (_req, res) => {
    res.json({ reports: store.get('reports') });
  });

  router.post('/admin/reports/:reportId/resolve', ownerOnly, (req, res) => {
    const reports = store.get('reports');
    const r = reports.find((x) => x.id === req.params.reportId);
    if (!r) return res.status(404).json({ error: 'NOT_FOUND' });
    r.status = 'resolved';
    r.resolution = sanitizeText(req.body?.resolution, 300);
    r.resolvedAt = Date.now();
    store.save('reports', reports);
    res.json({ report: r });
  });

  // Chats / Groups / Channels overview
  router.get('/admin/groups', ownerOnly, (_req, res) => {
    const groups = store.get('chats')
      .filter((c) => c.type === 'group')
      .map((g) => ({
        id: g.id,
        title: g.title,
        description: g.description || '',
        membersCount: (g.memberIds || []).length,
        adminsCount: (g.adminIds || []).length,
        createdAt: g.createdAt,
        updatedAt: g.updatedAt
      }));
    res.json({ groups, channels: store.get('channels'), communities: store.get('communities') });
  });

  router.delete('/admin/chats/:chatId', ownerOnly, (req, res) => {
    const next = store.get('chats').filter((c) => c.id !== req.params.chatId);
    store.save('chats', next);
    store.addAudit({
      actorId: req.user.id,
      actorEmail: req.user.email,
      action: 'delete_chat',
      targetType: 'chat',
      targetId: req.params.chatId,
      summary: `حذف محادثة/مجموعة إداريًا`
    });
    res.json({ ok: true });
  });

  // Platform Limits & Config (Appendix A live editor)
  router.get('/admin/config', ownerOnly, (_req, res) => {
    res.json({ config: store.get('config') });
  });

  router.patch('/admin/config', ownerOnly, (req, res) => {
    const current = store.get('config');
    const allowedKeys = [
      'maxGroupMembers', 'maxCommunityMembers', 'maxCallParticipants', 'meshMaxParticipants', 'maxBroadcastRecipients',
      'maxLinkedDevices', 'maxPinnedChats', 'maxPinnedMessages', 'aiEnabled', 'callsEnabled',
      'maintenanceMode', 'maintenanceMessage', 'announcementBanner'
    ];
    const next = { ...current };
    for (const k of allowedKeys) {
      if (req.body?.[k] !== undefined) next[k] = req.body[k];
    }
    store.save('config', next);
    realtime.broadcast('config_updated', { announcementBanner: next.announcementBanner, maintenanceMode: next.maintenanceMode });
    store.addAudit({
      actorId: req.user.id,
      actorEmail: req.user.email,
      action: 'update_config',
      targetType: 'config',
      targetId: 'global',
      summary: 'تحديث إعدادات وحدود المنصة'
    });
    res.json({ config: next });
  });

  // Calls Monitor (WebRTC + LiveKit)
  router.get('/admin/calls', ownerOnly, (_req, res) => {
    const calls = store.get('calls').slice(0, 100);
    res.json({ calls, webrtcSignaling: true, livekitConfigured: isLiveKitConfigured() });
  });

  router.post('/admin/calls/:callId/end', ownerOnly, (req, res) => {
    const calls = store.get('calls');
    const call = calls.find((c) => c.id === req.params.callId);
    if (!call) return res.status(404).json({ error: 'NOT_FOUND', message: 'المكالمة غير موجودة.' });
    call.status = 'ended';
    call.endedAt = Date.now();
    store.save('calls', calls);
    realtime.emitToUsers(call.participantIds || [], 'call_signal', {
      callId: call.id,
      action: 'end',
      fromUserId: 'admin',
      status: 'ended'
    });
    store.addAudit({
      actorId: req.user.id,
      actorEmail: req.user.email,
      action: 'force_end_call',
      targetType: 'call',
      targetId: call.id,
      summary: `إنهاء مكالمة ${call.callerName} إداريًا`
    });
    res.json({ ok: true, call });
  });

  // Channel verification toggle
  router.patch('/admin/channels/:channelId/verify', ownerOnly, (req, res) => {
    const channels = store.get('channels');
    const ch = channels.find((c) => c.id === req.params.channelId);
    if (!ch) return res.status(404).json({ error: 'NOT_FOUND', message: 'القناة غير موجودة.' });
    ch.verified = req.body?.verified !== undefined ? Boolean(req.body.verified) : !ch.verified;
    store.save('channels', channels);
    store.addAudit({
      actorId: req.user.id,
      actorEmail: req.user.email,
      action: ch.verified ? 'verify_channel' : 'unverify_channel',
      targetType: 'channel',
      targetId: ch.id,
      summary: `${ch.verified ? 'توثيق' : 'إلغاء توثيق'} قناة «${ch.name}»`
    });
    res.json({ channel: ch });
  });

  // Real-time system broadcast notice to all online users
  router.post('/admin/broadcast-notice', ownerOnly, (req, res) => {
    const message = sanitizeText(req.body?.message, 280);
    const current = store.get('config');
    current.announcementBanner = message;
    store.save('config', current);
    realtime.broadcast('config_updated', { announcementBanner: message, maintenanceMode: current.maintenanceMode });
    realtime.broadcast('owner_notice', { message, ts: Date.now() });
    store.addAudit({
      actorId: req.user.id,
      actorEmail: req.user.email,
      action: 'broadcast_notice',
      targetType: 'config',
      targetId: 'global',
      summary: message ? `بث تنبيه عام: ${message}` : 'مسح شريط الإعلان العام'
    });
    res.json({ ok: true, announcementBanner: message, deliveredOnline: realtime.onlineCount() });
  });

  // Comprehensive Platform Analytics Dashboard
  router.get('/admin/analytics', ownerOnly, (_req, res) => {
    const users = store.get('users').filter((u) => !u.deleted);
    const chats = store.get('chats');
    const messages = store.get('messages').filter((m) => !m.deletedForEveryone);
    const calls = store.get('calls');
    const reports = store.get('reports');
    const appeals = store.get('appeals');

    const dayMs = 24 * 60 * 60 * 1000;
    const now = new Date();
    const todayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
    const dailyMessages = [];
    for (let i = 6; i >= 0; i--) {
      const start = todayStart - i * dayMs;
      const end = start + dayMs;
      const d = new Date(start);
      const label = `${d.getDate()}/${d.getMonth() + 1}`;
      const count = messages.filter((m) => (m.createdAt || 0) >= start && (m.createdAt || 0) < end).length;
      dailyMessages.push({ label, count, start });
    }

    const callsByEngine = {
      webrtc_mesh: calls.filter((c) => !c.engine || c.engine === 'webrtc_mesh' || c.engine === 'webrtc').length,
      livekit: calls.filter((c) => c.engine === 'livekit').length
    };
    const callsByType = {
      audio: calls.filter((c) => c.type !== 'video').length,
      video: calls.filter((c) => c.type === 'video').length
    };

    const msgCountByChat = {};
    for (const m of messages) {
      msgCountByChat[m.chatId] = (msgCountByChat[m.chatId] || 0) + 1;
    }
    const topGroups = chats
      .filter((c) => c.type === 'group')
      .map((g) => ({
        id: g.id,
        title: g.title || 'مجموعة',
        membersCount: (g.memberIds || []).length,
        messagesCount: msgCountByChat[g.id] || 0
      }))
      .sort((a, b) => b.messagesCount - a.messagesCount || b.membersCount - a.membersCount)
      .slice(0, 5);

    const reportCatMap = {};
    for (const r of reports) {
      const cat = (r.reason || 'أخرى').trim() || 'أخرى';
      reportCatMap[cat] = (reportCatMap[cat] || 0) + 1;
    }
    const reportCategories = Object.entries(reportCatMap)
      .map(([category, count]) => ({ category, count }))
      .sort((a, b) => b.count - a.count)
      .slice(0, 6);

    const reviewedAppeals = appeals.filter((a) => a.status === 'approved' || a.status === 'rejected').length;
    const appealResolutionRate = appeals.length > 0 ? Math.round((reviewedAppeals / appeals.length) * 100) : 100;

    res.json({
      analytics: {
        dailyMessages,
        callsByEngine,
        callsByType,
        topGroups,
        reportCategories,
        appealResolutionRate,
        totalUsers: users.length,
        activeUsers: users.filter((u) => u.status === 'active').length,
        totalMessages: messages.length,
        totalCalls: calls.length,
        totalChannels: store.get('channels').length,
        verifiedChannels: store.get('channels').filter((c) => c.verified).length,
        totalQuickReplies: store.get('quick_replies').length,
        totalCatalogItems: store.get('catalog_items').length,
        businessProfilesCount: store.get('business_profiles').length,
        meshMaxParticipants: Number(store.get('config').meshMaxParticipants || 4)
      }
    });
  });

  // Audit Logs
  router.get('/admin/audit', ownerOnly, (_req, res) => {
    res.json({ logs: store.get('audit_logs').slice(0, 200) });
  });

  return router;
}

module.exports = { createAdminRouter };
