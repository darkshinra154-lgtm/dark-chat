'use strict';

const MENTION_REGEX = /(^|[\s،,.;:!?()[\]])@(ai|ذكاء|مساعد|ديجيتال|digital|assistant)(?=$|[\s،,.;:!?()[\]])/i;

function detectAiMention(text) {
  if (!text || typeof text !== 'string') return false;
  return MENTION_REGEX.test(text);
}

function stripAiMention(text) {
  return String(text || '')
    .replace(/@(ai|ذكاء|مساعد|ديجيتال|digital|assistant)/gi, '')
    .replace(/\s+/g, ' ')
    .trim();
}

function isAiConfigured() {
  return Boolean(process.env.GEMINI_API_KEY && process.env.GEMINI_API_KEY.trim());
}

async function generateAiReply({ prompt, contextMessages = [], chatTitle = '' }) {
  const apiKey = (process.env.GEMINI_API_KEY || '').trim();
  const model = (process.env.GEMINI_MODEL || 'gemini-2.5-flash').trim();
  const cleanPrompt = stripAiMention(prompt) || 'كيف يمكنني مساعدتك؟';

  if (!apiKey) {
    return {
      configured: false,
      text: 'المساعد الذكي جاهز للرد داخل المجموعات والدردشات، لكن مفتاح GEMINI_API_KEY غير مضبوط بعد على الخادم. أضفه في إعدادات البيئة ثم جرّب المنشن @ai مجددًا.'
    };
  }

  const contextLines = contextMessages
    .slice(-12)
    .map((m) => `${m.senderName || 'عضو'}: ${m.text || m.type}`)
    .join('\n');

  const systemInstruction = [
    'أنت مساعد ذكي مدمج داخل تطبيق المراسلة العربي "ديجيتال شات".',
    'أجب بلغة المستخدم (العربية افتراضيًا) بإيجاز ووضوح وأسلوب ودّي راقٍ ومناسب للدردشات والمجموعات.',
    chatTitle ? `اسم المحادثة الحالية: ${chatTitle}` : ''
  ].filter(Boolean).join('\n');

  const userContent = contextLines
    ? `سياق آخر الرسائل:\n${contextLines}\n\nالطلب الحالي:\n${cleanPrompt}`
    : cleanPrompt;

  const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(apiKey)}`;
  const resp = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      systemInstruction: { parts: [{ text: systemInstruction }] },
      contents: [{ role: 'user', parts: [{ text: userContent }] }],
      generationConfig: { temperature: 0.6, maxOutputTokens: 700 }
    })
  });

  if (!resp.ok) {
    throw new Error(`AI_UPSTREAM_${resp.status}`);
  }
  const data = await resp.json();
  const text = data?.candidates?.[0]?.content?.parts?.map((p) => p.text || '').join('').trim();
  return {
    configured: true,
    text: text || 'لم أتمكن من صياغة رد مناسب الآن، حاول إعادة صياغة سؤالك.'
  };
}

module.exports = { detectAiMention, stripAiMention, isAiConfigured, generateAiReply };
