# دليل الأداء والتكلفة — Dark Chat (Firebase Quotas)

> **تنبيه**: خدمة Firebase ليست مجانية بلا حدود. راجع تسعير Cloud Firestore Enterprise وFirebase Blaze Plan قبل الإطلاق التجاري.

## العمليات التي تولّد قراءات وكتابات
- **قائمة المحادثات**: استعلام واحد بحد أقصى `limit(50)` ومستمع لحظي يُغلق تلقائياً عند مغادرة الشاشة (`SharingStarted.WhileSubscribed(5000)`).
- **الرسائل**: لكل محادثة Subcollection مستقل (`conversations/{id}/messages`) مع `limit(60)` و`memberUids` مكررة لتجنب `get()` داخل `allow list`.
- **الحالات والقنوات والمجتمعات**: استعلامات مقيدة بالفهارس (`firestore.indexes.json`) وبحدود `limit(30–50)`.
- **مركز الإدارة**: لا تُفعّل مستمعات البلاغات أو المستخدمين أو السجلات إلا إذا تحقق `isAdmin == true`.

## تحسينات مطبّقة لحماية الحصص (Quotas)
1. **عدم تضخيم المستندات**: كل رسالة مستند مستقل بدل تخزين مصفوفة ضخمة داخل مستند المحادثة.
2. **منع القراءات العشوائية**: لا توجد `get()`/`exists()` داخل قواعد `allow list`.
3. **عدم تحديث Presence داخل Firestore كل ثانية**: استخدم Firebase Realtime Database مع `onDisconnect()` عند التفعيل.
4. **إلغاء المستمعات عند تسجيل الخروج**: عزل الجلسة داخل `key(uid)` مع `NonCancellable` أثناء `signOut()`.
5. **لا Base64 في Firestore**: الوسائط الكبيرة يجب أن تُرفع إلى Firebase Storage بعد تفعيله.
