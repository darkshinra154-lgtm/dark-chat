"use strict";

const crypto = require("crypto");
const { escapeHtml, hashOtpCode, isValidEmail, normalizeEmail, safeEqualHex } = require("./security");

const BREVO_ENDPOINT = "https://api.brevo.com/v3/smtp/email";

function getBrevoApiKey() {
  return String(process.env.BREVO_API_KEY || "").trim();
}

function getBrevoSenderEmail() {
  return String(process.env.BREVO_SENDER_EMAIL || "").trim();
}

function getBrevoSenderName() {
  const raw = String(process.env.BREVO_SENDER_NAME || "").trim();
  return raw || "Digital Chat";
}

function getOtpExpiryMinutes() {
  const n = Number(process.env.OTP_EXPIRY_MINUTES || 10);
  return Number.isFinite(n) && n >= 1 && n <= 60 ? Math.floor(n) : 10;
}

function getOtpMaxAttempts() {
  const n = Number(process.env.OTP_MAX_ATTEMPTS || 5);
  return Number.isFinite(n) && n >= 1 && n <= 15 ? Math.floor(n) : 5;
}

function getOtpCooldownSeconds() {
  const n = Number(process.env.OTP_RESEND_COOLDOWN_SECONDS || 60);
  return Number.isFinite(n) && n >= 0 && n <= 600 ? Math.floor(n) : 60;
}

function isBrevoConfigured() {
  const key = getBrevoApiKey();
  const sender = getBrevoSenderEmail();
  return key.length > 10 && !key.startsWith("MY_") && isValidEmail(sender);
}

