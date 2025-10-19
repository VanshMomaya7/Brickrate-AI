# BuildWise AI — README for Firebender

**Project:** BuildWise AI (Android APK) — Estimator + Chatbot Assistant
**Deliverable for Sprint:** `app-debug.apk` (Phase 1 MVP + Save & Share PDF)
**Timebox:** 3 hours (MVP sprint)

---

## Project Overview
BuildWise AI is a mobile-first Android application that provides quick construction cost estimates for a plot using mocked/local estimation logic in Phase 1, with a conversational chatbot overlay that helps users input data, explains outputs, and (later) acts as the gateway to a local ML model.

**MVP scope (for this sprint / deliverable):**
- Input: plot dimensions (length, width) + units + select city + choose layout type
- Mocked estimator that outputs cost for 3 layout types (Compact / Standard / Premium)
- UI: InputScreen → EstimateScreen (with expandable breakdowns)
- Save quote locally (persist across app restarts)
- Export & Share quote as PDF via Android share intent
- Chatbot overlay: **reuse existing local SLM chatbot**; add a small plugin bridge to autofill inputs and call the estimator

---

## Important integration note (READ FIRST)
You already have a working local chatbot with Small Language Models (SLMs). **Do not re-implement the chat stack.**

Instead, we add a **thin plugin bridge** that integrates the estimator and app actions into your existing chatbot's inference loop. The README below reflects this approach: reuse Chat UI + ModelManager and only add `ChatPlugin_Estimation.kt` (bridge) and wiring in `ChatViewModel`.


---

## Tech Stack & Libraries
- Language: **Kotlin**
- UI: **Jetpack Compose**
- Arch: Simple MVVM (ViewModels + Coroutines)
- Storage: File JSON in `filesDir/quotes/` (or DataStore as alternative)
- PDF: `android.graphics.pdf.PdfDocument`
- Sharing: `Intent.ACTION_SEND` + `FileProvider`
- Build system: Gradle (AGP = 8.11.1 in repo)


---

## Repo Structure (expected)
```
RunAnywhereAI/
 └── app/
     ├── src/main/java/.../MainActivity.kt
     ├── src/main/java/.../ui/
     │   ├── InputScreen.kt
     │   ├── EstimateScreen.kt
     │   └── SavedQuotesScreen.kt
     ├── src/main/java/.../model/
     │   ├── Estimator.kt
     │   └── Quote.kt
     ├── src/main/java/.../chat/
     │   ├── (EXISTING chat files: ChatUI.kt, ModelInference.kt, ChatViewModel.kt)
     │   └── ChatPlugin_Estimation.kt  <-- NEW bridge file to add
     ├── AndroidManifest.xml
     └── res/
```

If the project layout differs, place the bridge file under your existing chat package so it can be imported by `ChatViewModel`.


---

## Mocked Data & Estimation Logic (copy-paste)
Use this as the single-source mocked estimator for MVP.

```kotlin
val cityMultipliers = mapOf(
  "Mumbai" to 1.2,
  "Delhi" to 1.0,
  "Bengaluru" to 1.05,
  "Chennai" to 0.95,
  "Ahmedabad" to 0.85
)

enum class LayoutType { COMPACT, STANDARD, PREMIUM }

data class Quote(
  val id: String,
  val area: Double,
  val city: String,
  val layout: LayoutType,
  val breakdown: Map<String, Double>,
  val total: Double,
  val createdAt: Long
)

object Estimator {
  fun estimate(area: Double, city: String, layout: LayoutType): Quote {
    val multiplier = cityMultipliers[city] ?: 1.0
    val baseRatePerSqm = when(layout) {
      LayoutType.COMPACT -> 2000.0
      LayoutType.STANDARD -> 3000.0
      LayoutType.PREMIUM -> 4500.0
    }
    val contingency = 0.05
    val rawTotal = area * baseRatePerSqm * multiplier
    val total = rawTotal * (1 + contingency)
    val materials = total * 0.6
    val labor = total * 0.3
    val contingencyAmt = total * 0.1
    return Quote(
      id = "q_${System.currentTimeMillis()}",
      area = area,
      city = city,
      layout = layout,
      breakdown = mapOf("Materials" to materials, "Labor" to labor, "Contingency" to contingencyAmt),
      total = total,
      createdAt = System.currentTimeMillis()
    )
  }
}
```

**Estimator acceptance:** returns a Quote object containing a `breakdown` that the UI can render.


---

## Chatbot Integration — using your existing chatbot (exact instructions)
**Goal:** Use the existing local SLM chatbot for conversational UX while adding a small bridge that intercepts estimation-style messages and returns fast, structured responses.

