'use strict';

const express = require('express');
const passport = require('passport');
const crypto = require('crypto');
const {
  hashSecret,
  verifySecret,
  newId,
  newCode,
  normalizeEmail,
  isValidEmail,
  normalizeUsername,
  isValidUsername,
  normalizeOptionalPhone,
  sanitizeText,
  createRateLimiter
} = require('../lib/security');
const {
  issueSessionToken,
  getOwnerEmail,
  isGoogleStrategyConfigured,
  defaultPrivacy,
  checkAccountRestriction,
  requireAuth,
  sanitizeUser
} = require('../lib/passport');

function createAuthRouter({ store, realtime }) {
  const router = express.Router();
  const authLimiter = createRateLimiter({ windowMs: 60_000, max: 35 });

  // Bootstrap Owner account from OWNER_PASSWORD env if set
  ensureOwnerFromEnv(store);

  // Public auth capabilities for UI
  router.get('/auth/providers', (_req, res) => {
    const users = store.get('users');
    const ownerEmail = getOwnerEmail();
    const ownerExists = users.some((u) => !u.deleted && (u.role === 'owner' || normalizeEmail(u.email) === ownerEmail));
    res.json({
      local: true,
      google: isGoogleStrategyConfigured(),
      phoneOptional: true,
      ownerEmailHint: ownerEmail,
      ownerSetupRequired: !ownerExists
    });
  });

  // Register (Email + Password + Optional Phone + Username)
  router.post('/auth/register', authLimiter, (req, res) => {
    const displayName = sanitizeText(req.body?.displayName, 64);
    const email = normalizeEmail(req.body?.email);
    const password = String(req.body?.password || '');
    const usernameRaw = req.body?.username || (email ? email.split('@')[0] : '');
    const username = normalizeUsername(usernameRaw).replace(/[^a-z0-9_.]/g, '').slice(0, 24);
    const phone = normalizeOptionalPhone(req.body?.phone);

    if (!displayName || displayName.length < 2) {
      return res.status(400).json({ error: 'INVALID_NAME', message: 'أدخل اسم عرض لا يقل عن حرفين.' });
    }
    if (!isValidEmail(email)) {
      return res.status(400).json({ error: 'INVALID_EMAIL', message: 'أدخل بريدًا إلكترونيًا صحيحًا.' });
    }
    if (password.length < 6) {
      return res.status(400).json({ error: 'WEAK_PASSWORD', message: 'كلمة المرور يجب أن تكون 6 أحرف على الأقل.' });
    }
    if (phone === null) {
      return res.status(400).json({ error: 'INVALID_PHONE', message: 'صيغة رقم الهاتف الاختياري غير صحيحة.' });
    }
    const users = store.get('users');
    if (users.some((u) => !u.deleted && normalizeEmail(u.email) === email)) {
      return res.status(409).json({ error: 'EMAIL_TAKEN', message: 'هذا البريد مسجّل بالفعل، يمكنك تسجيل الدخول.' });
    }

    let finalUsername = isValidUsername(username) ? username : `user_${newCode(4).toLowerCase()}`;
    let suffix = 1;
    while (users.some((u) => !u.deleted && normalizeUsername(u.username) === finalUsername)) {
      suffix += 1;
      finalUsername = `${finalUsername.replace(/\d+$/, '')}${suffix}`.slice(0, 28);
    }

    const now = Date.now();
    const isOwner = email === getOwnerEmail();
    const user = {
      id: newId('usr'),
      displayName,
      username: finalUsername,
      email,
      emailVerified: false,
      phone: phone || '',
      passwordHash: hashSecret(password),
      googleId: '',
      avatarUrl: '',
      about: 'أهلًا! أستخدم ديجيتال شات.',
      role: isOwner ? 'owner' : 'user',
      status: 'active',
      banReason: '',
      banUntil: null,
      twoFactorEnabled: false,
      twoFactorPinHash: '',
      twoFactorHint: '',
      usernameKey: '',
      privacy: defaultPrivacy(),
      createdAt: now,
      updatedAt: now
    };
    users.push(user);
    store.save('users', users);

    const { token, session } = issueSessionToken(store, user, {
      deviceName: req.body?.deviceName,
      platform: req.body?.platform,
      ip: req.ip
    });

    store.addAudit({
      actorId: user.id,
      actorEmail: user.email,
      action: 'user_register',
      targetType: 'user',
      targetId: user.id,
      summary: `تسجيل حساب جديد: ${user.displayName}`
    });

    return res.status(201).json({
      token,
      sessionId: session.id,
      user: sanitizeUser(user, { includePrivate: true, realtime })
    });
  });

  // Login via Passport LocalStrategy (email / username / optional phone + password)
  router.post('/auth/login', authLimiter, (req, res, next) => {
    const identifier = sanitizeText(req.body?.identifier || req.body?.email || req.body?.username || req.body?.phone, 120);
    const password = String(req.body?.password || '');
    req.body.identifier = identifier;
    req.body.password = password;

    if (!identifier || !password) {
      return res.status(400).json({ error: 'MISSING_CREDENTIALS', message: 'أدخل البريد أو اسم المستخدم وكلمة المرور.' });
    }

    passport.authenticate('local', { session: false }, (err, user, info) => {
      if (err) return next(err);
      if (!user) {
        return res.status(401).json({
          error: 'INVALID_CREDENTIALS',
          message: info?.message || 'بيانات الدخول غير صحيحة.'
        });
      }

      // Check 2FA PIN if enabled
      if (user.twoFactorEnabled && user.twoFactorPinHash) {
        const pin = String(req.body?.twoFactorPin || '').trim();
        if (!pin) {
          return res.status(403).json({
            error: 'TWO_FACTOR_REQUIRED',
            hint: user.twoFactorHint || '',
            message: 'أدخل رمز التحقق بخطوتين (6 أرقام).'
          });
        }
        if (!verifySecret(pin, user.twoFactorPinHash)) {
          return res.status(401).json({
            error: 'INVALID_TWO_FACTOR_PIN',
            message: 'رمز التحقق بخطوتين غير صحيح.'
          });
        }
      }

      const { token, session } = issueSessionToken(store, user, {
        deviceName: req.body?.deviceName,
        platform: req.body?.platform,
        ip: req.ip
      });
      const restriction = checkAccountRestriction(user);
      // Issue restricted session token so user can view ban screen & submit appeal cleanly (WhatsApp style)
      return res.json({
        token,
        sessionId: session.id,
        restricted: Boolean(restriction),
        restriction,
        user: sanitizeUser(user, { includePrivate: true, realtime })
      });
    })(req, res, next);
  });

  // Passport Google OAuth 2.0 browser redirect
  router.get('/auth/google', (req, res, next) => {
    if (!isGoogleStrategyConfigured()) {
      return res.status(501).json({
        error: 'GOOGLE_AUTH_NOT_CONFIGURED',
        message: 'تسجيل الدخول بـ Google غير مفعّل بعد على الخادم. أضف GOOGLE_CLIENT_ID وGOOGLE_CLIENT_SECRET في server/.env.'
      });
    }
    const redirectUri = sanitizeText(req.query.redirect_uri || 'darkchat://auth/callback', 256);
    const state = Buffer.from(JSON.stringify({ redirectUri })).toString('base64url');
    return passport.authenticate('google', {
      scope: ['profile', 'email'],
      session: false,
      state
    })(req, res, next);
  });

  // Passport Google OAuth 2.0 callback
  router.get('/auth/google/callback', (req, res, next) => {
    if (!isGoogleStrategyConfigured()) {
      return res.status(501).send('Google OAuth is not configured on this server.');
    }
    passport.authenticate('google', { session: false }, (err, user) => {
      if (err || !user) {
        return res.redirect('darkchat://auth/callback?error=GOOGLE_AUTH_FAILED');
      }
      const { token } = issueSessionToken(store, user, { platform: 'google-oauth', ip: req.ip });
      let redirectUri = 'darkchat://auth/callback';
      try {
        const parsed = JSON.parse(Buffer.from(String(req.query.state || ''), 'base64url').toString('utf8'));
        if (parsed.redirectUri && (parsed.redirectUri.startsWith('darkchat://') || parsed.redirectUri.startsWith('https://'))) {
          redirectUri = parsed.redirectUri;
        }
      } catch {}
      const restriction = checkAccountRestriction(user);
      const sep = redirectUri.includes('?') ? '&' : '?';
      return res.redirect(`${redirectUri}${sep}token=${encodeURIComponent(token)}${restriction ? `&restricted=${encodeURIComponent(restriction.code)}` : ''}`);
    })(req, res, next);
  });

  // Verify Google ID Token from native Android client
  router.post('/auth/google/id-token', authLimiter, async (req, res) => {
    const idToken = String(req.body?.idToken || '').trim();
    if (!idToken) {
      return res.status(400).json({ error: 'MISSING_ID_TOKEN', message: 'رمز Google غير موجود.' });
    }
    if (!process.env.GOOGLE_CLIENT_ID) {
      return res.status(501).json({
        error: 'GOOGLE_AUTH_NOT_CONFIGURED',
        message: 'اضبط GOOGLE_CLIENT_ID في إعدادات الخادم لتفعيل التحقق من حساب Google.'
      });
    }
    try {
      const verifyResp = await fetch(`https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(idToken)}`);
      if (!verifyResp.ok) {
        return res.status(401).json({ error: 'INVALID_GOOGLE_TOKEN', message: 'فشل التحقق من رمز Google.' });
      }
      const info = await verifyResp.json();
      if (info.aud !== process.env.GOOGLE_CLIENT_ID || info.email_verified !== 'true') {
        return res.status(401).json({ error: 'INVALID_GOOGLE_AUDIENCE', message: 'حساب Google غير مطابق لإعدادات الخادم.' });
      }
      const email = normalizeEmail(info.email);
      const users = store.get('users');
      let user = users.find((u) => !u.deleted && (u.googleId === info.sub || normalizeEmail(u.email) === email));
      if (!user) {
        const base = normalizeUsername(email.split('@')[0]).replace(/[^a-z0-9_]/g, '') || 'user';
        let uname = base;
        let idx = 1;
        while (users.some((u) => normalizeUsername(u.username) === uname)) {
          idx += 1;
          uname = `${base}${idx}`;
        }
        user = {
          id: newId('usr'),
          displayName: sanitizeText(info.name || base, 64),
          username: uname,
          email,
          emailVerified: true,
          phone: '',
          passwordHash: hashSecret(crypto.randomBytes(24).toString('hex')),
          googleId: info.sub,
          avatarUrl: sanitizeText(info.picture || '', 512),
          about: 'أهلًا! أستخدم ديجيتال شات.',
          role: email === getOwnerEmail() ? 'owner' : 'user',
          status: 'active',
          banReason: '',
          banUntil: null,
          twoFactorEnabled: false,
          twoFactorPinHash: '',
          twoFactorHint: '',
          usernameKey: '',
          privacy: defaultPrivacy(),
          createdAt: Date.now(),
          updatedAt: Date.now()
        };
        users.push(user);
      } else {
        user.googleId = info.sub;
        user.emailVerified = true;
        if (!user.avatarUrl && info.picture) user.avatarUrl = sanitizeText(info.picture, 512);
        user.updatedAt = Date.now();
      }
      store.save('users', users);
      const { token, session } = issueSessionToken(store, user, {
        deviceName: req.body?.deviceName,
        platform: 'android-google',
        ip: req.ip
      });
      const restriction = checkAccountRestriction(user);
      return res.json({
        token,
        sessionId: session.id,
        restricted: Boolean(restriction),
        restriction,
        user: sanitizeUser(user, { includePrivate: true, realtime })
      });
    } catch {
      return res.status(502).json({ error: 'GOOGLE_VERIFY_FAILED', message: 'تعذر الاتصال بخدمة التحقق من Google حاليًا.' });
    }
  });

  // Owner Admin first-time setup (creates/claims owner account once if no owner exists yet)
  router.post('/owner/setup', authLimiter, (req, res) => {
    const email = normalizeEmail(req.body?.email || getOwnerEmail());
    const password = String(req.body?.password || '');
    const displayName = sanitizeText(req.body?.displayName || 'مالك المنصة', 64);

    if (email !== getOwnerEmail()) {
      return res.status(403).json({
        error: 'OWNER_EMAIL_MISMATCH',
        message: 'البريد المدخل غير مطابق لبريد المالك المصرّح به على الخادم.'
      });
    }
    if (password.length < 8) {
      return res.status(400).json({ error: 'WEAK_PASSWORD', message: 'كلمة مرور المالك يجب أن تكون 8 أحرف على الأقل.' });
    }
    const users = store.get('users');
    const existingOwner = users.find((u) => !u.deleted && (u.role === 'owner' || normalizeEmail(u.email) === email));
    if (existingOwner && existingOwner.passwordHash) {
      return res.status(409).json({
        error: 'OWNER_ALREADY_SETUP',
        message: 'حساب المالك مهيّأ بالفعل. استخدم تسجيل الدخول.'
      });
    }
    const now = Date.now();
    let owner = existingOwner;
    if (!owner) {
      owner = {
        id: newId('usr'),
        displayName,
        username: 'owner',
        email,
        emailVerified: true,
        phone: '',
        passwordHash: hashSecret(password),
        googleId: '',
        avatarUrl: '',
        about: 'مالك منصة ديجيتال شات',
        role: 'owner',
        status: 'active',
        banReason: '',
        banUntil: null,
        twoFactorEnabled: false,
        twoFactorPinHash: '',
        twoFactorHint: '',
        usernameKey: '',
        privacy: defaultPrivacy(),
        createdAt: now,
        updatedAt: now
      };
      users.push(owner);
    } else {
      owner.role = 'owner';
      owner.passwordHash = hashSecret(password);
      owner.status = 'active';
      owner.updatedAt = now;
    }
    store.save('users', users);
    const { token, session } = issueSessionToken(store, owner, { platform: 'owner-admin', deviceName: 'Owner Admin', ip: req.ip });
    store.addAudit({
      actorId: owner.id,
      actorEmail: owner.email,
      action: 'owner_setup',
      targetType: 'user',
      targetId: owner.id,
      summary: 'تم إعداد حساب المالك لأول مرة'
    });
    return res.status(201).json({ token, sessionId: session.id, user: sanitizeUser(owner, { includePrivate: true, realtime }) });
  });

  // Owner login (verifies OWNER role strictly)
  router.post('/owner/login', authLimiter, (req, res, next) => {
    const email = normalizeEmail(req.body?.email || req.body?.identifier);
    const password = String(req.body?.password || '');
    req.body.identifier = email;
    req.body.password = password;

    if (!email || !password) {
      return res.status(400).json({ error: 'MISSING_CREDENTIALS', message: 'أدخل بريد المالك وكلمة المرور.' });
    }
    passport.authenticate('local', { session: false }, (err, user) => {
      if (err) return next(err);
      if (!user) {
        return res.status(401).json({ error: 'INVALID_CREDENTIALS', message: 'بيانات الدخول غير صحيحة.' });
      }
      const isOwner = user.role === 'owner' || normalizeEmail(user.email) === getOwnerEmail();
      if (!isOwner) {
        return res.status(403).json({ error: 'OWNER_ONLY', message: 'هذا الحساب لا يملك صلاحية المالك.' });
      }
      if (user.role !== 'owner') {
        user.role = 'owner';
        store.save('users', store.get('users'));
      }
      const { token, session } = issueSessionToken(store, user, {
        deviceName: req.body?.deviceName || 'Owner Admin App',
        platform: 'owner-admin',
        ip: req.ip
      });
      return res.json({ token, sessionId: session.id, user: sanitizeUser(user, { includePrivate: true, realtime }) });
    })(req, res, next);
  });

  // Current profile (allowed when restricted so banned user can see exact status & submit appeal!)
  router.get('/auth/me', requireAuth(store, { allowRestricted: true }), (req, res) => {
    const appeals = store.get('appeals').filter((a) => a.userId === req.user.id);
    const latestAppeal = appeals.sort((a, b) => b.createdAt - a.createdAt)[0] || null;
    res.json({
      user: sanitizeUser(req.user, { includePrivate: true, realtime }),
      restricted: Boolean(req.restriction),
      restriction: req.restriction,
      latestAppeal,
      config: publicConfig(store.get('config'))
    });
  });

  // Submit ban/suspension appeal (WhatsApp style review request!)
  router.post('/appeals', requireAuth(store, { allowRestricted: true }), (req, res) => {
    const message = sanitizeText(req.body?.message, 1000);
    if (message.length < 5) {
      return res.status(400).json({ error: 'APPEAL_TOO_SHORT', message: 'اكتب توضيحًا مختصرًا لطلب المراجعة (5 أحرف على الأقل).' });
    }
    const appeals = store.get('appeals');
    const existingPending = appeals.find((a) => a.userId === req.user.id && a.status === 'pending');
    if (existingPending) {
      return res.status(409).json({
        error: 'APPEAL_ALREADY_PENDING',
        appeal: existingPending,
        message: 'لديك طلب مراجعة قيد الفحص بالفعل.'
      });
    }
    const appeal = {
      id: newId('apl'),
      userId: req.user.id,
      userEmail: req.user.email || '',
      userName: req.user.displayName || '',
      accountStatus: req.user.status || 'banned',
      banReason: req.user.banReason || '',
      message,
      status: 'pending',
      adminReply: '',
      createdAt: Date.now(),
      reviewedAt: null,
      reviewedBy: null
    };
    appeals.unshift(appeal);
    store.save('appeals', appeals);
    res.status(201).json({ appeal, message: 'تم استلام طلب المراجعة وسيتم فحصه قريبًا.' });
  });

  router.get('/appeals/mine', requireAuth(store, { allowRestricted: true }), (req, res) => {
    const appeals = store.get('appeals')
      .filter((a) => a.userId === req.user.id)
      .sort((a, b) => b.createdAt - a.createdAt);
    res.json({ appeals });
  });

  // Update profile (displayName, username, optional phone, about, avatarUrl, usernameKey)
  router.patch('/profile', requireAuth(store), (req, res) => {
    const users = store.get('users');
    const user = users.find((u) => u.id === req.user.id);
    if (!user) return res.status(404).json({ error: 'NOT_FOUND', message: 'الحساب غير موجود.' });

    if (req.body.displayName !== undefined) {
      const name = sanitizeText(req.body.displayName, 64);
      if (name.length >= 2) user.displayName = name;
    }
    if (req.body.about !== undefined) {
      user.about = sanitizeText(req.body.about, store.get('config').maxAboutLength || 139);
    }
    if (req.body.avatarUrl !== undefined) {
      user.avatarUrl = sanitizeText(req.body.avatarUrl, 512);
    }
    if (req.body.phone !== undefined) {
      const p = normalizeOptionalPhone(req.body.phone);
      if (p === null) {
        return res.status(400).json({ error: 'INVALID_PHONE', message: 'صيغة رقم الهاتف غير صحيحة.' });
      }
      user.phone = p;
    }
    if (req.body.username !== undefined) {
      const uname = normalizeUsername(req.body.username);
      if (!isValidUsername(uname)) {
        return res.status(400).json({ error: 'INVALID_USERNAME', message: 'اسم المستخدم يجب أن يكون 3-28 حرفًا إنجليزيًا أو رقمًا.' });
      }
      const conflict = users.some((u) => u.id !== user.id && !u.deleted && normalizeUsername(u.username) === uname);
      if (conflict) {
        return res.status(409).json({ error: 'USERNAME_TAKEN', message: 'اسم المستخدم مستخدم بالفعل.' });
      }
      user.username = uname;
    }
    if (req.body.usernameKey !== undefined) {
      user.usernameKey = sanitizeText(req.body.usernameKey, 16);
    }
    if (req.body.privacy && typeof req.body.privacy === 'object') {
      user.privacy = { ...defaultPrivacy(), ...(user.privacy || {}), ...req.body.privacy };
    }
    user.updatedAt = Date.now();
    store.save('users', users);
    res.json({ user: sanitizeUser(user, { includePrivate: true, realtime }) });
  });

  // Two-factor PIN setup/disable
  router.post('/auth/2fa', requireAuth(store), (req, res) => {
    const users = store.get('users');
    const user = users.find((u) => u.id === req.user.id);
    const enabled = Boolean(req.body?.enabled);
    if (!enabled) {
      user.twoFactorEnabled = false;
      user.twoFactorPinHash = '';
      user.twoFactorHint = '';
      store.save('users', users);
      return res.json({ twoFactorEnabled: false });
    }
    const pin = String(req.body?.pin || '').trim();
    if (!/^\d{6}$/.test(pin)) {
      return res.status(400).json({ error: 'INVALID_PIN', message: 'أدخل رمز PIN من 6 أرقام.' });
    }
    user.twoFactorEnabled = true;
    user.twoFactorPinHash = hashSecret(pin);
    user.twoFactorHint = sanitizeText(req.body?.hint, 64);
    store.save('users', users);
    res.json({ twoFactorEnabled: true, hint: user.twoFactorHint });
  });

  // Active sessions / Linked devices (max 4 linked devices)
  router.get('/auth/sessions', requireAuth(store), (req, res) => {
    const sessions = store.get('sessions')
      .filter((s) => s.userId === req.user.id && !s.revoked)
      .sort((a, b) => b.lastActiveAt - a.lastActiveAt)
      .map((s) => ({ ...s, current: req.authSession && s.id === req.authSession.id }));
    res.json({ sessions, maxLinkedDevices: store.get('config').maxLinkedDevices || 4 });
  });

  router.delete('/auth/sessions/:sessionId', requireAuth(store), (req, res) => {
    const sessions = store.get('sessions');
    const target = sessions.find((s) => s.id === req.params.sessionId && s.userId === req.user.id);
    if (!target) return res.status(404).json({ error: 'NOT_FOUND', message: 'الجلسة غير موجودة.' });
    target.revoked = true;
    store.save('sessions', sessions);
    res.json({ ok: true });
  });

  router.post('/auth/logout', requireAuth(store, { allowRestricted: true }), (req, res) => {
    if (req.authSession) {
      const sessions = store.get('sessions');
      const target = sessions.find((s) => s.id === req.authSession.id);
      if (target) target.revoked = true;
      store.save('sessions', sessions);
    }
    res.json({ ok: true });
  });

  router.post('/auth/logout-all', requireAuth(store, { allowRestricted: true }), (req, res) => {
    const sessions = store.get('sessions');
    for (const s of sessions) {
      if (s.userId === req.user.id) s.revoked = true;
    }
    store.save('sessions', sessions);
    realtime.disconnectUser(req.user.id, 'LOGGED_OUT_ALL');
    res.json({ ok: true });
  });

  // Request account info export
  router.get('/account/export', requireAuth(store), (req, res) => {
    const userChats = store.get('chats').filter((c) => c.memberIds.includes(req.user.id));
    res.json({
      exportedAt: Date.now(),
      account: sanitizeUser(req.user, { includePrivate: true, realtime }),
      chatsCount: userChats.length,
      messagesSentCount: store.get('messages').filter((m) => m.senderId === req.user.id).length,
      sessionsCount: store.get('sessions').filter((s) => s.userId === req.user.id && !s.revoked).length
    });
  });

  // Delete account
  router.delete('/account', requireAuth(store), (req, res) => {
    const users = store.get('users');
    const user = users.find((u) => u.id === req.user.id);
    if (user) {
      user.deleted = true;
      user.displayName = 'حساب محذوف';
      user.email = '';
      user.phone = '';
      user.avatarUrl = '';
      user.updatedAt = Date.now();
      store.save('users', users);
    }
    const sessions = store.get('sessions');
    for (const s of sessions) {
      if (s.userId === req.user.id) s.revoked = true;
    }
    store.save('sessions', sessions);
    realtime.disconnectUser(req.user.id, 'ACCOUNT_DELETED');
    res.json({ ok: true });
  });

  return router;
}

