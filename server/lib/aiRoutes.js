"use strict";

const { cleanString } = require("./security");

const GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta";
const DEFAULT_TEXT_MODEL = "gemini-2.5-flash";
const DEFAULT_IMAGE_MODEL = "gemini-2.0-flash-exp-image-generation";

// Simple in-memory per-user rate limit (requests per minute)
const aiRateBuckets = new Map();
const MAX_AI_REQS_PER_MIN = 20;

function checkRateLimit(uid) {
  const now = Date.now();
  const windowMs = 60_000;
  let list = aiRateBuckets.get(uid) || [];
  list = list.filter((ts) => now - ts < windowMs);
  if (list.length >= MAX_AI_REQS_PER_MIN) return false;
  list.push(now);
  aiRateBuckets.set(uid, list);
  return true;
}

function getGeminiApiKey() {
  return String(process.env.GEMINI_API_KEY || "").trim();
}

function isGeminiConfigured() {
  return Boolean(getGeminiApiKey());
}

function getTextModel() {
  return String(process.env.GEMINI_TEXT_MODEL || DEFAULT_TEXT_MODEL).trim() || DEFAULT_TEXT_MODEL;
}

function getImageModel() {
  return String(process.env.GEMINI_IMAGE_MODEL || DEFAULT_IMAGE_MODEL).trim() || DEFAULT_IMAGE_MODEL;
}

async function callGeminiGenerate({ model, contents, systemInstruction, generationConfig }) {
  const key = getGeminiApiKey();
  if (!key) {
    const err = new Error(
      "ميزة الذكاء الاصطناعي غير مفعّلة على الخادم بعد. أضف GEMINI_API_KEY داخل ملف server/.env ثم أعد تشغيل الخادم."
    );
    err.status = 503;
    throw err;
  }

  const endpoint = `${GEMINI_API_BASE}/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(key)}`;
  const payload = { contents };
  if (systemInstruction) {
    payload.systemInstruction = { parts: [{ text: systemInstruction }] };
  }
  if (generationConfig) {
    payload.generationConfig = generationConfig;
  }

  const resp = await fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });

  const data = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    const apiMsg = (data && data.error && data.error.message) || `Gemini HTTP ${resp.status}`;
    const err = new Error(apiMsg);
    err.status = resp.status >= 400 && resp.status < 600 ? resp.status : 502;
    throw err;
  }
  return data;
}

function extractTextFromResponse(data) {
  const candidates = (data && data.candidates) || [];
  const parts = (candidates[0] && candidates[0].content && candidates[0].content.parts) || [];
  return parts
    .filter((p) => typeof p.text === "string" && p.text.length > 0)
    .map((p) => p.text)
    .join("\n")
    .trim();
}

function extractImageFromResponse(data) {
  const candidates = (data && data.candidates) || [];
  const parts = (candidates[0] && candidates[0].content && candidates[0].content.parts) || [];
  for (const p of parts) {
    if (p.inlineData && p.inlineData.data) {
      return {
        mimeType: p.inlineData.mimeType || "image/png",
        base64: p.inlineData.data,
      };
    }
  }
  return null;
}

