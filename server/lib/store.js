"use strict";

const fs = require("fs");
const path = require("path");
const { EventEmitter } = require("events");

const COLLECTIONS = [
  "users",
  "publicProfiles",
  "blocked",
  "devices",
  "conversations",
  "messages",
  "events",
  "joinRequests",
  "memberTags",
  "media",
  "communities",
  "channels",
  "channelPosts",
  "statuses",
  "calls",
  "callSignals",
  "callLinks",
  "stickerPacks",
  "voiceChats",
  "linkChallenges",
  "reports",
  "adminLogs",
  "inviteCodes",
  "otps",
  "sessions",
];

/**
 * Atomic JSON-file database with an in-memory cache and real-time EventEmitter bus.
 * Each collection maps cleanly to `<DATA_DIR>/<collection>.json`.
 */
class JsonStore extends EventEmitter {
  constructor(dataDir) {
    super();
    this.setMaxListeners(200);
    this.dataDir = path.resolve(dataDir);
    this.uploadsDir = path.join(this.dataDir, "uploads");
    this.cache = new Map();
    this.writeLocks = new Map();
    fs.mkdirSync(this.dataDir, { recursive: true });
    fs.mkdirSync(this.uploadsDir, { recursive: true });
    this._loadAll();
  }

  _collectionPath(name) {
    if (!COLLECTIONS.includes(name)) {
      throw new Error(`Invalid collection name: ${name}`);
    }
    const resolved = path.resolve(this.dataDir, `${name}.json`);
    if (!resolved.startsWith(this.dataDir + path.sep)) {
      throw new Error("Path traversal blocked");
    }
    return resolved;
  }

  _loadAll() {
    for (const name of COLLECTIONS) {
      const filePath = this._collectionPath(name);
      if (!fs.existsSync(filePath)) {
        this.cache.set(name, []);
        this._writeSyncAtomic(filePath, []);
        continue;
      }
      try {
        const raw = fs.readFileSync(filePath, "utf8").trim();
        const parsed = raw ? JSON.parse(raw) : [];
        this.cache.set(name, Array.isArray(parsed) ? parsed : []);
      } catch (err) {
        const backupPath = `${filePath}.corrupt.${Date.now()}`;
        try {
          fs.copyFileSync(filePath, backupPath);
        } catch {
          // Ignore backup errors
        }
        this.cache.set(name, []);
        this._writeSyncAtomic(filePath, []);
        console.error(`[store] Recovered corrupt ${name}.json (backup: ${path.basename(backupPath)}):`, err.message);
      }
    }
  }

  _writeSyncAtomic(filePath, data) {
    const tmpPath = `${filePath}.${process.pid}.${Date.now()}.tmp`;
    const serialized = JSON.stringify(data, null, 2);
    fs.writeFileSync(tmpPath, serialized, "utf8");
    fs.renameSync(tmpPath, filePath);
  }

  _enqueuePersist(name) {
    const prev = this.writeLocks.get(name) || Promise.resolve();
    const next = prev
      .catch(() => {})
      .then(() => {
        const filePath = this._collectionPath(name);
        const snapshot = this.cache.get(name) || [];
        return fs.promises
          .writeFile(`${filePath}.${process.pid}.tmp`, JSON.stringify(snapshot, null, 2), "utf8")
          .then(() => fs.promises.rename(`${filePath}.${process.pid}.tmp`, filePath));
      });
    this.writeLocks.set(name, next);
    return next;
  }

  all(name) {
    if (!this.cache.has(name)) {
      throw new Error(`Unknown collection: ${name}`);
    }
    return this.cache.get(name);
  }

  findById(name, id) {
    return this.all(name).find((item) => item.id === id) || null;
  }

  findOne(name, predicate) {
    return this.all(name).find(predicate) || null;
  }

  filter(name, predicate) {
    return this.all(name).filter(predicate);
  }

  async insert(name, record) {
    const list = this.all(name);
    list.push(record);
    await this._enqueuePersist(name);
    return record;
  }

  async replace(name, id, updater) {
    const list = this.all(name);
    const idx = list.findIndex((item) => item.id === id);
    if (idx === -1) return null;
    const updated = typeof updater === "function" ? updater(list[idx]) : updater;
    list[idx] = updated;
    await this._enqueuePersist(name);
    return updated;
  }

  async upsert(name, predicate, recordFactory) {
    const list = this.all(name);
    const idx = list.findIndex(predicate);
    let result;
    if (idx === -1) {
      result = recordFactory(null);
      list.push(result);
    } else {
      result = recordFactory(list[idx]);
      list[idx] = result;
    }
    await this._enqueuePersist(name);
    return result;
  }

  async removeWhere(name, predicate) {
    const list = this.all(name);
    const kept = [];
    let removedCount = 0;
    for (const item of list) {
      if (predicate(item)) {
        removedCount += 1;
      } else {
        kept.push(item);
      }
    }
    if (removedCount > 0) {
      this.cache.set(name, kept);
      await this._enqueuePersist(name);
    }
    return removedCount;
  }

  async saveAll(name) {
    await this._enqueuePersist(name);
  }

  notify(topic, meta = {}) {
    this.emit("change", {
      topic,
      ts: Date.now(),
      targetUids: Array.isArray(meta.targetUids) ? meta.targetUids : null,
      adminOnly: Boolean(meta.adminOnly),
      conversationId: meta.conversationId || null,
      channelId: meta.channelId || null,
    });
  }

  stats() {
    const out = {};
    for (const name of COLLECTIONS) {
      if (name === "sessions" || name === "otps") continue;
      out[name] = (this.cache.get(name) || []).length;
    }
    return out;
  }
}

module.exports = { JsonStore, COLLECTIONS };
