'use strict';

class RealtimeHub {
  constructor() {
    this.clients = new Map(); // userId -> Set<res>
    this.lastSeen = new Map(); // userId -> timestamp
  }

  subscribe(userId, res) {
    const uid = String(userId);
    res.setHeader('Content-Type', 'text/event-stream');
    res.setHeader('Cache-Control', 'no-cache, no-transform');
    res.setHeader('Connection', 'keep-alive');
    res.setHeader('X-Accel-Buffering', 'no');
    if (typeof res.flushHeaders === 'function') res.flushHeaders();

    if (!this.clients.has(uid)) {
      this.clients.set(uid, new Set());
    }
    this.clients.get(uid).add(res);
    this.lastSeen.set(uid, Date.now());
    this.sendToRes(res, 'connected', { ok: true, userId: uid, ts: Date.now() });

    const keepAlive = setInterval(() => {
      try { res.write(': ping\n\n'); } catch {}
    }, 20_000);

    return () => {
      clearInterval(keepAlive);
      const set = this.clients.get(uid);
      if (set) {
        set.delete(res);
        if (set.size === 0) {
          this.clients.delete(uid);
          this.lastSeen.set(uid, Date.now());
        }
      }
    };
  }

  sendToRes(res, event, data) {
    try {
      res.write(`event: ${event}\n`);
      res.write(`data: ${JSON.stringify(data)}\n\n`);
    } catch {}
  }

  emitToUser(userId, event, data) {
    const set = this.clients.get(String(userId));
    if (!set) return;
    for (const res of set) {
      this.sendToRes(res, event, data);
    }
  }

  emitToUsers(userIds, event, data) {
    const unique = new Set((userIds || []).map(String));
    for (const uid of unique) {
      this.emitToUser(uid, event, data);
    }
  }

  broadcast(event, data) {
    for (const set of this.clients.values()) {
      for (const res of set) {
        this.sendToRes(res, event, data);
      }
    }
  }

  isOnline(userId) {
    const set = this.clients.get(String(userId));
    return Boolean(set && set.size > 0);
  }

  getLastSeen(userId) {
    return this.lastSeen.get(String(userId)) || null;
  }

  onlineCount() {
    return this.clients.size;
  }

  disconnectUser(userId, reason = 'SESSION_REVOKED', payload = {}) {
    const uid = String(userId);
    const set = this.clients.get(uid);
    if (!set) return;
    for (const res of set) {
      this.sendToRes(res, 'force_logout', { reason, ...payload });
      try { res.end(); } catch {}
    }
    this.clients.delete(uid);
  }
}

module.exports = { RealtimeHub };
