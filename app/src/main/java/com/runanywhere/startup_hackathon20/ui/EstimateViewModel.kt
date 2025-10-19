package com.runanywhere.startup_hackathon20.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runanywhere.startup_hackathon20.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import com.google.gson.Gson
import android.content.Context

data class InputState(
    val length: String = "",
    val width: String = "",
    val selectedUnit: String = "meters",
    val selectedCity: String = "Mumbai",
    val selectedLayout: LayoutType = LayoutType.STANDARD,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class EstimateState(
    val quotes: List<Quote> = emptyList(),
    val selectedQuote: Quote? = null,
    val showBreakdown: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class EstimateViewModel : ViewModel() {
    private val _inputState = MutableStateFlow(InputState())
    val inputState: StateFlow<InputState> = _inputState.asStateFlow()

    private val _estimateState = MutableStateFlow(EstimateState())
    val estimateState: StateFlow<EstimateState> = _estimateState.asStateFlow()

    private val _savedQuotes = MutableStateFlow<List<Quote>>(emptyList())
    val savedQuotes: StateFlow<List<Quote>> = _savedQuotes.asStateFlow()

    private lateinit var context: Context
    private val gson = Gson()

    fun init(context: Context) {
        this.context = context
        loadSavedQuotes()
    }

    // Input Screen Methods
    fun updateLength(length: String) {
        _inputState.value = _inputState.value.copy(length = length, errorMessage = null)
    }

    fun updateWidth(width: String) {
        _inputState.value = _inputState.value.copy(width = width, errorMessage = null)
    }

    fun updateUnit(unit: String) {
        _inputState.value = _inputState.value.copy(selectedUnit = unit)
    }

    fun updateCity(city: String) {
        _inputState.value = _inputState.value.copy(selectedCity = city)
    }

    fun updateLayout(layout: LayoutType) {
        _inputState.value = _inputState.value.copy(selectedLayout = layout)
    }

    fun generateEstimates() {
        viewModelScope.launch {
            val currentState = _inputState.value

            // Validate inputs
            val length = currentState.length.toDoubleOrNull()
            val width = currentState.width.toDoubleOrNull()

            if (length == null || length <= 0) {
                _inputState.value = currentState.copy(errorMessage = "Please enter a valid length")
                return@launch
            }

            if (width == null || width <= 0) {
                _inputState.value = currentState.copy(errorMessage = "Please enter a valid width")
                return@launch
            }

            _inputState.value = currentState.copy(isLoading = true, errorMessage = null)

            try {
                // Convert to square meters if needed
                val areaInSqM = if (currentState.selectedUnit == "feet") {
                    length * width * 0.092903 // Convert sq ft to sq m
                } else {
                    length * width
                }

                // Generate estimates for all three layouts
                val quotes = listOf(
                    Estimator.estimate(areaInSqM, currentState.selectedCity, LayoutType.COMPACT),
                    Estimator.estimate(areaInSqM, currentState.selectedCity, LayoutType.STANDARD),
                    Estimator.estimate(areaInSqM, currentState.selectedCity, LayoutType.PREMIUM)
                )

                _estimateState.value = _estimateState.value.copy(
                    quotes = quotes,
                    selectedQuote = quotes.find { it.layout == currentState.selectedLayout }
                )

                _inputState.value = currentState.copy(isLoading = false)
            } catch (e: Exception) {
                _inputState.value = currentState.copy(
                    isLoading = false,
                    errorMessage = "Error generating estimate: ${e.message}"
                )
            }
        }
    }

    // Estimate Screen Methods
    fun selectQuote(quote: Quote) {
        _estimateState.value = _estimateState.value.copy(selectedQuote = quote)
    }

    fun toggleBreakdown() {
        _estimateState.value = _estimateState.value.copy(
            showBreakdown = !_estimateState.value.showBreakdown
        )
    }

    fun saveQuote(quote: Quote) {
        viewModelScope.launch {
            try {
                val quotesDir = File(context.filesDir, "quotes")
                if (!quotesDir.exists()) {
                    quotesDir.mkdirs()
                }

                val quoteFile = File(quotesDir, "quote_${quote.id}.json")
                quoteFile.writeText(gson.toJson(quote))

                loadSavedQuotes()
            } catch (e: Exception) {
                _estimateState.value = _estimateState.value.copy(
                    errorMessage = "Error saving quote: ${e.message}"
                )
            }
        }
    }

    private fun loadSavedQuotes() {
        viewModelScope.launch {
            try {
                val quotesDir = File(context.filesDir, "quotes")
                if (!quotesDir.exists()) {
                    _savedQuotes.value = emptyList()
                    return@launch
                }

                val quotes = quotesDir.listFiles()?.mapNotNull { file ->
                    try {
                        gson.fromJson(file.readText(), Quote::class.java)
                    } catch (e: Exception) {
                        null
                    }
                }?.sortedByDescending { it.createdAt } ?: emptyList()

                _savedQuotes.value = quotes
            } catch (e: Exception) {
                _savedQuotes.value = emptyList()
            }
        }
    }

    fun clearError() {
        _inputState.value = _inputState.value.copy(errorMessage = null)
        _estimateState.value = _estimateState.value.copy(errorMessage = null)
    }
}