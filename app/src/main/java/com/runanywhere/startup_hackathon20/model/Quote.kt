package com.runanywhere.startup_hackathon20.model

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