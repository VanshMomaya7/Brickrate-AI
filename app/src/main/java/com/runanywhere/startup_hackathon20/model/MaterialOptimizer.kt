package com.runanywhere.startup_hackathon20.model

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
        MaterialOption(
            "Bricks",
            "Clay Bricks",
            "Fly-Ash Bricks",
            -15.0,
            +1,
            0.9,
            "Fly-ash bricks are cheaper and eco-friendly, suitable for most climates."
        ),
        MaterialOption(
            "Flooring",
            "Granite Tiles",
            "Vitrified Tiles",
            -12.0,
            -1,
            0.8,
            "Vitrified tiles cost less but offer slightly lower durability."
        ),
        MaterialOption(
            "Roofing",
            "Concrete Roof",
            "Metal Sheet Roof",
            -10.0,
            -2,
            0.95,
            "Metal sheets are cheaper and faster to install in dry regions."
        ),
        MaterialOption(
            "Cement",
            "Portland Cement",
            "Blended Cement",
            -8.0,
            0,
            0.9,
            "Blended cement offers similar strength at lower cost."
        ),
        MaterialOption(
            "Steel",
            "TMT Bars",
            "HYSD Bars",
            -6.0,
            -1,
            0.85,
            "HYSD bars are more economical for smaller constructions."
        ),
        MaterialOption(
            "Paint",
            "Premium Paint",
            "Economy Paint",
            -20.0,
            -2,
            0.95,
            "Economy paints provide good coverage at lower cost."
        ),
        MaterialOption(
            "Windows",
            "Aluminum Windows",
            "uPVC Windows",
            -18.0,
            +1,
            0.7,
            "uPVC windows offer better insulation and are cost-effective."
        )
    )

    fun suggestAlternatives(city: String): List<MaterialOption> {
        // Sort by cost savings (most savings first)
        return materialAlternatives.sortedBy { it.costDifferencePercent }
    }

    fun getAlternativesByCategory(category: String): List<MaterialOption> {
        return materialAlternatives.filter { it.category.equals(category, ignoreCase = true) }
    }

    fun calculateTotalSavings(
        originalCost: Double,
        selectedAlternatives: List<MaterialOption>
    ): Double {
        val totalSavingsPercent =
            selectedAlternatives.sumOf { kotlin.math.abs(it.costDifferencePercent) }
        return originalCost * (totalSavingsPercent / 100.0)
    }
}