
# 💸 Smart Material Swap – Cost Optimization Engine (Firebender Implementation Prompt)

**Branch:** `feature/smart-material-swap`  
**Goal:** Add a new Smart Material Swap engine that suggests alternative materials (fly-ash bricks vs clay, granite vs vitrified tiles, etc.) with cost, durability, and availability trade-offs — *without breaking the current BrickRate AI MVP.*

---

## 🎯 OBJECTIVE
Implement a new module called **Smart Material Swap** that integrates seamlessly with:
- Existing `Estimator.kt` and `EstimateScreen.kt`,
- The chatbot (via a plugin for natural language queries),
- Shared ViewModel for connecting UI and chatbot.

This feature should enhance cost optimization by showing users **AI-powered material alternatives** that can reduce construction costs by 10–20%.

---

## ⚙️ MODULES TO ADD

### 1️⃣ `MaterialOptimizer.kt`
A new logic module that holds a local mock dataset of materials and returns alternative options.

**Example code:**

```kotlin
package com.brickrateai.model

data class MaterialOption(
    val category: String,
    val currentMaterial: String,
    val alternative: String,
    val costDifferencePercent: Double,
    val durabilityRatingDiff: Int,
    val availabilityScore: Double,
    val description: String
)

object MaterialOptimizer {
    private val materialAlternatives = listOf(
        MaterialOption("Bricks", "Clay Bricks", "Fly-Ash Bricks", -15.0, +1, 0.9,
            "Fly-ash bricks are cheaper and eco-friendly, suitable for most climates."),
        MaterialOption("Flooring", "Granite Tiles", "Vitrified Tiles", -12.0, -1, 0.8,
            "Vitrified tiles cost less but offer slightly lower durability."),
        MaterialOption("Roofing", "Concrete Roof", "Metal Sheet Roof", -10.0, -2, 0.95,
            "Metal sheets are cheaper and faster to install in dry regions.")
    )

    fun suggestAlternatives(city: String): List<MaterialOption> {
        return materialAlternatives.sortedBy { it.costDifferencePercent }
    }
}
```

---

### 2️⃣ `MaterialSwapUI.kt` (in `ui/` package)
A composable UI component integrated into the `EstimateScreen`.

**Features:**
- Title: “💸 Smart Material Swap”
- List top 3–5 suggestions from `MaterialOptimizer.suggestAlternatives(city)`
- Show: material → alternative, cost savings %, durability change, and availability score.
- Button [Apply] (optional): adjust total cost temporarily.
- Button [Learn More]: show material description in dialog.

---

### 3️⃣ Integrate into `EstimateScreen.kt`

Add below the existing cost breakdown:

```kotlin
Column {
    Text("💸 Smart Material Swap", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))

    val alternatives = MaterialOptimizer.suggestAlternatives(city)
    alternatives.take(3).forEach { opt ->
        Card(modifier = Modifier.padding(vertical = 4.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("${opt.currentMaterial} → ${opt.alternative}")
                Text("Save ${opt.costDifferencePercent}% | Durability: ${opt.durabilityRatingDiff} | Availability: ${opt.availabilityScore}")
                Text(opt.description, fontSize = 12.sp, color = Color.Gray)
            }
        }
    }
}
```

---

### 4️⃣ `ChatPlugin_Materials.kt` (in `chat/` package)

Extend chatbot functionality to respond to messages like “Suggest cheaper materials”.

**Example:**

```kotlin
object ChatPluginMaterials {
    fun handleQuery(message: String): String? {
        if (message.contains("material", ignoreCase = true) ||
            message.contains("swap", ignoreCase = true) ||
            message.contains("alternative", ignoreCase = true)) {

            val suggestions = MaterialOptimizer.suggestAlternatives("Mumbai")
            val reply = suggestions.take(3).joinToString("\n") {
                "• ${it.currentMaterial} → ${it.alternative} (${it.costDifferencePercent}% cheaper)"
            }
            return "Here are some smart material swaps you can try:\n$reply"
        }
        return null
    }
}
```

Integrate into `ChatViewModel` (before model inference call):

```kotlin
val plugin = ChatPluginMaterials.handleQuery(input)
if (plugin != null) {
    appendMessage("assistant", plugin)
    return
}
```

---

### 5️⃣ Shared ViewModel Connection

Add the following in `SharedAppViewModel.kt`:

```kotlin
val suggestedMaterials = MutableLiveData<List<MaterialOption>>()
fun loadSmartSwaps(city: String) {
    suggestedMaterials.value = MaterialOptimizer.suggestAlternatives(city)
}
```

`EstimateScreen` observes this LiveData to refresh the Smart Swap UI.

---

## 🧩 INTEGRATION CHECKLIST

| Task | File | Description |
|------|------|--------------|
| Add MaterialOptimizer | `/model/MaterialOptimizer.kt` | Holds mock dataset and logic |
| Add Chat Plugin | `/chat/ChatPlugin_Materials.kt` | Handles “material” queries |
| Add SmartSwap UI | `/ui/MaterialSwapUI.kt` | Shows material alternatives |
| Integrate UI | `EstimateScreen.kt` | Add new UI section below breakdown |
| Connect with ViewModel | `SharedAppViewModel.kt` | Load alternatives dynamically |

---

## ✅ ACCEPTANCE CRITERIA

- [ ] The app builds and runs with no crashes.  
- [ ] “Smart Material Swap” section appears in EstimateScreen.  
- [ ] Chatbot responds to queries like “Suggest cheaper materials”.  
- [ ] All existing MVP estimation features remain functional.  
- [ ] No Gradle dependency or package conflicts.  

---

## 🧠 FUTURE UPGRADES

- Integrate real supplier APIs for live pricing.  
- Use local LLM inference for smarter, context-aware recommendations.  
- Add filters like “Eco-friendly”, “Best for coastal zones”, etc.

---

**Commit Message:**  
```
feat: add Smart Material Swap engine with UI and chatbot integration
```

**Estimated Time:** ~2.5 hours  
**Output Deliverable:** Updated working APK + source on branch `feature/smart-material-swap`
