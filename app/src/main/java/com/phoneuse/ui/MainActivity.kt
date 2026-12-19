package com.phoneuse.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.phoneuse.agent.Personalization
import com.phoneuse.app.AppGraph
import com.phoneuse.app.ModelProviders
import com.phoneuse.app.ReasoningEffort
import com.phoneuse.app.SettingsStore
import com.phoneuse.app.ThemeMode
import com.phoneuse.i18n.tr
import com.phoneuse.memory.Confidence
import com.phoneuse.memory.Memory
import com.phoneuse.memory.MemoryKind
import com.phoneuse.notify.AppScreen
import com.phoneuse.service.PhoneUseAccessibilityService
import com.phoneuse.skydive.SkydiveRuntime
import com.phoneuse.ui.cards.CardStateStore
import com.phoneuse.ui.cards.CardUiState
import com.phoneuse.ui.cards.LocalCardStates
import com.phoneuse.auth.PlanSignIn
import com.phoneuse.auth.SignInState
import com.phoneuse.ui.cards.rememberCardActionRunner
import com.phoneuse.ui.chat.ChatPaneLayout
import com.phoneuse.ui.chat.ChatPaneState
import com.phoneuse.ui.chat.ChatScreen
import com.phoneuse.ui.chat.ChatView
import com.phoneuse.ui.chat.ChatViewModel
import com.phoneuse.ui.chat.ConversationDraft
import com.phoneuse.ui.chat.ConversationDrafts
import com.phoneuse.ui.chat.DrawerContent
import com.phoneuse.ui.chat.ModelChoices
import com.phoneuse.ui.chat.ModelSheet
import com.phoneuse.ui.chat.SetupNeeds
import com.phoneuse.ui.chat.appendSpeech
import com.phoneuse.ui.chat.rememberAttachActions
import com.phoneuse.ui.chat.rememberConversationDraft
import com.phoneuse.ui.connectors.ConnectorsScreen
import com.phoneuse.ui.fold.FlexScreen
import com.phoneuse.ui.fold.FoldLayoutPolicy
import com.phoneuse.ui.fold.FoldMode
import com.phoneuse.ui.fold.ResultPane
import com.phoneuse.ui.fold.rememberMultiWindow
import com.phoneuse.ui.fold.rememberPosture
import com.phoneuse.ui.memory.MemoryScreen
import com.phoneuse.ui.routines.RoutinesScreen
import com.phoneuse.ui.settings.AccountInfo
import com.phoneuse.ui.settings.MemorySettings
import com.phoneuse.ui.settings.PermissionKey
import com.phoneuse.ui.settings.Permissions
import com.phoneuse.ui.settings.SettingsScreen
import com.phoneuse.ui.skydive.SkydiveSheet
import com.phoneuse.ui.theme.PhoneUseTheme
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.PuTab
import com.phoneuse.ui.theme.TabBar
import com.phoneuse.ui.theme.isDark
import com.phoneuse.ui.theme.pu
import com.phoneuse.ui.usage.UsageScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen { CHAT, SETTINGS, USAGE, MEMORY, CONNECTORS, ROUTINES }

/** Width from which the conversation list stays on screen (unfolded Fold, tablets). */
private val WIDE = FoldLayoutPolicy.WIDE_DP.dp

/** The conversation list as a rail (two-pane, and very wide screens beside the result pane). */
private val LIST_RAIL = 300.dp

class MainActivity : ComponentActivity() {
    /** Bumped on every resume so screens re-read state changed in system settings. */
    private var resumeTick by mutableIntStateOf(0)

    /** A conversation to show, from [open]'s intent; cleared once the chat has switched to it. */
    private var openRequest by mutableStateOf<OpenRequest?>(null)

