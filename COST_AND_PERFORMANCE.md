# التكلفة والأداء — Dark Chat (Supabase Edition)

- **طبقة الاتصال**: يستخدم `:app` مكتبة **OkHttp + `org.json`** مباشرةً بدون إضافة SDK ثقيل، ما يحافظ على حجم APK صغير وبناء سريع متوافق مع Kotlin الحديثة وCodeAssist (Java 17).
- **المزامنة اللحظية**: اتصال WebSocket واحد مشترك (`Phoenix Channels v1.0.0`) يستمع لتغييرات `postgres_changes` مع آلية Fallback poll لطيفة عند انقطاع الشبكة.
- **تحسين الاستعلامات**:
  - فهرس `GIN` على `conversations.member_uids`.
  - فهرس مركّب على `messages(conversation_id, created_at asc)`.
  - حدود `limit` واضحة على جميع استعلامات PostgREST.
- **تحسين التكلفة في Supabase**:
  - الخطة المجانية تكفي للنموذج الأولي والمختبرات (500MB PostgreSQL، 50k MAU).
  - يُنصح بإبقاء سياسات RLS محصورة على `auth.uid()` واستخدام `increment_channel_post_reaction` RPC لتفادي تضارب التحديثات.
  - المكالمات الجماعية والوسائط الكبيرة تحتاج خدمات متخصصة (Cloudflare Calls / LiveKit + Supabase Storage CDN).
