# إعداد Supabase لتطبيق Dark Chat

تم تحويل تطبيق **Dark Chat** بالكامل من Firebase إلى **Supabase** (PostgreSQL + Auth + PostgREST + Realtime WebSockets).

## 1. إنشاء قاعدة البيانات وسياسات الأمان (RLS)
1. أنشئ مشروعاً جديداً في [Supabase Dashboard](https://supabase.com/dashboard).
2. افتح **SQL Editor** والصق كامل محتوى الملف `supabase/schema.sql` ثم اضغط **Run**.
3. ينشئ السكربت الجداول التالية مع **Zero-Trust Row Level Security**:
   - `admins` (دالة `public.is_admin()` تمنح صلاحية الإدارة للبريد `darkshinra154@gmail.com` أو أي مستخدم مضاف جدولياً)
   - `profiles` و `public_profiles`
   - `blocked_users` و `linked_devices`
   - `conversations` و `messages`
   - `communities` و `channels` و `channel_posts`
   - `statuses` و `calls`
   - `reports` و `admin_logs`
   - دالة RPC الذرّية `public.increment_channel_post_reaction(p_post_id uuid)`
   - تفعيل **Realtime** للجداول: `conversations`, `messages`, `channels`, `channel_posts`, `statuses`.

## 2. إضافة المفاتيح في AI Studio Secrets
لا تضع المفاتيح داخل الكود أو `local.properties`. أضف المفتاحين التاليين في **لوحة Secrets داخل AI Studio**:
- `SUPABASE_URL` — مثال: `https://xxxxxxxxxxxx.supabase.co`
- `SUPABASE_ANON_KEY` — المفتاح العام (`anon` / `publishable`) من **Project Settings → API**

يُحقَن المفتاحان تلقائياً وقت البناء عبر `Secrets Gradle Plugin` داخل `BuildConfig.SUPABASE_URL` و `BuildConfig.SUPABASE_ANON_KEY`.

## 3. إعداد المصادقة (Auth)
- التطبيق يدعم الآن **البريد الإلكتروني وكلمة المرور** (`Sign In` / `Sign Up`) عبر Supabase GoTrue REST مع تجديد تلقائي للـ JWT وحفظ الجلسة في DataStore.
- لتسريع التجربة يمكن تعطيل *Confirm email* مؤقتاً من **Authentication → Providers → Email** أو تأكيد الحساب عبر رسالة البريد الإلكتروني.
- لإضافة Google Sign-In أو Phone OTP لاحقاً: فعّل المزوّد في **Authentication → Providers** ثم أرسل رمز الهوية إلى `/auth/v1/token?grant_type=id_token`.

## 4. الميزات الاختيارية للإنتاج
- **Supabase Storage**: إنشاء Buckets خاصة (`avatars`, `chat-media`) مع سياسات RLS لرفع الصور والفيديو والملفات الصوتية.
- **Push Notifications**: ربط Supabase Database Webhooks مع **Edge Function** ترسل إشعارات FCM v1.
- **WebRTC Calls**: يتطلب البث الصوتي والمرئي الفعلي خادم **STUN/TURN** (مثل Coturn أو Cloudflare Calls) وخادم **SFU** (مثل LiveKit) للمكالمات الجماعية.

## 5. نسخة CodeAssist (Java 17 + XML)
المجلد `codeassist-android/` يحتوي على هيكلة Java 17 + XML + `OkHttp` (`DarkChatSupabaseRepository.java`) المتوافقة مع CodeAssist. ضع `SUPABASE_URL` و `SUPABASE_ANON_KEY` داخل `codeassist-android/app/build.gradle` عند تصديره.