    /** A screen a notification opens (home, routines); cleared once shown. */
    private var screenRequest by mutableStateOf<AppScreen?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        PlanSignIn.attach(this)
        if (savedInstanceState == null) openRequest = conversationOf(intent)
        if (savedInstanceState == null) screenRequest = screenOf(intent)
        // The theme is read off the main thread (AppGraph); hold the first frame until it is known, so the
        // screen never flashes the other theme. The window background (values/values-night) shows meanwhile.
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (AppGraph.themeMode.value == null || AppGraph.fontSize.value == null) return false
                    content.viewTreeObserver.removeOnPreDrawListener(this)
                    return true
                }
            },
        )
        setContent {
            val loaded by AppGraph.themeMode.collectAsState()
            val theme = loaded ?: return@setContent
            val dark = isDark(theme)
            val fontSizeLoaded by AppGraph.fontSize.collectAsState()
            val fontSize = fontSizeLoaded ?: com.phoneuse.app.FontSize.DEFAULT
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            PhoneUseTheme(dark, fontSize.scale) {
                // Card state by card, above every layout: a card keeps its selection when it moves between
                // the chat, the unfolded result pane and flex mode.
                AppRoot(theme, resumeTick, openRequest, screenRequest, { screenRequest = null }) { openRequest = null }
            }
        }
    }

    override fun onDestroy() {
        PlanSignIn.detach(this)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        conversationOf(intent)?.let { openRequest = it }
        screenOf(intent)?.let { screenRequest = it }
    }

    override fun onStart() {
        super.onStart()
        AppGraph.uiVisible.value = true
    }

    override fun onResume() {
        super.onResume()
        lastResumedAt = SystemClock.elapsedRealtime()
        resumeTick++
    }

    override fun onStop() {
        AppGraph.uiVisible.value = false
        super.onStop()
    }

    // MainActivity is exported (the launcher); extras count only with our own signature (LaunchToken).
    private fun conversationOf(intent: Intent?): OpenRequest? {
        val id = intent?.getLongExtra(EXTRA_CONVERSATION, -1L)?.takeIf { it >= 0 } ?: return null
        if (!LaunchToken.of(this).verify(LaunchToken.conversation(id), intent.getStringExtra(LaunchToken.EXTRA))) return null
        return OpenRequest(id, intent.getBooleanExtra(EXTRA_REVEAL, false))
    }

    private fun screenOf(intent: Intent?): AppScreen? {
        val name = intent?.getStringExtra(EXTRA_SCREEN) ?: return null
        if (!LaunchToken.of(this).verify(LaunchToken.screen(name), intent.getStringExtra(LaunchToken.EXTRA))) return null
        return AppScreen.entries.firstOrNull { it.name == name }
    }

    companion object {
        const val EXTRA_CONVERSATION = "com.phoneuse.extra.CONVERSATION"
        private const val EXTRA_REVEAL = "com.phoneuse.extra.REVEAL"
        private const val EXTRA_SCREEN = "com.phoneuse.extra.SCREEN"

        /** elapsedRealtime of the last onResume; the return-to-chat fallback checks it. */
        @Volatile
        var lastResumedAt: Long = 0L
            private set

        /**
         * Brings the chat to the front showing [conversationId] (after a run that operated another app).
         * Callable from the accessibility service or the application context.
         */
        fun open(context: Context, conversationId: Long) {
            context.startActivity(openIntent(context, conversationId))
        }

        /**
         * The intent [open] starts; also used by the result notification's tap. Its data URI is the
         * conversation's own, so two notifications' PendingIntents never merge; the token signs the id.
         * [reveal]: scroll to the start of the newest answer (a result notification), not to its end.
         */
        fun openIntent(context: Context, conversationId: Long, reveal: Boolean = false): Intent =
            Intent(context, MainActivity::class.java)
                .setData(Uri.parse(LaunchTargets.uri(LaunchTargets.Kind.CONVERSATION, conversationId.toString())))
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
                .putExtra(EXTRA_CONVERSATION, conversationId)
                .putExtra(EXTRA_REVEAL, reveal)
                .putExtra(LaunchToken.EXTRA, LaunchToken.of(context).sign(LaunchToken.conversation(conversationId)))

        /** Opens the app on [screen] (a notification's tap); signed like a conversation, since the activity is exported. */
        fun screenIntent(context: Context, screen: AppScreen): Intent =
            Intent(context, MainActivity::class.java)
                .setData(Uri.parse(LaunchTargets.uri(LaunchTargets.Kind.SCREEN, screen.name.lowercase())))
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
                .putExtra(EXTRA_SCREEN, screen.name)
                .putExtra(LaunchToken.EXTRA, LaunchToken.of(context).sign(LaunchToken.screen(screen.name)))
    }
}

/** A conversation to open; [reveal] shows the start of its newest answer. */
private data class OpenRequest(val id: Long, val reveal: Boolean)

internal suspend fun loadAccount(settings: SettingsStore): AccountInfo {
    val plan = com.phoneuse.auth.SettingsPlanStore(settings).load()
    val mode = settings.authMode.first()
    return AccountInfo(
        mode = mode,
        chatGptSignedIn = plan != null,
        email = plan?.email,
        hasApiKey = settings.providerKey(mode).first().isNotBlank(),
        planEnabled = plan?.canUsePlan == true,
        compatibleBaseUrl = settings.compatibleBaseUrl.first(),
        hasModel = settings.model.first().isNotBlank(),
    )
}

