# مصفوفة الميزات — Dark Chat (Firebase Edition)

| الميزة | الحالة في `:app` | البنية في Firebase |
| --- | --- | --- |
| المصادقة (Google Sign-In / Credential Manager) | مفعّلة بالكامل | Firebase Auth + `default_web_client_id` |
| الملف الشخصي ودليل المستخدمين | مفعّلة بالكامل | `users` + `publicProfiles` |
| المحادثات الفردية والمجموعات والرسائل | مفعّلة بالكامل | `conversations` + `messages` (مع `memberUids`) |
| الرد، التعديل، الحذف للجميع، التثبيت، التفاعلات، الاستطلاعات | مفعّلة بالكامل | `conversations/{id}/messages` |
| الحالات (24 ساعة) والقنوات العامة | مفعّلة بالكامل | `statuses` + `channels` + `posts` |
| المجتمعات | مفعّلة بالكامل | `communities` |
| سجل المكالمات | مفعّل (بدون مكالمات وهمية) | `calls` — البث الحي يحتاج WebRTC TURN/SFU |
| الخصوصية، الحظر، الأجهزة المرتبطة | مفعّلة بالكامل | `users/{uid}/blocked` + `devices` |
| البلاغات ومركز الإدارة وسجل التدقيق | مفعّلة بالكامل | `reports` + `adminLogs` + `isAdmin()` |
| العربية RTL + الإنجليزية LTR + داكن/فاتح | مفعّلة بالكامل | DataStore + Compose `LayoutDirection` |
| رفع الوسائط / FCM / Phone OTP | موثّقة للإنتاج | Firebase Storage + Cloud Functions + Console |
