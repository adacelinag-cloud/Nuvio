package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.NuvioRepository
import com.example.data.attemptAutoSignIn
import com.example.data.configureAppCheck
import com.example.data.signOutUser
import com.example.ui.NuvioScreen
import com.example.ui.NuvioTab
import com.example.ui.NuvioViewModel
import com.example.ui.components.NuvioBottomBar
import com.example.ui.components.loadScaledBitmap
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PromptsScreen
import com.example.ui.theme.NuvioTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        // STEP 2: Render Compose UI
        setContent {
            NuvioTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    NuvioAppRoot()
                }
            }
        }
    }
}

@Composable
private fun NuvioAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var checkedAutoSignIn by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (!checkedAutoSignIn && currentUser == null) {
            checkedAutoSignIn = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            val factory = remember(uid) {
                viewModelFactory {
                    initializer {
                        NuvioViewModel(
                            userId = uid,
                            repository = NuvioRepository(context.applicationContext)
                        )
                    }
                }
            }
            val viewModel: NuvioViewModel = viewModel(key = uid, factory = factory)
            NuvioMainScaffold(
                viewModel = viewModel,
                fallbackName = user.displayName ?: "Usuario Nuvio",
                fallbackEmail = user.email ?: "",
                fallbackPhotoUrl = user.photoUrl?.toString(),
                onSignOut = {
                    signOutUser(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun NuvioMainScaffold(
    viewModel: NuvioViewModel,
    fallbackName: String,
    fallbackEmail: String,
    fallbackPhotoUrl: String?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val prompts by viewModel.prompts.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()

    var voiceTargetIsPrompts by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = loadScaledBitmap(context.contentResolver, uri, maxDim = 1024)
            if (bmp != null) {
                viewModel.setAttachment(bmp)
                viewModel.showMessage("Imagen lista para enviar")
            } else {
                viewModel.showMessage("No se pudo cargar la imagen")
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            if (voiceTargetIsPrompts) {
                viewModel.updatePromptsSearch(spoken)
            } else {
                val combined = if (uiState.composerText.isBlank()) spoken else "${uiState.composerText} $spoken"
                viewModel.updateComposerText(combined)
            }
        }
    }

    fun launchSpeechRecognizer(forPrompts: Boolean) {
        voiceTargetIsPrompts = forPrompts
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("es", "ES").toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (forPrompts) "Buscar indicación..." else "Habla con Nuvio...")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.showMessage("Dictado por voz no disponible en este dispositivo.")
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSpeechRecognizer(voiceTargetIsPrompts)
        } else {
            viewModel.showMessage("Permiso de micrófono necesario para dictar por voz.")
        }
    }

    fun triggerVoiceInput(forPrompts: Boolean) {
        voiceTargetIsPrompts = forPrompts
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchSpeechRecognizer(forPrompts)
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            scope.launch {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearSnackbar()
            }
        }
    }

    LaunchedEffect(uiState.dataError) {
        val err = uiState.dataError
        if (!err.isNullOrBlank()) {
            scope.launch {
                snackbarHostState.showSnackbar(err)
                viewModel.clearDataError()
            }
        }
    }

    val showBottomBar = uiState.activeScreen == NuvioScreen.HOME ||
        uiState.activeScreen == NuvioScreen.PROMPTS ||
        uiState.activeScreen == NuvioScreen.PROFILE

    val activeConversation = conversations.firstOrNull { it.id == uiState.activeConversationId }
    val displayedMessages = if (uiState.isTemporaryChat) uiState.temporaryMessages else activeMessages

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar && !useRail) {
                    NuvioBottomBar(
                        activeTab = uiState.activeTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showBottomBar && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        NavigationRailItem(
                            selected = uiState.activeTab == NuvioTab.CHATS,
                            onClick = { viewModel.selectTab(NuvioTab.CHATS) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == NuvioTab.CHATS) Icons.Rounded.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = "Chats"
                                )
                            },
                            label = { Text("Chats") }
                        )
                        NavigationRailItem(
                            selected = uiState.activeTab == NuvioTab.PROMPTS,
                            onClick = { viewModel.selectTab(NuvioTab.PROMPTS) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == NuvioTab.PROMPTS) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Indicaciones"
                                )
                            },
                            label = { Text("Ideas") }
                        )
                        NavigationRailItem(
                            selected = uiState.activeTab == NuvioTab.PROFILE,
                            onClick = { viewModel.selectTab(NuvioTab.PROFILE) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == NuvioTab.PROFILE) Icons.Rounded.Person else Icons.Outlined.PersonOutline,
                                    contentDescription = "Perfil"
                                )
                            },
                            label = { Text("Perfil") }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        when (uiState.activeScreen) {
                            NuvioScreen.HOME -> HomeScreen(
                                conversations = conversations,
                                composerText = uiState.composerText,
                                attachment = uiState.selectedAttachment,
                                isGenerating = uiState.isGenerating,
                                onComposerTextChange = viewModel::updateComposerText,
                                onSend = { viewModel.sendMessage() },
                                onQuickPrompt = { prompt -> viewModel.sendMessage(prompt) },
                                onAttachClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemoveAttachment = { viewModel.setAttachment(null) },
                                onMicClick = { triggerVoiceInput(forPrompts = false) },
                                onNewChat = { viewModel.startNewChat() },
                                onOpenHistory = viewModel::openHistory,
                                onOpenConversation = viewModel::openConversation
                            )

                            NuvioScreen.CHAT_DETAIL -> ChatDetailScreen(
                                title = activeConversation?.title ?: uiState.activeConversationTitle,
                                isPinned = activeConversation?.pinned ?: false,
                                canPin = activeConversation != null,
                                isTemporary = uiState.isTemporaryChat,
                                modelTier = profile?.modelTier ?: "Nuvio Rápido",
                                messages = displayedMessages,
                                pendingUserMessage = uiState.pendingUserMessage,
                                streamingText = uiState.streamingText,
                                isGenerating = uiState.isGenerating,
                                aiError = uiState.aiError,
                                composerText = uiState.composerText,
                                attachment = uiState.selectedAttachment,
                                onBack = { viewModel.navigateBack() },
                                onNewChat = { viewModel.startNewChat() },
                                onTogglePin = { activeConversation?.let(viewModel::togglePin) },
                                onComposerTextChange = viewModel::updateComposerText,
                                onSend = { viewModel.sendMessage() },
                                onStop = viewModel::stopGenerating,
                                onAttachClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemoveAttachment = { viewModel.setAttachment(null) },
                                onMicClick = { triggerVoiceInput(forPrompts = false) },
                                onCopyMessage = { viewModel.showMessage("Respuesta copiada") },
                                onDismissError = viewModel::clearAiError
                            )

                            NuvioScreen.HISTORY -> HistoryScreen(
                                conversations = conversations,
                                searchQuery = uiState.historySearchQuery,
                                onSearchQueryChange = viewModel::updateHistorySearch,
                                onBack = { viewModel.navigateBack() },
                                onNewChat = { viewModel.startNewChat() },
                                onOpenConversation = viewModel::openConversation,
                                onTogglePin = viewModel::togglePin,
                                onDeleteConversation = viewModel::deleteConversation
                            )

                            NuvioScreen.PROMPTS -> PromptsScreen(
                                prompts = prompts,
                                selectedCategory = uiState.selectedPromptCategory,
                                searchQuery = uiState.promptsSearchQuery,
                                onSelectCategory = viewModel::selectPromptCategory,
                                onSearchQueryChange = viewModel::updatePromptsSearch,
                                onOpenHistory = viewModel::openHistory,
                                onUsePrompt = viewModel::usePrompt,
                                onCreatePrompt = viewModel::createPrompt,
                                onDeletePrompt = viewModel::deletePrompt,
                                onMicClick = { triggerVoiceInput(forPrompts = true) }
                            )

                            NuvioScreen.PROFILE -> ProfileScreen(
                                profile = profile,
                                fallbackName = fallbackName,
                                fallbackEmail = fallbackEmail,
                                fallbackPhotoUrl = fallbackPhotoUrl,
                                chatsCount = conversations.size,
                                promptsCount = prompts.size,
                                onOpenHistory = viewModel::openHistory,
                                onOpenPrompts = { viewModel.selectTab(NuvioTab.PROMPTS) },
                                onNewChat = { viewModel.startNewChat() },
                                onUpdateProfile = viewModel::updateProfile,
                                onUpdateLanguage = viewModel::updateLanguage,
                                onUpdateModelTier = viewModel::updateModelTier,
                                onUpdateResponseTone = viewModel::updateResponseTone,
                                onUpdateSaveHistory = viewModel::updateSaveHistory,
                                onUpdatePrivacyMode = viewModel::updatePrivacyMode,
                                onExportChats = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Mis chats de Nuvio")
                                        putExtra(Intent.EXTRA_TEXT, viewModel.buildExportText())
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Exportar chats"))
                                },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}
