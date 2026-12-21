# WHATSAPP_PARITY_MATRIX — Dark Chat

| الميزة | الحالة | طبقة التنفيذ | ملاحظات صريحة |
| --- | --- | --- | --- |
| الهوية البصرية الزمردية (داكن / فاتح / نظام) | مكتمل | Android M3 + DataStore | خطوط `Cairo`, `IBM Plex Sans Arabic`, `JetBrains Mono` |
| دعم RTL عربي وLTR إنجليزي | مكتمل | Compose `LocalLayoutDirection` | قابل للتبديل الفوري |
| شريط تنقل 4 تبويبات + زر AI عائم اختياري | مكتمل | `MainActivity.kt` | يتحول إلى Rail على الشاشات العريضة |
| تسجيل الدخول والتسجيل وOTP (Brevo) | مكتمل | Node.js + Brevo | كلمات مرور `scrypt` + جلسات Bearer |
| إلغاء Firebase بالكامل | مكتمل | Gradle + App + Root | صفر اعتماديات أو مفاتيح Firebase |
| عداد غير المقروء لكل مستخدم (`unreadByUid`) | مكتمل | `appRoutes.js` | مُختبر آلياً في `test_server.js` |
| إبقاء الدردشات المؤرشفة + تثبيت/كتم/قفل لكل مستخدم | مكتمل | `appRoutes.js` + `SettingsTab.kt` | يحفظ الأرشيف عند وصول رسائل جديدة |
| المجموعات + الصلاحيات + طلبات الانضمام + `@all` للمشرفين | مكتمل | `groupFeatureRoutes.js` + `appRoutes.js` | روابط دعوة كاملة وقابلة للتدوير |
| الاستطلاعات المجهولة والمتعددة | مكتمل | `appRoutes.js` | يخفي هوية المصوّتين عن الآخرين |
| الفعاليات + صفحة ويب عامة للضيوف (`RSVP`) | مكتمل | `extraParityRoutes.js` | `GET /event/:id` + `POST /api/events/:id/guest-rsvp` |
| مكالمات صوت/فيديو جماعية حقيقية | مكتمل | LiveKit Android SDK + `livekit.js` | التوقيع HS256 على الخادم فقط |
| روابط المكالمات + غرفة انتظار الضيوف | مكتمل | `extraParityRoutes.js` | `GET /call/:code` + `/api/call-links` |
| حزم الملصقات (`Stickers`) | مكتمل | `extraParityRoutes.js` | حزمتان أساسيتان + إنشاء حزم مخصصة |
| إشعارات خلفية بدون Firebase/FCM | مكتمل | SSE + `BackgroundSyncWorker` | 4 قنوات إشعارات أندرويد |
| وكيل Gemini AI عبر الخادم | مكتمل | `aiRoutes.js` + `GeminiAiRepository.kt` | يتطلب `GEMINI_API_KEY` في `server/.env` فقط |
| فيديو AI عبر Veo | جزئي | `/api/ai/video-storyboard` | يولّد Storyboard جاهز؛ توليد MP4 المباشر يعتمد على صلاحيات المفتاح |
| لوحة إدارة المالك الحصرية | مكتمل | `OWNER_EMAIL` + `AdminCenterScreen.kt` | محمية على الخادم ضد غير المالك |
| التشفير E2EE الكامل (Signal Protocol) | غير منفّذ بعد | موثّق في `SECURITY_NOTES.md` | `e2eeImplemented: false` بصدق |
| فحص Google Play / Photo Picker | مكتمل | `PickVisualMedia` | بدون صلاحيات تخزين واسعة |
