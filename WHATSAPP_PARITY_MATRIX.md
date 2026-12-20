# WHATSAPP_PARITY_MATRIX — Dark Chat

| الميزة | الحالة | ملفات الخادم | ملفات Android |
| --- | --- | --- | --- |
| المصادقة + Brevo OTP + استعادة كلمة المرور | مكتملة | `server/lib/authRoutes.js`, `server/lib/brevo.js` | `AuthScreen.kt`, `AuthProfileRepository.kt` |
| قائمة المحادثات + الفلاتر + التثبيت + الأرشفة + Chat Lock | مكتملة | `server/lib/appRoutes.js` | `ChatsTab.kt`, `PrivacySecurityDialogs.kt` |
| الرسائل + Idempotency + Pagination + Read Receipts + Starred + Keep | مكتملة | `server/lib/appRoutes.js` | `ChatDetailScreen.kt`, `MessagingRepository.kt` |
| رفع/تنزيل الوسائط الحقيقية + View Once (`FLAG_SECURE`) | مكتملة | `server/lib/mediaRoutes.js` | `MediaViewerDialog.kt`, `ServerApiClient.kt` |
| تسجيل وتشغيل الرسائل الصوتية (`1x`/`1.5x`/`2x`) | مكتملة | `server/lib/mediaRoutes.js` | `VoiceMessageComponents.kt` |
| إدارة المجموعات + الأدوار + Member Tags + طلبات الانضمام + تدوير الرابط | مكتملة | `server/lib/groupFeatureRoutes.js` | `GroupInfoScreen.kt` |
| الاستطلاعات المتقدمة (متعدد، مخفي، مهلة، تعديل سؤال 15د) | مكتملة | `server/lib/appRoutes.js` | `ChatDetailScreen.kt` |
| الأحداث + RSVPs + إضافة إلى التقويم | مكتملة | `server/lib/groupFeatureRoutes.js` | `ChatEventsSheet.kt` |
| الحالات (24 ساعة + حالات المجموعات) | مكتملة | `server/lib/appRoutes.js` | `UpdatesTab.kt` |
| القنوات + تثبيت منشور + إحصاءات إدارية خاصة | مكتملة | `server/lib/appRoutes.js`, `server/lib/groupFeatureRoutes.js` | `UpdatesTab.kt` |
| المجتمعات | جزئية | `server/lib/appRoutes.js` | `CommunitiesTab.kt` |
| إشارات المكالمات + LiveKit Token + Voice Chats | جزئية (بدون `.so` SDK) | `server/lib/livekit.js`, `server/lib/groupFeatureRoutes.js` | `CallsTab.kt`, `ActiveCallOverlay.kt` |
| الأجهزة المرتبطة عبر QR/كود وإلغاء الجلسة | مكتملة | `server/lib/groupFeatureRoutes.js` | `LinkedDevicesDialog.kt` |
| البحث الشامل | مكتملة | `server/lib/groupFeatureRoutes.js` | `GlobalSearchDialog.kt` |
| قفل التطبيق + فحص الخصوصية + تصدير البيانات + حذف الحساب | مكتملة | `server/lib/groupFeatureRoutes.js` | `PrivacySecurityDialogs.kt`, `SettingsTab.kt` |
| E2EE Signal Protocol | مؤجلة (غير منفذة) | — | — |
| FCM Push والتطبيق مغلق | محجوبة بإعداد خارجي | — | — |
