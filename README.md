# Dark Chat — Firebase Android Edition

تطبيق مراسلة فورية أصلي لنظام Android يعتمد بالكامل على خدمات **Firebase** دون أي خادم Node.js محلي أو موقع ويب.

## المساران المعماريان داخل هذا المستودع

1. **التطبيق الفعلي القابل للتشغيل والمعاينة المباشرة (`app/`)**:
   - مبني بـ **Kotlin + Jetpack Compose + Material 3** ليعمل مباشرة في Streaming Emulator داخل AI Studio.
   - مربوط فعلياً بـ **Cloud Firestore** (قاعدة بيانات مسماة مخصصة) و**تسجيل الدخول عبر Google (Jetpack Credential Manager)**.
   - يدعم العربية (**RTL**) كلغة افتراضية مع مبدّل فوري للإنجليزية (**LTR**)، والوضعين الداكن والفاتح (Obsidian Signal Minimal).

2. **حزمة القوالب المتوافقة مع CodeAssist (`codeassist-android/`)**:
   - مشروع **Java 17 + XML Layouts + ViewBinding + Gradle Groovy** مستقل وجاهز كنقطة انطلاق للاستيراد داخل CodeAssist على الهاتف.

## الملفات المرجعية
- `FIREBASE_SETUP.md` — دليل ربط Firebase الكامل (Phone OTP, Storage, RTDB, FCM, App Check, Cloud Functions, WebRTC STUN/TURN).
- `FEATURE_MATRIX.md` — جدول شفاف يوضح حالة كل ميزة دون مبالغة أو وظائف وهمية.
- `COST_AND_PERFORMANCE.md` — إرشادات الأداء وترشيد قراءات/كتابات Firestore.
- `firestore.rules` / `firestore.indexes.json` / `storage.rules` / `database.rules.json` / `firebase-blueprint.json`.
