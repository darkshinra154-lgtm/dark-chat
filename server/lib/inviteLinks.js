"use strict";

const DEFAULT_PUBLIC_BASE_URL = "https://composure-hatchet-parasail.ngrok-free.dev";

function getPublicBaseUrl() {
  const configured = String(process.env.PUBLIC_BASE_URL || "").trim().replace(/\/+$/, "");
  if (configured) return configured;
  const domain = String(process.env.NGROK_DOMAIN || "").trim().replace(/^https?:\/\//i, "").replace(/\/+$/, "");
  if (domain) return `https://${domain}`;
  return DEFAULT_PUBLIC_BASE_URL;
}

function buildInviteUrl(targetType, rawCode) {
  const code = String(rawCode || "").trim().toUpperCase();
  if (!code) return "";
  const type = targetType === "community" ? "community" : "group";
  return `${getPublicBaseUrl()}/invite/${type}/${encodeURIComponent(code)}?s=cl&p=a&iam=2`;
}

function extractInviteCode(raw) {
  const input = String(raw || "").trim();
  if (!input) return "";
  // Full URL like https://.../invite/group/DC-XXXX?s=cl&p=a&iam=2 or darkchat://invite/group/DC-XXXX
  const urlMatch = input.match(/(?:\/invite\/(?:group|community)\/|\/join\/|invite\/(?:group|community)\/)([A-Za-z0-9_-]+)/i);
  if (urlMatch && urlMatch[1]) {
    return urlMatch[1].toUpperCase();
  }
  const codeParam = input.match(/[?&]code=([A-Za-z0-9_-]+)/i);
  if (codeParam && codeParam[1]) {
    return codeParam[1].toUpperCase();
  }
  return input.split("?")[0].split("#")[0].replace(/[^A-Za-z0-9_-]/g, "").toUpperCase();
}

function escapeHtml(value) {
  return String(value || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function renderInviteLandingHtml({ targetType, code, title, description, memberCount }) {
  const safeType = targetType === "community" ? "community" : "group";
  const safeCode = escapeHtml(String(code || "").toUpperCase());
  const safeTitle = escapeHtml(title || (safeType === "community" ? "مجتمع ديجيتال شات" : "مجموعة ديجيتال شات"));
  const safeDesc = escapeHtml(description || "انضم مباشرة عبر تطبيق ديجيتال شات.");
  const deepLink = `darkchat://invite/${safeType}/${encodeURIComponent(String(code || "").toUpperCase())}`;
  const fullUrl = escapeHtml(buildInviteUrl(safeType, code));
  const typeLabel = safeType === "community" ? "مجتمع ديجيتال شات" : "مجموعة ديجيتال شات";
  const countBadge = Number(memberCount) > 0 ? `<div class="meta">${Number(memberCount)} عضو</div>` : "";

  return `<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${safeTitle} — ديجيتال شات</title>
  <meta property="og:title" content="${safeTitle} — ديجيتال شات" />
  <meta property="og:description" content="${safeDesc}" />
  <meta property="og:type" content="website" />
  <style>
    :root { color-scheme: dark; }
    * { box-sizing: border-box; font-family: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif; }
    body {
      margin: 0; min-height: 100vh; display: flex; align-items: center; justify-content: center;
      background: radial-gradient(circle at top, #0E2F2A 0%, #0B141A 65%);
      color: #E9EDEF; padding: 20px;
    }
    .card {
      width: 100%; max-width: 420px; background: #162229; border: 1px solid #263942;
      border-radius: 28px; padding: 32px 24px; text-align: center;
      box-shadow: 0 24px 60px rgba(0,0,0,0.45);
    }
    .avatar {
      width: 84px; height: 84px; margin: 0 auto 18px; border-radius: 50%;
      background: linear-gradient(135deg, #00A884, #0B8068);
      display: flex; align-items: center; justify-content: center;
      font-size: 36px; font-weight: 800; color: #fff;
    }
    .badge {
      display: inline-block; padding: 5px 14px; border-radius: 999px;
      background: rgba(0,168,132,0.16); color: #25D366; font-size: 12px; font-weight: 700; margin-bottom: 10px;
    }
    h1 { margin: 0 0 8px; font-size: 24px; line-height: 1.3; }
    p { margin: 0 0 14px; color: #9FB1BC; font-size: 14px; line-height: 1.6; }
    .meta { color: #25D366; font-size: 13px; font-weight: 600; margin-bottom: 18px; }
    .btn {
      display: block; width: 100%; padding: 14px 20px; border-radius: 999px; border: 0;
      background: #00A884; color: #06211B; font-size: 16px; font-weight: 800;
      text-decoration: none; cursor: pointer; margin-bottom: 12px;
    }
    .btn-ghost {
      display: block; width: 100%; padding: 12px 18px; border-radius: 999px;
      border: 1px solid #2A3F4A; background: #101A20; color: #E9EDEF;
      font-size: 14px; font-weight: 600; cursor: pointer;
    }
    .code-box {
      margin-top: 18px; padding: 12px; border-radius: 16px; background: #0B141A;
      border: 1px dashed #2A3F4A; font-family: monospace; font-size: 13px; color: #8DD7C3;
      word-break: break-all; direction: ltr;
    }
  </style>
</head>
<body>
  <main class="card">
    <div class="avatar">د</div>
    <div class="badge">${typeLabel}</div>
    <h1>${safeTitle}</h1>
    <p>${safeDesc}</p>
    ${countBadge}
    <a class="btn" href="${deepLink}">انضم في ديجيتال شات</a>
    <button class="btn-ghost" type="button" onclick="copyInvite()">نسخ رابط الدعوة</button>
    <div class="code-box" id="inviteUrl">${fullUrl}</div>
    <p style="margin-top:12px;font-size:12px;">أو أدخل الرمز داخل التطبيق: <strong>${safeCode}</strong></p>
  </main>
  <script>
    function copyInvite() {
      const text = document.getElementById('inviteUrl').innerText;
      if (navigator.clipboard) navigator.clipboard.writeText(text);
      const btn = document.querySelector('.btn-ghost');
      btn.innerText = 'تم النسخ ✓';
      setTimeout(() => btn.innerText = 'نسخ رابط الدعوة', 1800);
    }
  </script>
</body>
</html>`;
}

module.exports = {
  DEFAULT_PUBLIC_BASE_URL,
  getPublicBaseUrl,
  buildInviteUrl,
  extractInviteCode,
  renderInviteLandingHtml,
};
