"use strict";

const { cleanString, newId } = require("./security");

const GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta";
const DEFAULT_TEXT_MODEL = "gemini-3.5-flash-lite";
const DEFAULT_FALLBACK_MODEL = "gemini-2.5-flash";
const DEFAULT_IMAGE_MODEL = "gemini-nano-banana-2.1";
const ALLOWED_THINKING_LEVELS = new Set(["minimal", "low", "medium", "high"]);

// Simple in-memory per-user rate limit (requests per minute)
const aiRateBuckets = new Map();
const MAX_AI_REQS_PER_MIN = 25;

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

function getFallbackTextModel() {
  return String(process.env.GEMINI_FALLBACK_MODEL || DEFAULT_FALLBACK_MODEL).trim() || DEFAULT_FALLBACK_MODEL;
}

function getImageModel() {
  return String(process.env.GEMINI_IMAGE_MODEL || DEFAULT_IMAGE_MODEL).trim() || DEFAULT_IMAGE_MODEL;
}

function useInteractionsApi() {
  const flag = String(process.env.GEMINI_USE_INTERACTIONS || "true").trim().toLowerCase();
  return flag !== "false" && flag !== "0" && flag !== "no";
}

const AI_MENTION_RE = /(?:^|[\s,،.:;!?()\[\]{}"'«»])@(ai|gemini|ذكاء|جيميني|مساعد)(?=$|[\s,،.:;!?()\[\]{}"'«»])/iu;

function extractAiMentionQuery(rawText) {
  const text = String(rawText || "").trim();
  if (!text) return null;
  if (!AI_MENTION_RE.test(text)) return null;
  const cleaned = text
    .replace(/(?:^|(?<=[\s,،.:;!?()\[\]{}"'«»]))@(?:ai|gemini|ذكاء|جيميني|مساعد)(?=$|[\s,،.:;!?()\[\]{}"'«»])/giu, " ")
    .replace(/\s+/g, " ")
    .trim();
  return cleaned;
}

function normalizeThinkingLevel(raw) {
  const lvl = String(raw || "minimal").trim().toLowerCase();
  return ALLOWED_THINKING_LEVELS.has(lvl) ? lvl : "minimal";
}

function requireApiKey() {
  const key = getGeminiApiKey();
  if (!key) {
    const err = new Error(
      "ميزة الذكاء الاصطناعي غير مفعّلة على الخادم بعد. أضف GEMINI_API_KEY داخل ملف server/.env ثم أعد تشغيل الخادم."
    );
    err.status = 503;
    throw err;
  }
  return key;
}

/**
 * Calls the modern Gemini Interactions API (POST /v1beta/interactions).
 * Note: gemini-3.5-flash-lite uses generation_config.thinking_level and does NOT
 * accept legacy sampling parameters (temperature, topP, topK, penalties).
 */
async function callGeminiInteraction({
  model,
  input,
  systemInstruction,
  previousInteractionId,
  thinkingLevel = "minimal",
  store = false,
}) {
  const key = requireApiKey();
  const payload = {
    model,
    input,
    store: Boolean(store),
    stream: false,
    generation_config: {
      thinking_level: normalizeThinkingLevel(thinkingLevel),
    },
  };
  if (systemInstruction) {
    payload.system_instruction = systemInstruction;
  }
  if (previousInteractionId) {
    payload.previous_interaction_id = previousInteractionId;
  }

  const resp = await fetch(`${GEMINI_API_BASE}/interactions`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": key,
    },
    body: JSON.stringify(payload),
  });

  const data = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    const apiMsg =
      (data && data.error && (data.error.message || data.error.status)) ||
      (data && data.message) ||
      `Gemini Interactions HTTP ${resp.status}`;
    const err = new Error(apiMsg);
    err.status = resp.status >= 400 && resp.status < 600 ? resp.status : 502;
    throw err;
  }
  return data;
}

/**
 * Calls generateContent endpoint (used for image generation models or if GEMINI_USE_INTERACTIONS=false).
 */
async function callGeminiGenerateContent({ model, contents, systemInstruction, generationConfig }) {
  const key = requireApiKey();
  const endpoint = `${GEMINI_API_BASE}/models/${encodeURIComponent(model)}:generateContent`;
  const payload = { contents };
  if (systemInstruction) {
    payload.systemInstruction = { parts: [{ text: systemInstruction }] };
  }
  if (generationConfig) {
    payload.generationConfig = generationConfig;
  }

  const resp = await fetch(endpoint, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": key,
    },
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

function extractTextFromInteraction(data) {
  if (!data || typeof data !== "object") return "";

  if (typeof data.output_text === "string" && data.output_text.trim()) {
    return data.output_text.trim();
  }

  // Primary Interactions API response shape: steps[] with type === "model_output"
  if (Array.isArray(data.steps)) {
    const chunks = [];
    for (const step of data.steps) {
      if (!step || step.type === "thought") continue;
      if (step.type === "model_output" || !step.type) {
        if (typeof step.text === "string" && step.text.trim()) {
          chunks.push(step.text);
        } else if (Array.isArray(step.content)) {
          for (const block of step.content) {
            if (block && typeof block.text === "string" && block.text.length > 0) {
              chunks.push(block.text);
            }
          }
        }
      }
    }
    const joined = chunks.join("\n").trim();
    if (joined) return joined;
  }

  // Alternate outputs[] shape
  if (Array.isArray(data.outputs)) {
    const chunks = [];
    for (const out of data.outputs) {
      if (!out || out.type === "thought") continue;
      if (typeof out.text === "string" && out.text.length > 0) {
        chunks.push(out.text);
      } else if (Array.isArray(out.content)) {
        for (const block of out.content) {
          if (block && typeof block.text === "string" && block.text.length > 0) {
            chunks.push(block.text);
          }
        }
      }
    }
    const joined = chunks.join("\n").trim();
    if (joined) return joined;
  }

  return extractTextFromCandidates(data);
}

function extractTextFromCandidates(data) {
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
    if (p.inline_data && p.inline_data.data) {
      return {
        mimeType: p.inline_data.mime_type || "image/png",
        base64: p.inline_data.data,
      };
    }
  }
  return null;
}

async function runTextTask({
  prompt,
  contextSnippet = "",
  imageBase64 = "",
  imageMime = "image/jpeg",
  systemInstruction = "",
  previousInteractionId = "",
  thinkingLevel = "minimal",
  store = false,
}) {
  const model = getTextModel();
  const fullText = contextSnippet ? `${contextSnippet}\n\nUser request:\n${prompt}` : prompt;

  if (useInteractionsApi()) {
    const input = imageBase64
      ? [
          {
            type: "image",
            data: imageBase64,
            mime_type: imageMime,
          },
          {
            type: "text",
            text: fullText || "Analyze this image clearly and concisely.",
          },
        ]
      : fullText;

    try {
      const data = await callGeminiInteraction({
        model,
        input,
        systemInstruction,
        previousInteractionId,
        thinkingLevel,
        store,
      });
      const text = extractTextFromInteraction(data);
      if (text) {
        return {
          text,
          interactionId: typeof data.id === "string" ? data.id : "",
          model,
          apiMode: "interactions-v1beta",
        };
      }
    } catch (err) {
      const status = Number(err && err.status);
      if (status === 401 || status === 403 || status === 503) {
        throw err;
      }
      // Fall through to generateContent fallback model when interactions endpoint or preview model is unavailable
    }
  }

  const parts = [];
  if (imageBase64) {
    parts.push({ inlineData: { mimeType: imageMime, data: imageBase64 } });
  }
  parts.push({ text: fullText || "Analyze this image clearly and concisely." });
  const primaryGcModel = useInteractionsApi() ? getFallbackTextModel() : model;
  try {
    const data = await callGeminiGenerateContent({
      model: primaryGcModel,
      contents: [{ role: "user", parts }],
      systemInstruction,
    });
    return {
      text: extractTextFromCandidates(data),
      interactionId: "",
      model: primaryGcModel,
      apiMode: "generateContent-v1beta",
    };
  } catch (err) {
    const fallbackModel = getFallbackTextModel();
    const status = Number(err && err.status);
    if (primaryGcModel !== fallbackModel && status !== 401 && status !== 403 && status !== 503) {
      const data = await callGeminiGenerateContent({
        model: fallbackModel,
        contents: [{ role: "user", parts }],
        systemInstruction,
      });
      return {
        text: extractTextFromCandidates(data),
        interactionId: "",
        model: fallbackModel,
        apiMode: "generateContent-fallback-v1beta",
      };
    }
    throw err;
  }
}

async function handleGroupAiMentionIfNeeded({ store, convId, triggerMsg }) {
  if (!store || !convId || !triggerMsg) return false;
  if (triggerMsg.kind !== "text") return false;
  if (triggerMsg.senderUid === "ai" || triggerMsg.senderUid === "system") return false;

  const query = extractAiMentionQuery(triggerMsg.body);
  if (query === null) return false;

  const conv = store.findById("conversations", convId);
  if (!conv) return false;

  if (!checkRateLimit(`mention:${triggerMsg.senderUid || "anon"}`)) {
    return false;
  }

  const isArabic = /[\u0600-\u06FF]/.test(triggerMsg.body || "");
  const recentMessages = store
    .filter(
      "messages",
      (m) =>
        m.conversationId === convId &&
        !m.deletedForAll &&
        m.id !== triggerMsg.id &&
        m.senderUid !== "system" &&
        m.kind === "text" &&
        m.body
    )
    .sort((a, b) => (a.createdAt || 0) - (b.createdAt || 0))
    .slice(-8);

  const contextSnippet = recentMessages
    .map((m) => `${m.senderName || "User"}: ${String(m.body || "").slice(0, 180)}`)
    .join("\n");

  const prompt =
    query ||
    (isArabic
      ? "تمت الإشارة إليك في هذه المحادثة. أجب باختصار وبشكل مفيد بناءً على سياق الرسائل الأخيرة، أو رحّب واسأل كيف يمكنك المساعدة إذا لم يكن هناك سؤال محدد."
      : "You were mentioned in this conversation. Reply helpfully and concisely based on the recent messages, or greet and ask how you can help.");

  let replyText = "";
  try {
    const result = await runTextTask({
      prompt,
      contextSnippet,
      thinkingLevel: "minimal",
      store: false,
      systemInstruction:
        conv.conversationType === "direct"
          ? "You are Digital Chat AI assisting inside a private chat. Reply clearly, naturally, and concisely in the user's language (Arabic when asked in Arabic, English when asked in English)."
          : "You are Digital Chat AI assisting inside a group chat. Reply clearly, naturally, and concisely in the user's language (Arabic when asked in Arabic, English when asked in English).",
    });
    replyText = (result && result.text ? String(result.text).trim() : "") ||
      (isArabic
        ? "لم أتمكن من صياغة رد الآن، جرّب إعادة صياغة سؤالك بعد قليل."
        : "I couldn't generate a reply right now. Please try rephrasing your question.");
  } catch (err) {
    const status = Number(err && err.status);
    if (!isGeminiConfigured() || status === 503) {
      replyText = isArabic
        ? "⚠️ ميزة المساعد الذكي قيد التفعيل حالياً. يرجى تفعيل الخدمة من إعدادات الخادم ثم المحاولة مجدداً."
        : "⚠️ AI assistant is not enabled yet. Please configure the server key and try again.";
    } else if (status === 429) {
      replyText = isArabic
        ? "⏳ وصل المساعد الذكي لحد الطلبات المؤقت. حاول مجدداً بعد دقيقة."
        : "⏳ AI assistant is temporarily busy. Please try again in a minute.";
    } else {
      replyText = isArabic
        ? "⚠️ تعذّر على المساعد الذكي الرد في هذه اللحظة، حاول مرة أخرى بعد قليل."
        : "⚠️ AI assistant couldn't reply right now. Please try again shortly.";
    }
  }

  const latestConv = store.findById("conversations", convId);
  if (!latestConv) return false;

  const now = Date.now();
  const formattedBody = `✨ Gemini AI:\n${replyText}`.slice(0, 4000);
  const aiMsg = {
    id: newId("msg"),
    clientMessageId: `ai_reply_${triggerMsg.id}`,
    conversationId: convId,
    senderUid: "ai",
    senderName: "Gemini AI",
    memberUids: latestConv.memberUids,
    body: formattedBody,
    kind: "text",
    mediaUri: "",
    mediaId: "",
    mediaMime: "",
    mediaName: "",
    mediaSize: 0,
    voiceDurationMs: 0,
    viewOnce: false,
    viewOnceOpenedBy: {},
    forwarded: false,
    replyToMessageId: triggerMsg.id,
    replyToPreview: String(triggerMsg.body || "").slice(0, 140),
    deliveryState: "delivered",
    readBy: { ai: now },
    starredBy: [],
    keptBy: [],
    editedFlag: false,
    deletedForAll: false,
    pinnedFlag: false,
    expiresAtMillis: 0,
    reactions: {},
    pollQuestion: "",
    pollOptions: [],
    pollAllowMultiple: false,
    pollAnonymous: false,
    pollExpiresAt: 0,
    pollVoterMap: {},
    createdAt: now,
    updatedAt: now,
  };

  await store.insert("messages", aiMsg);
  await store.replace("conversations", convId, (prev) => {
    const nextUnread = { ...(prev.unreadByUid || {}) };
    for (const mUid of prev.memberUids || []) {
      nextUnread[mUid] = Number(nextUnread[mUid] || 0) + 1;
    }
    return {
      ...prev,
      lastMessageText: formattedBody.slice(0, 120),
      lastMessageSenderUid: "ai",
      lastMessageKind: "text",
      unreadByUid: nextUnread,
      updatedAt: now,
    };
  });
  store.notify("messages", { conversationId: convId, targetUids: latestConv.memberUids });
  store.notify("conversations", { targetUids: latestConv.memberUids });
  return true;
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
      apiMode: useInteractionsApi() ? "interactions-v1beta" : "generateContent-v1beta",
      textModel: getTextModel(),
      imageModel: getImageModel(),
      videoMode: "storyboard",
      features: ["chat", "stateful-interactions", "thinking-level", "rewrite", "status-caption", "summarize", "voice-reply", "image", "video-storyboard"],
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
    const previousInteractionId = cleanString(body.previousInteractionId, 160, "");
    const thinkingLevel = normalizeThinkingLevel(body.thinkingLevel);

    if (!prompt && !imageBase64) {
      sendJson(res, 400, { error: "أدخل نصاً أو أرفق صورة." });
      return true;
    }
    if (imageBase64 && imageBase64.length > 6 * 1024 * 1024) {
      sendJson(res, 413, { error: "حجم الصورة المرفقة كبير جداً." });
      return true;
    }

    const result = await runTextTask({
      prompt,
      contextSnippet,
      imageBase64,
      imageMime,
      previousInteractionId,
      thinkingLevel,
      store: true,
      systemInstruction:
        "You are Digital Chat AI powered by Gemini 3.5 Flash-Lite via the user's self-hosted server. Reply clearly, helpfully, and concisely in the user's language (Arabic when asked in Arabic, English when asked in English).",
    });

    if (!result.text) {
      sendJson(res, 502, { error: "لم يرجع Gemini نصاً لهذه الرسالة." });
      return true;
    }
    sendJson(res, 200, {
      ok: true,
      text: result.text,
      interactionId: result.interactionId,
      model: result.model,
      apiMode: result.apiMode,
    });
    return true;
  }

  if (pathname === "/api/ai/voice-reply") {
    const body = await readJson(req);
    const spokenText = cleanString(body.prompt || body.spokenText, 1200, "");
    const previousInteractionId = cleanString(body.previousInteractionId, 160, "");
    if (!spokenText) {
      sendJson(res, 400, { error: "النص الصوتي فارغ." });
      return true;
    }
    const result = await runTextTask({
      prompt: spokenText,
      previousInteractionId,
      thinkingLevel: "minimal",
      store: true,
      systemInstruction:
        "You are on a live voice call inside Digital Chat. Keep answers conversational, very short (1-3 sentences), natural to speak aloud, with no markdown symbols. Match the user's language (Arabic or English).",
    });
    const text = result.text.replace(/[*#`_]/g, "").trim();
    sendJson(res, 200, {
      ok: true,
      text: text || "لم أسمعك بوضوح، هل يمكنك الإعادة؟",
      interactionId: result.interactionId,
      model: result.model,
    });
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
      ? `لخّص أهم النقاط والقرارات في هذه المحادثة في نقاط قصيرة وواضحة بالعربية:\n\n${snippet}`
      : `Summarize the key points and decisions from this chat in brief bullet points:\n\n${snippet}`;
    const result = await runTextTask({
      prompt,
      thinkingLevel: "low",
      store: false,
    });
    sendJson(res, 200, { ok: true, text: result.text, model: result.model });
    return true;
  }

  if (pathname === "/api/ai/rewrite") {
    const body = await readJson(req);
    const text = cleanString(body.text, 3000, "");
    const tone = cleanString(body.tone, 40, "friendly").toLowerCase();
    const isArabic = body.language !== "en";
    if (!text) {
      sendJson(res, 400, { error: "أدخل النص المراد إعادة صياغته." });
      return true;
    }
    const toneMap = {
      formal: isArabic ? "أعد صياغة النص بأسلوب رسمي واحترافي واضح" : "Rewrite this message in a clear, professional, formal tone",
      friendly: isArabic ? "أعد صياغة النص بأسلوب ودّي ولطيف ومناسب للدردشة" : "Rewrite this message in a warm, friendly chat tone",
      short: isArabic ? "اختصر النص لأقل عدد ممكن من الكلمات مع الحفاظ على المعنى" : "Make this message very short and punchy while keeping the meaning",
      translate_en: "Translate this text accurately into natural English",
      translate_ar: "ترجم هذا النص إلى العربية الطبيعية السلسة",
      fix_grammar: isArabic ? "صحح الأخطاء الإملائية والنحوية فقط مع الحفاظ على نفس الأسلوب" : "Fix spelling and grammar only while keeping the original voice",
    };
    const instruction = toneMap[tone] || toneMap.friendly;
    const result = await runTextTask({
      prompt: `${instruction}:\n\n${text}`,
      thinkingLevel: "minimal",
      store: false,
      systemInstruction: "Return ONLY the rewritten or translated message text with no preamble, quotes, or explanations.",
    });
    sendJson(res, 200, { ok: true, text: result.text, model: result.model, tone });
    return true;
  }

  if (pathname === "/api/ai/status-caption") {
    const body = await readJson(req);
    const mood = cleanString(body.mood || body.topic, 300, "");
    const isArabic = body.language !== "en";
    const prompt = isArabic
      ? `اكتب حالة واتساب/دارك شات قصيرة وجذابة (جملة واحدة مع إيموجي مناسب)${mood ? ` عن: ${mood}` : ""}. بدون علامات تنصيص أو شرح.`
      : `Write one catchy, short status update caption (one sentence with a fitting emoji)${mood ? ` about: ${mood}` : ""}. No quotes or explanations.`;
    const result = await runTextTask({
      prompt,
      thinkingLevel: "minimal",
      store: false,
    });
    const palette = ["#0B3F36", "#1D4E89", "#5B2A86", "#8B2635", "#2E4057", "#134D37"];
    const colorHex = palette[Math.floor(Math.random() * palette.length)];
    sendJson(res, 200, { ok: true, text: result.text.replace(/^["«]+|["»]+$/g, "").trim(), colorHex, model: result.model });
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

    const data = await callGeminiGenerateContent({
      model: getImageModel(),
      contents: [{ role: "user", parts }],
      generationConfig: { responseModalities: ["TEXT", "IMAGE"] },
    });
    const img = extractImageFromResponse(data);
    if (!img) {
      sendJson(res, 502, {
        error: extractTextFromCandidates(data) || "لم يتم إنشاء صورة. جرّب وصفاً مختلفاً أو تحقق من GEMINI_IMAGE_MODEL في server/.env.",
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

    const result = await runTextTask({
      prompt,
      thinkingLevel: "medium",
      store: false,
    });
    sendJson(res, 200, { ok: true, text: result.text, model: result.model });
    return true;
  }

  sendJson(res, 404, { error: "مسار الذكاء الاصطناعي غير موجود." });
  return true;
}

module.exports = {
  handleAiRoutes,
  handleGroupAiMentionIfNeeded,
  extractAiMentionQuery,
  isGeminiConfigured,
  getTextModel,
  getFallbackTextModel,
  getImageModel,
};
