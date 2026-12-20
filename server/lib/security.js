"use strict";

const crypto = require("crypto");

const SESSION_PEPPER =
  process.env.SESSION_PEPPER && process.env.SESSION_PEPPER.trim().length >= 16
    ? process.env.SESSION_PEPPER.trim()
    : crypto.randomBytes(32).toString("hex");

function isValidEmail(email) {
  if (typeof email !== "string") return false;
  const clean = email.trim();
  if (clean.length < 5 || clean.length > 120 || clean.includes(" ")) return false;
  const at = clean.indexOf("@");
  if (at <= 0 || at !== clean.lastIndexOf("@")) return false;
  const domain = clean.slice(at + 1);
  return domain.includes(".") && !domain.startsWith(".") && !domain.endsWith(".");
}

function normalizeEmail(email) {
  return String(email || "").trim().toLowerCase();
}

function cleanString(value, maxLen = 240, fallback = "") {
  if (typeof value !== "string") return fallback;
  return value.replace(/\u0000/g, "").trim().slice(0, maxLen);
}

function safeColorHex(hex, fallback = "#00A884") {
  if (typeof hex !== "string") return fallback;
  const clean = hex.trim();
  return /^#[0-9A-Fa-f]{6}$/.test(clean) ? clean.toUpperCase() : fallback;
}

function escapeHtml(raw) {
  return String(raw || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function newId(prefix = "") {
  const id = crypto.randomUUID();
  return prefix ? `${prefix}_${id}` : id;
}

function newInviteCode(prefix = "DC") {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = crypto.randomBytes(6);
  let out = "";
  for (let i = 0; i < 6; i++) {
    out += chars[bytes[i] % chars.length];
  }
  return `${prefix}-${out}`;
}

function hashPassword(password) {
  return new Promise((resolve, reject) => {
    const salt = crypto.randomBytes(16).toString("hex");
    crypto.scrypt(String(password), salt, 64, { N: 16384, r: 8, p: 1 }, (err, derived) => {
      if (err) return reject(err);
      resolve(`${salt}:${derived.toString("hex")}`);
    });
  });
}

function verifyPassword(password, storedHash) {
  return new Promise((resolve) => {
    if (typeof password !== "string" || typeof storedHash !== "string") {
      return resolve(false);
    }
    const parts = storedHash.split(":");
    if (parts.length !== 2) return resolve(false);
    const [salt, keyHex] = parts;
    if (!salt || !keyHex) return resolve(false);
    let expected;
    try {
      expected = Buffer.from(keyHex, "hex");
    } catch {
      return resolve(false);
    }
    crypto.scrypt(password, salt, expected.length, { N: 16384, r: 8, p: 1 }, (err, derived) => {
      if (err || derived.length !== expected.length) return resolve(false);
      resolve(crypto.timingSafeEqual(derived, expected));
    });
  });
}

function generateSessionToken() {
  return crypto.randomBytes(32).toString("base64url");
}

function hashSessionToken(token) {
  return crypto.createHash("sha256").update(String(token || "")).digest("hex");
}

function hashOtpCode(code, saltHex) {
  return crypto
    .createHmac("sha256", SESSION_PEPPER)
    .update(`${saltHex}:${String(code)}`)
    .digest("hex");
}

function safeEqualHex(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  try {
    const bufA = Buffer.from(a, "hex");
    const bufB = Buffer.from(b, "hex");
    if (bufA.length === 0 || bufA.length !== bufB.length) return false;
    return crypto.timingSafeEqual(bufA, bufB);
  } catch {
    return false;
  }
}

function createRateLimiter({ windowMs, max }) {
  const buckets = new Map();
  return function check(key) {
    const now = Date.now();
    const list = (buckets.get(key) || []).filter((ts) => now - ts < windowMs);
    if (list.length >= max) {
      buckets.set(key, list);
      return false;
    }
    list.push(now);
    buckets.set(key, list);
    if (buckets.size > 5000) {
      for (const [k, vals] of buckets.entries()) {
        if (!vals.length || now - vals[vals.length - 1] >= windowMs) {
          buckets.delete(k);
        }
      }
    }
    return true;
  };
}

function getClientIp(req) {
  const fwd = req.headers["x-forwarded-for"];
  if (typeof fwd === "string" && fwd.trim()) {
    return fwd.split(",")[0].trim();
  }
  return (req.socket && req.socket.remoteAddress) || "unknown";
}

function toSafeUser(user) {
  if (!user) return null;
  const { passwordHash, ...rest } = user;
  return rest;
}

module.exports = {
  isValidEmail,
  normalizeEmail,
  cleanString,
  safeColorHex,
  escapeHtml,
  newId,
  newInviteCode,
  hashPassword,
  verifyPassword,
  generateSessionToken,
  hashSessionToken,
  hashOtpCode,
  safeEqualHex,
  createRateLimiter,
  getClientIp,
  toSafeUser,
};
