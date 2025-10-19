package com.runanywhere.startup_hackathon20.chat

import com.runanywhere.startup_hackathon20.model.MaterialOptimizer

object ChatPluginMaterials {
    fun handleQuery(message: String, city: String = "Mumbai"): String? {
        val lowerMessage = message.lowercase()

        if (lowerMessage.contains("material") ||
            lowerMessage.contains("swap") ||
            lowerMessage.contains("alternative") ||
            lowerMessage.contains("cheaper") ||
            lowerMessage.contains("cost saving") ||
            lowerMessage.contains("optimize") ||
            lowerMessage.contains("substitute")
        ) {

            val suggestions = MaterialOptimizer.suggestAlternatives(city)
            val topSuggestions = suggestions.take(3)

            val reply = buildString {
                appendLine("🔧 Here are smart material swaps to reduce your construction costs:")
                appendLine()
                topSuggestions.forEach { option ->
                    val savings = kotlin.math.abs(option.costDifferencePercent).toInt()
                    appendLine("💡 ${option.currentMaterial} → ${option.alternative}")
                    appendLine("   💰 Save ${savings}% | Durability: ${if (option.durabilityRatingDiff >= 0) "+" else ""}${option.durabilityRatingDiff} | Available: ${(option.availabilityScore * 100).toInt()}%")
                    appendLine("   ℹ️ ${option.description}")
                    appendLine()
                }
                appendLine("💡 Tip: Check the 'Smart Material Swap' section in your estimate for more options!")
            }

            return reply
        }

        // Handle specific material category queries
        if (lowerMessage.contains("brick") || lowerMessage.contains("wall")) {
            val brickOptions = MaterialOptimizer.getAlternativesByCategory("Bricks")
            if (brickOptions.isNotEmpty()) {
                val option = brickOptions.first()
                return "🧱 For bricks, consider ${option.alternative} instead of ${option.currentMaterial}. " +
                        "You can save ${
                            kotlin.math.abs(option.costDifferencePercent).toInt()
                        }% with better eco-friendliness!"
            }
        }

        if (lowerMessage.contains("floor") || lowerMessage.contains("tile")) {
            val floorOptions = MaterialOptimizer.getAlternativesByCategory("Flooring")
            if (floorOptions.isNotEmpty()) {
                val option = floorOptions.first()
                return "🏠 For flooring, ${option.alternative} can save you ${
                    kotlin.math.abs(option.costDifferencePercent).toInt()
                }% " +
                        "compared to ${option.currentMaterial}. ${option.description}"
            }
        }

        if (lowerMessage.contains("roof") || lowerMessage.contains("ceiling")) {
            val roofOptions = MaterialOptimizer.getAlternativesByCategory("Roofing")
            if (roofOptions.isNotEmpty()) {
                val option = roofOptions.first()
                return "🏠 For roofing, consider ${option.alternative}. It's ${
                    kotlin.math.abs(option.costDifferencePercent).toInt()
                }% " +
                        "cheaper than ${option.currentMaterial}. ${option.description}"
            }
        }

        if (lowerMessage.contains("paint") || lowerMessage.contains("color")) {
            val paintOptions = MaterialOptimizer.getAlternativesByCategory("Paint")
            if (paintOptions.isNotEmpty()) {
                val option = paintOptions.first()
                return "🎨 For painting, ${option.alternative} can reduce costs by ${
                    kotlin.math.abs(
                        option.costDifferencePercent
                    ).toInt()
                }% " +
                        "while still providing good coverage and finish."
            }
        }

        return null
    }
}