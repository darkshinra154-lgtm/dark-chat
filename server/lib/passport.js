'use strict';

const passport = require('passport');
const { Strategy: LocalStrategy } = require('passport-local');
const { Strategy: JwtStrategy, ExtractJwt } = require('passport-jwt');
const { Strategy: GoogleStrategy } = require('passport-google-oauth20');
const jwt = require('jsonwebtoken');
const crypto = require('crypto');
const {
  verifySecret,
  normalizeEmail,
  normalizeUsername,
  normalizeOptionalPhone,
  newId,
  hashSecret
} = require('./security');

const RUNTIME_JWT_SECRET = process.env.JWT_SECRET || crypto.randomBytes(32).toString('hex');

function getJwtSecret() {
  return process.env.JWT_SECRET || RUNTIME_JWT_SECRET;
}

function getOwnerEmail() {
  return normalizeEmail(process.env.OWNER_EMAIL || 'darkshinra154@gmail.com');
}

function isGoogleStrategyConfigured() {
  return Boolean(
    process.env.GOOGLE_CLIENT_ID &&
    process.env.GOOGLE_CLIENT_SECRET
  );
}

function issueSessionToken(store, user, deviceMeta = {}) {
  const sessions = store.get('sessions');
  const sessionId = newId('ses');
  const expiresIn = process.env.JWT_EXPIRES_IN || '30d';
  const payload = {
    sub: user.id,
    sid: sessionId,
    role: user.role || 'user',
    email: user.email || ''
  };
  const token = jwt.sign(payload, getJwtSecret(), { expiresIn });
  const now = Date.now();
  const session = {
    id: sessionId,
    userId: user.id,
    deviceName: String(deviceMeta.deviceName || 'Android').slice(0, 80),
    platform: String(deviceMeta.platform || 'android').slice(0, 32),
    ip: String(deviceMeta.ip || '').slice(0, 64),
    revoked: false,
    createdAt: now,
    lastActiveAt: now
  };
  sessions.push(session);
  // Prune old revoked sessions to keep JSON lean
  const trimmed = sessions.filter((s) => !s.revoked || now - s.lastActiveAt < 7 * 86400_000);
  store.save('sessions', trimmed);
  return { token, session };
}