@Composable
private fun AppRoot(
    theme: ThemeMode,
    resumeTick: Int,
    openRequest: OpenRequest?,
    screenRequest: AppScreen?,
    onScreenHandled: () -> Unit,
    onOpenHandled: () -> Unit,
) {
    val c = pu
    val settings = AppGraph.settings
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // Memory actions from the UI: a failure (disk full, locked DB) shows a toast instead of crashing the app.
    fun memoryAction(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: com.phoneuse.memory.SecretInMemoryException) {
                // A password, card or ID number: say why it was not kept.
                Toast.makeText(context, e.message, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, tr("Couldn't change the memory", "기억을 바꾸지 못했어요"), Toast.LENGTH_SHORT).show()
            }
        }
    }
    val vm = remember {
        ChatViewModel(
            AppGraph.chats, SkydiveRuntime.chatRunner, scope,
            onDraftMoved = ConversationDrafts::move,
            onDeleted = { ConversationDrafts.forget(it) },
        )
    }

    // Keep the open conversation across activity recreation.
    // Also a new chat being followed (sent, not yet created), so its run stays stoppable from here.
    var savedCurrent by rememberSaveable { mutableStateOf<Long?>(null) }
    var savedView by rememberSaveable { mutableStateOf(ChatView.TIMELINE) }
    var savedFollowing by rememberSaveable { mutableStateOf(false) }
    var savedStale by rememberSaveable { mutableStateOf<Long?>(null) }
    var savedMoveDraft by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(vm) {
        val restore = savedCurrent
        when {
            restore != null -> vm.select(restore, savedView == ChatView.TOPIC)
            savedFollowing -> vm.resumeFollowing(savedStale, savedMoveDraft)
            savedView == ChatView.TODAY -> vm.showToday()
        }
        launch {
            vm.followingNew.collect {
                savedFollowing = it
                savedStale = vm.followStale
                savedMoveDraft = vm.moveDraftOnFollow
            }
        }
        launch { vm.view.collect { savedView = it } }
        vm.current.collect {
            savedCurrent = it
            AppGraph.shownConversation = it
        }
    }

    var screen by rememberSaveable { mutableStateOf(Screen.CHAT) }
    // Skydive floats over the other apps; its sheet has the sign-in and permissions.
    var liveSheetOpen by rememberSaveable { mutableStateOf(false) }
    var microphone by remember { mutableStateOf(SkydiveRuntime.hasMicrophone(context)) }
    LaunchedEffect(resumeTick) { microphone = SkydiveRuntime.hasMicrophone(context) }
    val activity = androidx.activity.compose.LocalActivity.current
    LaunchedEffect(activity) { SkydiveRuntime.leaveApp.collect { activity?.moveTaskToBack(true) } }
    LaunchedEffect(Unit) {
        SkydiveRuntime.setupRequested.collect { asked ->
            if (asked) {
                SkydiveRuntime.setupRequested.value = false
                liveSheetOpen = true
            }
        }
    }
    // Where the memory screen was opened from (the chat's memory chips or settings); back returns there.
    var memoryFrom by rememberSaveable { mutableStateOf(Screen.SETTINGS) }
    fun openMemory(from: Screen) {
        memoryFrom = from
        screen = Screen.MEMORY
    }
    // Coming back after a run that operated another app: show that conversation.
    // The chat pane's scroll state; a result notification asks it to show the answer's start.
    val chatPaneState = remember(vm) { ChatPaneState() }
    LaunchedEffect(openRequest) {
        val request = openRequest ?: return@LaunchedEffect
        vm.select(request.id)
        if (request.reveal) chatPaneState.reveal = request.id
        screen = Screen.CHAT
        onOpenHandled()
    }
    // A notification's own screen: a routine's opens Routines, anything else a new chat.
    LaunchedEffect(screenRequest) {
        val target = screenRequest ?: return@LaunchedEffect
        onScreenHandled()
        when (target) {
            AppScreen.HOME -> {
                vm.showToday()
                screen = Screen.CHAT
            }
            AppScreen.ROUTINES -> screen = Screen.ROUTINES
        }
    }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var accountVersion by remember { mutableIntStateOf(0) }
    val signIn by PlanSignIn.state.collectAsState()
    LaunchedEffect(signIn) {
        val result = signIn as? SignInState.Done ?: return@LaunchedEffect
        accountVersion++
        val message = if (result.planEnabled) tr("Signed in", "로그인했어요")
        else tr("Signed in. Allow ChatGPT plan use in Settings.", "로그인했어요. 설정에서 ChatGPT 요금제 사용을 허용해 주세요.")
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        PlanSignIn.consume(result)
    }
    // Settings' 커넥터 line: what is connected.
    val connectorServers by AppGraph.connectors.store.servers.collectAsState()
    val connectorGoogle by AppGraph.connectors.store.google.collectAsState()
    LaunchedEffect(Unit) {
        try {
            AppGraph.connectors.store.load()
        } catch (e: Exception) {
            android.util.Log.w("PhoneUse", "loading connectors failed", e)
        }
    }
    val connectorsSummary = (listOfNotNull("Google".takeIf { connectorGoogle?.connected == true }) + connectorServers.filter { it.enabled }.map { it.name })
        .takeIf { it.isNotEmpty() }?.joinToString(" · ", postfix = tr(" connected", " 연결됨")).orEmpty()

    val model by settings.model.collectAsState(SettingsStore.DEFAULT_MODEL)
    val modelAuto by settings.modelAuto.collectAsState(true)
    val fast by settings.fastMode.collectAsState(SettingsStore.DEFAULT_FAST_MODE)
    val effort by settings.reasoningEffort.collectAsState(ReasoningEffort.MEDIUM)
    val authMode by settings.authMode.collectAsState(null)
    // The chosen provider's presets and, with its key, the models its own endpoint lists.
    var refresh by remember { mutableIntStateOf(0) }
    val catalogWindow = remember(resumeTick) { System.currentTimeMillis() / (6 * 60 * 60 * 1000L) }
    val modelChoices by produceState(ModelChoices(), authMode, accountVersion, refresh, catalogWindow) {
        val mode = authMode ?: return@produceState
        val base = ModelChoices(
            provider = ModelProviders.label(mode),
            presets = ModelProviders.presets(mode), defaultModel = settings.automaticModel(mode),
            fastSupported = ModelProviders.supportsFast(mode),
            autoSupported = mode != com.phoneuse.app.AuthMode.COMPATIBLE,
        )
        value = base
        // The plan sign-in lists the account's own models.
        val compatible = mode == com.phoneuse.app.AuthMode.COMPATIBLE
        val (baseUrl, savedKey) = if (compatible) settings.compatibleCredentials() else "" to settings.providerKey(mode).first()
        val key = if (mode == com.phoneuse.app.AuthMode.CHATGPT) {
            val plan = com.phoneuse.auth.SettingsPlanStore(settings).load() ?: return@produceState
            value = value.copy(planUsage = plan.canUsePlan)
            try {
                com.phoneuse.auth.PlanAuth(com.phoneuse.auth.SettingsPlanStore(settings), com.phoneuse.auth.PlanTokenClient(AppGraph.http))
                    .headers().getValue("Authorization").removePrefix("Bearer ")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                plan.accessToken
            }
        } else savedKey
        if (if (compatible) baseUrl.isBlank() else key.isBlank()) return@produceState
        val shown = value.copy(onRefresh = { refresh++ })
        value = shown.copy(loading = true)
        value = try {
            val listed = ModelProviders.listModels(mode, key, AppGraph.http, baseUrl).filter { it.isNotBlank() }.distinct()
            settings.rememberListedModels(mode, listed, baseUrl)
            shown.copy(
                listed = listed, defaultModel = settings.automaticModel(mode),
                listError = if (listed.isEmpty()) tr("No models returned", "제공사가 반환한 모델이 없어요") else null,
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            shown.copy(listError = tr("Couldn't load the model list: ", "모델 목록을 불러오지 못했어요: ") + (e.message ?: e.javaClass.simpleName).take(120))
        }
    }
    val webSearch by settings.webSearch.collectAsState(true)
    val memoryOn by settings.memoryEnabled.collectAsState(true)
    val autoRemember by settings.autoRemember.collectAsState(true)
    val personalization by settings.personalization.collectAsState(Personalization())
    // Null until the first read, so "기억했어요" lines do not flash as undone.
    val memories by remember { AppGraph.memories.references() }.collectAsState(null)
    val memoryIds = remember(memories) { memories?.mapTo(HashSet()) { it.id } }
    val memoryTexts = remember(memories) { memories?.mapTo(HashSet()) { it.text } }
    // Settings "펼친 화면에서: 대화만" keeps the result pane (and flex mode's card) away.
    val unfoldedLayout by settings.unfoldedLayout.collectAsState(com.phoneuse.app.UnfoldedLayout.SIDE_BY_SIDE)
    var accountRead by remember { mutableStateOf(false) }
    val account by produceState(AccountInfo(), accountVersion, resumeTick, authMode, model.isNotBlank()) {
        // Off the main thread: reading the sign-in decrypts with the Keystore.
        value = runCatching { withContext(Dispatchers.Default) { loadAccount(settings) } }.getOrDefault(value)
        accountRead = true
    }
    val conversations by vm.conversations.collectAsState()
    val current by vm.current.collectAsState()
    // Inputs of the fold layouts (FoldLayoutPolicy).
    val topicMessages by vm.messages.collectAsState()
    val messages = topicMessages.takeIf { it.lastOrNull()?.conversationId == current }.orEmpty()
    val runningHere by vm.runningHere.collectAsState()
    val asking by vm.cardHere.collectAsState()
    val liveSteps by vm.liveSteps.collectAsState()
    val resultCard = remember(messages) { FoldLayoutPolicy.resultCard(messages) }
    val streaming by vm.streamingText.collectAsState()
    // Card states belong to the conversation on screen (a new store per conversation, remembered, so a discarded
    // composition changes nothing); every layout below shares it, so a card keeps its state across them.
    val cardStates = remember(current) { CardStateStore { CardUiState() } }
    CompositionLocalProvider(LocalCardStates provides cardStates) {
    // Scroll position and attach sheet of the chat (chatPaneState above), kept while flex mode shows no chat.
    val posture = rememberPosture()
    val multiWindow = rememberMultiWindow()
    val onResultAction = key(current) {
        rememberCardActionRunner { text ->
            if (!vm.sendCardPrompt(text, current)) Toast.makeText(context, tr("You can do that when the current task finishes", "지금 작업이 끝나면 할 수 있어요"), Toast.LENGTH_SHORT).show()
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !settings.notificationsAsked.first()) {
            settings.markNotificationsAsked()
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val accessibilityOn by PhoneUseAccessibilityService.connected.collectAsState()
    // Until the account has been read, nothing is asked for.
    val setup = SetupNeeds(
        account = accountRead && !account.ready,
        accessibility = !accessibilityOn && remember(resumeTick) { !Permissions.status(context, PermissionKey.ACCESSIBILITY).granted },
    )
    BackHandler(enabled = screen == Screen.SETTINGS) { screen = Screen.CHAT }
    BackHandler(enabled = screen == Screen.USAGE) { screen = Screen.SETTINGS }
    BackHandler(enabled = screen == Screen.MEMORY) { screen = if (memoryFrom == Screen.MEMORY) Screen.CHAT else memoryFrom }
    BackHandler(enabled = screen == Screen.CONNECTORS) { screen = Screen.SETTINGS }
    BackHandler(enabled = screen == Screen.ROUTINES) { screen = Screen.CHAT }
    val routineList by remember { com.phoneuse.routine.RoutineSystem.get(context).store.routines }.collectAsState()

    // Read inside the movable chat pane, which keeps the first lambda it was given.
    val setupState = rememberUpdatedState(setup)
    val draftState = rememberConversationDraft(current)
    // The picker and import scope survive even when a fold layout temporarily has no chat pane.
    val attach = rememberAttachActions(vm, chatPaneState)
    val chatPane = remember(vm, attach) {
        movableContentOf { showMenu: Boolean, modifier: Modifier, layout: ChatPaneLayout, composer: Pair<Long?, ConversationDraft> ->
            val (owner, ownerDraft) = composer
            ChatScreen(
                vm = vm,
                onNewChat = vm::newChat,
                current = owner,
                attach = attach,
                model = model,
                fast = fast && authMode?.let { ModelProviders.supportsFast(it) } == true,
                showMenuButton = showMenu,
                onMenu = { scope.launch { drawerState.open() } },
                onModelChip = { sheetOpen = true },
                input = ownerDraft.value,
                onInput = { ownerDraft.value = it },
                onAppendSpeech = { ownerDraft.value = ownerDraft.value.appendSpeech(it) },
                modifier = modifier,
                memoryIds = memoryIds,
                onForgetMemory = { memoryId -> memoryAction { AppGraph.memories.delete(memoryId) } },
                memoryTexts = memoryTexts,
                onRestoreMemory = { forgotten ->
                    memoryAction {
                        AppGraph.memories.restore(
                            Memory(
                                id = forgotten.id,
                                text = forgotten.text,
                                kind = runCatching { MemoryKind.valueOf(forgotten.kind) }.getOrDefault(MemoryKind.ME),
                                confidence = runCatching { Confidence.valueOf(forgotten.confidence) }.getOrDefault(Confidence.SURE),
                                conversationId = forgotten.conversationId,
                                origin = forgotten.origin,
                                date = forgotten.date,
                                due = forgotten.due,
                                createdAt = 0L,
                                updatedAt = 0L,
                            ),
                        )
                    }
                },
                onOpenMemory = { openMemory(Screen.CHAT) },
                layout = layout,
                paneState = chatPaneState,
                onSkydive = { scope.launch { SkydiveRuntime.openOrSetUp(context) } },
                setup = setupState.value,
                onSetupAccount = { screen = Screen.SETTINGS },
                onSetupAccessibility = { Permissions.open(context, PermissionKey.ACCESSIBILITY) },
            )
        }
    }

    val topInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    // The chat draws under the status bar itself.
    val sideInsets = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)

    BoxWithConstraints(Modifier.fillMaxSize().background(c.bg)) {
        val wide = maxWidth >= WIDE
        val chatColumn = FoldLayoutPolicy.chatColumnDp(maxWidth.value.toInt()).dp
        val fold = FoldLayoutPolicy.decide(
            widthDp = maxWidth.value.toInt(),
            posture = posture,
            multiWindow = multiWindow,
            hasCard = resultCard != null && unfoldedLayout == com.phoneuse.app.UnfoldedLayout.SIDE_BY_SIDE,
            runningHere = runningHere,
            asking = asking != null,
        )
        // The list is in the drawer on the phone layout, the progress layout and the result pane without a rail.
        val hasDrawer = when (fold.mode) {
            FoldMode.PHONE, FoldMode.SPLIT_PROGRESS -> true
            FoldMode.RESULT_PANE -> !fold.listRail
            FoldMode.TWO_PANE, FoldMode.FLEX -> false
        }
        // Back closes the drawer only where the drawer exists; unfolding with it open just closes it.
        BackHandler(enabled = screen == Screen.CHAT && hasDrawer && drawerState.isOpen) { scope.launch { drawerState.close() } }
        LaunchedEffect(hasDrawer) {
            if (!hasDrawer && drawerState.isOpen) drawerState.snapTo(DrawerValue.Closed)
        }

        // Phones get the four places as tabs; wide screens have the list rail or the drawer.
        val tabs = !wide && fold.mode == FoldMode.PHONE

        @Composable
        fun drawer(modifier: Modifier) = DrawerContent(
            conversations = conversations,
            current = current,
            accountLine = account.summary,
            onNewChat = {
                vm.newChat()
                scope.launch { drawerState.close() }
            },
            onSelect = {
                vm.select(it)
                scope.launch { drawerState.close() }
            },
            onDelete = { vm.delete(it) },
            // With the tabs on screen the drawer is only the conversations.
            onSettings = if (tabs) null else ({
                screen = Screen.SETTINGS
                scope.launch { drawerState.close() }
            }),
            modifier = modifier,
            onRoutines = if (tabs) null else ({
                screen = Screen.ROUTINES
                scope.launch { drawerState.close() }
            }),
            routinesOn = routineList.count { it.enabled },
        )

        @Composable
        fun withDrawer(content: @Composable () -> Unit) = ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            scrimColor = c.scrim,
            drawerContent = {
                ModalDrawerSheet(
                    drawerState = drawerState,
                    modifier = Modifier.width(318.dp),
                    drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                    drawerContainerColor = c.surface,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                ) {
                    drawer(Modifier.fillMaxWidth())
                }
            },
            content = content,
        )

        @Composable
        fun settingsPane(modifier: Modifier) = SettingsScreen(
            settings = settings,
            http = AppGraph.http,
            account = account,
            model = model,
            fast = fast,
            effort = effort,
            theme = theme,
            resumeTick = resumeTick,
            webSearch = webSearch,
            memory = MemorySettings(memoryOn, autoRemember, memories?.size ?: 0, personalization),
            onAccountChanged = { accountVersion++ },
            onOpenModelSheet = { sheetOpen = true },
            onOpenUsage = { screen = Screen.USAGE },
            onOpenMemory = { openMemory(Screen.SETTINGS) },
            onDeleteAll = {
                // The chat leaves the deleted conversation and any run stops; FullWipe deletes everything else
                // (and the conversations again, in case the screen's own delete raced a new one).
                // The run is stopped and waited for first, and the wipe runs in the process scope (AppGraph.wipeAll).
                vm.newChat()
                com.phoneuse.app.FullWipe.resultText(AppGraph.wipeAll(context))
            },
            onBack = if (tabs) null else ({ screen = Screen.CHAT }),
            modifier = modifier,
            onOpenConnectors = { screen = Screen.CONNECTORS },
            onOpenSkydive = { liveSheetOpen = true },
            connectorsSummary = connectorsSummary,
            onExport = { com.phoneuse.chat.ChatExport.saveToDownloads(context, AppGraph.chats) },
            countExpired = { days -> AppGraph.expiredConversations(days) },
        )

        @Composable
        fun page() {
            when (screen) {
                Screen.ROUTINES -> Box(Modifier.fillMaxSize().windowInsetsPadding(topInsets), contentAlignment = Alignment.TopCenter) {
                    RoutinesScreen(
                        onBack = if (tabs) null else ({ screen = Screen.CHAT }),
                        // The sentence goes to a new chat, where make_routine shows the preview card to save.
                        onMakeFromSentence = { text ->
                            val started = vm.startTyped(tr("Make a routine: $text", "루틴 만들어줘: $text"))
                            if (started) {
                                screen = Screen.CHAT
                            } else {
                                Toast.makeText(context, tr("You can do that when the current task finishes", "지금 작업이 끝나면 할 수 있어요"), Toast.LENGTH_SHORT).show()
                            }
                            started
                        },
                        onOpenConversation = { id ->
                            vm.select(id)
                            screen = Screen.CHAT
                        },
                        resumeTick = resumeTick,
                        modifier = Modifier.widthIn(max = 640.dp),
                    )
                }
                Screen.CONNECTORS -> Box(Modifier.fillMaxSize().windowInsetsPadding(topInsets), contentAlignment = Alignment.TopCenter) {
                    ConnectorsScreen(
                        connectors = AppGraph.connectors,
                        resumeTick = resumeTick,
                        onBack = { screen = Screen.SETTINGS },
                        modifier = Modifier.widthIn(max = 640.dp),
                    )
                }
                Screen.SETTINGS -> Box(Modifier.fillMaxSize().windowInsetsPadding(topInsets), contentAlignment = Alignment.TopCenter) {
                    settingsPane(Modifier.widthIn(max = 640.dp))
                }
                // Board UnfoldedSettings: wide screens keep the settings list beside the memory pane.
                Screen.MEMORY -> if (wide) {
                    Row(Modifier.fillMaxSize().windowInsetsPadding(topInsets)) {
                        Box(Modifier.width(360.dp).fillMaxHeight()) { settingsPane(Modifier.fillMaxWidth()) }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(c.line))
                        MemoryScreen(
                            store = AppGraph.memories,
                            memoryOn = memoryOn,
                            onMemoryOn = { v -> scope.launch { settings.setMemoryEnabled(v) } },
                            onBack = null,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            wide = true,
                        )
                    }
                } else {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(topInsets), contentAlignment = Alignment.TopCenter) {
                        MemoryScreen(
                            store = AppGraph.memories,
                            memoryOn = memoryOn,
                            onMemoryOn = { v -> scope.launch { settings.setMemoryEnabled(v) } },
                            // Opened from its tab it has nowhere to go back to.
                            onBack = if (tabs && memoryFrom == Screen.MEMORY) null else ({ screen = memoryFrom }),
                            modifier = Modifier.widthIn(max = 640.dp),
                        )
                    }
                }
                Screen.USAGE -> Box(Modifier.fillMaxSize().windowInsetsPadding(topInsets), contentAlignment = Alignment.TopCenter) {
                    UsageScreen(
                        settings = settings,
                        usage = AppGraph.usage,
                        onBack = { screen = Screen.SETTINGS },
                        modifier = Modifier.widthIn(max = 640.dp),
                    )
                }
                Screen.CHAT -> {
                    val card = resultCard
                    when {
                        fold.mode == FoldMode.TWO_PANE -> Row(Modifier.fillMaxSize()) {
                            Box(Modifier.width(LIST_RAIL).fillMaxHeight().background(c.surface)) {
                                drawer(Modifier.fillMaxWidth())
                            }
                            Box(Modifier.width(1.dp).fillMaxHeight().background(c.line))
                            Box(Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(sideInsets), contentAlignment = Alignment.TopCenter) {
                                chatPane(false, Modifier.widthIn(max = 560.dp), ChatPaneLayout.NORMAL, current to draftState)
                            }
                        }
                        // Board UnfoldedFlex: the whole screen; opening the device flat again returns to the chat.
                        fold.mode == FoldMode.FLEX && card != null -> FlexScreen(
                            pane = card,
                            // While the agent answers here, its live text; otherwise the newest reply.
                            reply = FoldLayoutPolicy.flexReply(messages, runningHere, streaming),
                            outdated = FoldLayoutPolicy.cardIsOutdated(messages, card),
                            onAction = onResultAction,
                            runningHere = runningHere,
                            liveSteps = liveSteps,
                            onVoice = { spoken ->
                                if (!vm.send(spoken)) Toast.makeText(context, tr("You can speak when the task in the other chat finishes", "다른 대화의 작업이 끝나면 말할 수 있어요"), Toast.LENGTH_SHORT).show()
                            },
                            onStop = { vm.stop() },
                            modifier = Modifier.fillMaxSize().windowInsetsPadding(topInsets),
                        )
                        // Board Unfolded / UnfoldedPhotos: the chat, then the conversation's last card large.
                        fold.mode == FoldMode.RESULT_PANE && card != null -> {
                            @Composable
                            fun panes() = Row(Modifier.fillMaxSize()) {
                                if (fold.listRail) {
                                    Box(Modifier.width(LIST_RAIL).fillMaxHeight().background(c.surface)) {
                                        drawer(Modifier.fillMaxWidth())
                                    }
                                    Box(Modifier.width(1.dp).fillMaxHeight().background(c.line))
                                }
                                Box(Modifier.width(chatColumn).fillMaxHeight().windowInsetsPadding(sideInsets)) {
                                    chatPane(!fold.listRail, Modifier.fillMaxSize(), ChatPaneLayout.BESIDE_RESULT, current to draftState)
                                }
                                Box(Modifier.width(1.dp).fillMaxHeight().background(c.line))
                                ResultPane(card, onResultAction, Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(topInsets))
                            }
                            if (fold.listRail) panes() else withDrawer { panes() }
                        }
                        else -> {
                            @Composable
                            fun chat() {
                                Box(Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(sideInsets)) {
                                    // Board UnfoldedSplit: a small window beside the app being operated shows the progress only.
                                    val layout = if (fold.mode == FoldMode.SPLIT_PROGRESS) ChatPaneLayout.PROGRESS else ChatPaneLayout.NORMAL
                                    chatPane(true, Modifier.fillMaxSize(), layout, current to draftState)
                                }
                            }
                            // With the tabs, the drawer covers them too (below).
                            if (tabs) chat() else withDrawer { chat() }
                        }
                    }
                }
            }
        }

        val onTab = screen == Screen.CHAT || screen == Screen.ROUTINES || screen == Screen.SETTINGS || (screen == Screen.MEMORY && memoryFrom == Screen.MEMORY)
        var barHeight by remember { mutableStateOf(0.dp) }
        val density = LocalDensity.current
        val barShown = tabs && onTab
        // The bar stays where it is and the keyboard covers it, so the page above has that much less to avoid.
        val covered = if (barShown) barHeight else 0.dp
        @Composable
        fun place() = Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(PaddingValues(bottom = covered))) { page() }
            if (barShown) {
                TabBar(
                    listOf(
                        PuTab(Screen.CHAT, tr("Chat", "대화"), PuIcons.Chat, PuIcons.ChatFilled, badge = screen != Screen.CHAT && asking != null),
                        PuTab(Screen.ROUTINES, tr("Routines", "루틴"), PuIcons.Clock, PuIcons.ClockFilled),
                        PuTab(Screen.MEMORY, tr("Memory", "메모리"), PuIcons.Spark, PuIcons.SparkFilled),
                        PuTab(Screen.SETTINGS, tr("Settings", "설정"), PuIcons.Person, PuIcons.PersonFilled),
                    ),
                    selected = screen,
                    onSelect = { if (it == Screen.MEMORY) openMemory(Screen.MEMORY) else screen = it },
                    Modifier
                        .onSizeChanged { barHeight = with(density) { it.height.toDp() } }
                        .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .padding(bottom = 4.dp),
                )
            }
        }
        if (tabs) withDrawer { place() } else place()
    }

    if (liveSheetOpen) {
        SkydiveSheet(microphone, onMicrophone = { microphone = it; SkydiveRuntime.enableMicrophone(context) }, onDismiss = { liveSheetOpen = false })
    }
    val sheetMode = authMode
    if (sheetOpen && sheetMode != null && modelChoices.provider == ModelProviders.label(sheetMode)) {
        ModelSheet(
            model = model,
            fast = fast,
            effort = effort,
            onModel = { scope.launch { settings.setModel(it, sheetMode) } },
            auto = modelAuto,
            onAuto = if (modelChoices.autoSupported) ({ scope.launch { settings.setModelAuto(sheetMode) } }) else null,
            onFast = { scope.launch { settings.setFastMode(it) } },
            onEffort = { scope.launch { settings.setReasoningEffort(it) } },
            onDismiss = { sheetOpen = false },
            choices = modelChoices,
        )
    }
    }
}
