/**
 * SnapLedger AI — Serverless Gemini Receipt Extraction Proxy (Cloudflare Worker)
 *
 * Keeps your GEMINI_API_KEY 100% hidden server-side so it can NEVER be extracted
 * from the Android APK. Free tier handles 100,000 requests/day!
 *
 * Endpoints:
 *   GET  /health   -> { ok: true, model: "..." }
 *   POST /extract  -> { rawText: "...", currency?: "USD" } -> structured receipt JSON
 */

const VALID_CATEGORIES = [
  "SOFTWARE",
  "TRAVEL",
  "MEALS",
  "EQUIPMENT",
  "OFFICE",
  "FUEL",
  "MARKETING",
  "UTILITIES",
  "PERSONAL"
];

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, X-App-Token"
};

function jsonResponse(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json",
      ...CORS_HEADERS
    }
  });
}

function sanitizeNumber(value, fallback = 0) {
  const num = Number(value);
  return Number.isFinite(num) && num >= 0 ? Math.round(num * 100) / 100 : fallback;
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    const url = new URL(request.url);

    if (url.pathname === "/health" && request.method === "GET") {
      return jsonResponse({
        ok: true,
        service: "snapledger-ai-proxy",
        model: env.GEMINI_MODEL || "gemini-2.0-flash",
        hasApiKey: Boolean(env.GEMINI_API_KEY)
      });
    }

    if (url.pathname !== "/extract" || request.method !== "POST") {
      return jsonResponse({ error: "Not found. Use POST /extract or GET /health." }, 404);
    }

    // Optional client token check
    if (env.APP_CLIENT_TOKEN) {
      const token = request.headers.get("X-App-Token") || "";
      if (token !== env.APP_CLIENT_TOKEN) {
        return jsonResponse({ error: "Unauthorized" }, 401);
      }
    }

    if (!env.GEMINI_API_KEY) {
      return jsonResponse({ error: "Server missing GEMINI_API_KEY secret" }, 500);
    }

    let payload;
    try {
      payload = await request.json();
    } catch {
      return jsonResponse({ error: "Invalid JSON body" }, 400);
    }

    const rawText = typeof payload.rawText === "string" ? payload.rawText.trim() : "";
    const currency = typeof payload.currency === "string" ? payload.currency.toUpperCase() : "USD";

    if (!rawText || rawText.length < 4) {
      return jsonResponse({ error: "rawText is required" }, 400);
    }

    const clippedText = rawText.slice(0, 8000);
    const model = env.GEMINI_MODEL || "gemini-2.0-flash";
    const geminiUrl = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(env.GEMINI_API_KEY)}`;

    const prompt = [
      "You are an expert accountant AI. Extract structured tax-deductible receipt fields from the OCR text below.",
      `Default currency: ${currency}.`,
      `Valid categories (choose EXACTLY one): ${VALID_CATEGORIES.join(", ")}.`,
      "Rules:",
      "- MEALS for clients are typically 0.5 deductionRate; personal expenses are isTaxDeductible=false and deductionRate=0.0; business expenses are usually 1.0.",
      "- Return strict JSON ONLY with keys: merchant (string), amount (number), taxAmount (number), category (string), isTaxDeductible (boolean), deductionRate (number 0..1), paymentMethod (string), notes (string), confidenceScore (number 0..1).",
      "",
      "OCR TEXT:",
      clippedText
    ].join("\n");

    let geminiResp;
    try {
      geminiResp = await fetch(geminiUrl, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [{ parts: [{ text: prompt }] }],
          generationConfig: {
            temperature: 0.1,
            responseMimeType: "application/json"
          }
        })
      });
    } catch (err) {
      return jsonResponse({ error: "Upstream AI request failed", detail: String(err) }, 502);
    }

    if (!geminiResp.ok) {
      const text = await geminiResp.text();
      return jsonResponse({ error: "Gemini API error", status: geminiResp.status, detail: text.slice(0, 500) }, 502);
    }

    const data = await geminiResp.json();
    const rawJson = data?.candidates?.[0]?.content?.parts?.[0]?.text;
    if (!rawJson) {
      return jsonResponse({ error: "Empty AI response" }, 502);
    }

    let parsed;
    try {
      parsed = JSON.parse(rawJson);
    } catch {
      return jsonResponse({ error: "AI returned invalid JSON", raw: rawJson.slice(0, 300) }, 502);
    }

    const category = VALID_CATEGORIES.includes(String(parsed.category || "").toUpperCase())
      ? String(parsed.category).toUpperCase()
      : "OFFICE";

    const isDeductible = Boolean(parsed.isTaxDeductible);
    const rate = isDeductible
      ? Math.min(1, Math.max(0, Number.isFinite(Number(parsed.deductionRate)) ? Number(parsed.deductionRate) : (category === "MEALS" ? 0.5 : 1.0)))
      : 0;

    return jsonResponse({
      merchant: String(parsed.merchant || "Scanned Receipt").slice(0, 80),
      amount: sanitizeNumber(parsed.amount, 0),
      taxAmount: sanitizeNumber(parsed.taxAmount, 0),
      category,
      isTaxDeductible: isDeductible,
      deductionRate: rate,
      paymentMethod: String(parsed.paymentMethod || "Business Card").slice(0, 40),
      notes: String(parsed.notes || "").slice(0, 240),
      confidenceScore: Math.min(0.99, Math.max(0.5, Number(parsed.confidenceScore) || 0.96)),
      provider: model
    });
  }
};
