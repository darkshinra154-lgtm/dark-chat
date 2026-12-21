"use strict";

/**
 * Optional ngrok tunnel helper for exposing the local Dark Chat Node.js server
 * through a reserved HTTPS domain (e.g. composure-hatchet-parasail.ngrok-free.dev).
 *
 * Gracefully skips if NGROK_AUTHTOKEN is empty or @ngrok/ngrok is not installed.
 */
async function startTunnel(port) {
  const token = String(process.env.NGROK_AUTHTOKEN || "").trim();
  if (!token) {
    return null;
  }

  let ngrok;
  try {
    ngrok = require("@ngrok/ngrok");
  } catch {
    console.warn("[ngrok] @ngrok/ngrok is not installed. Run `npm install` in server/ to enable tunnel.");
    return null;
  }

  const options = {
    addr: `http://${String(process.env.LOCAL_HOST || "127.0.0.1").trim()}:${port}`,
    authtoken: token,
  };

  const domain = String(process.env.NGROK_DOMAIN || "").trim();
  if (domain) {
    options.domain = domain.replace(/^https?:\/\//i, "").replace(/\/+$/, "");
  }

  const listener = await ngrok.forward(options);
  return listener.url();
}

async function stopTunnel() {
  try {
    const ngrok = require("@ngrok/ngrok");
    await ngrok.disconnect();
  } catch {
    // Ignore when tunnel wasn't started or package isn't installed
  }
}

module.exports = { startTunnel, stopTunnel };
