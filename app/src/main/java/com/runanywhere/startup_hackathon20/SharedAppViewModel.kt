package com.runanywhere.startup_hackathon20

import androidx.lifecycle.ViewModel
import com.runanywhere.startup_hackathon20.model.Quote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SharedAppViewModel : ViewModel() {
    private val _pendingQuote = MutableStateFlow<Quote?>(null)
    val pendingQuote: StateFlow<Quote?> = _pendingQuote.asStateFlow()

    private val _navigateToEstimate = MutableStateFlow(false)
    val navigateToEstimate: StateFlow<Boolean> = _navigateToEstimate.asStateFlow()

    fun openEstimateScreenWithQuote(quote: Quote) {
        _pendingQuote.value = quote
        _navigateToEstimate.value = true
    }

    fun clearPendingQuote() {
        _pendingQuote.value = null
    }

    fun clearNavigateToEstimate() {
        _navigateToEstimate.value = false
    }
}