async function handleAiRoutes({ req, res, pathname, readJson, sendJson, authCtx }) {
  if (!pathname.startsWith("/api/ai")) return false;
  if (!authCtx) {
    sendJson(res, 401, { error: "يجب تسجيل الدخول لاستخدام الذكاء الاصطناعي." });
    return true;
  }

  const uid = authCtx.user.userId;

  if (pathname === "/api/ai/status" && req.method === "GET") {
    sendJson(res, 200, {
      ok: true,
      configured: isGeminiConfigured(),
      provider: "nodejs-gemini-proxy",
      textModel: getTextModel(),
      imageModel: getImageModel(),
      videoMode: "storyboard",
    });
    return true;
  }

  if (req.method !== "POST") {
    sendJson(res, 405, { error: "Method not allowed" });
    return true;
  }

  if (!checkRateLimit(uid)) {
    sendJson(res, 429, { error: "تم تجاوز الحد المسموح لطلبات الذكاء الاصطناعي في الدقيقة. انتظر قليلاً." });
    return true;
  }

  if (pathname === "/api/ai/chat") {
    const body = await readJson(req);
    const prompt = cleanString(body.prompt, 4000, "");
    const contextSnippet = cleanString(body.contextSnippet, 6000, "");
    const imageBase64 = typeof body.imageBase64 === "string" ? body.imageBase64.trim() : "";
    const imageMime = cleanString(body.imageMime, 60, "image/jpeg");

    if (!prompt && !imageBase64) {
      sendJson(res, 400, { error: "أدخل نصاً أو أرفق صورة." });
      return true;
    }

    const parts = [];
    if (imageBase64) {
      if (imageBase64.length > 6 * 1024 * 1024) {
        sendJson(res, 413, { error: "حجم الصورة المرفقة كبير جداً." });
        return true;
      }
      parts.push({ inlineData: { mimeType: imageMime, data: imageBase64 } });
    }
    const fullText = contextSnippet ? `${contextSnippet}\n\nUser request:\n${prompt}` : prompt;
    parts.push({ text: fullText || "Analyze this image." });

    const data = await callGeminiGenerate({
      model: getTextModel(),
      contents: [{ role: "user", parts }],
      systemInstruction:
        "You are Dark Chat AI powered by Gemini via the user's self-hosted server. Reply clearly, helpfully, and concisely in the user's language (Arabic when asked in Arabic, English when asked in English).",
      generationConfig: { temperature: 0.7, maxOutputTokens: 1600 },
    });

    const text = extractTextFromResponse(data);
    if (!text) {
      sendJson(res, 502, { error: "لم يرجع Gemini نصاً لهذه الرسالة." });
      return true;
    }
    sendJson(res, 200, { ok: true, text, model: getTextModel() });
    return true;
  }

  if (pathname === "/api/ai/voice-reply") {
    const body = await readJson(req);
    const spokenText = cleanString(body.prompt || body.spokenText, 1200, "");
    if (!spokenText) {
      sendJson(res, 400, { error: "النص الصوتي فارغ." });
      return true;
    }
    const data = await callGeminiGenerate({
      model: getTextModel(),
      contents: [{ role: "user", parts: [{ text: spokenText }] }],
      systemInstruction:
        "You are on a live voice call inside Dark Chat. Keep answers conversational, very short (1-3 sentences), natural to speak aloud, with no markdown symbols. Match the user's language (Arabic or English).",
      generationConfig: { temperature: 0.65, maxOutputTokens: 260 },
    });
    const text = extractTextFromResponse(data).replace(/[*#`_]/g, "").trim();
    sendJson(res, 200, { ok: true, text: text || "لم أسمعك بوضوح، هل يمكنك الإعادة؟" });
    return true;
  }

  if (pathname === "/api/ai/summarize") {
    const body = await readJson(req);
    const snippet = cleanString(body.contextSnippet || body.text, 8000, "");
    const isArabic = body.language !== "en";
    if (!snippet) {
      sendJson(res, 400, { error: "لا توجد رسائل لتلخيصها." });
      return true;
    }
    const prompt = isArabic
      ? "لخّص أهم النقاط والقرارات في هذه المحادثة في نقاط قصيرة وواضحة بالعربية:"
      : "Summarize the key points and decisions from this chat in brief bullet points:";
    const data = await callGeminiGenerate({
      model: getTextModel(),
      contents: [{ role: "user", parts: [{ text: `${prompt}\n\n${snippet}` }] }],
      generationConfig: { temperature: 0.4, maxOutputTokens: 900 },
    });
    const text = extractTextFromResponse(data);
    sendJson(res, 200, { ok: true, text });
    return true;
  }

  if (pathname === "/api/ai/image") {
    const body = await readJson(req);
    const prompt = cleanString(body.prompt, 1500, "");
    const sourceBase64 = typeof body.imageBase64 === "string" ? body.imageBase64.trim() : "";
    const sourceMime = cleanString(body.imageMime, 60, "image/jpeg");
    if (!prompt) {
      sendJson(res, 400, { error: "أدخل وصف الصورة المطلوبة." });
      return true;
    }
    const parts = [];
    if (sourceBase64 && sourceBase64.length <= 6 * 1024 * 1024) {
      parts.push({ inlineData: { mimeType: sourceMime, data: sourceBase64 } });
    }
    parts.push({ text: prompt });

    const data = await callGeminiGenerate({
      model: getImageModel(),
      contents: [{ role: "user", parts }],
      generationConfig: { responseModalities: ["TEXT", "IMAGE"] },
    });
    const img = extractImageFromResponse(data);
    if (!img) {
      sendJson(res, 502, {
        error: extractTextFromResponse(data) || "لم يتم إنشاء صورة. جرّب وصفاً مختلفاً أو تحقق من صلاحية نموذج الصور.",
      });
      return true;
    }
    sendJson(res, 200, { ok: true, mimeType: img.mimeType, imageBase64: img.base64, model: getImageModel() });
    return true;
  }

  if (pathname === "/api/ai/video-storyboard") {
    const body = await readJson(req);
    const topic = cleanString(body.topic, 1000, "");
    const style = cleanString(body.style, 80, "cinematic");
    const durationSeconds = Math.max(5, Math.min(120, Number(body.durationSeconds || 15) || 15));
    const isArabic = body.language !== "en";
    if (!topic) {
      sendJson(res, 400, { error: "أدخل فكرة الفيديو." });
      return true;
    }
    const prompt = isArabic
      ? `اكتب سيناريو وقصة مصوّرة (Storyboard) احترافية لفيديو قصير مدته ${durationSeconds} ثانية.\nالفكرة: ${topic}\nالأسلوب البصري: ${style}\nنظّم الناتج في مشاهد مرقّمة تشمل التوقيت، وصف اللقطة وحركة الكاميرا، التعليق الصوتي، والنص الظاهر.`
      : `Write a production-ready short video storyboard (${durationSeconds} seconds).\nConcept: ${topic}\nVisual style: ${style}\nBreak into numbered scenes with timestamp, camera movement & visual prompt, voice-over, and on-screen text.`;

    const data = await callGeminiGenerate({
      model: getTextModel(),
      contents: [{ role: "user", parts: [{ text: prompt }] }],
      generationConfig: { temperature: 0.75, maxOutputTokens: 1600 },
    });
    const text = extractTextFromResponse(data);
    sendJson(res, 200, { ok: true, text, model: getTextModel() });
    return true;
  }

  sendJson(res, 404, { error: "مسار الذكاء الاصطناعي غير موجود." });
  return true;
}

module.exports = {
  handleAiRoutes,
  isGeminiConfigured,
  getTextModel,
  getImageModel,
};
