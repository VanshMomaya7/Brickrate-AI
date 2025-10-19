package com.runanywhere.startup_hackathon20.chat

import com.runanywhere.startup_hackathon20.model.Estimator
import com.runanywhere.startup_hackathon20.model.LayoutType
import com.runanywhere.startup_hackathon20.model.Quote

object ChatPluginEstimation {
    private val pattern = Regex(
        "(\\d+(?:\\.\\d+)?)\\s*[xX]\\s*(\\d+(?:\\.\\d+)?)\\s*([A-Za-z]+)?\\s*(compact|standard|premium)?",
        RegexOption.IGNORE_CASE
    )

    fun handleQuery(message: String): PluginResult? {
        val m = pattern.find(message) ?: return null
        val (lenS, widS, cityRaw, layoutRaw) = m.destructured
        val length = lenS.toDoubleOrNull() ?: return null
        val width = widS.toDoubleOrNull() ?: return null
        val city = cityRaw.takeIf { it.isNotBlank() }?.trim()?.replaceFirstChar { it.uppercase() }
            ?: "Mumbai"
        val layout = when (layoutRaw.trim().lowercase()) {
            "premium" -> LayoutType.PREMIUM
            "standard" -> LayoutType.STANDARD
            "compact" -> LayoutType.COMPACT
            else -> LayoutType.STANDARD
        }
        val area = length * width
        val quote = Estimator.estimate(area, city, layout)
        val text = "Estimated total for ${length.toInt()}x${width.toInt()} in $city (${
            layout.name.lowercase().replaceFirstChar { it.uppercase() }
        }): ₹${quote.total.toLong()}"
        return PluginResult(text = text, quote = quote)
    }
}

data class PluginResult(val text: String, val quote: Quote)