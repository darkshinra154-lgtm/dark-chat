# دليل إعداد وربط Firebase الكامل — Dark Chat

## 1. المعلومات المُهيأة تلقائياً
- **Package Name (`applicationId`)**: `com.aistudio.darkchat.xkrmzq`
- **Firebase Project ID**: `project-8f566857-33aa-420e-8e7`
- **Named Firestore Database ID**: `ai-studio-android-darkchat-34bc5513-499d-4259-b76c-cb5fb7a43dfd`
- **مفعّل حالياً**:
  - Cloud Firestore (Enterprise Edition)
  - Firebase Authentication (Google Sign-In via Credential Manager)
  - `app/google-services.json` (مسجّل به SHA-1 / SHA-256 لمفتاح التوقيع التجريبي)
  - `firestore.rules` (Zero-Trust) و `firestore.indexes.json`

## 2. مكان ملف `google-services.json` لـ CodeAssist
ضع ملف `google-services.json` الحقيقي داخل المسار التالي في مشروع CodeAssist:
`codeassist-android/app/google-services.json`
لا تضع مفاتيح Service Account أو Admin SDK داخل APK أبداً.

## 3. الخدمات الإضافية التي تتطلب تفعيلاً يدوياً من Firebase Console

### Phone Authentication (OTP)
1. افتح Firebase Console → Authentication → Sign-in method.
2. فعّل **Phone**.
3. تأكد من إضافة SHA-1 و SHA-256 في إعدادات تطبيق Android.
4. لا تخزن رمز OTP داخل Firestore من جهة العميل.

### Firebase Storage (الوسائط والصور والفيديو والتسجيلات الصوتية)
1. فعّل Storage من Firebase Console.
2. طبّق قواعد الأمان المرجعية الموجودة في `storage.rules`.
3. استخدم الرفع والاستئناف عبر SDK الرسمي بدل تخزين Base64 داخل Firestore.

### Firebase Realtime Database (Online Presence / Typing / Call Signaling)
1. أنشئ قاعدة Realtime Database من Firebase Console.
2. طبّق قواعد الأمان المرجعية الموجودة في `database.rules.json`.
3. استخدم `onDisconnect()` لتحديث حالة الاتصال وآخر ظهور لحظياً بأقل تكلفة.

### Firebase Cloud Messaging (FCM) و Cloud Functions
- **ملاحظة مالية مهمة**: نشر Cloud Functions قد يتطلب الترقية إلى خطة **Firebase Blaze (Pay-as-you-go)** وإعداد الفوترة (Billing). الخدمة ليست مجانية بلا حدود.
- لا ترسل إشعارات FCM الحساسة مباشرةً من التطبيق بمفاتيح سرية؛ استخدم Cloud Functions السحابية لإرسال الإشعارات، وتنظيف الحالات المنتهية بعد 24 ساعة، وتعيين Custom Claims للمسؤولين، وحظر الحسابات إدارياً.

### Firebase App Check (Play Integrity)
1. في الإنتاج، فعّل Play Integrity من Firebase Console → App Check.
2. أضف SHA-256 لشهادة الإصدار (Release Keystore).

### WebRTC للمكالمات الصوتية والمرئية
- يمكن استخدام Realtime Database أو Firestore كقناة إشارات (Signaling) فقط.
- لنقل الصوت والفيديو فعلياً تحتاج إلى خوادم **STUN/TURN** (مثل coturn أو مزود متخصص).
- لمكالمات المجموعات واسعة النطاق تحتاج إلى **SFU** (مثل LiveKit أو Janus أو mediasoup).