function configurePassport(store) {
  // 1) Local Strategy (Email OR Username OR Optional Phone + Password)
  passport.use(
    'local',
    new LocalStrategy(
      {
        usernameField: 'identifier',
        passwordField: 'password',
        session: false,
        passReqToCallback: false
      },
      (identifierRaw, password, done) => {
        try {
          const raw = String(identifierRaw || '').trim();
          const email = normalizeEmail(raw);
          const uname = normalizeUsername(raw);
          const phone = normalizeOptionalPhone(raw);
          const users = store.get('users');
          const user = users.find((u) => {
            if (u.deleted) return false;
            if (email && u.email && normalizeEmail(u.email) === email) return true;
            if (uname && u.username && normalizeUsername(u.username) === uname) return true;
            if (phone && u.phone && u.phone === phone) return true;
            return false;
          });
          if (!user || !user.passwordHash || !verifySecret(password, user.passwordHash)) {
            return done(null, false, { message: 'بيانات الدخول غير صحيحة.' });
          }
          return done(null, user);
        } catch (err) {
          return done(err);
        }
      }
    )
  );

  // 2) JWT Strategy (Bearer Token + Active Session Validation inside sessions.json)
  passport.use(
    'jwt',
    new JwtStrategy(
      {
        jwtFromRequest: ExtractJwt.fromAuthHeaderAsBearerToken(),
        secretOrKey: getJwtSecret(),
        passReqToCallback: false
      },
      (payload, done) => {
        try {
          if (!payload || !payload.sub || !payload.sid) {
            return done(null, false, { code: 'INVALID_TOKEN' });
          }
          const sessions = store.get('sessions');
          const session = sessions.find((s) => s.id === payload.sid && s.userId === payload.sub);
          if (!session || session.revoked) {
            return done(null, false, { code: 'SESSION_REVOKED' });
          }
          const users = store.get('users');
          const user = users.find((u) => u.id === payload.sub && !u.deleted);
          if (!user) {
            return done(null, false, { code: 'USER_NOT_FOUND' });
          }
          session.lastActiveAt = Date.now();
          return done(null, user, { session });
        } catch (err) {
          return done(err, false);
        }
      }
    )
  );

  // 3) Google OAuth 2.0 Strategy (active whenever GOOGLE_CLIENT_ID & SECRET are configured)
  if (isGoogleStrategyConfigured()) {
    const callbackURL = process.env.GOOGLE_CALLBACK_URL ||
      `${(process.env.PUBLIC_BASE_URL || 'http://localhost:3000').replace(/\/$/, '')}/api/auth/google/callback`;
    passport.use(
      'google',
      new GoogleStrategy(
        {
          clientID: process.env.GOOGLE_CLIENT_ID,
          clientSecret: process.env.GOOGLE_CLIENT_SECRET,
          callbackURL,
          passReqToCallback: false
        },
        (_accessToken, _refreshToken, profile, done) => {
          try {
            const email = normalizeEmail(profile.emails?.[0]?.value || '');
            if (!email) {
              return done(null, false, { message: 'لم يوفّر حساب Google بريدًا إلكترونيًا.' });
            }
            const users = store.get('users');
            let user = users.find((u) => !u.deleted && (u.googleId === profile.id || normalizeEmail(u.email) === email));
            if (user) {
              if (!user.googleId) user.googleId = profile.id;
              if (!user.avatarUrl && profile.photos?.[0]?.value) user.avatarUrl = profile.photos[0].value;
              user.emailVerified = true;
              user.updatedAt = Date.now();
              store.save('users', users);
            } else {
              const baseName = normalizeUsername(email.split('@')[0]).replace(/[^a-z0-9_]/g, '') || 'user';
              let username = baseName;
              let idx = 1;
              while (users.some((u) => normalizeUsername(u.username) === username)) {
                idx += 1;
                username = `${baseName}${idx}`;
              }
              user = {
                id: newId('usr'),
                displayName: profile.displayName || baseName,
                username,
                email,
                emailVerified: true,
                phone: '',
                passwordHash: hashSecret(crypto.randomBytes(24).toString('hex')),
                googleId: profile.id,
                avatarUrl: profile.photos?.[0]?.value || '',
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
              store.save('users', users);
            }
            return done(null, user);
          } catch (err) {
            return done(err);
          }
        }
      )
    );
  }

  return passport;
}

function defaultPrivacy() {
  return {
    lastSeen: 'everyone',
    profilePhoto: 'everyone',
    about: 'everyone',
    status: 'everyone',
    readReceipts: true,
    groupsAdd: 'everyone',
    allowCalls: 'everyone',
    blockUnknown: false,
    scamAlert: true,
    linkPreviews: true
  };
}

function checkAccountRestriction(user) {
  if (!user) return null;
  if (user.status === 'banned') {
    return {
      code: 'ACCOUNT_BANNED',
      status: 'banned',
      reason: user.banReason || 'تم حظر هذا الحساب لمخالفته سياسات الاستخدام.',
      until: user.banUntil || null
    };
  }
  if (user.status === 'suspended' || user.status === 'frozen') {
    if (user.banUntil && Date.now() > user.banUntil) {
      return null; // expired suspension
    }
    return {
      code: 'ACCOUNT_SUSPENDED',
      status: user.status,
      reason: user.banReason || 'تم تجميد هذا الحساب مؤقتًا للمراجعة.',
      until: user.banUntil || null
    };
  }
  return null;
}

function requireAuth(store, { allowRestricted = false } = {}) {
  return (req, res, next) => {
    passport.authenticate('jwt', { session: false }, (err, user, info) => {
      if (err) {
        return res.status(500).json({ error: 'AUTH_ERROR', message: 'حدث خطأ أثناء التحقق من الجلسة.' });
      }
      if (!user) {
        return res.status(401).json({
          error: info?.code || 'UNAUTHORIZED',
          message: 'يرجى تسجيل الدخول مجددًا للمتابعة.'
        });
      }
      // Auto-lift expired temporary suspension
      if ((user.status === 'suspended' || user.status === 'frozen') && user.banUntil && Date.now() > user.banUntil) {
        user.status = 'active';
        user.banReason = '';
        user.banUntil = null;
        store.save('users', store.get('users'));
      }
      const restriction = checkAccountRestriction(user);
      if (restriction && !allowRestricted) {
        return res.status(403).json({
          error: restriction.code,
          restriction,
          message: restriction.reason
        });
      }
      req.user = user;
      req.authSession = info?.session || null;
      req.restriction = restriction;
      next();
    })(req, res, next);
  };
}

function requireOwner(store) {
  const auth = requireAuth(store, { allowRestricted: false });
  return (req, res, next) => {
    auth(req, res, () => {
      const isOwner = req.user.role === 'owner' || normalizeEmail(req.user.email) === getOwnerEmail();
      if (!isOwner) {
        return res.status(403).json({
          error: 'OWNER_ONLY',
          message: 'هذه الصلاحية مخصّصة لمالك المنصة فقط.'
        });
      }
      next();
    });
  };
}

function sanitizeUser(user, { includePrivate = false, realtime = null } = {}) {
  if (!user) return null;
  const base = {
    id: user.id,
    displayName: user.displayName || user.username || 'مستخدم',
    username: user.username || '',
    avatarUrl: user.avatarUrl || '',
    about: user.about || '',
    role: user.role || 'user',
    status: user.status || 'active',
    isOnline: realtime ? realtime.isOnline(user.id) : false,
    lastSeen: realtime ? realtime.getLastSeen(user.id) : (user.updatedAt || null),
    createdAt: user.createdAt || 0
  };
  if (includePrivate) {
    return {
      ...base,
      email: user.email || '',
      emailVerified: Boolean(user.emailVerified),
      phone: user.phone || '',
      hasGoogleLinked: Boolean(user.googleId),
      twoFactorEnabled: Boolean(user.twoFactorEnabled),
      twoFactorHint: user.twoFactorHint || '',
      usernameKey: user.usernameKey || '',
      privacy: { ...defaultPrivacy(), ...(user.privacy || {}) },
      banReason: user.banReason || '',
      banUntil: user.banUntil || null
    };
  }
  return base;
}

module.exports = {
  configurePassport,
  issueSessionToken,
  getJwtSecret,
  getOwnerEmail,
  isGoogleStrategyConfigured,
  defaultPrivacy,
  checkAccountRestriction,
  requireAuth,
  requireOwner,
  sanitizeUser
};
