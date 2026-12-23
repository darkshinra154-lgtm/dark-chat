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
    ? `<span class="badge ok">البريد مفعّل (${escapeHtml(getBrevoSenderName())} &lt;${escapeHtml(getBrevoSenderEmail())}&gt;)</span>`
    : `<span class="badge warn">البريد غير مضبوط</span>`;

  const livekitBadge = isLiveKitConfigured()
    ? `<span class="badge ok">المكالمات جاهزة (${escapeHtml(getLiveKitUrl())})</span>`
    : `<span class="badge warn">المكالمات اختيارية</span>`;

  const adminBadge = hasAdmin
    ? `<span class="badge ok">حساب المالك مهيأ</span>`
    : `<span class="badge warn">بانتظار تسجيل المالك</span>`;

  return `<!doctype html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>ديجيتال شات — حالة الخدمة</title>
  <style>
    body{font-family:system-ui,-apple-system,sans-serif;background:#0b141a;color:#e9edef;margin:0;padding:24px;}
    .wrap{max-width:820px;margin:0 auto;}
    .card{background:#111b21;border:1px solid #222e35;border-radius:18px;padding:22px;margin-bottom:16px;}
    h1{margin:0 0 8px;color:#00a884;font-size:26px;}
    p{margin:6px 0;color:#aebac1;line-height:1.6;}
    .badges{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px;}
    .badge{font-size:12px;padding:5px 12px;border-radius:999px;font-weight:600;}
    .ok{background:#0b3f36;color:#25d366;}
    .warn{background:#3b2f0b;color:#f5b942;}
    .grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(130px,1fr));gap:10px;margin-top:12px;}
    .stat{background:#182229;border:1px solid #2a3942;border-radius:12px;padding:12px;text-align:center;}
    .num{font-size:22px;font-weight:700;color:#00a884;}
    .label{font-size:11px;color:#8696a0;margin-top:4px;font-family:monospace;}
    .btn{display:inline-block;margin-top:14px;background:#00a884;color:#06211b;text-decoration:none;font-weight:800;padding:11px 22px;border-radius:999px;}
  </style>
</head>
<body>
  <div class="wrap">
    <div class="card">
      <h1>ديجيتال شات</h1>
      <p>الخدمة تعمل بنجاح على المنفذ ${Number(port)}.</p>
      <div class="badges">
        <span class="badge ok">متصل • مدة التشغيل ${Number(uptimeSec)}s</span>
        ${brevoBadge}
        ${livekitBadge}
        ${adminBadge}
      </div>
      <a class="btn" href="/admin">فتح تطبيق لوحة تحكم المالك ←</a>
    </div>
    <div class="card">
      <p><strong>إحصاءات السجلات:</strong></p>
      <div class="grid">${rows}</div>
    </div>
  </div>
</body>
</html>`;
}

