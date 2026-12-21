# خادم ShinraChat / Dark Chat (Node.js + JSON + Brevo + LiveKit)

خادم متكامل بدون أي مكتبات خارجية (**Zero Dependencies**) — يعمل مباشرة على **Termux** بقاعدة بيانات ملفات JSON، تحديثات لحظية (**SSE**)، إرسال رموز التحقق واستعادة كلمة المرور عبر **Brevo**، وتوقيع توكنات المكالمات الصوتية والمرئية عبر **LiveKit** من جهة الخادم (حتى لا يوضع أي مفتاح سري داخل ملف APK).

## التشغيل على Termux

```bash
cd server
cp .env.example .env
# عدّل ملف .env لإضافة إعدادات Brevo و LiveKit (اختيارية أثناء التطوير)
node server.js
```

## إعدادات `server/.env`

### 1. Brevo (رموز OTP واستعادة كلمة المرور والدعوات)
- `BREVO_API_KEY` (مفتاح API من لوحة Brevo)
- `BREVO_SENDER_EMAIL` (بريد مرسل معتمد داخل Brevo)
- `BREVO_SENDER_NAME` (اسم المرسل الظاهر، مثال: `ShinraChat`)
- `OTP_EXPIRY_MINUTES=10`
- `OTP_MAX_ATTEMPTS=5`
- `OTP_RESEND_COOLDOWN_SECONDS=60`

### 2. LiveKit (مكالمات الصوت والفيديو)
- `LIVEKIT_URL` (عنوان خادم LiveKit WebSocket، مثل `wss://your-project.livekit.cloud`)
- `LIVEKIT_API_KEY` (يبقى على الخادم فقط)
- `LIVEKIT_API_SECRET` (يبقى على الخادم فقط)

### 3. الدومين المخصص (ngrok)
لتشغيل الخادم على الدومين الثابت `https://composure-hatchet-parasail.ngrok-free.dev`:
```bash
cd server
npm install
```
ثم أضف داخل `server/.env`:
- `PUBLIC_BASE_URL=https://composure-hatchet-parasail.ngrok-free.dev`
- `NGROK_DOMAIN=composure-hatchet-parasail.ngrok-free.dev`
- `NGROK_AUTHTOKEN=` *(ضع التوكن الخاص بك من لوحة ngrok — يُنصح بتدوير التوكن إذا شاركته سابقاً في أي محادثة)*

### 4. مالك التطبيق (Owner-Only Admin Center)
- `OWNER_EMAIL=darkshinra154@gmail.com` — يكتشف الخادم تلقائياً مالك التطبيق من هذا البريد الإلكتروني بعد تسجيل الدخول الفعلي بكلمة المرور أو رمز التحقق، ويمنحه وحده صلاحية التحكم في القنوات وحذف الحسابات ومراجعة البلاغات.

> **تنبيه أمني:** لا ترفع ملف `server/.env` إلى Git ولا تضع مفاتيح `BREVO_API_KEY` أو `LIVEKIT_API_SECRET` أو `NGROK_AUTHTOKEN` داخل كود تطبيق Android.

## أهم المسارات (Endpoints)
- `GET /api/health` — حالة الخادم و الدومين و Brevo و LiveKit (بدون أي أسرار)
- `GET /invite/:type/:code` و `GET /join/:code` — صفحة ويب أنيقة لفتح رابط الدعوة داخل التطبيق (`darkchat://invite/...`)
- `POST /api/auth/register` | `/api/auth/login` | `/api/auth/logout`
- `POST /api/auth/otp/send` | `/api/auth/otp/verify`
- `POST /api/auth/password/reset` — استعادة كلمة المرور برمز Brevo OTP
- `POST /api/livekit-token` — توليد LiveKit Access Token (HS256 JWT) للمستخدم المسجّل
- `GET /api/events` — بث التحديثات اللحظية (SSE)
- `GET/POST /api/conversations` & `/api/conversations/:id/messages` (مع `unreadByUid` مستقل لكل مستخدم)
- `GET/POST /api/communities` | `/api/channels` | `/api/statuses` | `/api/calls`
- `DELETE /api/admin/channels/:id` | `DELETE /api/admin/users/:id` — للمالك فقط

