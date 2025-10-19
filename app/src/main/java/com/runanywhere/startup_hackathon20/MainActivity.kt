package com.runanywhere.startup_hackathon20

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.runanywhere.startup_hackathon20.chat.ChatbotOverlay
import com.runanywhere.startup_hackathon20.model.LayoutType
import com.runanywhere.startup_hackathon20.model.Quote
import com.runanywhere.startup_hackathon20.ui.*
import com.runanywhere.startup_hackathon20.ui.theme.Startup_hackathon20Theme
import com.runanywhere.startup_hackathon20.utils.PdfGenerator
import kotlinx.coroutines.launch

enum class AppScreen {
    INPUT, ESTIMATE, SAVED_QUOTES
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Startup_hackathon20Theme {
                BuildWiseApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildWiseApp() {
    val viewModel: EstimateViewModel = viewModel()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentScreen by remember { mutableStateOf(AppScreen.INPUT) }

    // Initialize ViewModel with context
    LaunchedEffect(Unit) {
        viewModel.init(context)
    }

    val inputState by viewModel.inputState.collectAsState()
    val estimateState by viewModel.estimateState.collectAsState()
    val savedQuotes by viewModel.savedQuotes.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                Text(
                        when (currentScreen) {
                            AppScreen.INPUT -> "Brick rate - Powered by AI"
                            AppScreen.ESTIMATE -> "Estimates"
                            AppScreen.SAVED_QUOTES -> "Saved Quotes"
                        }
                    )
                },
                navigationIcon = {
                    if (currentScreen != AppScreen.INPUT) {
                        IconButton(onClick = { currentScreen = AppScreen.INPUT }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (currentScreen == AppScreen.INPUT) {
                        TextButton(
                            onClick = { currentScreen = AppScreen.SAVED_QUOTES }
                        ) {
                            Text("Saved")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentScreen) {
                AppScreen.INPUT -> {
                    InputScreen(
                        inputState = inputState,
                        onLengthChange = viewModel::updateLength,
                        onWidthChange = viewModel::updateWidth,
                        onUnitChange = viewModel::updateUnit,
                        onCityChange = viewModel::updateCity,
                        onLayoutChange = viewModel::updateLayout,
                        onGenerateEstimate = {
                            viewModel.generateEstimates()
                            currentScreen = AppScreen.ESTIMATE
                        },
                        onClearError = viewModel::clearError
                    )

                    // Chatbot Overlay only on input screen
                    ChatbotOverlay(
                        onEstimateRequest = { length, width, city, layout ->
                            viewModel.updateLength(length.toString())
                            viewModel.updateWidth(width.toString())
                            viewModel.updateCity(city)
                            layout?.let {
                                val layoutType = when (it.lowercase()) {
                                    "compact" -> LayoutType.COMPACT
                                    "premium" -> LayoutType.PREMIUM
                                    else -> LayoutType.STANDARD
                                }
                                viewModel.updateLayout(layoutType)
                            }
                        },
                        modifier = Modifier.padding(16.dp)
                    )
                }

                AppScreen.ESTIMATE -> {
                    EstimateScreen(
                        estimateState = estimateState,
                        onQuoteSelect = viewModel::selectQuote,
                        onToggleBreakdown = viewModel::toggleBreakdown,
                        onSaveQuote = { quote ->
                            viewModel.saveQuote(quote)
                            Toast.makeText(context, "Quote saved successfully!", Toast.LENGTH_SHORT)
                                .show()
                        },
                        onSharePdf = { quote ->
                            coroutineScope.launch {
                                try {
                                    val pdfFile = PdfGenerator.createPdfForQuote(context, quote)
                                    sharePdf(context, pdfFile)
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Error creating PDF: ${e.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onBackToInput = {
                            currentScreen = AppScreen.INPUT
                        }
                    )
                }

                AppScreen.SAVED_QUOTES -> {
                    SavedQuotesScreen(
                        savedQuotes = savedQuotes,
                        onQuoteSelect = { quote ->
                            // Navigate to estimate screen with this quote
                            viewModel.selectQuote(quote)
                            currentScreen = AppScreen.ESTIMATE
                        },
                        onBackToInput = {
                            currentScreen = AppScreen.INPUT
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Content based on current screen goes here
            }
        }
    }

    // Show error messages as toasts
    LaunchedEffect(inputState.errorMessage) {
        inputState.errorMessage?.let { error ->
            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(estimateState.errorMessage) {
        estimateState.errorMessage?.let { error ->
            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
        }
    }
}

private fun sharePdf(context: Context, pdfFile: java.io.File) {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "BuildWise AI - Construction Estimate")
            putExtra(Intent.EXTRA_TEXT, "Construction estimate generated by BuildWise AI")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(shareIntent, "Share Estimate PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "Error sharing PDF: ${e.message}", Toast.LENGTH_LONG).show()
    }
}