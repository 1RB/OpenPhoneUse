package com.phoneuse.skydive

import android.content.Context
import com.phoneuse.app.AppGraph
import com.phoneuse.i18n.tr
import com.phoneuse.overlay.OverlayUserGate
import com.phoneuse.service.PhoneUseAccessibilityService
import com.phoneuse.skydive.auth.ChatGptLogin
import com.phoneuse.skydive.auth.ChatGptSignIn
import com.phoneuse.skydive.auth.SubscriptionAccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * EXPERIMENT on its own branch: drives this phone with OpenAI Skydive through the undocumented endpoint freefall
 * found. One session at a time, and never beside an agent run. Main thread.
 */
internal object SkydiveRuntime {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val login = ChatGptLogin()
    private var factory: ScreenWebRtcFactory? = null

    val account by lazy { SkydiveAccount(AppGraph.settings, login).also { scope.launch { it.load() } } }
    private val tokensToSave = kotlinx.coroutines.channels.Channel<com.phoneuse.skydive.auth.ChatGptTokens>(1)
    val signIn = ChatGptSignIn(login) { tokensToSave.trySend(it) }
    private var signInJob: Job? = null

    private val backgroundSince: StateFlow<Long?> by lazy {
        AppGraph.uiVisible
            .map { front -> if (front) null else System.currentTimeMillis() }
            .stateIn(scope, SharingStarted.Eagerly, null)
    }

    private val _progress = MutableStateFlow<SessionProgress?>(null)
    val progress: StateFlow<SessionProgress?> = _progress.asStateFlow()
    private val _result = MutableStateFlow<SessionResult?>(null)
    val result: StateFlow<SessionResult?> = _result.asStateFlow()
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private var agent: SkydiveAgent? = null

    fun startSignIn() {
        if (signInJob?.isActive == true) return
        signInJob = scope.launch { if (signIn.run()) account.save(tokensToSave.receive()) }
    }

    fun cancelSignIn() {
        signInJob?.cancel()
        signIn.reset()
    }

    fun signOut() {
        stop()
        scope.launch { account.signOut() }
    }

    /** Why a session cannot start now, or null. */
    fun blocker(offline: Boolean = false): String? = when {
        _running.value -> tr("A session is already running.", "이미 세션이 진행 중이에요.")
        AppGraph.runner.running.value -> tr("Start this when the current task finishes.", "지금 작업이 끝난 뒤에 시작해 주세요.")
        PhoneUseAccessibilityService.instance == null -> tr("Turn on the accessibility service first.", "접근성 서비스를 먼저 켜 주세요.")
        !offline && account.label.value == null -> tr("Sign in to ChatGPT first.", "ChatGPT 로그인이 필요해요.")
        else -> null
    }

    fun start(context: Context, goal: String, microphone: Boolean, offline: Boolean = false, onEnd: () -> Unit) {
        val service = PhoneUseAccessibilityService.instance
        if (service == null || blocker(offline) != null) return onEnd()
        _running.value = true
        _result.value = null
        _progress.value = null
        backgroundSince // starts following the app's visibility
        val rtc = factory ?: ScreenWebRtcFactory(context.applicationContext).also { factory = it }
        val check = if (offline) OfflineCheck(context.applicationContext) else null
        val signaler = check ?: SkydiveSignaling(SubscriptionAccess(account), EFFORT, replies = SkydiveSignaling.Replies.OVERLAY)
        var session: AccessibilitySkydiveSession? = null
        val bar = SkydiveBar(service, onMute = { session?.toggleMute() }, onStop = ::stop)
        val live = AccessibilitySkydiveSession(service, rtc, signaler, bar, OverlayUserGate(bar), backgroundSince, microphone)
        session = live
        val current = SkydiveAgent(live)
        agent = current
        scope.launch {
            // A routine or a chat run needs the same screen: it wins.
            val yields = launch {
                AppGraph.runner.running.first { it }
                current.cancel()
            }
            val lost = launch {
                PhoneUseAccessibilityService.connected.first { !it }
                current.cancel()
            }
            try {
                bar.setMuted(!microphone)
                bar.show(this)
                _result.value = withContext(Dispatchers.Default) {
                    current.run(goal) { p ->
                        _progress.value = p
                        scope.launch { bar.setStatus(live.streamProblem ?: p.statusLine) }
                    }
                }
            } catch (e: RuntimeException) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _result.value = SessionResult(SessionOutcome.FAILED, tr("Couldn't start the session: ${e.javaClass.simpleName}", "세션을 시작하지 못했어요: ${e.javaClass.simpleName}"), 0, emptyList())
            } finally {
                withContext(NonCancellable) {
                    yields.cancel()
                    lost.cancel()
                    bar.close()
                    withContext(Dispatchers.Default) { check?.close() }
                    agent = null
                    _running.value = false
                    onEnd()
                }
            }
        }
    }

    /** Ends the session and forgets what the last one said ("Delete all data"); the sign-in stays. */
    fun forget() {
        stop()
        _result.value = null
        _progress.value = null
    }

    fun followUp(text: String) {
        if (text.isNotBlank()) agent?.sendFollowUp(text.trim())
    }

    fun stop() {
        agent?.cancel()
    }

    private const val EFFORT = "low"
}
