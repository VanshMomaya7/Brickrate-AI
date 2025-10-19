package com.runanywhere.startup_hackathon20.model

val cityMultipliers = mapOf(
    "Mumbai" to 1.2,
    "Delhi" to 1.0,
    "Bengaluru" to 1.05,
    "Chennai" to 0.95,
    "Ahmedabad" to 0.85
)

object Estimator {
    fun estimate(area: Double, city: String, layout: LayoutType): Quote {
        val multiplier = cityMultipliers[city] ?: 1.0
        val baseRatePerSqm = when (layout) {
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
            breakdown = mapOf(
                "Materials" to materials,
                "Labor" to labor,
                "Contingency" to contingencyAmt
            ),
            total = total,
            createdAt = System.currentTimeMillis()
        )
    }
}