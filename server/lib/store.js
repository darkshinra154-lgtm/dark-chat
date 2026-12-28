'use strict';

const fs = require('fs');
const path = require('path');
const { resolveConfinedPath, newId } = require('./security');

const DEFAULT_CONFIG = {
  appName: 'ديجيتال شات',
  maxGroupMembers: 1024,
  maxCommunityMembers: 2000,
  maxCommunityGroups: 100,
  maxCallParticipants: 32,
  meshMaxParticipants: 4,
  maxBroadcastRecipients: 256,
  maxLinkedDevices: 4,
  maxPinnedChats: 3,
  maxPinnedMessages: 4,
  maxForwardTargets: 5,
  maxMediaBatch: 100,
  maxDocumentSizeBytes: 25 * 1024 * 1024,
  maxMessageLength: 65536,
  maxCaptionLength: 1024,
  maxAboutLength: 139,
  maxGroupNameLength: 100,
  maxGroupDescriptionLength: 512,
  editWindowMs: 15 * 60 * 1000,
  deleteForEveryoneWindowMs: (2 * 24 + 12) * 60 * 60 * 1000,
  statusTtlMs: 24 * 60 * 60 * 1000,
  videoNoteMaxSeconds: 60,
  scheduledMinLeadMs: 10 * 60 * 1000,
  scheduledMaxLeadMs: 14 * 24 * 60 * 60 * 1000,
  mentionAllAdminThreshold: 32,
  aiEnabled: true,
  callsEnabled: true,
  googleAuthEnabled: true,
  phoneOptional: true,
  maintenanceMode: false,
  maintenanceMessage: '',
  announcementBanner: ''
};

const COLLECTION_DEFAULTS = {
  users: [],
  sessions: [],
  devices: [],
  contacts: [],
  blocks: [],
  chats: [],
  messages: [],
  reactions: [],
  polls: [],
  events: [],
  statuses: [],
  communities: [],
  channels: [],
  channel_posts: [],
  lists: [],
  calls: [],
  call_links: [],
  scheduled: [],
  reports: [],
  appeals: [],
  audit_logs: [],
  stickers: [],
  broadcasts: [],
  quick_replies: [],
  catalog_items: [],
  business_profiles: [],
  config: DEFAULT_CONFIG
};

class AtomicJsonStore {
  constructor(dataDir) {
    this.dataDir = path.resolve(dataDir);
    this.uploadsDir = path.join(this.dataDir, 'uploads');
    this.stickersDir = path.join(this.dataDir, 'stickers');
    this.cache = new Map();
    this.writeQueues = new Map();

    fs.mkdirSync(this.dataDir, { recursive: true });
    fs.mkdirSync(this.uploadsDir, { recursive: true });
    fs.mkdirSync(this.stickersDir, { recursive: true });

    for (const name of Object.keys(COLLECTION_DEFAULTS)) {
      this._loadSync(name);
    }
  }

  _filePath(name) {
    if (!Object.prototype.hasOwnProperty.call(COLLECTION_DEFAULTS, name)) {
      throw new Error(`UNKNOWN_COLLECTION:${name}`);
    }
    return resolveConfinedPath(this.dataDir, `${name}.json`);
  }

  _loadSync(name) {
    const file = this._filePath(name);
    const fallback = structuredClone(COLLECTION_DEFAULTS[name]);
    if (!fs.existsSync(file)) {
      this.cache.set(name, fallback);
      this._writeAtomicSync(name, fallback);
      return fallback;
    }
    try {
      const raw = fs.readFileSync(file, 'utf8');
      const parsed = JSON.parse(raw);
      if (name === 'config') {
        const merged = { ...DEFAULT_CONFIG, ...(parsed && typeof parsed === 'object' ? parsed : {}) };
        this.cache.set(name, merged);
        return merged;
      }
      const value = Array.isArray(parsed) ? parsed : fallback;
      this.cache.set(name, value);
      return value;
    } catch {
      const backupFile = `${file}.corrupt-${Date.now()}`;
      try { fs.copyFileSync(file, backupFile); } catch {}
      this.cache.set(name, fallback);
      this._writeAtomicSync(name, fallback);
      return fallback;
    }
  }

  _writeAtomicSync(name, data) {
    const file = this._filePath(name);
    const tmp = `${file}.${process.pid}.${Date.now()}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(data, null, 2), 'utf8');
    fs.renameSync(tmp, file);
  }

  get(name) {
    if (!this.cache.has(name)) {
      this._loadSync(name);
    }
    return this.cache.get(name);
  }

  save(name, nextData) {
    this.cache.set(name, nextData);
    const prev = this.writeQueues.get(name) || Promise.resolve();
    const task = prev
      .catch(() => {})
      .then(() => {
        this._writeAtomicSync(name, this.cache.get(name));
      });
    this.writeQueues.set(name, task);
    return task;
  }

  async flushAll() {
    await Promise.all([...this.writeQueues.values()]);
  }

  addAudit({ actorId, actorEmail, action, targetType, targetId, summary, meta = {} }) {
    const logs = this.get('audit_logs');
    const entry = {
      id: newId('aud'),
      actorId: actorId || 'system',
      actorEmail: actorEmail || 'system',
      action,
      targetType: targetType || '',
      targetId: targetId || '',
      summary: summary || '',
      meta,
      createdAt: Date.now()
    };
    logs.unshift(entry);
    if (logs.length > 1500) logs.length = 1500;
    this.save('audit_logs', logs);
    return entry;
  }
}

module.exports = { AtomicJsonStore, DEFAULT_CONFIG };
