package com.runanywhere.startup_hackathon20

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    INPUT, ESTIMATE, SAVED_QUOTES, CHAT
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
    val sharedAppViewModel: SharedAppViewModel = viewModel()
    val chatViewModel: ChatViewModel = viewModel { ChatViewModel(sharedAppViewModel) }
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
    val pendingQuote by sharedAppViewModel.pendingQuote.collectAsState()
    val navigateToEstimate by sharedAppViewModel.navigateToEstimate.collectAsState()

    // Handle auto-fill from chat
    LaunchedEffect(pendingQuote, navigateToEstimate) {
        pendingQuote?.let { quote ->
            if (navigateToEstimate) {
                // Auto-fill the form with quote data
                val area = quote.area
                val estimatedLength = kotlin.math.sqrt(area).toInt()
                val estimatedWidth = (area / estimatedLength).toInt()

                viewModel.updateLength(estimatedLength.toString())
                viewModel.updateWidth(estimatedWidth.toString())
                viewModel.updateCity(quote.city)
                viewModel.updateLayout(quote.layout)

                // Generate estimates and navigate
                viewModel.generateEstimates()
                currentScreen = AppScreen.ESTIMATE

                // Clear the pending quote
                sharedAppViewModel.clearPendingQuote()
                sharedAppViewModel.clearNavigateToEstimate()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (currentScreen) {
                            AppScreen.INPUT -> "Brickrate AI"
                            AppScreen.ESTIMATE -> "Estimates"
                            AppScreen.SAVED_QUOTES -> "Saved Quotes"
                            AppScreen.CHAT -> "Brickrate AI Assistant"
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
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = { currentScreen = AppScreen.CHAT }
                        ) {
                            Text("Chat")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Text("🏠") },
                    label = { Text("Home") },
                    selected = currentScreen == AppScreen.INPUT,
                    onClick = { currentScreen = AppScreen.INPUT }
                )
                NavigationBarItem(
                    icon = { Text("💾") },
                    label = { Text("Saved") },
                    selected = currentScreen == AppScreen.SAVED_QUOTES,
                    onClick = { currentScreen = AppScreen.SAVED_QUOTES }
                )
                NavigationBarItem(
                    icon = { Text("🤖") },
                    label = { Text("Chat") },
                    selected = currentScreen == AppScreen.CHAT,
                    onClick = { currentScreen = AppScreen.CHAT }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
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
                            viewModel.selectQuote(quote)
                            currentScreen = AppScreen.ESTIMATE
                        },
                        onBackToInput = {
                            currentScreen = AppScreen.INPUT
                        }
                    )
                }

                AppScreen.CHAT -> {
                    ChatScreen(chatViewModel = chatViewModel)
                }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(chatViewModel: ChatViewModel = viewModel()) {
    val messages by chatViewModel.messages.collectAsState()
    val isLoading by chatViewModel.isLoading.collectAsState()
    val availableModels by chatViewModel.availableModels.collectAsState()
    val downloadProgress by chatViewModel.downloadProgress.collectAsState()
    val currentModelId by chatViewModel.currentModelId.collectAsState()
    val statusMessage by chatViewModel.statusMessage.collectAsState()

    var inputText by remember { mutableStateOf("") }
    var showModelSelector by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Status bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.secondaryContainer,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium
                )
                downloadProgress?.let { progress ->
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }
            }
        }

        // Model selector toggle
        TextButton(
            onClick = { showModelSelector = !showModelSelector },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("${if (showModelSelector) "Hide" else "Show"} Models")
        }

        // Model selector (collapsible)
        if (showModelSelector) {
            ModelSelector(
                models = availableModels,
                currentModelId = currentModelId,
                onDownload = { modelId -> chatViewModel.downloadModel(modelId) },
                onLoad = { modelId -> chatViewModel.loadModel(modelId) },
                onRefresh = { chatViewModel.refreshModels() }
            )
        }

        // Welcome message when no messages
        if (messages.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "🤖 Brickrate AI Assistant",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Try these examples:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• \"Estimate for 30x40 Mumbai premium\"\n• \"Estimate 20x50 Delhi standard\"\n• \"What is reinforced concrete?\" (requires model)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Messages List
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { message ->
                MessageBubble(message)
            }
        }

        // Input Field
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type a message or estimation request...") },
                enabled = !isLoading
            )

            Button(
                onClick = {
                    if (inputText.isNotBlank()) {
                        chatViewModel.sendMessage(inputText)
                        inputText = ""
                    }
                },
                enabled = !isLoading && inputText.isNotBlank()
            ) {
                Text("Send")
            }
        }
    }
}

// Import necessary components from existing chatbot overlay
@Composable
fun MessageBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier.widthIn(max = 280.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (message.isUser)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(12.dp),
                color = if (message.isUser)
                    MaterialTheme.colorScheme.onPrimary
                else
                    MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun ModelSelector(
    models: List<com.runanywhere.sdk.models.ModelInfo>,
    currentModelId: String?,
    onDownload: (String) -> Unit,
    onLoad: (String) -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Available Models",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onRefresh) {
                    Text("Refresh")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (models.isEmpty()) {
                Text(
                    text = "No models available. Initializing...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(models) { model ->
                        ModelItem(
                            model = model,
                            isLoaded = model.id == currentModelId,
                            onDownload = { onDownload(model.id) },
                            onLoad = { onLoad(model.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModelItem(
    model: com.runanywhere.sdk.models.ModelInfo,
    isLoaded: Boolean,
    onDownload: () -> Unit,
    onLoad: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isLoaded)
                MaterialTheme.colorScheme.tertiaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = model.name,
                style = MaterialTheme.typography.titleSmall
            )

            if (isLoaded) {
                Text(
                    text = "✓ Currently Loaded",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onDownload,
                        modifier = Modifier.weight(1f),
                        enabled = !model.isDownloaded
                    ) {
                        Text(if (model.isDownloaded) "Downloaded" else "Download")
                    }

                    Button(
                        onClick = onLoad,
                        modifier = Modifier.weight(1f),
                        enabled = model.isDownloaded
                    ) {
                        Text("Load")
                    }
                }
            }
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
            putExtra(Intent.EXTRA_SUBJECT, "Brickrate AI - Construction Estimate")
            putExtra(Intent.EXTRA_TEXT, "Construction estimate generated by Brickrate AI")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(shareIntent, "Share Estimate PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "Error sharing PDF: ${e.message}", Toast.LENGTH_LONG).show()
    }
}