### What to add (minimal): `ChatPlugin_Estimation.kt`
- Purpose: detect simple estimation queries, run `Estimator.estimate(...)`, and return a short assistant string OR instruct the app UI to navigate/open estimate screen.
- Place this file inside your current chat package and import it from `ChatViewModel`.

**Plugin code (starter):**
```kotlin
object ChatPluginEstimation {
    // Very small regex-based parser for MVP
    private val areaRegex = Regex("(\\d+(?:\\.\\d+)?)\\s*[xX]\\s*(\\d+(?:\\.\\d+)?)\\s*(?:in|at)?\\s*([A-Za-z]+)?")

    fun handleQuery(message: String): PluginResult? {
        val match = areaRegex.find(message)
        if (match != null) {
            val (len, wid, cityRaw) = match.destructured
            val area = len.toDouble() * wid.toDouble()
            val city = if (cityRaw.isBlank()) "Mumbai" else cityRaw.trim().capitalize()
            val quote = Estimator.estimate(area, city, LayoutType.STANDARD)
            val text = "Estimated total for ${len}x${wid} in $city (Standard): ₹${quote.total.toLong()}"
            // PluginResult carries both display text and a structured Quote to the app
            return PluginResult(text = text, quote = quote)
        }
        return null
    }
}

data class PluginResult(val text: String, val quote: Quote)
```

### How to wire into your existing `ChatViewModel`
Inside the function that processes user messages (before calling the LLM):
```kotlin
fun onUserMessage(input: String) {
    val plugin = ChatPluginEstimation.handleQuery(input)
    if (plugin != null) {
        // 1) Send plugin.text as assistant reply in chat UI
        appendMessage(sender = "assistant", text = plugin.text)
        // 2) Optionally push structured quote to UI state (shared ViewModel / Nav)
        sharedAppViewModel.openEstimateScreenWithQuote(plugin.quote)
        return
    }

    // fallback to normal SLM inference
    val llmResponse = modelInference.generate(input)
    appendMessage(sender = "assistant", text = llmResponse)
}
```

**Notes:**
- This keeps your existing model inference untouched. The plugin is a thin first-pass handler. Later we can route more complex parsing/QA to your local LLM.
- For UI navigation, use a shared `AppViewModel` or a callback so the chat layer can trigger `EstimateScreen` with the produced `Quote`.


---

## Tasks for Firebender (updated)
All previous tickets remain; replace any "create chat UI" tickets with the **bridge-integration** ticket below.

**T_chat_integration — Integrate Estimator plugin into existing chatbot** (10–15m)
- Add `ChatPlugin_Estimation.kt` and wire it into `ChatViewModel` as shown above.
- Acceptance: Sending a chat message like "Estimate 30x40 Mumbai" returns a bot message and opens the Estimate screen pre-filled with the quote data.

(Other tickets T1–T7 remain unchanged — see original README canvas version.)


---

## Commands & Dev Tips (unchanged)
- Check device: `adb devices`
- Build debug APK: `./gradlew clean assembleDebug`
- Install APK: `adb install -r app/build/outputs/apk/debug/app-debug.apk`


---

## QA Checklist (must pass before handing APK)
- [ ] App launches to Input screen
- [ ] Chat plugin intercepts estimation queries and replies (e.g., "30x40 Mumbai")
- [ ] Validations for inputs (no negative/empty)
- [ ] Estimates appear for all three layouts
- [ ] Expandable breakdown shows materials/labor/contingency
- [ ] Save persists and SavedQuotesScreen lists saved quotes
- [ ] Shared PDF opens and matches quote content
- [ ] No crashes on primary flows


---

## Edge-case & Fallback Plan
If plugin parsing fails frequently for a query, fallback to model inference (existing SLM) by letting the LLM generate a response; ensure the chat UI shows a helpful message like: "I couldn't parse dimensions — can you write them like `30x40 Mumbai`?"


---

## Handoff Notes & Communication
- Commit in small increments with messages like: `feat: InputScreen + Estimator` or `feat: chat-plugin integration`.
- Push to a feature branch `feature/mvp-estimator` and share the APK as a pipeline artifact or direct file.


---

## Deliverables (end of 3-hour sprint)
- `app-debug.apk` (installed & tested on device)
- Source code pushed to the repo branch
- Short demo checklist: Input → Estimate → Save → Share PDF


---

If you want, I can now also:
- produce a compact `integration.patch` snippet for `ChatViewModel` showing exact insertion points (copy-paste ready), and
- generate a short message template you can send to Firebender with the exact branch name and PR checklist.

Tell me which of those you'd like next.