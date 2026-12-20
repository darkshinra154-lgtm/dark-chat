# API_DOCUMENTATION — Dark Chat Node.js Server (v2.0)

جميع المسارات المحمية تتطلب الترويسة:
`Authorization: Bearer <session_token>`

## 1. الصحة والبث اللحظي
- `GET /api/health` — حالة الخادم (`brevoConfigured`, `livekitConfigured`, `mediaUploadsEnabled`, `e2eeImplemented`, `fcmPushEnabled`, `stats`). بدون أي مفاتيح سرية.
- `GET /api/events` — تدفق SSE لحظي (`conversations`, `messages`, `typing`, `events`, `voice_chat`, `incoming_call`, `devices`, `statuses`, `channels`, `communities`, `calls`, `reports`, `admin`).

## 2. المصادقة والحساب
- `POST /api/auth/register` — `{ email, password, displayName, otpCode? }`
- `POST /api/auth/login` — `{ email, password, deviceName? }`
- `POST /api/auth/otp/send` — `{ email, purpose: "login"|"verify"|"reset" }` (عبر Brevo)
- `POST /api/auth/otp/verify` — `{ email, code, displayName?, login? }`
- `POST /api/auth/password/reset` — `{ email, code, newPassword }` (يلغي جميع الجلسات)
- `POST /api/auth/password` — تغيير كلمة المرور للمسجلين
- `POST /api/auth/logout` — إلغاء الجلسة الحالية
- `GET /api/me` — بيانات المستخدم الحالي
- `GET /api/me/export` — تصدير بيانات المستخدم والمحادثات والرسائل كـ JSON
- `DELETE /api/me` — `{ password }` حذف الحساب وتعطيل جميع الجلسات

## 3. الوسائط الثنائية الحقيقية (`server/data/uploads/`)
- `POST /api/media/upload` — جسم ثنائي خام (`application/octet-stream` أو نوع الملف)، مع الترويسات أو Query params: `fileName`, `mimeType`, `conversationId`, `channelId`, `viewOnce`, `durationMs`. يتحقق من Magic Bytes ويحظر التنفيذيات (`.apk`, `.exe`, `.js`, `.html`, `.svg`, إلخ).
- `GET /api/media/:id` — تنزيل محمي بالصلاحيات؛ إذا كان `viewOnce=true` يُسجَّل الفتح ويعيد `410 Gone` في أي محاولة ثانية من غير المرسل.
- `DELETE /api/media/:id` — للمالك أو المشرف العام.

## 4. المحادثات والرسائل والاستطلاعات والأحداث
- `GET /api/conversations` / `POST /api/conversations` / `DELETE /api/conversations/:id`
- `PATCH /api/conversations/:id/flags` — `{ pinnedFlag, mutedFlag, archivedFlag, favoriteFlag }`
- `PATCH /api/conversations/:id/settings` — `{ title, description, disappearingHours, onlyAdminsPost, onlyAdminsAddMembers, requireApproval, allowAllMentionAdminsOnly }`
- `POST /api/conversations/:id/read` — تصفير غير المقروء وتسجيل `readBy` (فقط إذا كانت `privacyReadReceipts` مفعلة).
- `GET /api/conversations/:id/messages?limit=120&before=<ms>` — يدعم Pagination وفلترة الرسائل المنتهية وتجريد المصوتين في الاستطلاع المخفي.
- `POST /api/conversations/:id/messages` — يدعم `clientMessageId`, `mediaId`, `viewOnce`, `forwarded`, `voiceDurationMs`, `pollAllowMultiple`, `pollAnonymous`, `pollExpiresAt`.
- `PATCH /api/conversations/:id/messages/:msgId` — `{ body?, deletedForAll?, pinnedFlag?, starred?, kept? }`
- `PATCH /api/conversations/:id/messages/:msgId/poll` — تعديل سؤال الاستطلاع خلال 15 دقيقة.
- `POST /api/conversations/:id/messages/:msgId/vote` — `{ optionIndex }` (يدعم متعدد الاختيارات + قفل بعد انتهاء الوقت).
- `POST /api/conversations/:id/messages/:msgId/react` — `{ emoji }`
- `GET /api/conversations/:id/media` — معرض الوسائط والروابط والمستندات.
- `GET/POST /api/conversations/:id/typing` — مؤشر الكتابة/التسجيل (ينتهي بعد 8 ثوانٍ).

## 5. إدارة المجموعات والطلبات والأحداث
- `GET /api/conversations/:id/details` — الأعضاء والأدوار والـ `memberTag` وعدد طلبات الانضمام.
- `POST /api/conversations/:id/members` — إضافة عضو مع احترام `privacyGroups`.
- `DELETE /api/conversations/:id/members/:targetUid` — مغادرة أو إزالة عضو.
- `PATCH /api/conversations/:id/members/:targetUid/role` — `{ isAdmin }`
- `PUT /api/conversations/:id/members/me/tag` — `{ tag }` (وسم العضو داخل المجموعة).
- `POST /api/conversations/:id/invite/rotate` — إلغاء الرابط القديم وتوليد رمز جديد (مشرفون فقط).
- `GET /api/conversations/:id/join-requests` — عرض الطلبات المعلقة (مشرفون فقط).
- `POST /api/conversations/:id/join-requests/:reqId/decide` — `{ approve: true|false }`
- `GET/POST /api/conversations/:id/events`
- `POST /api/conversations/:id/events/:eventId/rsvp` — `{ status: "going"|"maybe"|"not_going" }`
- `DELETE /api/conversations/:id/events/:eventId`

## 6. المكالمات والمحادثات الصوتية الجماعية
- `POST /api/livekit-token` — توقيع LiveKit Access Token (HS256) على الخادم فقط.
- `POST /api/calls/signal` — `{ action: "start"|"accept"|"reject"|"cancel"|"end"|"busy", peerUid?, signalId?, callType?, roomName? }`
- `GET /api/calls/active` — المكالمات النشطة للمستخدم.
- `GET /api/conversations/:id/voice-chat`
- `POST /api/conversations/:id/voice-chat/start|join|leave|end`

## 7. الأجهزة المرتبطة والبحث والإحصاءات
- `POST /api/devices/link/challenge` — توليد رمز ربط مؤقت لمدة دقيقتين و`qrPayload`.
- `POST /api/devices/link/approve` — موافقة الجهاز الأساسي على رمز الربط.
- `POST /api/devices/link/claim` — (بدون auth) استلام `session_token` حقيقي بعد الموافقة.
- `DELETE /api/devices/:id` — يحذف الجهاز ويُلغي جلسة `sessions` المرتبطة فورًا.
- `GET /api/search?q=<text>` — بحث شامل في المحادثات والرسائل والقنوات والأحداث.
- `GET /api/channels/:id/stats` — إحصاءات إدارية فقط دون كشف هوية المتابعين.
- `PATCH /api/channels/:id/posts/:postId/pin` — تثبيت منشور في القناة.
