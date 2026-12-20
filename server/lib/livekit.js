"use strict";

const crypto = require("crypto");

function getLiveKitUrl() {
  return String(process.env.LIVEKIT_URL || process.env.VITE_LIVEKIT_URL || "").trim();
}

function getLiveKitApiKey() {
  return String(process.env.LIVEKIT_API_KEY || "").trim();
}

function getLiveKitApiSecret() {
  return String(process.env.LIVEKIT_API_SECRET || "").trim();
}

function isLiveKitConfigured() {
  const url = getLiveKitUrl();
  const key = getLiveKitApiKey();
  const secret = getLiveKitApiSecret();
  return (
    (url.startsWith("wss://") || url.startsWith("ws://")) &&
    key.length >= 6 &&
    secret.length >= 16
  );
}

function sanitizeRoomName(raw) {
  const cleaned = String(raw || "")
    .trim()
    .replace(/[^a-zA-Z0-9_-]/g, "-")
    .replace(/-+/g, "-")
    .replace(/^-|-$/g, "")
    .slice(0, 64);
  return cleaned || `room-${crypto.randomBytes(4).toString("hex")}`;
}

function base64UrlEncode(input) {
  const buf = Buffer.isBuffer(input) ? input : Buffer.from(String(input), "utf8");
  return buf.toString("base64").replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

/**
 * Mints a standard LiveKit Access Token JWT (HS256) using only Node.js built-in crypto.
 * Keeps LIVEKIT_API_KEY and LIVEKIT_API_SECRET strictly on the server.
 */
function mintLiveKitToken({
  identity,
  name,
  roomName,
  ttlSeconds = 3600,
  canPublish = true,
  canSubscribe = true,
  canPublishData = true,
}) {
  if (!isLiveKitConfigured()) {
    const err = new Error(
      "خدمة LiveKit غير مُفعّلة على الخادم بعد. أضف LIVEKIT_URL و LIVEKIT_API_KEY و LIVEKIT_API_SECRET في ملف server/.env ثم أعد تشغيل الخادم."
    );
    err.status = 503;
    throw err;
  }

  const nowSec = Math.floor(Date.now() / 1000);
  const expSec = nowSec + Math.max(60, Math.min(86400, Number(ttlSeconds) || 3600));
  const safeRoom = sanitizeRoomName(roomName);
  const safeIdentity = String(identity || "").trim().slice(0, 80);
  const safeName = String(name || safeIdentity).trim().slice(0, 80);

  const header = { alg: "HS256", typ: "JWT" };
  const payload = {
    iss: getLiveKitApiKey(),
    sub: safeIdentity,
    name: safeName,
    jti: crypto.randomBytes(12).toString("hex"),
    nbf: nowSec - 5,
    exp: expSec,
    video: {
      roomJoin: true,
      room: safeRoom,
      canPublish: Boolean(canPublish),
      canSubscribe: Boolean(canSubscribe),
      canPublishData: Boolean(canPublishData),
    },
  };

  const signingInput = `${base64UrlEncode(JSON.stringify(header))}.${base64UrlEncode(JSON.stringify(payload))}`;
  const signature = crypto
    .createHmac("sha256", getLiveKitApiSecret())
    .update(signingInput)
    .digest();

  return {
    url: getLiveKitUrl(),
    token: `${signingInput}.${base64UrlEncode(signature)}`,
    roomName: safeRoom,
    identity: safeIdentity,
    name: safeName,
    expiresAt: expSec * 1000,
  };
}

module.exports = {
  getLiveKitUrl,
  isLiveKitConfigured,
  sanitizeRoomName,
  mintLiveKitToken,
};
