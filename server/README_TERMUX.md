# Dark Chat Node.js Server (Termux & Cloud Ready)

خادم متكامل بدون أي مكتبات خارجية (**Zero Dependencies**) — يعمل مباشرة على **Termux** باستخدام ملفات JSON كقاعدة بيانات مع تحديثات لحظية (SSE) وإرسال إيميلات **Resend** من جهة الخادم (حتى لا يوضع أي مفتاح سري داخل ملف APK).

## 1) التشغيل على Termux (Android)

```bash
pkg update && pkg install -y nodejs
cd server
cp .env.example .env
# عدّل ملف .env لإضافة RESEND_API_KEY أو ADMIN_EMAIL / ADMIN_PASSWORD (اختياري)
nano .env
node server.js
```

> لا تحتاج `npm install` إطلاقًا لأن الخادم مبني فقط بوحدات Node.js الأساسية.

- **من نفس الهاتف:** اربط التطبيق على `http://127.0.0.1:3000`
- **من هاتف آخر على نفس الـ Wi-Fi:** استخدم عنوان `LAN` الذي يطبعه الخادم عند التشغيل (مثال: `http://192.168.1.5:3000`)
- **لوحة حالة المطور:** افتح `http://127.0.0.1:3000` في المتصفح

## 2) فتح الخادم للإنترنت وقت التطوير (HTTPS مجاني)

يمكنك تمرير المنفذ 3000 عبر **Cloudflare Tunnel**:

```bash
cloudflared tunnel --url http://127.0.0.1:3000
```

ثم انسخ رابط `https://....trycloudflare.com` وضعه داخل إعدادات الخادم في تطبيق Dark Chat.

## 3) الرفع على منصة سحابية لاحقًا (Render / Railway / Fly.io / VPS)

- **Start command:** `node server.js`
- **Root directory:** `server`
- **Environment Variables:**
  - `PORT` (تضبطه المنصة تلقائيًا)
  - `DATA_DIR` (يفضّل ربطه بـ Persistent Disk مثل `/data`)
  - `RESEND_API_KEY` (مفتاحك من لوحة Resend)
  - `RESEND_FROM_EMAIL` (`onboarding@resend.dev` أو بريد نطاقك الموثّق)
  - `ADMIN_EMAIL` و `ADMIN_PASSWORD` (لحساب المشرف الرئيسي)

## 4) ملفات قاعدة البيانات (JSON)

تُحفظ تلقائيًا داخل مجلد `server/data/` بكتابة ذرية (Atomic Write):
`users.json`, `publicProfiles.json`, `conversations.json`, `messages.json`, `communities.json`, `channels.json`, `channelPosts.json`, `statuses.json`, `calls.json`, `reports.json`, `adminLogs.json`, `inviteCodes.json`, `blocked.json`, `devices.json`, `otps.json`, `sessions.json`.
