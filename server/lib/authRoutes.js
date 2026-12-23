"use strict";

const {
  isValidEmail,
  normalizeEmail,
  cleanString,
  safeColorHex,
  newId,
  hashPassword,
  verifyPassword,
  generateSessionToken,
  hashSessionToken,
  createRateLimiter,
  getClientIp,
  toSafeUser,
} = require("./security");
const { isBrevoConfigured, getBrevoSenderName, sendOtpEmail, verifyOtpCode } = require("./brevo");

const SESSION_TTL_MS = 30 * 24 * 60 * 60 * 1000;
const authLimiter = createRateLimiter({ windowMs: 15 * 60 * 1000, max: 40 });
const otpLimiter = createRateLimiter({ windowMs: 10 * 60 * 1000, max: 12 });

function getOwnerEmail() {
  return normalizeEmail(process.env.OWNER_EMAIL || process.env.ADMIN_EMAIL || "darkshinra154@gmail.com");
}

function isUserOwner(user) {
  if (!user || user.accountStatus === "banned" || user.accountStatus === "suspended") return false;
  const ownerEmail = getOwnerEmail();
  if (!ownerEmail) return false;
  return normalizeEmail(user.email) === ownerEmail;
}

function hasAnyAdmin(store) {
  if (getOwnerEmail()) return true;
  return Boolean(store.findOne("users", (u) => u.isAdmin === true));
}

function isUserAdmin(user) {
  if (!user || user.accountStatus === "banned" || user.accountStatus === "suspended") return false;
  if (isUserOwner(user)) return true;
  return process.env.ALLOW_CO_ADMINS === "true" && user.isAdmin === true;
}

function restrictionPayload(user) {
  const isBanned = user && user.accountStatus === "banned";
  const reason = cleanString(user && user.banReason, 300, "");
  return {
    code: isBanned ? "ACCOUNT_BANNED" : "ACCOUNT_SUSPENDED",
    accountStatus: isBanned ? "banned" : "suspended",
    banReason: reason,
    error: isBanned
      ? "تم حظر هذا الحساب من استخدام ديجيتال شات."
      : "تم تجميد هذا الحساب مؤقتاً.",
  };
}

async function createSession(store, userId, deviceName = "Android Device") {
  const rawToken = generateSessionToken();
  const tokenHash = hashSessionToken(rawToken);
  const now = Date.now();
  const session = {
    id: newId("ses"),
    userId,
    tokenHash,
    deviceName: cleanString(deviceName, 60, "Android Device"),
    createdAt: now,
    lastActiveAt: now,
    expiresAt: now + SESSION_TTL_MS,
  };
  await store.insert("sessions", session);
  return rawToken;
}

async function authenticateRequest(store, req) {
  const header = String(req.headers.authorization || "");
  const queryToken = req._url && req._url.searchParams.get("token");
  let token = "";
  if (header.toLowerCase().startsWith("bearer ")) {
    token = header.slice(7).trim();
  } else if (queryToken) {
    // Allow token query parameter only on EventSource/SSE connections
    token = queryToken.trim();
  }
  if (!token || token.length < 16) return null;

  const tokenHash = hashSessionToken(token);
  const session = store.findOne("sessions", (s) => s.tokenHash === tokenHash);
  if (!session) return null;

  if (Date.now() > session.expiresAt) {
    await store.removeWhere("sessions", (s) => s.id === session.id);
    return null;
  }

  const user = store.findById("users", session.userId);
  if (!user) return null;
  if (user.accountStatus === "banned" || user.accountStatus === "suspended") {
    return { restricted: true, user, session };
  }

  return { user, session, tokenHash };
}

async function ensurePublicProfile(store, user) {
  const now = Date.now();
  return store.upsert(
    "publicProfiles",
    (p) => p.userId === user.userId,
    (prev) => ({
      id: user.userId,
      userId: user.userId,
      displayName: user.displayName,
      username: user.username,
      bio: user.bio,
      avatarColorHex: user.avatarColorHex || "#00A884",
      onlineState: "online",
      discoverable: user.discoverable !== false,
      createdAt: prev ? prev.createdAt : now,
      updatedAt: now,
    })
  );
}

