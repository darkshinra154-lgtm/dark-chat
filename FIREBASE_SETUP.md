# إعداد Firebase لتطبيق Dark Chat

تمت إعادة تطبيق **Dark Chat** بالكامل إلى **Firebase** (Cloud Firestore + Firebase Auth عبر Google Sign-In/Credential Manager).

## الموارد المُعدّة تلقائياً
- **Firebase Project ID**: `project-8f566857-33aa-420e-8e7`
- **Firestore Database ID (Named DB)**: `ai-studio-android-darkchat-34bc5513-499d-4259-b76c-cb5fb7a43dfd`
- **Package Name**: `com.aistudio.darkchat.xkrmzq`
- **Google Sign-In**: مفعّل عبر Jetpack `CredentialManager` باستخدام `R.string.default_web_client_id` المولّد تلقائياً من `app/google-services.json`.

## ملفات الأمان والفهارس
- `firestore.rules`: قواعد Zero-Trust للمستخدمين، المحادثات، الرسائل، المجتمعات، القنوات، الحالات، سجل المكالمات، البلاغات، وسجل الإدارة غير القابل للتعديل (`adminLogs`).
- `firestore.indexes.json`: الفهارس المركّبة لجميع الاستعلامات.
- `firebase.json`: مهيّأ على قاعدة البيانات المسمّاة فقط (ومنفذ المحاكي `8085`).
- `firestore.test.js`: اختبارات وحدة لقواعد الأمان عبر `@firebase/rules-unit-testing`.

## الميزات الاختيارية للإنتاج
- **Firebase Storage**: لتخزين الوسائط والصور والفيديو مع قواعد صلاحيات مطابقة للمحادثات.
- **Firebase Cloud Messaging (FCM) & Cloud Functions**: لإرسال الإشعارات الفورية والعمليات الموثوقة.
- **Phone OTP**: فعّل مزوّد Phone من Firebase Console عند الحاجة.
- **WebRTC Calls**: يتطلب البث الصوتي/المرئي المباشر خادم STUN/TURN (وSFU للمجموعات الكبيرة).

## نسخة CodeAssist (Java 17 + XML)
توجد داخل `codeassist-android/` مع `DarkChatFirestoreRepository.java`. انسخ `app/google-services.json` إلى `codeassist-android/app/` عند التصدير إلى CodeAssist.
