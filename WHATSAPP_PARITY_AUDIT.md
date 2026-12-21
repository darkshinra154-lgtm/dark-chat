# WHATSAPP_PARITY_AUDIT — Dark Chat

## 1. الحالة المعمارية الفعلية (بعد إلغاء Firebase نهائياً)
- **التطبيق**: `Dark Chat` (`applicationId = com.aistudio.darkchat.xkrmzq`, `namespace = com.example`) مبني بـ Kotlin وJetpack Compose وMaterial 3.
- **إلغاء Firebase الكامل**: تم حذف إضافة `google-services`، واعتماديات `firebase-bom` / `firebase-ai` / `firebase-appcheck-*`، وملفات `app/google-services.json` و`firebase_applet_config.xml` و`AppCheckInit.kt`، والملفات التاريخية غير المستخدمة في جذر المشروع (`firebase.json`, `firestore.*`, `storage.rules`, `database.rules.json`, `firebase-blueprint.json`).
- **الخادم الفعلي**: خادم Node.js موحّد في `server/` (جاهز لـ Termux والنطاق العام عبر ngrok) بتخزين JSON ذري وملفات وسائط ثنائية وبث لحظي SSE وBrevo OTP ومكالمات LiveKit ووكيل Gemini آمن.
- **الإشعارات بدون FCM**: تعمل عبر قناة SSE الحية داخل التطبيق + عامل `WorkManager` دوري (`BackgroundSyncWorker`) يقرأ `GET /api/sync/notifications?since=<ts>` مع 4 قنوات إشعارات أندرويد مستقلة.

## 2. الإصلاحات الحرجة المُنجزة
- **خطأ `Default FirebaseApp is not initialized`**: زال نهائياً بحذف Firebase وتحويل الذكاء الاصطناعي إلى وكيل خادم Node.js (`/api/ai/*`).
- **علامة غير مقروء بعد الخروج من المحادثة**: يتم حساب `unreadCount` لكل مستخدم على حدة عبر `unreadByUid` في الخادم، مع تصفيره فور الإرسال أو فتح المحادثة.
- **إبقاء الدردشات المؤرشفة**: تمت إضافة `archivedByUid` و`keepArchivedByUid` في الخادم ومفتاح تبديل في الإعدادات.
- **التنقل الرئيسي**: 4 تبويبات رئيسية (`الدردشات`, `التحديثات`, `المجتمعات`, `المكالمات`) + زر AI عائم اختياري يخضع لمفتاح تفعيل المستخدم في الإعدادات.

## 3. ما هو حقيقي الآن وما هو قيد التطوير المستقبلي
- **حقيقي ويعمل**: المصادقة والجلسات، الدردشات والمجموعات والصلاحيات وطلبات الانضمام وألقاب الأعضاء، روابط الدعوة الكاملة، روابط المكالمات وغرفة الضيوف، ردود ضيوف الفعاليات، حزم الملصقات، مكالمات LiveKit، البث اللحظي SSE ومزامنة الخلفية، وكيل Gemini عبر الخادم (يتطلب `GEMINI_API_KEY` في `server/.env` فقط)، لوحة المالك الحصرية (`OWNER_EMAIL`).
- **غير مدّعى كمنجز بالكامل**: التشفير من طرف إلى طرف E2EE (`e2eeImplemented: false`)، إشعارات FCM (`fcmPushEnabled: false`)، رفع ملفات بحجم 2GB، توليد فيديو Veo المباشر (يعمل حالياً كسيناريو Storyboard جاهز).
