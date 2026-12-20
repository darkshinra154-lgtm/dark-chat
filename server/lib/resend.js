"use strict";

const crypto = require("crypto");
const { escapeHtml, hashOtpCode, isValidEmail, normalizeEmail, safeEqualHex } = require("./security");

const RESEND_ENDPOINT = "https://api.resend.com/emails";
const OTP_TTL_MS = 10 * 60 * 1000;
const MAX_OTP_ATTEMPTS = 5;

function getResendApiKey() {
  return String(process.env.RESEND_API_KEY || "").trim();
}

function getResendFromEmail() {
  const raw = String(process.env.RESEND_FROM_EMAIL || "").trim();
  return raw || "onboarding@resend.dev";
}

function isResendConfigured() {
  const key = getResendApiKey();
  return key.length > 8 && key !== "MY_RESEND_API_KEY";
}

async function sendViaResend({ to, subject, html, text }) {
  if (!isResendConfigured()) {
    const err = new Error(
      "خدمة Resend غير مُفعّلة على الخادم بعد. أضف RESEND_API_KEY في ملف server/.env ثم أعد تشغيل الخادم."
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

  const response = await fetch(RESEND_ENDPOINT, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${getResendApiKey()}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      from: getResendFromEmail(),
      to: [cleanTo],
      subject,
      html,
      text,
    }),
  });

  const bodyText = await response.text();
  if (!response.ok) {
    let detail = "";
    try {
      const parsed = JSON.parse(bodyText);
      detail = parsed.message || parsed.error || "";
    } catch {
      detail = bodyText.slice(0, 180);
    }
    const friendly =
      response.status === 401
        ? "مفتاح RESEND_API_KEY غير صالح أو منتهي الصلاحية على الخادم."
        : response.status === 403
          ? "Resend رفض الإرسال: مع onboarding@resend.dev يمكنك الإرسال فقط لبريد حسابك في Resend أو توثيق نطاق مخصص."
          : response.status === 429
            ? "تم تجاوز حد الإرسال المؤقت في Resend. حاول بعد قليل."
            : `تعذر إرسال البريد (${response.status}): ${detail}`;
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

  const num = crypto.randomInt(100000, 1000000);
  const code = String(num);
  const salt = crypto.randomBytes(16).toString("hex");
  const codeHash = hashOtpCode(code, salt);
  const expiresAt = Date.now() + OTP_TTL_MS;

  const subject =
    purpose === "login"
      ? "رمز الدخول إلى Dark Chat"
      : "رمز التحقق من البريد في Dark Chat";

  const html = `
    <div dir="rtl" style="font-family:Arial,sans-serif;background:#0d1418;color:#e9edef;padding:24px;border-radius:16px;max-width:480px;margin:auto;">
      <h2 style="color:#00a884;margin:0 0 12px;">Dark Chat</h2>
      <p style="margin:0 0 16px;font-size:15px;">استخدم رمز التحقق التالي لإكمال العملية. الرمز صالح لمدة 10 دقائق:</p>
      <div style="background:#182229;border:1px solid #2a3942;border-radius:12px;padding:16px;text-align:center;font-size:28px;font-weight:bold;letter-spacing:6px;color:#00a884;">
        ${escapeHtml(code)}
      </div>
      <p style="margin:16px 0 0;font-size:12px;color:#8696a0;">لا تشارك هذا الرمز مع أي شخص. إذا لم تطلب هذا الرمز، تجاهل الرسالة.</p>
    </div>
  `.trim();

  const text = `رمز التحقق الخاص بك في Dark Chat هو: ${code}\nصالح لمدة 10 دقائق. لا تشاركه مع أي شخص.`;

  await sendViaResend({ to: email, subject, html, text });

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
      attemptsLeft: MAX_OTP_ATTEMPTS,
      createdAt: Date.now(),
    })
  );

  return { expiresAt };
}

async function verifyOtpCode(store, rawEmail, rawCode) {
  const email = normalizeEmail(rawEmail);
  const code = String(rawCode || "").replace(/\D/g, "");
  if (!isValidEmail(email) || code.length !== 6) {
    return { ok: false, error: "أدخل بريداً صحيحاً ورمزاً مكوّناً من 6 أرقام." };
  }

  const record = store.findOne("otps", (item) => item.email === email);
  if (!record) {
    return { ok: false, error: "لا يوجد رمز تحقق نشط لهذا البريد. أرسل رمزاً جديداً." };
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
  const safeSender = escapeHtml(senderName || "مستخدم Dark Chat");
  const cleanCode = String(inviteCode || "").trim().slice(0, 32).toUpperCase();
  const codeBlock = cleanCode
    ? `<div style="margin:16px 0;background:#182229;border:1px solid #2a3942;border-radius:12px;padding:12px;text-align:center;font-size:20px;font-weight:bold;letter-spacing:2px;color:#00a884;">${escapeHtml(cleanCode)}</div>`
    : "";

  const html = `
    <div dir="rtl" style="font-family:Arial,sans-serif;background:#0d1418;color:#e9edef;padding:24px;border-radius:16px;max-width:480px;margin:auto;">
      <h2 style="color:#00a884;margin:0 0 12px;">دعوة إلى Dark Chat</h2>
      <p style="font-size:15px;">قام <strong>${safeSender}</strong> بدعوتك للانضمام إلى Dark Chat.</p>
      ${codeBlock}
      <p style="font-size:12px;color:#8696a0;">افتح تطبيق Dark Chat واستخدم رمز الدعوة للانضمام إلى المحادثة أو المجتمع.</p>
    </div>
  `.trim();

  const text = `${senderName || "مستخدم Dark Chat"} دعاك للانضمام إلى Dark Chat.${cleanCode ? ` رمز الدعوة: ${cleanCode}` : ""}`;
  return sendViaResend({
    to,
    subject: "دعوة للانضمام إلى Dark Chat",
    html,
    text,
  });
}

module.exports = {
  isResendConfigured,
  getResendFromEmail,
  sendOtpEmail,
  verifyOtpCode,
  sendInviteEmail,
};
