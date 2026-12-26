'use strict';

const crypto = require('crypto');
const path = require('path');

function hashSecret(plain) {
  const value = String(plain || '');
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(value, salt, 64).toString('hex');
  return `scrypt:${salt}:${derived}`;
}

function verifySecret(plain, stored) {
  if (!plain || !stored || typeof stored !== 'string') return false;
  const parts = stored.split(':');
  if (parts.length !== 3 || parts[0] !== 'scrypt') return false;
  const [, salt, hashHex] = parts;
  try {
    const derived = crypto.scryptSync(String(plain), salt, 64);
    const expected = Buffer.from(hashHex, 'hex');
    if (derived.length !== expected.length) return false;
    return crypto.timingSafeEqual(derived, expected);
  } catch {
    return false;
  }
}

function newId(prefix = 'id') {
  return `${prefix}_${crypto.randomBytes(8).toString('hex')}`;
}

function newCode(len = 6) {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  const bytes = crypto.randomBytes(len);
  let out = '';
  for (let i = 0; i < len; i++) {
    out += chars[bytes[i] % chars.length];
  }
  return out;
}

function safetyFingerprint(idA, idB) {
  const pair = [String(idA || ''), String(idB || '')].sort().join(':');
  const digest = crypto.createHash('sha256').update(pair).digest();
  const blocks = [];
  for (let i = 0; i < 12; i++) {
    const num = ((digest[i] << 8) | digest[(i + 12) % digest.length]) % 100000;
    blocks.push(String(num).padStart(5, '0'));
  }
  return blocks.join(' ');
}

function resolveConfinedPath(rootDir, userSegment) {
  const base = path.resolve(rootDir);
  const target = path.resolve(base, String(userSegment || ''));
  if (target !== base && !target.startsWith(base + path.sep)) {
    throw new Error('PATH_TRAVERSAL_BLOCKED');
  }
  return target;
}

function normalizeEmail(email) {
  return String(email || '').trim().toLowerCase();
}

function isValidEmail(email) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(normalizeEmail(email));
}

function normalizeUsername(raw) {
  return String(raw || '').trim().toLowerCase().replace(/^@+/, '');
}

function isValidUsername(u) {
  return /^[a-z0-9_.]{3,28}$/.test(normalizeUsername(u));
}

function normalizeOptionalPhone(raw) {
  const cleaned = String(raw || '').trim().replace(/[\s\-()]/g, '');
  if (!cleaned) return '';
  if (!/^\+?[0-9]{6,16}$/.test(cleaned)) return null;
  return cleaned.startsWith('+') ? cleaned : `+${cleaned}`;
}

function sanitizeText(raw, maxLen = 4096) {
  return String(raw ?? '').replace(/\u0000/g, '').trim().slice(0, maxLen);
}

function createRateLimiter({ windowMs = 60_000, max = 60 } = {}) {
  const buckets = new Map();
  return function rateLimit(req, res, next) {
    const key = `${req.ip || req.socket?.remoteAddress || 'anon'}:${req.baseUrl || ''}${req.path || ''}`;
    const now = Date.now();
    let b = buckets.get(key);
    if (!b || now > b.resetAt) {
      b = { count: 0, resetAt: now + windowMs };
      buckets.set(key, b);
    }
    b.count += 1;
    if (b.count > max) {
      return res.status(429).json({
        error: 'RATE_LIMITED',
        message: 'محاولات كثيرة جدًا، انتظر قليلًا ثم أعد المحاولة.'
      });
    }
    next();
  };
}

module.exports = {
  hashSecret,
  verifySecret,
  newId,
  newCode,
  safetyFingerprint,
  resolveConfinedPath,
  normalizeEmail,
  isValidEmail,
  normalizeUsername,
  isValidUsername,
  normalizeOptionalPhone,
  sanitizeText,
  createRateLimiter
};
