package com.runanywhere.startup_hackathon20

import androidx.lifecycle.ViewModel
import com.runanywhere.startup_hackathon20.model.MaterialOption
import com.runanywhere.startup_hackathon20.model.MaterialOptimizer
import com.runanywhere.startup_hackathon20.model.Quote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SharedAppViewModel : ViewModel() {
    private val _pendingQuote = MutableStateFlow<Quote?>(null)
    val pendingQuote: StateFlow<Quote?> = _pendingQuote.asStateFlow()

    private val _navigateToEstimate = MutableStateFlow(false)
    val navigateToEstimate: StateFlow<Boolean> = _navigateToEstimate.asStateFlow()

    private val _suggestedMaterials = MutableStateFlow<List<MaterialOption>>(emptyList())
    val suggestedMaterials: StateFlow<List<MaterialOption>> = _suggestedMaterials.asStateFlow()

    private val _appliedMaterialSwaps = MutableStateFlow<List<MaterialOption>>(emptyList())
    val appliedMaterialSwaps: StateFlow<List<MaterialOption>> = _appliedMaterialSwaps.asStateFlow()

    fun openEstimateScreenWithQuote(quote: Quote) {
        _pendingQuote.value = quote
        _navigateToEstimate.value = true
        // Load material suggestions for the quote's city
        loadSmartSwaps(quote.city)
    }

    fun clearPendingQuote() {
        _pendingQuote.value = null
    }

    fun clearNavigateToEstimate() {
        _navigateToEstimate.value = false
    }

    fun loadSmartSwaps(city: String) {
        _suggestedMaterials.value = MaterialOptimizer.suggestAlternatives(city)
    }

    fun applyMaterialSwaps(selectedSwaps: List<MaterialOption>) {
        _appliedMaterialSwaps.value = selectedSwaps
    }

    fun clearMaterialSwaps() {
        _appliedMaterialSwaps.value = emptyList()
    }

    fun calculateOptimizedCost(originalCost: Double): Double {
        val appliedSwaps = _appliedMaterialSwaps.value
        return if (appliedSwaps.isNotEmpty()) {
            val savings = MaterialOptimizer.calculateTotalSavings(originalCost, appliedSwaps)
            originalCost - savings
        } else {
            originalCost
        }
    }
}