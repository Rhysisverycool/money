# SnapLedger AI — Monetization & Growth Playbook

## 1. Google Play Console Product IDs

Create these exact IDs inside **Google Play Console → Monetize → Products**:

| Plan | Product Type | Exact Product ID | Suggested Price | Offer |
|---|---|---|---|---|
| Annual Pro | Subscription | `snapledger_pro_annual` | **$79.99 / year** | 3-day free trial |
| Monthly Pro | Subscription | `snapledger_pro_monthly` | **$14.99 / month** | 3-day free trial |
| Weekly Sprint | Subscription | `snapledger_pro_weekly` | **$6.99 / week** | No trial (high urgency!) |
| Lifetime Founder | In-App Product | `snapledger_pro_lifetime` | **$199.99 one-time** | Launch cash-flow boost |

> **Why this pricing works:** On-device ML Kit OCR costs **$0.00 per scan**, and Room stores data locally. Your gross margin after Google's 15% small-business fee (first $1M/year!) is **~85%**.

## 2. Revenue Math Example

| Monthly Active Users | Free-to-Paid Conversion | Avg Revenue / Paid User | Monthly Gross Revenue |
|---|---|---|---|
| 10,000 | 3.5% (350 paid) | $10.50/mo | **$3,675 / mo** |
| 50,000 | 4.5% (2,250 paid) | $11.50/mo | **$25,875 / mo** |
| 200,000 | 5.0% (10,000 paid) | $12.00/mo | **$120,000 / mo** |

## 3. High-ROI Launch Checklist

1. **Before Release Build**: Verify `release` buildType sets `ENABLE_BILLING_SIMULATOR = false` (already configured in `app/build.gradle.kts`).
2. **Play Billing Backend Verification**: Before scaling paid ads, add server-side purchase token validation (e.g., RevenueCat or Google Play Developer API + Cloud Functions) to prevent modded APKs and handle renewals/cancellations reliably.
3. **Optional Gemini Cloud Upgrade**: Route complex/crumpled receipts from `ReceiptParser.kt` to a tiny backend proxy calling Gemini Flash for Pro users (`BuildConfig.AI_API_ENDPOINT`). Advertise it as *"Pro Cloud AI Extraction"*.
4. **High-Intent Acquisition Channels**:
   - **Short-form video (TikTok/Reels/Shorts)**: *"How freelancers legally cut their tax bill by $4,200/yr in 10 seconds"* → show tablet split view + instant OCR demo.
   - **Play Store ASO keywords**: `receipt scanner`, `tax deduction tracker`, `expense tracker freelancer`, `business mileage & receipt`, `invoice scanner tablet`.
   - **Seasonal Spike**: Push hard in **January–April** (US/global tax filing season) and **December** (year-end write-off rush) with a limited-time Annual discount.
   - **B2B Tablet Angle**: Pitch accountants, realtors, and contractors — very few Android expense scanners have a polished **two-pane tablet layout**!
5. **Conversion Optimization**:
   - Keep the **Onboarding Savings Calculator** personalized — seeing *"$4,060 estimated tax savings"* makes `$79.99/year` feel like a 50x ROI no-brainer.
   - A/B test Annual price (`$59.99` vs `$79.99` vs `$99.99`) and trial length (`3-day` vs `7-day`) once you hit 1,000 installs/month.
6. **Legal & Store Compliance**:
   - Add hosted **Privacy Policy** and **Terms of Service** URLs in Settings & Play Console listing.
   - Note in your description that tax savings estimates are informational and not certified tax advice.
