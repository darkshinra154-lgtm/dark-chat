# Dark Chat — Supabase Edition

تطبيق مراسلة فورية متكامل لنظام Android بمسارين:
1. **التطبيق الحي القابل للتشغيل (`:app`)**: Kotlin + Jetpack Compose + Material 3 + **Supabase (PostgreSQL + Auth + PostgREST + Realtime WebSockets)** مع دعم العربية RTL افتراضياً والإنجليزية LTR، وسمات Obsidian Signal (داكن/فاتح/نظام).
2. **نسخة CodeAssist (`codeassist-android/`)**: هيكلة Java 17 + XML + Gradle Groovy + `OkHttp` متوافقة مع CodeAssist.

## الميزات الرئيسية
- **المصادقة**: تسجيل الدخول وإنشاء الحساب عبر البريد الإلكتروني وكلمة المرور (Supabase Auth + تجديد JWT تلقائي).
- **المحادثات**: محادثات فردية ومجموعات، ردود، تعديل، حذف للجميع، تثبيت، تفاعلات JSONB، استطلاعات، تنسيق نصوص، فلاتر وبحث، وتحديثات Realtime.
- **التحديثات**: حالات 24 ساعة وقنوات عامة مع متابعة ومنشورات وتفاعل ذرّي عبر RPC.
- **المجتمعات والمكالمات**: إنشاء المجتمعات وأكواد الدعوة، وسجل مكالمات محفوظ في PostgreSQL (مع إشعار صريح بأن البث المباشر يتطلب خادم WebRTC TURN).
- **الخصوصية والإدارة**: إعدادات الخصوصية، المستخدمون المحظورون، الأجهزة المرتبطة، البلاغات، ومركز إدارة مقفول بصلاحية RLS (`public.is_admin()`).

## خطوات التشغيل
تم ضبط `SUPABASE_URL` و `SUPABASE_ANON_KEY` (المفتاح العام القابل للنشر) مباشرةً داخل `app/src/main/java/com/example/core/SupabaseConfig.kt`. راجع [SUPABASE_SETUP.md](./SUPABASE_SETUP.md) لتنفيذ `supabase/schema.sql` في Supabase SQL Editor.
