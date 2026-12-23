"use strict";

const fs = require("fs");
const http = require("http");
const os = require("os");
const path = require("path");
const { loadEnvFile } = require("./lib/env");
loadEnvFile();

const { JsonStore } = require("./lib/store");
const { isBrevoConfigured, getBrevoSenderEmail, getBrevoSenderName } = require("./lib/brevo");
const { isLiveKitConfigured, getLiveKitUrl } = require("./lib/livekit");
const {
  authenticateRequest,
  handleAuthRoutes,
  seedEnvAdminIfConfigured,
  hasAnyAdmin,
  isUserAdmin,
} = require("./lib/authRoutes");
const { handleAppRoutes } = require("./lib/appRoutes");
const { handleMediaRoutes } = require("./lib/mediaRoutes");
const { handleGroupFeatureRoutes } = require("./lib/groupFeatureRoutes");
const { handleAiRoutes, isGeminiConfigured } = require("./lib/aiRoutes");
const { handlePublicParityPages, handleExtraParityRoutes } = require("./lib/extraParityRoutes");
const { renderDashboardHtml, renderAdminConsoleHtml } = require("./lib/dashboard");
const { startTunnel, stopTunnel } = require("./tunnel");
const { getPublicBaseUrl, extractInviteCode, renderInviteLandingHtml } = require("./lib/inviteLinks");

const HOST = process.env.HOST || "0.0.0.0";
const PORT = Number(process.env.PORT || 3000);
const DATA_DIR = path.resolve(__dirname, process.env.DATA_DIR || "./data");
const MAX_BODY_BYTES = 1024 * 1024; // 1 MB

const ALLOWED_ORIGINS = String(process.env.ALLOWED_ORIGINS || "")
  .split(",")
  .map((s) => s.trim())
  .filter(Boolean);

function applyCors(req, res) {
  const origin = req.headers.origin;
  if (!origin) return;
  if (ALLOWED_ORIGINS.includes(origin)) {
    res.setHeader("Access-Control-Allow-Origin", origin);
    res.setHeader("Vary", "Origin");
    res.setHeader("Access-Control-Allow-Methods", "GET,POST,PATCH,DELETE,OPTIONS");
    res.setHeader("Access-Control-Allow-Headers", "Content-Type,Authorization,ngrok-skip-browser-warning");
  }
}

function sendJson(res, status, payload) {
  if (res.writableEnded) return;
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
  });
  res.end(body);
}

function readJson(req) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on("data", (chunk) => {
      size += chunk.length;
      if (size > MAX_BODY_BYTES) {
        req.destroy();
        const err = new Error("حجم الطلب أكبر من الحد المسموح (1MB).");
        err.status = 413;
        return reject(err);
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      const raw = Buffer.concat(chunks).toString("utf8").trim();
      if (!raw) return resolve({});
      try {
        const parsed = JSON.parse(raw);
        if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) {
          return resolve(parsed);
        }
        return resolve({});
      } catch {
        const err = new Error("تنسيق JSON غير صالح.");
        err.status = 400;
        return reject(err);
      }
    });
    req.on("error", reject);
  });
}