function ensureOwnerFromEnv(store) {
  const envPass = String(process.env.OWNER_PASSWORD || '').trim();
  const ownerEmail = getOwnerEmail();
  if (!envPass) return;
  const users = store.get('users');
  let owner = users.find((u) => !u.deleted && normalizeEmail(u.email) === ownerEmail);
  if (!owner) {
    owner = {
      id: newId('usr'),
      displayName: 'مالك ديجيتال شات',
      username: 'owner',
      email: ownerEmail,
      emailVerified: true,
      phone: '',
      passwordHash: hashSecret(envPass),
      googleId: '',
      avatarUrl: '',
      about: 'مالك منصة ديجيتال شات',
      role: 'owner',
      status: 'active',
      banReason: '',
      banUntil: null,
      twoFactorEnabled: false,
      twoFactorPinHash: '',
      twoFactorHint: '',
      usernameKey: '',
      privacy: defaultPrivacy(),
      createdAt: Date.now(),
      updatedAt: Date.now()
    };
    users.push(owner);
    store.save('users', users);
  }
}

function publicConfig(cfg) {
  return {
    appName: cfg.appName,
    maxGroupMembers: cfg.maxGroupMembers,
    maxCommunityMembers: cfg.maxCommunityMembers,
    maxCallParticipants: cfg.maxCallParticipants,
    maxBroadcastRecipients: cfg.maxBroadcastRecipients,
    maxLinkedDevices: cfg.maxLinkedDevices,
    maxPinnedChats: cfg.maxPinnedChats,
    maxPinnedMessages: cfg.maxPinnedMessages,
    maxForwardTargets: cfg.maxForwardTargets,
    editWindowMs: cfg.editWindowMs,
    deleteForEveryoneWindowMs: cfg.deleteForEveryoneWindowMs,
    aiEnabled: cfg.aiEnabled,
    callsEnabled: cfg.callsEnabled,
    phoneOptional: cfg.phoneOptional,
    maintenanceMode: cfg.maintenanceMode,
    maintenanceMessage: cfg.maintenanceMessage,
    announcementBanner: cfg.announcementBanner
  };
}

module.exports = { createAuthRouter, publicConfig };