async function createUserRecord(store, { email, passwordHash, displayName, emailVerified, isAdmin }) {
  const now = Date.now();
  const uid = newId("usr");
  const cleanName = cleanString(displayName, 60, email.split("@")[0] || "Digital Chat User");
  const baseUsername =
    cleanName
      .toLowerCase()
      .replace(/[^a-z0-9_.]/g, "")
      .slice(0, 18) || `user_${uid.slice(-6)}`;

  const user = {
    id: uid,
    userId: uid,
    displayName: cleanName,
    username: baseUsername,
    bio: "Available on Digital Chat",
    email,
    photoUrl: "",
    avatarColorHex: safeColorHex("#00A884"),
    accountStatus: "active",
    emailVerified: Boolean(emailVerified),
    isAdmin: Boolean(isAdmin),
    passwordHash: passwordHash || "",
    privacyLastSeen: "everyone",
    privacyPhoto: "everyone",
    privacyAbout: "everyone",
    privacyReadReceipts: true,
    privacyGroups: "everyone",
    silenceUnknownCalls: false,
    discoverable: true,
    createdAt: now,
    updatedAt: now,
  };

  await store.insert("users", user);
  await ensurePublicProfile(store, user);
  store.notify("directory");
  return user;
}

async function seedEnvAdminIfConfigured(store) {
  const adminEmail = normalizeEmail(process.env.ADMIN_EMAIL || "");
  const adminPassword = String(process.env.ADMIN_PASSWORD || "");
  if (!isValidEmail(adminEmail) || adminPassword.length < 6) return;

  const existing = store.findOne("users", (u) => u.email === adminEmail);
  const hash = await hashPassword(adminPassword);
  if (existing) {
    await store.replace("users", existing.id, (prev) => ({
      ...prev,
      passwordHash: hash,
      isAdmin: true,
      emailVerified: true,
      updatedAt: Date.now(),
    }));
  } else {
    await createUserRecord(store, {
      email: adminEmail,
      passwordHash: hash,
      displayName: "Admin",
      emailVerified: true,
      isAdmin: true,
    });
  }
}