function createDarkChatServer(dataDir = DATA_DIR) {
  const store = new JsonStore(dataDir);
  const sseClients = new Set();

  store.on("change", (evt) => {
    const payload = `data: ${JSON.stringify({
      topic: evt.topic,
      conversationId: evt.conversationId || "",
      channelId: evt.channelId || "",
      ts: evt.ts,
    })}\n\n`;

    for (const client of sseClients) {
      if (evt.adminOnly && !client.isAdmin) continue;
      if (evt.targetUids && !evt.targetUids.includes(client.userId)) continue;
      try {
        client.res.write(payload);
      } catch {
        sseClients.delete(client);
      }
    }
  });

  const heartbeat = setInterval(() => {
    for (const client of sseClients) {
      try {
        client.res.write(": ping\n\n");
      } catch {
        sseClients.delete(client);
      }
    }
  }, 20000);
  if (typeof heartbeat.unref === "function") heartbeat.unref();

  const server = http.createServer(async (req, res) => {
    applyCors(req, res);

    if (req.method === "OPTIONS") {
      res.writeHead(204);
      return res.end();
    }

    let urlObj;
    try {
      urlObj = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);
    } catch {
      return sendJson(res, 400, { error: "Invalid URL" });
    }
    req._url = urlObj;
    const pathname = urlObj.pathname;

    try {
      // Built-in developer dashboard (no secrets / no PII)
      if ((pathname === "/" || pathname === "/status") && req.method === "GET") {
        const html = renderDashboardHtml({
          port: server.address() ? server.address().port : PORT,
          stats: store.stats(),
          uptimeSec: Math.floor(process.uptime()),
          hasAdmin: hasAnyAdmin(store),
        });
        res.writeHead(200, {
          "Content-Type": "text/html; charset=utf-8",
          "Cache-Control": "no-store",
          "X-Content-Type-Options": "nosniff",
        });
        return res.end(html);
      }

      // Standalone full-control Owner Console web app (/admin) served from /owner-admin/
      const ownerAdminDir = path.join(__dirname, "..", "owner-admin");
      if ((pathname === "/admin" || pathname === "/admin/" || pathname === "/admin/index.html") && req.method === "GET") {
        const ownerHtmlPath = path.join(ownerAdminDir, "index.html");
        const html = fs.existsSync(ownerHtmlPath)
          ? fs.readFileSync(ownerHtmlPath, "utf8")
          : renderAdminConsoleHtml();
        res.writeHead(200, {
          "Content-Type": "text/html; charset=utf-8",
          "Cache-Control": "no-store",
          "X-Content-Type-Options": "nosniff",
        });
        return res.end(html);
      }
      if ((pathname === "/admin/manifest.json" || pathname === "/manifest.json") && req.method === "GET") {
        const manifestPath = path.join(ownerAdminDir, "manifest.json");
        if (fs.existsSync(manifestPath)) {
          res.writeHead(200, {
            "Content-Type": "application/manifest+json; charset=utf-8",
            "Cache-Control": "no-cache",
          });
          return res.end(fs.readFileSync(manifestPath, "utf8"));
        }
      }

      // Public styled HTML invite landing page (supports WhatsApp-style full links)
      const inviteLandingMatch = pathname.match(/^\/(?:invite\/(group|community)|join)\/([^/]+)$/);
      if (inviteLandingMatch && req.method === "GET") {
        const urlType = inviteLandingMatch[1] || "group";
        const code = extractInviteCode(decodeURIComponent(inviteLandingMatch[2]));
        const inv = store.findOne("inviteCodes", (i) => i.code === code && i.activeFlag !== false);
        let title = "دعوة ديجيتال شات";
        let description = "انضم مباشرة إلى هذه المحادثة عبر تطبيق ديجيتال شات.";
        let memberCount = 0;
        let resolvedType = urlType;
        if (inv) {
          resolvedType = inv.targetType === "community" ? "community" : "group";
          const target =
            resolvedType === "community"
              ? store.findById("communities", inv.targetId)
              : store.findById("conversations", inv.targetId);
          if (target) {
            title = target.name || target.title || title;
            description = target.description || description;
            memberCount = Array.isArray(target.memberUids) ? target.memberUids.length : 0;
          }
        }
        const html = renderInviteLandingHtml({
          targetType: resolvedType,
          code,
          title,
          description,
          memberCount,
        });
        res.writeHead(inv ? 200 : 404, {
          "Content-Type": "text/html; charset=utf-8",
          "Cache-Control": "no-store",
          "X-Content-Type-Options": "nosniff",
        });
        return res.end(html);
      }

      // Public guest call waiting room & guest event RSVP pages
      if (await handlePublicParityPages({ store, req, res, pathname })) {
        return;
      }

      if (pathname === "/api/health" && req.method === "GET") {
        return sendJson(res, 200, {
          ok: true,
          service: "dark-chat-server",
          version: "2.1.0",
          storage: "json-files",
          publicBaseUrl: getPublicBaseUrl(),
          brevoConfigured: isBrevoConfigured(),
          brevoSenderEmail: getBrevoSenderEmail(),
          brevoSenderName: getBrevoSenderName(),
          livekitConfigured: isLiveKitConfigured(),
          livekitUrl: getLiveKitUrl(),
          aiConfigured: isGeminiConfigured(),
          aiProvider: "nodejs-gemini-proxy",
          mediaUploadsEnabled: true,
          e2eeImplemented: false,
          fcmPushEnabled: false,
          firebaseRemoved: true,
          hasAdmin: hasAnyAdmin(store),
          uptimeSec: Math.floor(process.uptime()),
          stats: store.stats(),
          serverTime: Date.now(),
        });
      }

      const authCtx = await authenticateRequest(store, req);

      // Real-time Server-Sent Events stream
      if (pathname === "/api/events" && req.method === "GET") {
        if (!authCtx) return sendJson(res, 401, { error: "يجب تسجيل الدخول للاشتراك في التحديثات اللحظية." });
        res.writeHead(200, {
          "Content-Type": "text/event-stream; charset=utf-8",
          "Cache-Control": "no-cache, no-transform",
          Connection: "keep-alive",
          "X-Accel-Buffering": "no",
        });
        res.write(`data: ${JSON.stringify({ topic: "connected", ts: Date.now() })}\n\n`);
        const client = {
          userId: authCtx.user.userId,
          isAdmin: isUserAdmin(authCtx.user),
          res,
        };
        sseClients.add(client);
        req.on("close", () => sseClients.delete(client));
        return;
      }

      if (pathname.startsWith("/api/media")) {
        return await handleMediaRoutes({
          store,
          req,
          res,
          pathname,
          sendJson,
          authCtx,
        });
      }

      if (pathname.startsWith("/api/auth/") || pathname === "/api/me") {
        const handled = await handleAuthRoutes({
          store,
          req,
          res,
          pathname,
          readJson,
          sendJson,
          authCtx,
        });
        if (handled !== false) return;
      }

      if (pathname.startsWith("/api/")) {
        const handledAi = await handleAiRoutes({
          store,
          req,
          res,
          pathname,
          readJson,
          sendJson,
          authCtx,
        });
        if (handledAi) return;
        const handledParity = await handleExtraParityRoutes({
          store,
          req,
          res,
          pathname,
          readJson,
          sendJson,
          authCtx,
        });
        if (handledParity) return;
        const handledExt = await handleGroupFeatureRoutes({
          store,
          req,
          res,
          pathname,
          readJson,
          sendJson,
          authCtx,
        });
        if (handledExt !== false) return;
        return await handleAppRoutes({
          store,
          req,
          res,
          pathname,
          readJson,
          sendJson,
          authCtx,
        });
      }

      return sendJson(res, 404, { error: "Not found" });
    } catch (err) {
      const status = err && Number.isInteger(err.status) ? err.status : 500;
      const message = status >= 500 ? "حدث خطأ داخلي في الخادم." : err.message;
      if (status >= 500) console.error("[server]", pathname, err);
      return sendJson(res, status, { error: message });
    }
  });

  return { server, store };
}

