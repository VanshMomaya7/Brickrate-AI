# BuildWise AI — README for Firebender (Chatbot Tab + Autofill Integration)

**Project:** BuildWise AI (Android APK) — Estimator + Chatbot Assistant
**Deliverable for Sprint:** `app-debug.apk` (Phase 1 MVP + Save & Share PDF + Chatbot tab integration)
**Timebox:** Iterative — MVP already done; this task is focused on integrating existing local SLM chatbot into the app as a **Chatbot Tab** that can autofill the estimator form.

---

## Goal (exact)
Add a new **Chatbot** tab in the app (bottom or top navigation). Clicking this tab opens the **existing chatbot page** (reuse current chat UI and model-management screens). The chatbot already supports **download & load model** logic — reuse that.

**Crucial behavior to implement:**
- When a user sends a message in the chatbot like:
  ```
  Estimate for 30x40 Mumbai premium
  ```
  the chatbot must **instantly autofill** the estimator `InputScreen` form with `length=30`, `width=40`, `city=Mumbai`, `layout=PREMIUM` and **immediately show the estimate output** (same flow as using the form and tapping Get Estimate).

This must be implemented as a thin bridge (plugin) that integrates into the existing chat inference loop — do **not** re-implement the existing chatbot stack.

---

## High-level integration strategy
1. **UI layer:** Add a new `ChatTab` entry to the app navigation (bottom bar or top tabs). When selected, it navigates to the existing Chat screen (reuse the chat activity/composable already present in the repo).

2. **Bridge layer:** Implement `ChatPlugin_Estimation.kt` that parses short NL estimation queries and returns a structured `PluginResult(quote, text)`.

3. **Chat wiring:** Modify the existing `ChatViewModel` (or its message-processing hook) to first attempt plugin handling for each user message; if plugin returns a `PluginResult`, the chat UI displays the plugin text answer and also calls the shared `AppViewModel` to autofill & open the `EstimateScreen` with the structured `Quote`.

4. **Shared state:** Use a `SharedAppViewModel` or a callback interface so the chat layer can invoke `openEstimateScreenWithQuote(quote)` which navigates to the `EstimateScreen` pre-populated with the provided quote data and triggers any UI animations.

5. **No model changes:** Do not change the existing model download/load code. The ChatTab simply reuses the same chat UI where models can still be swapped/downloaded.

---

## Files to add / update (concrete)
- **Add** `ChatPlugin_Estimation.kt` (in your existing chat package) — new
- **Update** `ChatViewModel.kt` — insert plugin check before LLM inference — small change
- **Update** app navigation (e.g., `MainActivity.kt` or NavHost) — add `ChatTab` entry pointing to the existing Chat screen/composable — small change
- **Add (if missing)** `SharedAppViewModel.kt` — a lightweight shared ViewModel to route app-level actions (open EstimateScreen, fill inputs) — small

---

## ChatPlugin_Estimation (starter code — copy-paste ready)
Place this in the chat package and import Estimator, LayoutType, Quote.

```kotlin
package com.runanywhere.startup_hackathon20.chat

import com.runanywhere.startup_hackathon20.model.Estimator
import com.runanywhere.startup_hackathon20.model.LayoutType
import com.runanywhere.startup_hackathon20.model.Quote

object ChatPluginEstimation {
    private val pattern = Regex("(\d+(?:\.\d+)?)\s*[xX]\s*(\d+(?:\.\d+)?)\s*([A-Za-z]+)?\s*(compact|standard|premium)?", RegexOption.IGNORE_CASE)

    fun handleQuery(message: String): PluginResult? {
        val m = pattern.find(message) ?: return null
        val (lenS, widS, cityRaw, layoutRaw) = m.destructured
        val length = lenS.toDoubleOrNull() ?: return null
        val width = widS.toDoubleOrNull() ?: return null
        val city = cityRaw.takeIf { it.isNotBlank() }?.trim()?.capitalize() ?: "Mumbai"
        val layout = when(layoutRaw.trim().lowercase()) {
            "premium" -> LayoutType.PREMIUM
            "standard" -> LayoutType.STANDARD
            "compact" -> LayoutType.COMPACT
            else -> LayoutType.STANDARD
        }
        val area = length * width
        val quote = Estimator.estimate(area, city, layout)
        val text = "Estimated total for ${length.toInt()}x${width.toInt()} in $city (${layout.name.capitalize()}): ₹${quote.total.toLong()}"
        return PluginResult(text = text, quote = quote)
    }
}

data class PluginResult(val text: String, val quote: Quote)
```

**Notes:** This is intentionally minimal and regex-based for MVP. Future improvements: fallbacks to LLM for fuzzy inputs (e.g., "thirty by forty").

---

## ChatViewModel wiring (copy-paste insertion snippet)
Inside your existing message processing method (where you currently call the SLM inference), insert the plugin check before model inference.

```kotlin
// PSEUDO: put this in the method that receives user messages
fun processUserMessage(input: String) {
    // 1) plugin attempt
    val plugin = ChatPluginEstimation.handleQuery(input)
    if (plugin != null) {
        // send assistant reply to chat UI
        appendMessage(sender = "assistant", text = plugin.text)
        // call shared app view model to open estimator screen with structured quote
        sharedAppViewModel.openEstimateScreenWithQuote(plugin.quote)
        return
    }

    // 2) fallback to existing model inference
    val llmReply = modelInference.generate(input)
    appendMessage(sender = "assistant", text = llmReply)
}
```

