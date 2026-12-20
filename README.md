# Dark Chat — Firebase Edition

تطبيق مراسلة فورية متكامل لنظام Android بمسارين:
1. **التطبيق الحي القابل للتشغيل (`:app`)**: Kotlin + Jetpack Compose + Material 3 + **Cloud Firestore (Named DB) + Google Sign-In (Jetpack Credential Manager)** مع العربية RTL افتراضياً والإنجليزية LTR، وسمات Obsidian Signal (داكن/فاتح/نظام).
2. **نسخة CodeAssist (`codeassist-android/`)**: هيكلة Java 17 + XML + Gradle Groovy + Firebase Firestore/Auth متوافقة مع CodeAssist.

## الميزات الرئيسية
- **المصادقة**: تسجيل الدخول بحساب Google عبر `CredentialManager` مع تسجيل دخول صامت تلقائي عند الفتح.
- **المحادثات**: محادثات فردية ومجموعات، ردود، تعديل، حذف للجميع، تثبيت، تفاعلات، استطلاعات، تنسيق نصوص، فلاتر وبحث، وتزامن لحظي عبر `snapshots()`.
- **التحديثات**: حالات 24 ساعة وقنوات عامة مع متابعة ومنشورات وتفاعل ذرّي.
- **المجتمعات والمكالمات**: إنشاء المجتمعات وأكواد الدعوة، وسجل مكالمات محفوظ في Firestore (مع إشعار صريح بأن البث المباشر يتطلب خادم WebRTC TURN).
- **الخصوصية والإدارة**: إعدادات الخصوصية، المستخدمون المحظورون، الأجهزة المرتبطة، البلاغات، ومركز إدارة محمي بقواعد أمان Firestore (`isAdmin()`).

راجع [FIREBASE_SETUP.md](./FIREBASE_SETUP.md) لتفاصيل المشروع والقواعد والفهارس.
