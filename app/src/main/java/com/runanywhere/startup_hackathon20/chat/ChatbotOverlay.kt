package com.runanywhere.startup_hackathon20.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.runanywhere.startup_hackathon20.ChatMessage
import com.runanywhere.startup_hackathon20.ChatViewModel
import kotlinx.coroutines.launch

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Composable
fun ChatbotOverlay(
    onEstimateRequest: (length: Double, width: Double, city: String, layout: String?) -> Unit,
    modifier: Modifier = Modifier,
    chatViewModel: ChatViewModel = viewModel()
) {
    var showChat by remember { mutableStateOf(false) }
    var inputText by remember { mutableStateOf("") }

    val messages by chatViewModel.messages.collectAsState()
    val isLoading by chatViewModel.isLoading.collectAsState()
    val availableModels by chatViewModel.availableModels.collectAsState()
    val downloadProgress by chatViewModel.downloadProgress.collectAsState()
    val currentModelId by chatViewModel.currentModelId.collectAsState()
    val statusMessage by chatViewModel.statusMessage.collectAsState()

    Box(modifier = modifier) {
        // Floating Action Button
        FloatingActionButton(
            onClick = { showChat = !showChat },
            modifier = Modifier.align(Alignment.BottomEnd),
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(
                imageVector = if (showChat) Icons.Default.Close else Icons.Default.Add,
                contentDescription = if (showChat) "Close chat" else "Open chat"
            )
        }

        // Chat Dialog
        if (showChat) {
            Dialog(
                onDismissRequest = { showChat = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                ChatDialog(
                    messages = messages,
                    inputText = inputText,
                    isLoading = isLoading,
                    availableModels = availableModels,
                    downloadProgress = downloadProgress,
                    currentModelId = currentModelId,
                    statusMessage = statusMessage,
                    onInputChange = { inputText = it },
                    onSendMessage = { message ->
                        // First try to parse BuildWise specific commands
                        val estimateResponse = processEstimateMessage(message, onEstimateRequest)
                        if (estimateResponse != null) {
                            // Add user message manually for BuildWise responses
                            chatViewModel.addMessages(message, estimateResponse)
                        } else {
                            // Use AI model for general chat
                            chatViewModel.sendMessage(message)
                        }
                        inputText = ""
                    },
                    onDownloadModel = chatViewModel::downloadModel,
                    onLoadModel = chatViewModel::loadModel,
                    onRefreshModels = chatViewModel::refreshModels,
                    onClose = { showChat = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDialog(
    messages: List<ChatMessage>,
    inputText: String,
    isLoading: Boolean,
    availableModels: List<com.runanywhere.sdk.models.ModelInfo>,
    downloadProgress: Float?,
    currentModelId: String?,
    statusMessage: String,
    onInputChange: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onDownloadModel: (String) -> Unit,
    onLoadModel: (String) -> Unit,
    onRefreshModels: () -> Unit,
    onClose: () -> Unit
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var showModelSelector by remember { mutableStateOf(false) }

    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            coroutineScope.launch {
                listState.animateScrollToItem(messages.size - 1)
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .fillMaxHeight(0.8f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            TopAppBar(
                title = { Text("BuildWise AI Assistant") },
                actions = {
                    TextButton(onClick = { showModelSelector = !showModelSelector }) {
                        Text("Models")
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )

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

            // Model selector (collapsible)
            if (showModelSelector) {
                ModelSelector(
                    models = availableModels,
                    currentModelId = currentModelId,
                    onDownload = onDownloadModel,
                    onLoad = onLoadModel,
                    onRefresh = onRefreshModels
                )
            }

            if (messages.isEmpty()) {
                // Welcome message
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "👋 Welcome to BuildWise AI!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "I can help with construction estimates AND general questions!",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Construction estimates:\n• \"Estimate for 30x40 Mumbai\"\n• \"Cost for premium 50x60 Delhi\"\n\nGeneral chat:\n• \"What is reinforced concrete?\"\n• \"Best materials for foundation?\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (currentModelId == null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Text(
                                text = "⚠️ Please download and load an AI model for general chat. Construction estimates work without a model!",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Messages
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { message ->
                    MessageBubble(message)
                }
            }

            // Input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                TextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask about construction or anything else...") },
                    shape = RoundedCornerShape(24.dp)
                )

                FloatingActionButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                        }
                    },
                    modifier = Modifier.size(48.dp),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.Send, contentDescription = "Send")
                    }
                }
            }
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
                    text = "AI Models (for general chat)",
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
            ),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.isUser) 16.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 16.dp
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

// BuildWise specific message processing
fun processEstimateMessage(
    message: String,
    onEstimateRequest: (length: Double, width: Double, city: String, layout: String?) -> Unit
): String? {
    val lowerMessage = message.lowercase()

    // Only process construction estimation queries
    if (!lowerMessage.contains("estimate") &&
        !lowerMessage.contains("cost") &&
        !lowerMessage.contains("price") &&
        !lowerMessage.contains("construction") &&
        !lowerMessage.contains("build")
    ) {
        return null // Let AI model handle general questions
    }

    // Simple regex patterns for parsing construction queries
    val dimensionPattern = """([0-9]+\.?[0-9]*)\s*[xX×]\s*([0-9]+\.?[0-9]*)""".toRegex()
    val cityPattern = """(mumbai|delhi|bengaluru|chennai|ahmedabad)""".toRegex()
    val layoutPattern = """(compact|standard|premium)""".toRegex()

    val dimensionMatch = dimensionPattern.find(lowerMessage)
    val cityMatch = cityPattern.find(lowerMessage)
    val layoutMatch = layoutPattern.find(lowerMessage)

    return if (dimensionMatch != null) {
        val length = dimensionMatch.groupValues[1].toDoubleOrNull()
        val width = dimensionMatch.groupValues[2].toDoubleOrNull()
        val city = cityMatch?.value?.replaceFirstChar { it.uppercase() } ?: "Mumbai"
        val layout = layoutMatch?.value

        if (length != null && width != null) {
            // Trigger the estimate request
            onEstimateRequest(length, width, city, layout)

            val area = length * width
            val layoutText = layout?.let { " with $it layout" } ?: ""
            "🏗️ Perfect! I found a ${length}×${width} plot (${area.toInt()} sq m) in $city$layoutText.\n\n✅ I've pre-filled the estimation form for you. Tap 'Get Estimate' to see detailed pricing for all layout options!\n\n💡 For more construction questions, I can help with general building advice too!"
        } else {
            "I couldn't parse the dimensions. Please use format like '30x40' or '50 x 60'."
        }
    } else if (lowerMessage.contains("estimate") || lowerMessage.contains("cost") || lowerMessage.contains(
            "price"
        )
    ) {
        "🏗️ I'd be happy to help with a construction estimate! Please provide the plot dimensions and city.\n\nExamples:\n• 'Estimate for 30×40 in Mumbai'\n• 'Cost for 50×60 Delhi premium layout'\n• 'What's the price for 40×50 Chennai?'\n\n💡 I can also answer general construction questions if you have any!"
    } else {
        null // Let AI model handle other construction questions
    }
}