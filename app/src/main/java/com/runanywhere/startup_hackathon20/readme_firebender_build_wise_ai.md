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
- Chatbot overlay (basic conversational assistant) that can autofill inputs and show textual estimate responses

---

## Tech Stack & Libraries

- Language: **Kotlin**
- UI: **Jetpack Compose**
- Arch: Simple MVVM (ViewModels + Coroutines)
- Storage: File JSON in `filesDir/quotes/` (or `DataStore` as alternative)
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
     │   ├── ChatbotOverlay.kt
     │   └── ChatViewModel.kt
     ├── AndroidManifest.xml
     └── res/
```

If the project structure differs, adapt the file paths but keep the components and responsibilities the same.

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

## Chatbot Integration (MVP behavior)

**Design:** Chatbot is a modular overlay (floating FAB in bottom-right). When tapped, it expands into a chat UI (Compose) and accepts plain-text queries.

**Minimum MVP chat actions:**

- User: "Estimate for 30x40 Mumbai"
- Chat controller parses numbers and city -> auto-fills InputScreen fields
- Chat triggers Estimator.estimate(...) and displays the textual response.

**Chat responsibilities (MVP):**

- Parse simple NL input (regex-based for MVP)
- Map extracted values to the InputScreen state via shared ViewModel or deep-link style call: `onChatEstimate(length, width, city, layout?)`
- Return a short natural-language summary of the quote

**Implementation hints:**

- Integrate estimator plugin (ChatPlugin_Estimation.kt) into existing chatbot inference loop.
- For parsing, use simple patterns, e.g. `([0-9]+\.?[0-9]*)\s*[xX]\s*([0-9]+\.?[0-9]*)` to extract `length x width`.
- Later (Phase 2) replace parsing with the local LLM inference for richer queries.

---

## Tasks for Firebender (Ticket style)

Each ticket includes acceptance criteria.

**T1 — Project skeleton & run config** (10–15m)

- Create `MainActivity` using Compose and a NavHost.
- Acceptance: App launches to `InputScreen`.

**T2 — InputScreen** (20m)

- Fields: length, width, units, city (dropdown), layout (radio)
- Button: `Get Estimate`
- Acceptance: Validation errors for empty/negative inputs; pressing button navigates and passes inputs.

**T3 — Estimator (mock)** (20m)

- Implement `Estimator` object (copy code above).
- Acceptance: Returns Quote and no exceptions for reasonable inputs.

**T4 — EstimateScreen UI** (25m)

- Show 3 layout options (cards) with cost numbers; allow selecting one to view expanded breakdown.
- Buttons: Save, Share PDF
- Acceptance: UI updates instantly when layout selected and breakdown expandable.

**T5 — Save Quote** (15m)

- Save JSON to `filesDir/quotes/quote_<id>.json`.
- Implement `SavedQuotesScreen` listing saved quotes.
- Acceptance: Saved quotes persist across restarts.

**T6 — PDF generation & share** (25m)

- Implement `createPdfForQuote(quote): File` using `PdfDocument`.
- Configure `FileProvider` in Manifest and `res/xml/file_paths.xml`.
- Acceptance: The generated PDF can be shared and opened on device.

**T7 — Build & apk** (10m)

- Run `./gradlew clean assembleDebug` and produce `app-debug.apk`.
- Acceptance: APK installs on a connected device via `adb install -r`.

---

## Commands & Dev Tips

- Check device: `adb devices`
- Build debug APK: `./gradlew clean assembleDebug`
- Install APK: `adb install -r app/build/outputs/apk/debug/app-debug.apk`
- If install fails due to signature/version conflict: `adb uninstall com.<your.package>` then install.

**FileProvider snippet (Manifest)**

```xml
<provider
  android:name="androidx.core.content.FileProvider"
  android:authorities="${applicationId}.fileprovider"
  android:exported="false"
  android:grantUriPermissions="true">
  <meta-data
    android:name="android.support.FILE_PROVIDER_PATHS"
    android:resource="@xml/file_paths" />
</provider>
```

**res/xml/file_paths.xml**

```xml
<paths>
  <cache-path name="cache" path="."/>
  <external-path name="external" path="."/>
</paths>
```

---

## QA Checklist (must pass before handing APK)

- [ ] App launches to Input screen
- [ ] Validations for inputs (no negative/empty)
- [ ] Estimates appear for all three layouts
- [ ] Expandable breakdown shows materials/labor/contingency
- [ ] Save persists and SavedQuotesScreen lists saved quotes
- [ ] Shared PDF opens and matches quote content
- [ ] No crashes on primary flows

---

## Edge-case & Fallback Plan

If time runs out for PDF or persistent storage, implement a quick fallback:

- Provide a `Share as Text` option that copies the quote summary to clipboard or shares plain text via `Intent.ACTION_SEND`.
- This is acceptable as a demo fallback.

---

## Handoff Notes & Communication

- Commit in small increments with messages like: `feat: InputScreen + Estimator` or `fix: PDF share authority`.
- Push to a feature branch `feature/mvp-estimator` and share the APK as a pipeline artifact or direct file.

---

## Contacts / Roles

- **Vansh (Product Lead)**: testing, accept features, final approval
- **GPT-5 (Architect)**: task breakdown, code snippets, QA guidance
- **Firebender (Developer)**: implementation and builds

---

## Deliverables (end of 3-hour sprint)

- `app-debug.apk` (installed & tested on device)
- Source code pushed to the repo branch
- Short demo checklist: Input → Estimate → Save → Share PDF

---

Good luck — build fast, commit often, and ping if you hit a blocker. I’ll be here to produce any code snippets, bug fixes, or clarification for each ticket.
