'use strict';

const jwt = require('jsonwebtoken');

function isLiveKitConfigured() {
  return Boolean(
    process.env.LIVEKIT_URL &&
    process.env.LIVEKIT_API_KEY &&
    process.env.LIVEKIT_API_SECRET
  );
}

function mintLiveKitToken({ roomName, identity, name, ttlSeconds = 3600 }) {
  if (!isLiveKitConfigured()) {
    return null;
  }
  const now = Math.floor(Date.now() / 1000);
  const payload = {
    jti: `${identity}-${now}`,
    iss: process.env.LIVEKIT_API_KEY,
    sub: String(identity),
    nbf: now - 5,
    exp: now + ttlSeconds,
    name: String(name || identity),
    video: {
      room: String(roomName),
      roomJoin: true,
      canPublish: true,
      canSubscribe: true,
      canPublishData: true
    }
  };
  return {
    url: process.env.LIVEKIT_URL,
    roomName: String(roomName),
    token: jwt.sign(payload, process.env.LIVEKIT_API_SECRET, { algorithm: 'HS256' })
  };
}

module.exports = { isLiveKitConfigured, mintLiveKitToken };
