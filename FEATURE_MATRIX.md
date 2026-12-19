# مصفوفة الميزات — Dark Chat (Supabase Edition)

| الميزة | الحالة في `:app` | البنية في Supabase |
| --- | --- | --- |
| المصادقة (بريد + كلمة مرور + JWT Refresh) | مفعّلة بالكامل | GoTrue REST (`/auth/v1/*`) + DataStore |
| الملف الشخصي ودليل المستخدمين | مفعّلة بالكامل | `profiles` + `public_profiles` + RLS |
| المحادثات الفردية والمجموعات والرسائل | مفعّلة بالكامل | `conversations` + `messages` + Realtime |
| الرد، التعديل، الحذف للجميع، التثبيت، التفاعلات، الاستطلاعات | مفعّلة بالكامل | `messages` (`reactions jsonb`, `poll_options text[]`) |
| الحالات (24 ساعة) والقنوات العامة | مفعّلة بالكامل | `statuses` + `channels` + `channel_posts` + RPC |
| المجتمعات | مفعّلة بالكامل | `communities` + RLS |
| سجل المكالمات | مفعّل (بدون مكالمات وهمية) | `calls` — البث الحي يحتاج WebRTC TURN/SFU |
| الخصوصية، الحظر، الأجهزة المرتبطة | مفعّلة بالكامل | `profiles` + `blocked_users` + `linked_devices` |
| البلاغات ومركز الإدارة وسجل التدقيق | مفعّلة بالكامل | `reports` + `admin_logs` + `public.is_admin()` |
| العربية RTL + الإنجليزية LTR + داكن/فاتح | مفعّلة بالكامل | DataStore + Compose `LayoutDirection` |
| رفع الوسائط / Push Notifications / Phone OTP | موثّقة للإنتاج | Supabase Storage + Edge Functions + FCM |
