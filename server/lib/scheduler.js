'use strict';

function startBackgroundJobs({ store, realtime, deliverScheduledMessage }) {
  const timer = setInterval(() => {
    const now = Date.now();

    // 1) Deliver due scheduled messages (10m – 14d lead time, works even when sender is offline)
    const scheduled = store.get('scheduled');
    if (scheduled.length > 0) {
      let changed = false;
      for (const item of scheduled) {
        if (item.status === 'pending' && item.sendAt <= now) {
          item.status = 'sending';
          changed = true;
          try {
            deliverScheduledMessage(item);
            item.status = 'sent';
            item.sentAt = now;
          } catch {
            item.status = 'failed';
          }
        }
      }
      if (changed) {
        store.save('scheduled', scheduled);
      }
    }

    // 2) Expire 24h statuses
    const statuses = store.get('statuses');
    const activeStatuses = statuses.filter((s) => !s.expiresAt || s.expiresAt > now);
    if (activeStatuses.length !== statuses.length) {
      store.save('statuses', activeStatuses);
    }

    // 3) Expire disappearing messages
    const messages = store.get('messages');
    const remaining = messages.filter((m) => m.kept || !m.expiresAt || m.expiresAt > now);
    if (remaining.length !== messages.length) {
      store.save('messages', remaining);
    }

    // 4) Lift expired temporary suspensions
    const users = store.get('users');
    let lifted = false;
    for (const u of users) {
      if ((u.status === 'suspended' || u.status === 'frozen') && u.banUntil && now > u.banUntil) {
        u.status = 'active';
        u.banReason = '';
        u.banUntil = null;
        lifted = true;
        realtime.emitToUser(u.id, 'account_restored', { status: 'active' });
      }
    }
    if (lifted) store.save('users', users);
  }, 5000);

  if (typeof timer.unref === 'function') timer.unref();
  return () => clearInterval(timer);
}

module.exports = { startBackgroundJobs };