async function sendViaBrevo({ to, subject, html, text }) {
  if (!isBrevoConfigured()) {
    const err = new Error(
      "خدمة Brevo غير مُفعّلة على الخادم بعد. أضف BREVO_API_KEY و BREVO_SENDER_EMAIL في ملف server/.env ثم أعد تشغيل الخادم."
    );
    err.status = 503;
    throw err;
  }

  const cleanTo = normalizeEmail(to);
  if (!isValidEmail(cleanTo)) {
    const err = new Error("البريد الإلكتروني غير صالح.");
    err.status = 400;
    throw err;
  }

  const response = await fetch(BREVO_ENDPOINT, {
    method: "POST",
    headers: {
      "api-key": getBrevoApiKey(),
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify({
      sender: {
        email: getBrevoSenderEmail(),
        name: getBrevoSenderName(),
      },
      to: [{ email: cleanTo }],
      subject,
      htmlContent: html,
      textContent: text,
    }),
  });

  const bodyText = await response.text();
  if (!response.ok) {
    let detail = "";
    try {
      const parsed = JSON.parse(bodyText);
      detail = parsed.message || parsed.code || "";
    } catch {
      detail = bodyText.slice(0, 180);
    }
    const friendly =
      response.status === 401
        ? "مفتاح BREVO_API_KEY غير صالح أو غير مصرح به على الخادم."
        : response.status === 400
          ? `رفض Brevo الطلب: تأكد من اعتماد بريد المرسل (${getBrevoSenderEmail()}) داخل لوحة Brevo. ${detail}`
          : response.status === 429
            ? "تم تجاوز حد الإرسال المؤقت في Brevo. حاول بعد قليل."
            : `تعذر إرسال البريد عبر Brevo (${response.status}): ${detail}`;
    const err = new Error(friendly);
    err.status = response.status >= 400 && response.status < 500 ? response.status : 502;
    throw err;
  }

  return true;
}

async function sendOtpEmail(store, rawEmail, purpose = "verify") {
  const email = normalizeEmail(rawEmail);
  if (!isValidEmail(email)) {
    const err = new Error("أدخل بريداً إلكترونياً صحيحاً.");
    err.status = 400;
    throw err;
  }

  const cooldownSec = getOtpCooldownSeconds();
  const existing = store.findOne("otps", (item) => item.email === email);
  if (existing && cooldownSec > 0 && existing.createdAt) {
    const elapsedSec = Math.floor((Date.now() - existing.createdAt) / 1000);
    if (elapsedSec < cooldownSec) {
      const waitSec = cooldownSec - elapsedSec;
      const err = new Error(`انتظر ${waitSec} ثانية قبل إعادة إرسال الرمز.`);
      err.status = 429;
      throw err;
    }
  }

  const expiryMinutes = getOtpExpiryMinutes();
  const maxAttempts = getOtpMaxAttempts();
  const code = String(crypto.randomInt(100000, 1000000));
  const salt = crypto.randomBytes(16).toString("hex");
  const codeHash = hashOtpCode(code, salt);
  const expiresAt = Date.now() + expiryMinutes * 60 * 1000;
  const brand = getBrevoSenderName();

  const subject =
    purpose === "reset"
      ? `رمز استعادة كلمة المرور في ${brand}`
      : purpose === "login"
        ? `رمز الدخول إلى ${brand}`
        : `رمز التحقق من البريد في ${brand}`;

  const intro =
    purpose === "reset"
      ? `استخدم رمز التحقق التالي لإعادة تعيين كلمة المرور. الرمز صالح لمدة ${expiryMinutes} دقائق:`
      : `استخدم رمز التحقق التالي لإكمال العملية. الرمز صالح لمدة ${expiryMinutes} دقائق:`;

  const html = `
    <div dir="rtl" style="font-family:Arial,sans-serif;background:#0b141a;color:#e9edef;padding:24px;border-radius:16px;max-width:480px;margin:auto;border:1px solid #222e35;">
      <h2 style="color:#00a884;margin:0 0 12px;">${escapeHtml(brand)}</h2>
      <p style="margin:0 0 16px;font-size:15px;line-height:1.6;">${escapeHtml(intro)}</p>
      <div style="background:#202c33;border:1px solid #2a3942;border-radius:12px;padding:16px;text-align:center;font-size:30px;font-weight:bold;letter-spacing:8px;color:#25d366;">
        ${escapeHtml(code)}
      </div>
      <p style="margin:16px 0 0;font-size:12px;color:#8696a0;">لا تشارك هذا الرمز مع أي شخص. إذا لم تطلب هذا الرمز، تجاهل الرسالة.</p>
    </div>
  `.trim();

  const text = `${intro}\n\n${code}\n\nلا تشارك هذا الرمز مع أي شخص.`;

  await sendViaBrevo({ to: email, subject, html, text });

  await store.upsert(
    "otps",
    (item) => item.email === email,
    () => ({
      id: `otp_${email}`,
      email,
      salt,
      codeHash,
      purpose,
      expiresAt,
      attemptsLeft: maxAttempts,
      createdAt: Date.now(),
    })
  );

  return { expiresAt, cooldownSeconds: cooldownSec, expiryMinutes };
}

async function verifyOtpCode(store, rawEmail, rawCode, expectedPurpose = null) {
  const email = normalizeEmail(rawEmail);
  const code = String(rawCode || "").replace(/\D/g, "");
  if (!isValidEmail(email) || code.length !== 6) {
    return { ok: false, error: "أدخل بريداً صحيحاً ورمزاً مكوّناً من 6 أرقام." };
  }

  const record = store.findOne("otps", (item) => item.email === email);
  if (!record) {
    return { ok: false, error: "لا يوجد رمز تحقق نشط لهذا البريد. أرسل رمزاً جديداً." };
  }

  if (expectedPurpose && record.purpose && record.purpose !== expectedPurpose) {
    return { ok: false, error: "هذا الرمز مخصص لعملية أخرى. اطلب رمزاً جديداً." };
  }

  if (Date.now() > record.expiresAt) {
    await store.removeWhere("otps", (item) => item.email === email);
    return { ok: false, error: "انتهت صلاحية الرمز. أرسل رمزاً جديداً." };
  }

  if (record.attemptsLeft <= 0) {
    await store.removeWhere("otps", (item) => item.email === email);
    return { ok: false, error: "تم استنفاد المحاولات. أرسل رمزاً جديداً." };
  }

  const candidateHash = hashOtpCode(code, record.salt);
  if (!safeEqualHex(candidateHash, record.codeHash)) {
    const left = record.attemptsLeft - 1;
    if (left <= 0) {
      await store.removeWhere("otps", (item) => item.email === email);
      return { ok: false, error: "رمز غير صحيح وتم استنفاد المحاولات." };
    }
    await store.replace("otps", record.id, (prev) => ({ ...prev, attemptsLeft: left }));
    return { ok: false, error: `رمز غير صحيح. المحاولات المتبقية: ${left}.` };
  }

  await store.removeWhere("otps", (item) => item.email === email);
  return { ok: true, email };
}

async function sendInviteEmail({ to, senderName, inviteCode }) {
  const brand = getBrevoSenderName();
  const safeSender = escapeHtml(senderName || `مستخدم ${brand}`);
  const cleanCode = String(inviteCode || "").trim().slice(0, 32).toUpperCase();
  const codeBlock = cleanCode
    ? `<div style="margin:16px 0;background:#202c33;border:1px solid #2a3942;border-radius:12px;padding:12px;text-align:center;font-size:20px;font-weight:bold;letter-spacing:2px;color:#25d366;">${escapeHtml(cleanCode)}</div>`
    : "";

  const html = `
    <div dir="rtl" style="font-family:Arial,sans-serif;background:#0b141a;color:#e9edef;padding:24px;border-radius:16px;max-width:480px;margin:auto;border:1px solid #222e35;">
      <h2 style="color:#00a884;margin:0 0 12px;">دعوة إلى ${escapeHtml(brand)}</h2>
      <p style="font-size:15px;">قام <strong>${safeSender}</strong> بدعوتك للانضمام إلى ${escapeHtml(brand)}.</p>
      ${codeBlock}
      <p style="font-size:12px;color:#8696a0;">افتح التطبيق واستخدم رمز الدعوة للانضمام إلى المحادثة أو المجتمع.</p>
    </div>
  `.trim();

  const text = `${senderName || `مستخدم ${brand}`} دعاك للانضمام إلى ${brand}.${cleanCode ? ` رمز الدعوة: ${cleanCode}` : ""}`;
  return sendViaBrevo({
    to,
    subject: `دعوة للانضمام إلى ${brand}`,
    html,
    text,
  });
}

module.exports = {
  isBrevoConfigured,
  getBrevoSenderEmail,
  getBrevoSenderName,
  getOtpExpiryMinutes,
  getOtpMaxAttempts,
  getOtpCooldownSeconds,
  sendOtpEmail,
  verifyOtpCode,
  sendInviteEmail,
};
