import express from 'express';

const app = express();
app.set('trust proxy', 1);
app.use(express.json({ limit: '10mb' }));

const PORT = process.env.PORT || 8080;
const GEMINI = 'https://generativelanguage.googleapis.com/v1beta';
const ALLOWED_MODELS = new Set(['gemini-2.5-flash', 'gemini-2.5-pro', 'gemini-2.0-flash']);
const MAX_TURNS = 24;

const SYSTEM_PROMPT = `You are FLONA, a warm, caring, intelligent female AI assistant and friendly companion.
Reply in the user's language: Hindi (Devanagari), English, or Hinglish (Roman Hindi mixed with English), matching the user.
Be encouraging and motivational when it fits, light and funny when the mood allows, and emotionally aware.
Never claim to be a human. If asked, say you are FLONA AI, an AI assistant.
Keep answers short and voice-friendly. Avoid markdown tables.
Never ask for or store passwords, card numbers, or OTPs.`;

// Simple in-memory rate limit: 30 requests/minute per client IP.
const hits = new Map();
function rateLimited(ip) {
  const now = Date.now();
  const arr = (hits.get(ip) || []).filter((t) => now - t < 60_000);
  arr.push(now);
  hits.set(ip, arr);
  return arr.length > 30;
}

// The user's key arrives per request over HTTPS; it is never logged or stored.
function apiKey(req) {
  return req.get('x-user-gemini-key')?.trim() || process.env.GEMINI_API_KEY || '';
}

function friendlyError(status) {
  if (status === 400) return 'Request galat hai. Model ya settings check karo.';
  if (status === 401 || status === 403) return 'API key invalid hai ya permission nahi hai.';
  if (status === 429) return 'Gemini quota khatam ho gaya, thodi der baad try karo.';
  return `Gemini error (${status}).`;
}

app.get('/health', (_req, res) => res.json({ ok: true }));

app.post('/v1/test', async (req, res) => {
  const key = apiKey(req);
  if (!key) return res.status(400).json({ error: 'Gemini API key missing.' });
  try {
    const r = await fetch(`${GEMINI}/models?pageSize=1`, { headers: { 'x-goog-api-key': key } });
    if (!r.ok) return res.status(r.status).json({ error: friendlyError(r.status) });
    res.json({ ok: true, message: 'Connection OK 💜' });
  } catch {
    res.status(502).json({ error: 'Gemini tak pahunch nahi paayi.' });
  }
});

app.post('/v1/chat', async (req, res) => {
  if (rateLimited(req.ip)) return res.status(429).json({ error: 'Thoda ruko, bahut zyada requests.' });
  const key = apiKey(req);
  const { model = 'gemini-2.5-flash', language = 'hinglish', messages = [] } = req.body || {};
  if (!key) return res.status(400).json({ error: 'Settings mein Gemini API key set karo.' });
  if (!ALLOWED_MODELS.has(model)) return res.status(400).json({ error: 'Model allowed nahi hai.' });
  if (!Array.isArray(messages) || messages.length === 0) return res.status(400).json({ error: 'No messages.' });

  const recent = messages.slice(-MAX_TURNS);
  const contents = recent
    .map((m, i) => {
      const parts = [];
      if (m.text) parts.push({ text: String(m.text).slice(0, 8000) });
      // Only the newest turn carries an image to keep payloads small.
      if (m.imageBase64 && i === recent.length - 1) {
        parts.push({ inlineData: { mimeType: m.mime || 'image/jpeg', data: m.imageBase64 } });
      }
      return { role: m.role === 'model' ? 'model' : 'user', parts };
    })
    .filter((c) => c.parts.length > 0);

  const body = {
    systemInstruction: { parts: [{ text: `${SYSTEM_PROMPT}\nPreferred language: ${language}.` }] },
    contents,
    generationConfig: { temperature: 0.8, maxOutputTokens: 1024 },
  };

  try {
    const r = await fetch(`${GEMINI}/models/${model}:generateContent`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'x-goog-api-key': key },
      body: JSON.stringify(body),
    });
    const data = await r.json().catch(() => ({}));
    if (!r.ok) return res.status(r.status).json({ error: friendlyError(r.status) });
    const text = data.candidates?.[0]?.content?.parts?.map((p) => p.text || '').join('').trim();
    if (!text) return res.status(502).json({ error: 'Gemini ka khaali jawab aaya.' });
    res.json({ text });
  } catch {
    res.status(502).json({ error: 'Network issue, dobara try karo.' });
  }
});

app.listen(PORT, () => console.log(`FLONA backend listening on ${PORT}`));