function getLanAddresses() {
  const result = [];
  const ifaces = os.networkInterfaces();
  for (const name of Object.keys(ifaces)) {
    for (const info of ifaces[name] || []) {
      if (info.family === "IPv4" && !info.internal) {
        result.push(info.address);
      }
    }
  }
  return result;
}

if (require.main === module) {
  const { server, store } = createDarkChatServer(DATA_DIR);
  seedEnvAdminIfConfigured(store)
    .catch((err) => console.error("[admin-seed]", err.message))
    .finally(() => {
      server.listen(PORT, HOST, async () => {
        console.log("========================================");
        console.log(" Digital Chat Server v2.2.0 is running!");
        console.log(` Data dir : ${DATA_DIR}`);
        console.log(` Local    : http://127.0.0.1:${PORT}`);
        for (const ip of getLanAddresses()) {
          console.log(` LAN      : http://${ip}:${PORT}`);
        }
        console.log(` Domain   : ${getPublicBaseUrl()}`);
        console.log(` Brevo    : ${isBrevoConfigured() ? `Active (${getBrevoSenderName()} <${getBrevoSenderEmail()}>)` : "Not configured (add BREVO_API_KEY & BREVO_SENDER_EMAIL in server/.env)"}`);
        console.log(` LiveKit  : ${isLiveKitConfigured() ? `Active (${getLiveKitUrl()})` : "Not configured (add LIVEKIT_URL/KEY/SECRET in server/.env)"}`);
        console.log(` GeminiAI : ${isGeminiConfigured() ? "Active (server-side proxy)" : "Not configured (add GEMINI_API_KEY in server/.env)"}`);
        try {
          const tunnelUrl = await startTunnel(PORT);
          if (tunnelUrl) console.log(` Tunnel   : ${tunnelUrl}`);
        } catch (err) {
          console.warn("[tunnel]", err && err.message ? err.message : err);
        }
        console.log("========================================");
      });
    });

  const shutdown = async () => {
    try {
      await stopTunnel();
    } catch {}
    server.close(() => process.exit(0));
    setTimeout(() => process.exit(0), 2000).unref();
  };
  process.on("SIGINT", shutdown);
  process.on("SIGTERM", shutdown);
}

module.exports = { createDarkChatServer };
