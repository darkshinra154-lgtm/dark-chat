# Feature Matrix — Dark Chat

| الميزة | الخدمة المستخدمة | الحالة | ملاحظات |
|---|---|---|---|
| تسجيل الدخول عبر Google (Credential Manager) | Firebase Auth | Implemented | `GetSignInWithGoogleOption` + `GetGoogleIdOption` بدون Anonymous Auth |
| الملف الشخصي ودليل المستخدمين بدون PII | Cloud Firestore | Implemented | فصل `users/{uid}` عن `publicProfiles/{uid}` |
| المحادثات الفردية والمجموعات الفورية | Cloud Firestore | Implemented | مستمعات حية، Pagination، فلاتر (الكل/غير مقروءة/المفضلة/المجموعات/المؤرشفة) |
| الرد والاقتباس والتعديل والحذف للجميع والتثبيت والتفاعلات | Cloud Firestore | Implemented | محمية بـ `firestore.rules` مع فحص `affectedKeys()` |
| تنسيق النصوص (`*عريض*`, `_مائل_`, `~مشطوب~`, `` `كود` ``) | Client Compose | Implemented | عرض فوري داخل فقاعات الرسائل |
| استطلاعات الرأي داخل المحادثات | Cloud Firestore | Implemented | إنشاء وعرض خيارات الاستطلاع داخل المحادثة |
| الحالات (24 ساعة) مع المشاهدات والتفاعلات | Cloud Firestore | Implemented | تنظيف الخادم الدوري يتطلب Cloud Functions (مُوثّق) |
| القنوات العامة والمتابعة والنشر والتفاعلات | Cloud Firestore | Implemented | التحقق من صلاحيات المشرف والتوثيق الإداري |
| المجتمعات وأكواد الدعوة والإعلانات | Cloud Firestore | Implemented | بطاقات مجتمعات حية مرتبطة بقاعدة البيانات |
| الإعدادات: العربية RTL / الإنجليزية LTR + الوضع الداكن والفاتح | DataStore Preferences | Implemented | حفظ فوري وتبديل لحظي لاتجاه الواجهة والألوان |
| إعدادات الخصوصية وقائمة المحظورين والأجهزة المرتبطة | Cloud Firestore | Implemented | معزولة بالكامل لكل `uid` |
| تقديم البلاغات ومركز الإدارة (مستخدمين/بلاغات/قنوات/سجل تدقيق) | Cloud Firestore | Implemented | مقيد بـ `admins/{uid}` والبريد الموثق + `adminLogs` غير قابل للتعديل |
| سجل المكالمات (Call History) | Cloud Firestore | Implemented | يخزن السجل فعلياً دون مكالمات وهمية |
| المكالمات الصوتية والمرئية المباشرة (WebRTC) | TURN/SFU + Signaling | Needs Configuration | يتطلب خوادم STUN/TURN وSFU (مُوثّق في `FIREBASE_SETUP.md`) |
| Phone OTP Authentication | Firebase Auth (Phone) | Needs Configuration | يتطلب التفعيل اليدوي من Firebase Console |
| رفع الوسائط والملفات الكبيرة | Firebase Storage | Needs Configuration | قواعد `storage.rules` جاهزة للتفعيل اليدوي |
| Online Presence / Typing Indicator | Firebase RTDB | Needs Configuration | قواعد `database.rules.json` جاهزة للتفعيل اليدوي |
| إشعارات الدفع FCM والعمليات المجدولة | FCM + Cloud Functions | Needs Configuration | يتطلب Firebase Blaze وBilling |
| التشفير الطرفي (E2EE) | Signal Protocol / Audited Lib | Not Implemented | لم يُدّعَ تنفيذه حفاظاً على الأمان والشفافية |
| هيكلة Java 17 + XML المتوافقة مع CodeAssist | Android Gradle Groovy | Documented Blueprint | متوفرة في `/codeassist-android/` |
