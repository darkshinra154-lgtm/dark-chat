# WHATSAPP_PARITY_MATRIX — Dark Chat

| الميزة | الحالة | طبقة التنفيذ | ملاحظات صريحة |
| --- | --- | --- | --- |
| الهوية البصرية الحديثة على طراز واتساب 2025/2026 (داكن / فاتح / نظام) | مكتمل | `Color.kt` + `Theme.kt` + `AdminTheme.kt` | ألوان واتساب الأصلية الداكنة (`#0B141A` / `#005C4B` / `#21C063`) والفاتحة (`#FFFFFF` / `#D9FDD3` / `#EFEAE2` / `#1DAA61`) + خطوط `Cairo`, `IBM Plex Sans Arabic`, `JetBrains Mono` |
| دعم RTL عربي وLTR إنجليزي + 70+ لغة | مكتمل | Compose `LocalLayoutDirection` | قابل للتبديل الفوري |
| شريط تنقل سفلي مسطّح Edge-to-Edge (4 تبويبات) + حلقة AI | مكتمل | `MainActivity.kt` | `NavigationBar` قياسي مع فاصل علوي رفيع و`NavigationRail` للشاشات العريضة |
| شريط بحث دائري، فلاتر سريعة، قوائم محادثات مخصصة، تحديد متعدد | مكتمل | `ChatsTab.kt` + `CustomListsDialog.kt` + DataStore | إنشاء/تعديل/حذف القوائم، تثبيت/كتم/أرشفة/قفل/قراءة جماعية، علامة «غير مقروء» يدوية |
| دليل جهات الاتصال والمفضلة | مكتمل | `ContactsDirectoryDialog.kt` + `CallsTab.kt` | بحث بالاسم أو المعرّف، تمييز المفضلة بنجمة ذهبية، اتصال/محادثة بلمسة واحدة |
| أدوات الأعمال (ملف، كتالوج، ردود ترحيب/غياب، تصنيفات ملونة) | مكتمل (محلي + مشاركة) | `BusinessToolsDialog.kt` + `WorkspaceModels.kt` + DataStore | مشاركة عناصر الكتالوج داخل الدردشات وربط التصنيفات بصفوف المحادثات |
| خصوصية الحالة (الجميع / باستثناء / فقط) | مكتمل (تفضيلات محلية) | `StatusPrivacyDialog.kt` + `UpdatesTab.kt` + DataStore | شارة جمهور الحالة بجانب عنوان التحديثات |
| نسخ احتياطي واستعادة للإعدادات والقوائم والتصنيفات | مكتمل (محلي آمن) | `BackupRestoreDialog.kt` + `PreferencesRepository.kt` | تصدير/مشاركة/استعادة JSON (v3) يشمل القوائم والكتالوج وقوائم البث والمجدولة وسمات الدردشة وإشعارات كل محادثة ومؤقت الاختفاء الافتراضي بدون رموز دخول أو PIN |
| قوائم البث الجماعي (`Broadcast Lists`) | مكتمل | `BroadcastListsDialog.kt` + `MainActivity.kt` | إنشاء/حذف قوائم بث وإرسال رسالة حقيقية لعدة مستلمين عبر محادثاتهم الفردية |
| الرسائل المجدولة والتذكيرات | مكتمل (عميل محلي) | `ScheduledMessagesDialog.kt` + `MainActivity.kt` | جدولة رسائل وتُرسل تلقائياً عند فتح التطبيق بعد حلول الموعد أو يدوياً بضغطة واحدة |
| سمات الدردشة المخصصة لكل محادثة | مكتمل | `ChatThemeAndMediaDialogs.kt` + `ChatDetailScreen.kt` | 6 سمات واتساب حديثة تطبق على فقاعات الإرسال وخلفية المحادثة وتحفظ محلياً |
| معرض الوسائط والروابط والمستندات (`Media, Links & Docs`) | مكتمل | `ChatThemeAndMediaDialogs.kt` + `ChatDetailScreen.kt` | 3 تبويبات حقيقية مستخرجة من رسائل المحادثة مع فحص أمان محلي للروابط |
| كاشف الروابط المشبوهة ومحاولات التصيد (على الجهاز فقط) | مكتمل | `SecurityUtils.kt` + `ChatDetailScreen.kt` | ينبّه محلياً على الروابط المختصرة أو IP المباشر أو عبارات التصيد دون إرسال النص للخادم |
| إشعارات مخصصة وكتم لكل محادثة (8 ساعات / أسبوع / دائماً) | مكتمل | `ChatNotificationsDialog.kt` + `MainActivity.kt` | يحترم الكتم والأولوية والاهتزاز وإخفاء معاينة شاشة القفل فعلياً عند وصول التنبيه |
| مدير التخزين وإدارة البيانات الفعلي | مكتمل | `StorageManagerDialog.kt` + `SettingsTab.kt` | يقرأ الحجم الحقيقي للمؤقتة وملفات التطبيق مع شريط توزيع نسبي وتنظيف فوري وعرض المحادثات النشطة |
| تصدير المحادثات (`.txt` / `.json`) عبر Share Sheet | مكتمل | `ChatExportAndStarredDialogs.kt` + `ChatDetailScreen.kt` | خيارات تضمين التوقيت وأسماء المرسلين ومعاينة فورية ومشاركة آمنة بدون صلاحيات تخزين |
| مركز المحادثات المثبتة والرسائل المميزة بنجمة | مكتمل | `ChatExportAndStarredDialogs.kt` + `MainActivity.kt` | بحث سريع وفتح مباشر للمحادثات المثبتة/المفضلة والرسائل المميزة من المحادثة المفتوحة |
| بطاقة التواصل الشخصية ومشاركة المعرّف | مكتمل | `ContactCardAndTimerDialogs.kt` + `SettingsTab.kt` | بطاقة ملف شخصي أنيقة مع شارة هوية بصرية ونسخ/مشاركة `@username` (ليست رمز QR قياسي قابل للمسح) |
| مؤقت الرسائل ذاتية الاختفاء الافتراضي (إيقاف / 24س / 7أ / 90ي) | مكتمل (تفضيل محلي) | `ContactCardAndTimerDialogs.kt` + `PreferencesRepository.kt` | محفوظ في DataStore ومشمول في النسخة الاحتياطية v3 |
| تسجيل الدخول والتسجيل وOTP (Brevo) | مكتمل | Node.js + Brevo | كلمات مرور `scrypt` + جلسات Bearer (يتطلب تشغيل `/server`) |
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
| لوحة إدارة المالك الحصرية | مكتمل | `OWNER_EMAIL` + `owner-admin-android` | مزامنة الألوان الحديثة مع تطبيق المستخدم |
| التشفير E2EE الكامل (Signal Protocol) | غير منفّذ بعد | موثّق في `SECURITY_NOTES.md` | `e2eeImplemented: false` بصدق — يحتاج بروتوكول تبادل مفاتيح حقيقي |
| Passkeys / WebAuthn وبوابات الدفع | غير منفّذ بعد | — | يتطلب خادم WebAuthn ومزود دفع معتمد |
| فحص Google Play / Photo Picker | مكتمل | `PickVisualMedia` | بدون صلاحيات تخزين واسعة |
