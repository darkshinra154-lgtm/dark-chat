"use strict";

const { escapeHtml } = require("./security");
const { isBrevoConfigured, getBrevoSenderEmail, getBrevoSenderName } = require("./brevo");
const { isLiveKitConfigured, getLiveKitUrl } = require("./livekit");

function renderDashboardHtml({ port, stats, uptimeSec, hasAdmin }) {
  const rows = Object.entries(stats)
    .map(
      ([name, count]) =>
        `<div class="stat"><div class="num">${Number(count)}</div><div class="label">${escapeHtml(name)}</div></div>`
    )
    .join("");

  const brevoBadge = isBrevoConfigured()
    ? `<span class="badge ok">Brevo Active (${escapeHtml(getBrevoSenderName())} &lt;${escapeHtml(getBrevoSenderEmail())}&gt;)</span>`
    : `<span class="badge warn">Brevo Not Configured (set BREVO_API_KEY &amp; BREVO_SENDER_EMAIL in server/.env)</span>`;

  const livekitBadge = isLiveKitConfigured()
    ? `<span class="badge ok">LiveKit Ready (${escapeHtml(getLiveKitUrl())})</span>`
    : `<span class="badge warn">LiveKit Optional (set LIVEKIT_URL / KEY / SECRET in server/.env)</span>`;

  const adminBadge = hasAdmin
    ? `<span class="badge ok">Admin Claimed</span>`
    : `<span class="badge warn">No Admin Yet (claim via /api/auth/bootstrap-admin)</span>`;

  return `<!doctype html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>Dark Chat Server</title>
  <style>
    body{font-family:system-ui,-apple-system,sans-serif;background:#0b141a;color:#e9edef;margin:0;padding:24px;}
    .wrap{max-width:820px;margin:0 auto;}
    .card{background:#111b21;border:1px solid #222e35;border-radius:16px;padding:20px;margin-bottom:16px;}
    h1{margin:0 0 8px;color:#00a884;font-size:26px;}
    p{margin:6px 0;color:#aebac1;line-height:1.5;}
    .badges{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px;}
    .badge{font-size:12px;padding:5px 10px;border-radius:999px;font-weight:600;}
    .ok{background:#0b3f36;color:#25d366;}
    .warn{background:#3b2f0b;color:#f5b942;}
    .grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(140px,1fr));gap:10px;margin-top:12px;}
    .stat{background:#182229;border:1px solid #2a3942;border-radius:12px;padding:12px;text-align:center;}
    .num{font-size:22px;font-weight:700;color:#00a884;}
    .label{font-size:12px;color:#8696a0;margin-top:4px;font-family:monospace;}
    code{background:#182229;padding:2px 6px;border-radius:6px;font-family:monospace;color:#25d366;direction:ltr;display:inline-block;}
    ul{margin:8px 0 0;padding:0 18px;color:#aebac1;line-height:1.9;direction:ltr;text-align:left;font-family:monospace;font-size:13px;}
  </style>
</head>
<body>
  <div class="wrap">
    <div class="card">
      <h1>Dark Chat Node.js Server</h1>
      <p>خادم محلي جاهز للعمل على Termux أو السحابة بقاعدة بيانات ملفات JSON وتحديثات لحظية عبر SSE.</p>
      <div class="badges">
        <span class="badge ok">Online • Port ${Number(port)} • Uptime ${Number(uptimeSec)}s</span>
        ${brevoBadge}
        ${livekitBadge}
        ${adminBadge}
      </div>
    </div>

    <div class="card">
      <p><strong>إحصاءات ملفات JSON (عدد السجلات فقط — بدون بيانات شخصية):</strong></p>
      <div class="grid">${rows}</div>
    </div>

    <div class="card">
      <p><strong>أهم نقاط الاتصال (API Endpoints):</strong></p>
      <ul>
        <li>GET /api/health</li>
        <li>POST /api/auth/register | /api/auth/login | /api/auth/logout</li>
        <li>POST /api/auth/otp/send | /api/auth/otp/verify | /api/auth/password/reset</li>
        <li>POST /api/livekit-token (LiveKit HS256 JWT token signing)</li>
        <li>GET /api/events (Real-time SSE stream)</li>
        <li>GET/POST /api/conversations &amp; /api/conversations/:id/messages</li>
        <li>GET/POST /api/communities | /api/channels | /api/statuses | /api/calls</li>
        <li>GET/POST /api/reports | /api/admin/*</li>
      </ul>
      <p style="margin-top:12px;">اربط تطبيق Dark Chat على نفس الهاتف عبر: <code>http://127.0.0.1:${Number(port)}</code></p>
    </div>
  </div>
</body>
</html>`;
}

module.exports = { renderDashboardHtml };