**Important:** `sharedAppViewModel` is the cross-screen bridge. If not present, add a singleton or pass a callback into ChatViewModel. The function `openEstimateScreenWithQuote(quote)` should navigate to `EstimateScreen` and populate the Input form fields and instantly show the estimate results.

---

## Shared App ViewModel (lightweight example)
Add `SharedAppViewModel.kt` in a common package if you don't already have one:

```kotlin
class SharedAppViewModel : ViewModel() {
    private val _pendingQuote = MutableLiveData<Quote?>(null)
    val pendingQuote: LiveData<Quote?> = _pendingQuote

    fun openEstimateScreenWithQuote(quote: Quote) {
        _pendingQuote.value = quote
    }

    // Call this from EstimateScreen once it has consumed the quote
    fun clearPendingQuote() { _pendingQuote.value = null }
}
```

**Usage:** `EstimateScreen` observes `sharedAppViewModel.pendingQuote` and when non-null it fills the form and displays the result automatically.

---

## EstimateScreen changes (auto-fill + immediate display)
In `EstimateScreen` view code, add an observer for `sharedAppViewModel.pendingQuote`:
- If a `Quote` appears, set the form fields to `area`-derived length/width (if stored), `city`, `layout`, then call your normal estimate display routine (or use the passed Quote directly).
- After consuming, call `sharedAppViewModel.clearPendingQuote()`.

**Acceptance behavior:** when the chat plugin produces a Quote, the estimate screen should appear with fields filled and the breakdown visible without additional user taps.

---

## Navigation change (ChatTab)
If your app uses a bottom nav or top tabs, add a new tab called **Chat** that points to the existing chat composable/activity. Example (Compose + BottomNav):

```kotlin
BottomNavigation {
  BottomNavigationItem(icon=..., label="Home") { /* open Home */ }
  BottomNavigationItem(icon=..., label="Quotes") { /* open SavedQuotes */ }
  BottomNavigationItem(icon=..., label="Chat") { /* open Chat screen (reuse) */ }
}
```

No extra chat UI work is required — reusing existing chat keeps the model download/load flows working.

---

## Testing checklist (specific)
1. Open app → Click **Chat** tab → Existing Chat UI opens.
2. Type: `Estimate for 30x40 Mumbai premium` → Chatbot responds with an estimate message **AND** the app navigates to the `EstimateScreen` with form autofilled (`length=30`, `width=40`, `city=Mumbai`, `layout=PREMIUM`) and the breakdown visible.
3. Repeat for variations: `Estimate 20x50 Delhi standard`, `20x10 Chennai compact` etc.
4. If plugin doesn't parse input, the chatbot should fall back to the SLM and reply helpfully.

---

## Tasks for Firebender (prioritized)
**T1 — Add ChatTab to navigation** (5–10m)
- Add tab entry referencing existing Chat screen.
- Acceptance: Chat tab opens the existing chatbot page unchanged.

**T2 — Add ChatPlugin_Estimation.kt** (10–15m)
- Implement plugin file (use snippet). Place into existing chat package.
- Acceptance: plugin compiles and is accessible from ChatViewModel.

**T3 — Wire plugin into ChatViewModel** (5–10m)
- Insert plugin check before LLM inference.
- Acceptance: a message matching the pattern triggers plugin handling and bypasses model inference.

**T4 — SharedAppViewModel** (5–10m)
- Add the lightweight shared ViewModel (or reuse existing global app VM).
- Acceptance: ChatViewModel can call `openEstimateScreenWithQuote`.

**T5 — EstimateScreen auto-fill** (10–15m)
- Observe pending quote and auto-fill + show breakdown immediately.
- Acceptance: Quote from plugin fills form and displays breakdown automatically.

**T6 — QA & edge cases** (15–20m)
- Test parsing for different phrasings; ensure fallback to SLM when not matched.
- Acceptance: Robust demonstration cases pass.

Total estimated time: ~1 hour (conservative) to integrate and test end-to-end.

---

## QA & Demo script for reviewers
1. Launch app, click **Chat** tab.
2. Type: `Estimate for 30x40 Mumbai premium` → expect instant chat reply + navigation to populated Estimate screen.
3. Verify breakdown numbers match Estimator output.
4. Save the quote and generate PDF (existing flows) to confirm no regressions.

---

## Commands & Build
- Build debug APK: `./gradlew clean assembleDebug`
- Install APK on device: `adb install -r app/build/outputs/apk/debug/app-debug.apk`

---

## Notes & future improvements
- Parser currently regex-based. Future improvement: use the local SLM to parse fuzzy inputs into structured queries, or use hybrid approach: try plugin → if missing fields, call LLM to clarify.
- Consider adding deep integration for more advanced commands: `Show me cheapest layout` or `Compare Mumbai vs Delhi for 40x30` — plugin can return structured results and the UI can render comparisons.

---

If you want, I can now generate:
- a copy-paste `integration.patch` for `ChatViewModel` showing exactly where to insert the plugin check, and
- a short message template you can send to Firebender with branch/PR instructions.

Which would you like next?