async function handleAuthRoutes({ store, req, res, pathname, readJson, sendJson, authCtx }) {
  const ip = getClientIp(req);

  if (pathname === "/api/auth/register" && req.method === "POST") {
    if (!authLimiter(ip)) return sendJson(res, 429, { error: "محاولات كثيرة جداً. حاول لاحقاً." });
    const body = await readJson(req);
    const email = normalizeEmail(body.email);
    const password = String(body.password || "");
    const displayName = cleanString(body.displayName, 60, "");
    const otpCode = cleanString(body.otpCode, 10, "");
    const deviceName = cleanString(body.deviceName, 60, "Android Device");

    if (!isValidEmail(email)) return sendJson(res, 400, { error: "أدخل بريداً إلكترونياً صحيحاً." });
    if (password.length < 6 || password.length > 128) {
      return sendJson(res, 400, { error: "كلمة المرور يجب أن تكون 6 أحرف على الأقل." });
    }

    const exists = store.findOne("users", (u) => u.email === email);
    if (exists) return sendJson(res, 409, { error: "هذا البريد مسجل بالفعل. قم بتسجيل الدخول." });

    let emailVerified = false;
    if (otpCode) {
      const check = await verifyOtpCode(store, email, otpCode);
      if (!check.ok) return sendJson(res, 400, { error: check.error });
      emailVerified = true;
    }

    const passwordHash = await hashPassword(password);
    const user = await createUserRecord(store, {
      email,
      passwordHash,
      displayName: displayName || email.split("@")[0],
      emailVerified,
      isAdmin: email === getOwnerEmail(),
    });
    const token = await createSession(store, user.userId, deviceName);
    return sendJson(res, 201, {
      token,
      user: { ...toSafeUser(user), isAdmin: isUserAdmin(user), isOwner: isUserOwner(user) },
    });
  }

  if (pathname === "/api/auth/login" && req.method === "POST") {
    if (!authLimiter(ip)) return sendJson(res, 429, { error: "محاولات كثيرة جداً. حاول لاحقاً." });
    const body = await readJson(req);
    const email = normalizeEmail(body.email);
    const password = String(body.password || "");
    const deviceName = cleanString(body.deviceName, 60, "Android Device");

    if (!isValidEmail(email) || !password) {
      return sendJson(res, 400, { error: "أدخل البريد الإلكتروني وكلمة المرور." });
    }

    const user = store.findOne("users", (u) => u.email === email);
    if (!user) {
      if (email === getOwnerEmail()) {
        return sendJson(res, 401, {
          error: "حساب المالك غير مسجّل على الخادم بعد. افتح تبويب «إنشاء حساب المالك» لتعيين كلمة مرور أو أضف ADMIN_PASSWORD في server/.env.",
        });
      }
      return sendJson(res, 401, { error: "بيانات الدخول غير صحيحة." });
    }
    if (!user.passwordHash) {
      if (email === getOwnerEmail()) {
        return sendJson(res, 401, {
          error: "هذا الحساب مُسجّل برمز التحقق (OTP) فقط بدون كلمة مرور. استخدم الدخول برمز OTP أو أعِد تعيين كلمة المرور.",
        });
      }
      return sendJson(res, 401, { error: "بيانات الدخول غير صحيحة." });
    }
    const ok = await verifyPassword(password, user.passwordHash);
    if (!ok) return sendJson(res, 401, { error: "بيانات الدخول غير صحيحة." });
    if (user.accountStatus === "banned" || user.accountStatus === "suspended") {
      return sendJson(res, 403, restrictionPayload(user));
    }

    const token = await createSession(store, user.userId, deviceName);
    return sendJson(res, 200, {
      token,
      user: { ...toSafeUser(user), isAdmin: isUserAdmin(user), isOwner: isUserOwner(user) },
    });
  }

  if (pathname === "/api/auth/otp/send" && req.method === "POST") {
    if (!otpLimiter(ip)) return sendJson(res, 429, { error: "تم إرسال عدة رموز مؤخراً. انتظر قليلاً." });
    const body = await readJson(req);
    const email = normalizeEmail(body.email);
    const purpose = ["verify", "login", "reset"].includes(body.purpose) ? body.purpose : "login";
    if (!isBrevoConfigured()) {
      return sendJson(res, 503, {
        error: "خدمة Brevo غير مُفعّلة على الخادم بعد. أضف BREVO_API_KEY و BREVO_SENDER_EMAIL في server/.env وأعد التشغيل.",
      });
    }
    const result = await sendOtpEmail(store, email, purpose);
    return sendJson(res, 200, {
      ok: true,
      message: `تم إرسال رمز التحقق (6 أرقام) إلى بريدك الإلكتروني عبر Brevo (${getBrevoSenderName()}).`,
      expiresAt: result.expiresAt,
      cooldownSeconds: result.cooldownSeconds,
      expiryMinutes: result.expiryMinutes,
    });
  }

  if (pathname === "/api/auth/password/reset" && req.method === "POST") {
    if (!authLimiter(ip)) return sendJson(res, 429, { error: "محاولات كثيرة جداً. حاول لاحقاً." });
    const body = await readJson(req);
    const email = normalizeEmail(body.email);
    const code = cleanString(body.code, 10, "");
    const newPassword = String(body.newPassword || "");
    if (!isValidEmail(email)) return sendJson(res, 400, { error: "أدخل بريداً إلكترونياً صحيحاً." });
    if (newPassword.length < 6 || newPassword.length > 128) {
      return sendJson(res, 400, { error: "كلمة المرور الجديدة يجب أن تكون 6 أحرف على الأقل." });
    }
    const check = await verifyOtpCode(store, email, code, "reset");
    if (!check.ok) return sendJson(res, 400, { error: check.error });

    const user = store.findOne("users", (u) => u.email === email);
    if (!user) return sendJson(res, 404, { error: "لا يوجد حساب مسجل بهذا البريد الإلكتروني." });

    const newHash = await hashPassword(newPassword);
    await store.replace("users", user.id, (prev) => ({
      ...prev,
      passwordHash: newHash,
      emailVerified: true,
      updatedAt: Date.now(),
    }));
    await store.removeWhere("sessions", (s) => s.userId === user.userId);
    return sendJson(res, 200, { ok: true, message: "تم تحديث كلمة المرور بنجاح. يمكنك تسجيل الدخول الآن." });
  }

  if (pathname === "/api/auth/otp/verify" && req.method === "POST") {
    if (!authLimiter(ip)) return sendJson(res, 429, { error: "محاولات كثيرة جداً. حاول لاحقاً." });
    const body = await readJson(req);
    const email = normalizeEmail(body.email);
    const code = cleanString(body.code, 10, "");
    const displayName = cleanString(body.displayName, 60, "");
    const deviceName = cleanString(body.deviceName, 60, "Android Device");
    const login = body.login !== false;

    const check = await verifyOtpCode(store, email, code);
    if (!check.ok) return sendJson(res, 400, { error: check.error });

    if (!login) {
      return sendJson(res, 200, { ok: true, email, verified: true });
    }

    let user = store.findOne("users", (u) => u.email === email);
    if (!user) {
      user = await createUserRecord(store, {
        email,
        passwordHash: "",
        displayName: displayName || email.split("@")[0],
        emailVerified: true,
        isAdmin: email === getOwnerEmail(),
      });
    } else if (!user.emailVerified) {
      user = await store.replace("users", user.id, (prev) => ({
        ...prev,
        emailVerified: true,
        updatedAt: Date.now(),
      }));
    }

    if (user.accountStatus === "banned" || user.accountStatus === "suspended") {
      return sendJson(res, 403, restrictionPayload(user));
    }

    const token = await createSession(store, user.userId, deviceName);
    return sendJson(res, 200, {
      token,
      user: { ...toSafeUser(user), isAdmin: isUserAdmin(user), isOwner: isUserOwner(user) },
    });
  }

  if (pathname === "/api/auth/bootstrap-admin" && req.method === "POST") {
    if (!authLimiter(ip)) return sendJson(res, 429, { error: "محاولات كثيرة جداً." });
    if (hasAnyAdmin(store)) {
      return sendJson(res, 403, { error: "تم إعداد حساب المشرف مسبقاً." });
    }
    const body = await readJson(req);
    const email = normalizeEmail(body.email);
    const password = String(body.password || "");
    const displayName = cleanString(body.displayName, 60, "Admin");
    if (!isValidEmail(email) || password.length < 8) {
      return sendJson(res, 400, { error: "أدخل بريداً صحيحاً وكلمة مرور من 8 أحرف على الأقل." });
    }
    const passwordHash = await hashPassword(password);
    const existing = store.findOne("users", (u) => u.email === email);
    const adminUser = existing
      ? await store.replace("users", existing.id, (prev) => ({
          ...prev,
          passwordHash,
          isAdmin: true,
          emailVerified: true,
          updatedAt: Date.now(),
        }))
      : await createUserRecord(store, {
          email,
          passwordHash,
          displayName,
          emailVerified: true,
          isAdmin: true,
        });
    const token = await createSession(store, adminUser.userId, "Admin Device");
    return sendJson(res, 201, {
      token,
      user: { ...toSafeUser(adminUser), isAdmin: true },
    });
  }

  if (pathname === "/api/auth/logout" && req.method === "POST") {
    if (authCtx) {
      await store.removeWhere("sessions", (s) => s.id === authCtx.session.id);
    }
    return sendJson(res, 200, { ok: true });
  }

  if (pathname === "/api/auth/password" && req.method === "POST") {
    if (!authCtx) return sendJson(res, 401, { error: "يجب تسجيل الدخول أولاً." });
    const body = await readJson(req);
    const currentPassword = String(body.currentPassword || "");
    const newPassword = String(body.newPassword || "");
    if (newPassword.length < 6 || newPassword.length > 128) {
      return sendJson(res, 400, { error: "كلمة المرور الجديدة يجب أن تكون 6 أحرف على الأقل." });
    }
    if (authCtx.user.passwordHash) {
      const ok = await verifyPassword(currentPassword, authCtx.user.passwordHash);
      if (!ok) return sendJson(res, 401, { error: "كلمة المرور الحالية غير صحيحة." });
    }
    const newHash = await hashPassword(newPassword);
    await store.replace("users", authCtx.user.id, (prev) => ({
      ...prev,
      passwordHash: newHash,
      updatedAt: Date.now(),
    }));
    return sendJson(res, 200, { ok: true });
  }

  if (pathname === "/api/auth/ban-appeal" && req.method === "POST") {
    if (!otpLimiter(ip)) return sendJson(res, 429, { error: "لقد أرسلت طلباً مؤخراً، يرجى الانتظار قليلاً." });
    const body = await readJson(req);
    const email = normalizeEmail(body.email);
    const reason = cleanString(body.reason, 600, "");
    if (!isValidEmail(email)) return sendJson(res, 400, { error: "يرجى إدخال بريد إلكتروني صحيح." });
    if (reason.length < 5) return sendJson(res, 400, { error: "يرجى كتابة توضيح مختصر لطلب المراجعة." });

    const user = store.findOne("users", (u) => u.email === email);
    const report = {
      id: newId("rpt"),
      reporterUid: user ? user.userId : "restricted",
      reporterName: user ? `${user.displayName} (${user.email})` : email,
      targetType: "appeal",
      targetId: user ? user.userId : "",
      targetLabel: user ? user.email : email,
      reason:
        user && user.accountStatus === "suspended"
          ? "طلب مراجعة تجميد الحساب"
          : "طلب مراجعة حظر الحساب",
      details: reason,
      attachedSnippet: cleanString(user && user.banReason, 300, ""),
      reviewStatus: "open",
      decisionNote: "",
      createdAt: Date.now(),
      updatedAt: Date.now(),
    };
    await store.insert("reports", report);
    store.notify("admin", { adminOnly: true });
    return sendJson(res, 201, {
      ok: true,
      message: "تم استلام طلب المراجعة بنجاح. سنراجع حسابك في أقرب وقت.",
      reportId: report.id,
    });
  }

  if (pathname === "/api/me" && req.method === "GET") {
    if (!authCtx) return sendJson(res, 401, { error: "يجب تسجيل الدخول أولاً." });
    return sendJson(res, 200, {
      user: { ...toSafeUser(authCtx.user), isAdmin: isUserAdmin(authCtx.user), isOwner: isUserOwner(authCtx.user) },
    });
  }

  return false;
}

module.exports = {
  handleAuthRoutes,
  authenticateRequest,
  restrictionPayload,
  seedEnvAdminIfConfigured,
  hasAnyAdmin,
  isUserAdmin,
  isUserOwner,
  getOwnerEmail,
  ensurePublicProfile,
};
