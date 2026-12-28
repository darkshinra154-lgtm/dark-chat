'use strict';

require('dotenv').config();
const express = require('express');
const cors = require('cors');
const path = require('path');
const passport = require('passport');

const { AtomicJsonStore } = require('./lib/store');
const { RealtimeHub } = require('./lib/realtime');
const { configurePassport, requireAuth, isGoogleStrategyConfigured } = require('./lib/passport');
const { seedStickerPacks } = require('./lib/stickers');
const { isAiConfigured } = require('./lib/ai');
const { isLiveKitConfigured } = require('./lib/livekit');
const { startBackgroundJobs } = require('./lib/scheduler');

const { createAuthRouter, publicConfig } = require('./routes/auth');
const { createSocialRouter } = require('./routes/social');
const { createHubRouter } = require('./routes/hub');
const { createAdminRouter } = require('./routes/admin');
const { createBusinessRouter } = require('./routes/business');

function createApp(options = {}) {
  const dataDir = options.dataDir || process.env.DATA_DIR || path.join(__dirname, 'data');
  const store = new AtomicJsonStore(dataDir);
  const realtime = new RealtimeHub();

  seedStickerPacks(store);
  configurePassport(store);

  const app = express();
  app.disable('x-powered-by');

  const allowedOrigins = (process.env.ALLOWED_ORIGINS || '*').split(',').map((s) => s.trim()).filter(Boolean);
  app.use(cors({
    origin: allowedOrigins.includes('*') ? true : allowedOrigins,
    credentials: true
  }));

  app.use(express.json({ limit: '30mb' }));
  app.use(passport.initialize());

  // Static sticker packs & uploaded media
  app.use('/stickers', express.static(store.stickersDir));
  app.use('/uploads', express.static(store.uploadsDir));

  // Health & Capability Discovery (clean JSON, zero stack leaks)
  app.get('/api/health', (_req, res) => {
    res.json({
      ok: true,
      name: 'Digital Chat Server',
      version: '3.1.0',
      auth: 'passport.js',
      database: 'json-atomic',
      googleAuth: isGoogleStrategyConfigured(),
      aiConfigured: isAiConfigured(),
      livekitConfigured: isLiveKitConfigured(),
      webrtcSignaling: true,
      callEngine: isLiveKitConfigured() ? 'webrtc_mesh+livekit' : 'webrtc_mesh',
      onlineUsers: realtime.onlineCount(),
      config: publicConfig(store.get('config'))
    });
  });

  // Real-time SSE Stream (requires valid JWT; allows restricted account to listen for restore/ban events)
  app.get('/api/stream', requireAuth(store, { allowRestricted: true }), (req, res) => {
    const unsubscribe = realtime.subscribe(req.user.id, res);
    req.on('close', unsubscribe);
  });

  // Mount API Routers
  const authRouter = createAuthRouter({ store, realtime });
  const socialRouter = createSocialRouter({ store, realtime });
  const hubRouter = createHubRouter({ store, realtime });
  const adminRouter = createAdminRouter({ store, realtime });
  const businessRouter = createBusinessRouter({ store });

  app.use('/api', authRouter);
  app.use('/api', socialRouter);
  app.use('/api', hubRouter);
  app.use('/api', businessRouter);
  app.use('/api', adminRouter);

  // Start background jobs (scheduled msgs, 24h status expiry, disappearing msgs, auto-unfreeze)
  const stopJobs = startBackgroundJobs({
    store,
    realtime,
    deliverScheduledMessage: socialRouter.deliverScheduled
  });

  // 404 handler (friendly Arabic JSON)
  app.use((_req, res) => {
    res.status(404).json({ error: 'NOT_FOUND', message: 'الخدمة المطلوبة غير متوفرة.' });
  });

  // Global error handler
  app.use((err, _req, res, _next) => {
    if (err && err.type === 'entity.parse.failed') {
      return res.status(400).json({ error: 'BAD_JSON', message: 'تنسيق الطلب غير صالح.' });
    }
    res.status(500).json({ error: 'SERVER_ERROR', message: 'حدث خطأ غير متوقع، حاول مجددًا.' });
  });

  return { app, store, realtime, stopJobs };
}

if (require.main === module) {
  const port = Number(process.env.PORT || 3000);
  const host = process.env.HOST || '0.0.0.0';
  const { app } = createApp();
  app.listen(port, host, () => {
    console.log(`Digital Chat v3.0 (Passport.js + JSON DB) listening on http://${host}:${port}`);
  });
}

module.exports = { createApp };