function renderAdminConsoleHtml() {
  return `<!doctype html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1" />
  <meta name="theme-color" content="#0b141a" />
  <title>لوحة تحكم المالك — ديجيتال شات</title>
  <style>
    :root{
      --bg:#0b141a;--panel:#111b21;--card:#182229;--border:#233138;
      --text:#e9edef;--muted:#8696a0;--primary:#00a884;--primary2:#25d366;
      --danger:#ea4335;--warn:#f5b749;--okbg:#0b3f36;
    }
    *{box-sizing:border-box}
    body{margin:0;font-family:system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;background:var(--bg);color:var(--text);min-height:100vh}
    .hidden{display:none!important}
    .center-login{min-height:100vh;display:flex;align-items:center;justify-content:center;padding:20px;background:radial-gradient(circle at top,#0e2f2a 0%,#0b141a 60%)}
    .login-card{width:100%;max-width:410px;background:var(--panel);border:1px solid var(--border);border-radius:24px;padding:28px;box-shadow:0 24px 60px rgba(0,0,0,.45)}
    .logo{width:56px;height:56px;border-radius:16px;background:linear-gradient(135deg,#00a884,#25d366);color:#06211b;display:flex;align-items:center;justify-content:center;font-weight:900;font-size:26px;margin-bottom:14px}
    h1,h2,h3{margin:0}
    p{margin:6px 0;color:var(--muted);line-height:1.5;font-size:14px}
    input,textarea,select{width:100%;background:var(--card);border:1px solid var(--border);color:var(--text);border-radius:12px;padding:12px 14px;font-size:14px;outline:none;font-family:inherit}
    input:focus,textarea:focus,select:focus{border-color:var(--primary)}
    label{display:block;font-size:12px;color:var(--muted);margin:12px 0 6px;font-weight:600}
    button,.btn{background:var(--primary);color:#06211b;border:0;border-radius:999px;padding:10px 18px;font-weight:800;font-size:13px;cursor:pointer;transition:.15s}
    button:hover{filter:brightness(1.08)}
    .btn-full{width:100%;padding:13px;font-size:15px;margin-top:16px}
    .btn-ghost{background:var(--card);color:var(--text);border:1px solid var(--border)}
    .btn-warn{background:#3b2f0b;color:var(--warn);border:1px solid #594711}
    .btn-danger{background:#3b1815;color:#ff8a80;border:1px solid #5c2520}
    .btn-sm{padding:6px 12px;font-size:12px}
    .err{margin-top:12px;padding:10px 12px;border-radius:12px;background:#3b1815;color:#ff8a80;font-size:13px}
    .toast{position:fixed;bottom:20px;left:50%;transform:translateX(-50%);background:#00a884;color:#06211b;padding:10px 20px;border-radius:999px;font-weight:800;font-size:13px;box-shadow:0 12px 30px rgba(0,0,0,.4);z-index:99}
    header{position:sticky;top:0;z-index:20;background:rgba(17,27,33,.94);backdrop-filter:blur(10px);border-bottom:1px solid var(--border);padding:14px 18px;display:flex;align-items:center;justify-content:space-between;gap:12px}
    .brand{display:flex;align-items:center;gap:10px}
    .brand .mini{width:36px;height:36px;border-radius:12px;background:var(--primary);color:#06211b;display:flex;align-items:center;justify-content:center;font-weight:900}
    .wrap{max-width:1180px;margin:0 auto;padding:18px}
    .tabs{display:flex;gap:8px;overflow-x:auto;padding-bottom:12px;margin-bottom:14px}
    .tab{white-space:nowrap;background:var(--panel);color:var(--muted);border:1px solid var(--border);padding:9px 16px;border-radius:999px;font-weight:700;cursor:pointer}
    .tab.active{background:var(--okbg);color:var(--primary2);border-color:#0f6c57}
    .kpis{display:grid;grid-template-columns:repeat(auto-fill,minmax(160px,1fr));gap:12px;margin-bottom:18px}
    .kpi{background:var(--panel);border:1px solid var(--border);border-radius:16px;padding:16px}
    .kpi .v{font-size:28px;font-weight:900;color:var(--primary2)}
    .kpi .k{font-size:12px;color:var(--muted);margin-top:4px}
    .panel{background:var(--panel);border:1px solid var(--border);border-radius:18px;padding:16px;margin-bottom:16px}
    .search-row{display:flex;gap:10px;margin-bottom:12px;flex-wrap:wrap}
    .search-row input{flex:1;min-width:220px}
    .list{display:flex;flex-direction:column;gap:10px}
    .row-card{background:var(--card);border:1px solid var(--border);border-radius:14px;padding:14px;display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap}
    .row-info{flex:1;min-width:200px}
    .row-title{font-weight:800;font-size:15px;display:flex;align-items:center;gap:6px;flex-wrap:wrap}
    .row-sub{font-size:12px;color:var(--muted);margin-top:3px;word-break:break-word}
    .actions{display:flex;gap:6px;flex-wrap:wrap}
    .pill{font-size:11px;padding:3px 8px;border-radius:999px;font-weight:700}
    .pill-ok{background:var(--okbg);color:var(--primary2)}
    .pill-warn{background:#3b2f0b;color:var(--warn)}
    .pill-err{background:#3b1815;color:#ff8a80}
    .modal-bg{position:fixed;inset:0;background:rgba(0,0,0,.68);display:flex;align-items:center;justify-content:center;padding:16px;z-index:50}
    .modal{width:100%;max-width:460px;background:var(--panel);border:1px solid var(--border);border-radius:20px;padding:20px}
  </style>
</head>
<body>
  <div id="loginView" class="center-login">
    <form class="login-card" onsubmit="handleLogin(event)">
      <div class="logo">د</div>
      <h2>لوحة تحكم المالك</h2>
      <p>التطبيق الإداري الكامل لإدارة تطبيق ديجيتال شات والمستخدمين والمجموعات والقنوات والبث المباشر.</p>
      <label>بريد المالك الإلكتروني</label>
      <input id="loginEmail" type="email" required placeholder="owner@example.com" autocomplete="email" />
      <label>كلمة المرور</label>
      <input id="loginPass" type="password" required placeholder="••••••••" autocomplete="current-password" />
      <div id="loginErr" class="err hidden"></div>
      <button class="btn-full" type="submit" id="loginBtn">دخول المالك</button>
    </form>
  </div>

  <div id="appView" class="hidden">
    <header>
      <div class="brand">
        <div class="mini">د</div>
        <div>
          <div style="font-weight:900;font-size:16px">إدارة ديجيتال شات</div>
          <div id="ownerEmailLabel" style="font-size:11px;color:var(--muted)"></div>
        </div>
      </div>
      <div class="actions">
        <button class="btn-ghost btn-sm" onclick="refreshAll()">تحديث</button>
        <button class="btn-danger btn-sm" onclick="logout()">خروج</button>
      </div>
    </header>

    <div class="wrap">
      <div class="tabs">
        <button class="tab active" data-tab="overview" onclick="switchTab('overview')">نظرة عامة</button>
        <button class="tab" data-tab="users" onclick="switchTab('users')">المستخدمون</button>
        <button class="tab" data-tab="groups" onclick="switchTab('groups')">المجموعات</button>
        <button class="tab" data-tab="channels" onclick="switchTab('channels')">القنوات</button>
        <button class="tab" data-tab="broadcast" onclick="switchTab('broadcast')">رسالة جماعية</button>
        <button class="tab" data-tab="reports" onclick="switchTab('reports')">البلاغات</button>
        <button class="tab" data-tab="logs" onclick="switchTab('logs')">السجل</button>
      </div>

      <section id="tab-overview"></section>

      <section id="tab-users" class="hidden">
        <div class="panel">
          <div class="search-row">
            <input id="userSearch" placeholder="بحث بالاسم أو البريد أو اسم المستخدم..." oninput="renderUsers()" />
          </div>
          <div id="usersList" class="list"></div>
        </div>
      </section>

      <section id="tab-groups" class="hidden">
        <div class="panel">
          <div id="groupsList" class="list"></div>
        </div>
      </section>

      <section id="tab-channels" class="hidden">
        <div class="panel">
          <div id="channelsList" class="list"></div>
        </div>
      </section>

      <section id="tab-broadcast" class="hidden">
        <div class="panel">
          <h3>إرسال إعلان رسمي</h3>
          <p>أرسل رسالة إدارية مباشرة إلى جميع المستخدمين أو نشرها في جميع القنوات أو كليهما.</p>
          <label>الفئة المستهدفة</label>
          <select id="bcastTarget">
            <option value="users">جميع المستخدمين (رسالة خاصة)</option>
            <option value="channels">جميع القنوات (منشور جديد)</option>
            <option value="all">المستخدمون والقنوات معاً</option>
          </select>
          <label>نص الرسالة</label>
          <textarea id="bcastBody" rows="4" placeholder="اكتب الإعلان أو التحديث الرسمي هنا..."></textarea>
          <button style="margin-top:12px" onclick="sendBroadcast()">إرسال الآن</button>
        </div>
      </section>

      <section id="tab-reports" class="hidden">
        <div class="panel"><div id="reportsList" class="list"></div></div>
      </section>

      <section id="tab-logs" class="hidden">
        <div class="panel"><div id="logsList" class="list"></div></div>
      </section>
    </div>
  </div>

  <div id="msgModal" class="modal-bg hidden" onclick="if(event.target===this)closeMsgModal()">
    <div class="modal">
      <h3 id="msgModalTitle">إرسال رسالة للمستخدم</h3>
      <label>نص الرسالة</label>
      <textarea id="directMsgText" rows="4" placeholder="اكتب رسالتك المباشرة..."></textarea>
      <div class="actions" style="margin-top:14px;justify-content:flex-end">
        <button class="btn-ghost" onclick="closeMsgModal()">إلغاء</button>
        <button onclick="confirmDirectMsg()">إرسال</button>
      </div>
    </div>
  </div>

  <div id="toast" class="toast hidden"></div>

  <script>
    let token = localStorage.getItem('ac_owner_token') || '';
    let ownerUser = null;
    let cache = { overview: null, users: [], groups: [], channels: [], reports: [], logs: [] };
    let targetMsgUid = '';

    const esc = (s) => String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
    const fmtDate = (ms) => ms ? new Date(Number(ms)).toLocaleString('ar-EG') : '—';

    function toast(text) {
      const el = document.getElementById('toast');
      el.textContent = text;
      el.classList.remove('hidden');
      setTimeout(() => el.classList.add('hidden'), 2400);
    }

    async function api(path, opts = {}) {
      const res = await fetch(path, {
        ...opts,
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: 'Bearer ' + token } : {}),
          ...(opts.headers || {}),
        }
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(data.error || ('HTTP ' + res.status));
      return data;
    }

    async function handleLogin(e) {
      e.preventDefault();
      const errEl = document.getElementById('loginErr');
      const btn = document.getElementById('loginBtn');
      errEl.classList.add('hidden');
      btn.disabled = true;
      try {
        const email = document.getElementById('loginEmail').value.trim();
        const password = document.getElementById('loginPass').value;
        const data = await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) });
        if (!data.user || !data.user.isOwner) {
          throw new Error('هذا الحساب ليس حساب مالك التطبيق.');
        }
        token = data.token;
        ownerUser = data.user;
        localStorage.setItem('ac_owner_token', token);
        showApp();
      } catch (err) {
        errEl.textContent = err.message;
        errEl.classList.remove('hidden');
      } finally {
        btn.disabled = false;
      }
    }

    function logout() {
      if (token) fetch('/api/auth/logout', { method: 'POST', headers: { Authorization: 'Bearer ' + token } }).catch(()=>{});
      token = '';
      ownerUser = null;
      localStorage.removeItem('ac_owner_token');
      document.getElementById('appView').classList.add('hidden');
      document.getElementById('loginView').classList.remove('hidden');
    }

    function switchTab(name) {
      document.querySelectorAll('.tab').forEach(t => t.classList.toggle('active', t.dataset.tab === name));
      ['overview','users','groups','channels','broadcast','reports','logs'].forEach(k => {
        document.getElementById('tab-' + k).classList.toggle('hidden', k !== name);
      });
    }

    async function showApp() {
      document.getElementById('loginView').classList.add('hidden');
      document.getElementById('appView').classList.remove('hidden');
      document.getElementById('ownerEmailLabel').textContent = ownerUser?.email || '';
      await refreshAll();
    }

    async function refreshAll() {
      try {
        const [ov, us, gr, ch, rp, lg] = await Promise.all([
          api('/api/admin/overview'),
          api('/api/admin/users'),
          api('/api/admin/groups'),
          api('/api/admin/channels'),
          api('/api/admin/reports'),
          api('/api/admin/logs'),
        ]);
        cache = { overview: ov, users: us.items || [], groups: gr.items || [], channels: ch.items || [], reports: rp.items || [], logs: lg.items || [] };
        renderOverview(); renderUsers(); renderGroups(); renderChannels(); renderReports(); renderLogs();
      } catch (err) {
        if (String(err.message).includes('401') || String(err.message).includes('تسجيل الدخول')) logout();
        else toast(err.message);
      }
    }

    function renderOverview() {
      const c = cache.overview?.counts || {};
      const s = cache.overview?.services || {};
      const items = [
        ['إجمالي المستخدمين', c.users],
        ['نشطون', c.activeUsers],
        ['معلّقون / محظورون', (c.suspendedUsers||0)+(c.bannedUsers||0)],
        ['المجموعات', c.groups],
        ['المحادثات الفردية', c.directChats],
        ['القنوات', c.channels],
        ['المجتمعات', c.communities],
        ['الرسائل', c.messages],
        ['بلاغات مفتوحة', c.openReports],
      ];
      document.getElementById('tab-overview').innerHTML =
        '<div class="kpis">' + items.map(([k,v]) => '<div class="kpi"><div class="v">' + Number(v||0) + '</div><div class="k">' + esc(k) + '</div></div>').join('') + '</div>' +
        '<div class="panel"><h3>حالة الخدمات</h3><div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px">' +
        '<span class="pill ' + (s.ai?'pill-ok':'pill-warn') + '">المساعد الذكي: ' + (s.ai?'يعمل':'متوقف') + '</span>' +
        '<span class="pill ' + (s.email?'pill-ok':'pill-warn') + '">البريد والتحقق: ' + (s.email?'يعمل':'متوقف') + '</span>' +
        '<span class="pill ' + (s.calls?'pill-ok':'pill-warn') + '">المكالمات المرئية: ' + (s.calls?'يعمل':'متوقف') + '</span>' +
        '<span class="pill pill-ok">مدة التشغيل: ' + Number(cache.overview?.uptimeSec||0) + 's</span>' +
        '</div></div>';
    }

    function renderUsers() {
      const q = (document.getElementById('userSearch').value || '').trim().toLowerCase();
      const filtered = cache.users.filter(u =>
        !q || [u.displayName, u.email, u.username].some(x => String(x||'').toLowerCase().includes(q))
      );
      document.getElementById('usersList').innerHTML = filtered.length ? filtered.map(u => {
        const st = u.accountStatus || 'active';
        const pill = st === 'active' ? 'pill-ok' : st === 'suspended' ? 'pill-warn' : 'pill-err';
        const uid = esc(u.userId || u.id);
        return '<div class="row-card">' +
          '<div class="row-info">' +
          '<div class="row-title">' + esc(u.displayName || 'بدون اسم') + ' <span class="pill ' + pill + '">' + esc(st) + '</span></div>' +
          '<div class="row-sub">' + esc(u.email) + ' • @' + esc(u.username||'-') + ' • ' + fmtDate(u.updatedAt) + '</div>' +
          '</div>' +
          '<div class="actions">' +
          '<button class="btn-sm" onclick="openMsgModal(\'' + uid + '\',\'' + esc(u.displayName||u.email).replace(/'/g,'') + '\')">رسالة</button>' +
          (st!=='active' ? '<button class="btn-ghost btn-sm" onclick="setUserStatus(\'' + uid + '\',\'active\')">تفعيل</button>' : '') +
          (st!=='suspended' ? '<button class="btn-warn btn-sm" onclick="setUserStatus(\'' + uid + '\',\'suspended\')">تعليق</button>' : '') +
          (st!=='banned' ? '<button class="btn-danger btn-sm" onclick="setUserStatus(\'' + uid + '\',\'banned\')">حظر</button>' : '') +
          '<button class="btn-danger btn-sm" onclick="deleteUser(\'' + uid + '\')">حذف</button>' +
          '</div></div>';
      }).join('') : '<p>لا يوجد مستخدمون مطابقون.</p>';
    }

    function renderGroups() {
      document.getElementById('groupsList').innerHTML = cache.groups.length ? cache.groups.map(g =>
        '<div class="row-card">' +
        '<div class="row-info">' +
        '<div class="row-title">' + esc(g.title) + ' <span class="pill pill-ok">' + Number(g.memberCount||0) + ' أعضاء</span></div>' +
        '<div class="row-sub">' + esc(g.description || g.lastMessageText || 'بدون وصف') + '</div>' +
        '</div>' +
        '<div class="actions">' +
        '<button class="btn-danger btn-sm" onclick="deleteGroup(\'' + esc(g.id) + '\')">حذف المجموعة</button>' +
        '</div></div>'
      ).join('') : '<p>لا توجد مجموعات بعد.</p>';
    }

    function renderChannels() {
      document.getElementById('channelsList').innerHTML = cache.channels.length ? cache.channels.map(ch =>
        '<div class="row-card">' +
        '<div class="row-info">' +
        '<div class="row-title">' + esc(ch.name) + ' ' + (ch.verifiedFlag?'<span class="pill pill-ok">موثقة ✓</span>':'') + ' <span class="pill pill-warn">' + Number(ch.followerCount||0) + ' متابع</span></div>' +
        '<div class="row-sub">' + esc(ch.category) + ' • ' + esc(ch.description || '') + '</div>' +
        '</div>' +
        '<div class="actions">' +
        '<button class="btn-ghost btn-sm" onclick="toggleVerify(\'' + esc(ch.id) + '\',' + (!ch.verifiedFlag) + ')">' + (ch.verifiedFlag?'إلغاء التوثيق':'توثيق') + '</button>' +
        '<button class="btn-danger btn-sm" onclick="deleteChannel(\'' + esc(ch.id) + '\')">حذف</button>' +
        '</div></div>'
      ).join('') : '<p>لا توجد قنوات بعد.</p>';
    }

    function renderReports() {
      document.getElementById('reportsList').innerHTML = cache.reports.length ? cache.reports.map(r =>
        '<div class="row-card">' +
        '<div class="row-info">' +
        '<div class="row-title">' + esc(r.targetLabel || r.targetId) + ' <span class="pill pill-warn">' + esc(r.reviewStatus) + '</span></div>' +
        '<div class="row-sub">' + esc(r.reason) + ' • ' + esc(r.details || '') + '</div>' +
        '</div>' +
        '<div class="actions">' +
        '<button class="btn-sm" onclick="decideReport(\'' + esc(r.id) + '\',\'resolved\')">اعتماد الحل</button>' +
        '<button class="btn-ghost btn-sm" onclick="decideReport(\'' + esc(r.id) + '\',\'dismissed\')">رفض</button>' +
        '</div></div>'
      ).join('') : '<p>لا توجد بلاغات.</p>';
    }

    function renderLogs() {
      document.getElementById('logsList').innerHTML = cache.logs.length ? cache.logs.map(l =>
        '<div class="row-card"><div class="row-info">' +
        '<div class="row-title">' + esc(l.action) + '</div>' +
        '<div class="row-sub">' + esc(l.actorEmail) + ' • ' + esc(l.note || l.targetId) + ' • ' + fmtDate(l.createdAt) + '</div>' +
        '</div></div>'
      ).join('') : '<p>لا توجد عمليات مسجلة.</p>';
    }

    function openMsgModal(uid, name) {
      targetMsgUid = uid;
      document.getElementById('msgModalTitle').textContent = 'رسالة مباشرة إلى: ' + name;
      document.getElementById('directMsgText').value = '';
      document.getElementById('msgModal').classList.remove('hidden');
    }
    function closeMsgModal() { document.getElementById('msgModal').classList.add('hidden'); }
    async function confirmDirectMsg() {
      const body = document.getElementById('directMsgText').value.trim();
      if (!body) return;
      try {
        await api('/api/admin/users/' + encodeURIComponent(targetMsgUid) + '/message', { method: 'POST', body: JSON.stringify({ body }) });
        closeMsgModal();
        toast('تم إرسال الرسالة بنجاح');
        refreshAll();
      } catch (e) { toast(e.message); }
    }

    async function setUserStatus(uid, accountStatus) {
      try {
        await api('/api/admin/users/' + encodeURIComponent(uid) + '/status', { method: 'PATCH', body: JSON.stringify({ accountStatus }) });
        toast('تم تحديث حالة الحساب');
        refreshAll();
      } catch (e) { toast(e.message); }
    }

    async function deleteUser(uid) {
      if (!confirm('حذف هذا الحساب نهائياً؟')) return;
      try {
        await api('/api/admin/users/' + encodeURIComponent(uid), { method: 'DELETE' });
        toast('تم حذف المستخدم');
        refreshAll();
      } catch (e) { toast(e.message); }
    }

    async function deleteGroup(id) {
      if (!confirm('حذف هذه المجموعة ورسائلها نهائياً؟')) return;
      try {
        await api('/api/admin/groups/' + encodeURIComponent(id), { method: 'DELETE' });
        toast('تم حذف المجموعة');
        refreshAll();
      } catch (e) { toast(e.message); }
    }

    async function toggleVerify(id, verifiedFlag) {
      try {
        await api('/api/admin/channels/' + encodeURIComponent(id) + '/verify', { method: 'PATCH', body: JSON.stringify({ verifiedFlag }) });
        toast('تم تحديث توثيق القناة');
        refreshAll();
      } catch (e) { toast(e.message); }
    }

    async function deleteChannel(id) {
      if (!confirm('حذف هذه القناة ومنشوراتها نهائياً؟')) return;
      try {
        await api('/api/admin/channels/' + encodeURIComponent(id), { method: 'DELETE' });
        toast('تم حذف القناة');
        refreshAll();
      } catch (e) { toast(e.message); }
    }

    async function decideReport(id, reviewStatus) {
      try {
        await api('/api/admin/reports/' + encodeURIComponent(id), { method: 'PATCH', body: JSON.stringify({ reviewStatus }) });
        toast('تم حفظ القرار');
        refreshAll();
      } catch (e) { toast(e.message); }
    }

    async function sendBroadcast() {
      const target = document.getElementById('bcastTarget').value;
      const body = document.getElementById('bcastBody').value.trim();
      if (!body) return toast('اكتب نص الإعلان أولاً');
      try {
        const res = await api('/api/admin/broadcast', { method: 'POST', body: JSON.stringify({ target, body }) });
        document.getElementById('bcastBody').value = '';
        toast('تم الإرسال (' + (res.deliveredUsers||0) + ' مستخدم، ' + (res.deliveredChannels||0) + ' قناة)');
        refreshAll();
      } catch (e) { toast(e.message); }
    }

    // Auto-restore owner session
    if (token) {
      api('/api/me').then(d => {
        if (d.user && d.user.isOwner) { ownerUser = d.user; showApp(); }
        else logout();
      }).catch(() => logout());
    }
  </script>
</body>
</html>`;
}

module.exports = { renderDashboardHtml, renderAdminConsoleHtml };
