# API_DOCUMENTATION — Dark Chat Server (Firebase-Free)

القاعدة الافتراضية: `PUBLIC_BASE_URL` (مثال: `https://<your-domain>`) أو محلياً `http://127.0.0.1:3000`.
المصادقة: `Authorization: Bearer <token>` لجميع المسارات المحمية.

## الصحة والبث اللحظي
- `GET /api/health` — حالة الخادم (`firebaseRemoved: true`, `aiConfigured`, `livekitConfigured`, `brevoConfigured`, `e2eeImplemented: false`, `fcmPushEnabled: false`).
- `GET /api/events` — تدفق Server-Sent Events (SSE) للتحديثات الفورية.
- `GET /api/sync/notifications?since=<timestamp>` — تغذية المزامنة الخلفية (بدون FCM) للرسائل الجديدة والمكالمات الرنّانة.

## الذكاء الاصطناعي (وكيل Gemini على الخادم فقط)
- `GET /api/ai/status` — حالة التهيئة وأسماء النماذج دون كشف `GEMINI_API_KEY`.
- `POST /api/ai/chat` — دردشة نصية أو تحليل صورة (base64 اختياري).
- `POST /api/ai/voice-reply` — رد قصير مناسب للمكالمة الصوتية (TTS).
- `POST /api/ai/summarize` — تلخيص مقطع يرسله المستخدم طوعاً.
- `POST /api/ai/image` — توليد/تعديل صورة عبر Gemini.
- `POST /api/ai/video-storyboard` — إنشاء سيناريو Storyboard لفيديو.

## المحادثات والمجموعات والوسائط
- `GET / POST /api/conversations`
- `PATCH /api/conversations/:id/flags` — أعلام لكل مستخدم: `pinnedFlag`, `mutedFlag`, `archivedFlag`, `favoriteFlag`, `keepArchived`, `lockedFlag`.
- `PATCH /api/conversations/:id/settings` — إعدادات المجموعة (`onlyAdminsPost`, `onlyAdminsAddMembers`, `requireApproval`, `allowAllMentionAdminsOnly`, `disappearingHours`).
- `POST /api/conversations/:id/read` — تصفير `unreadByUid[uid]` وتسجيل `readBy`.
- `GET / POST /api/conversations/:id/messages` — يدعم `clientMessageId` لمنع التكرار وفحص صلاحية `@all`.
- `PATCH /api/conversations/:id/messages/:msgId` — تعديل، حذف للجميع، تثبيت، تمييز بنجمة، حفظ.
- `POST /api/conversations/:id/messages/:msgId/react` و`/vote`
- `GET /api/conversations/:id/details`, `/media`, `/join-requests`, `/events`
- `POST /api/conversations/:id/invite/rotate`
- `POST /api/media/upload` و`GET /api/media/:id`

## روابط الضيوف والمكالمات والملصقات
- `GET / POST /api/call-links` و`DELETE /api/call-links/:code`
- `GET /call/:code` — صفحة ويب عامة لغرفة انتظار الضيوف.
- `GET /event/:id` — صفحة ويب عامة لدعوة الفعالية (عند `allowGuests: true`).
- `POST /api/events/:id/guest-rsvp` — تسجيل رد الضيف بالاسم والحالة.
- `GET / POST /api/stickers/packs` — حزم الملصقات الافتراضية والمخصصة.
- `GET /invite/:type/:code` و`GET /join/:code` — صفحات هبوط روابط الدعوة الكاملة.

## المكالمات والقنوات والمجتمعات والإدارة
- `POST /api/livekit-token`, `GET / POST /api/calls`, `POST /api/calls/signal`, `GET /api/calls/active`, `/api/conversations/:id/voice-chat/*`
- `GET / POST /api/communities`, `/api/channels`, `/api/statuses`, `/api/search`, `/api/reports`
- `GET /api/admin/*`, `DELETE /api/admin/channels/:id`, `DELETE /api/admin/users/:id` (للمالك `OWNER_EMAIL` فقط).
