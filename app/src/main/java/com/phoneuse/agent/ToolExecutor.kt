package com.phoneuse.agent

import com.phoneuse.i18n.tr
import com.phoneuse.cards.CardSpec
import com.phoneuse.chat.ForgottenMemory
import com.phoneuse.chat.MemoryRef
import com.phoneuse.chat.PlanRevision
import com.phoneuse.files.FileTools
import com.phoneuse.model.InputItem
import com.phoneuse.model.ToolSpec
import com.phoneuse.model.VisionProfile
import com.phoneuse.phone.ContactAdder
import com.phoneuse.phone.SmsTool
import com.phoneuse.risk.RiskCategory
import com.phoneuse.risk.SystemSurface
import com.phoneuse.risk.severer
import com.phoneuse.screen.Bounds
import com.phoneuse.screen.CompressedScreen
import com.phoneuse.screen.CoordinateRangeException
import com.phoneuse.screen.CoordinateSpace
import com.phoneuse.screen.ImageSize
import com.phoneuse.screen.ScreenSnapshot
import com.phoneuse.screen.TreeCompressor
import com.phoneuse.screen.UiNode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.hypot

data class ToolResult(
    val output: String,
    val screen: CompressedScreen?,
    val screenshot: ByteArray?,
    val finishedSummary: String?,
    /** True when the tool acted on or read the phone screen (not a file, ask_user, finish or list_apps call). */
    val deviceTool: Boolean = false,
    /** A valid card from show_card, to be shown with this run's reply. */
    val card: CardSpec? = null,
    /** finish's stay_in_app: the result is the other app on screen, so the run does not return to the chat. */
    val stayInApp: Boolean = false,
    /** finish's success (default true); false when the model reported the task could not be done. */
    val finishedOk: Boolean = true,
    /** A memory remember saved; the reply shows "기억했어요 · <text> [취소]" for it. */
    val remembered: MemoryRef? = null,
    /** A memory forget removed; the reply shows "잊었어요 · <text> [되돌리기]" for it. */
    val forgotten: ForgottenMemory? = null,
    val fact: ActionFact = ActionFact.Unknown,
    val plan: PlanRevision? = null,
)

/** Malformed or missing arguments; reported as "ERROR: invalid arguments: ...". */

/** A step that could not be carried out; reported as "ERROR: ...". */
private class StepFail(message: String, val fact: ActionFact = ActionFact.Failed) : Exception(message)

/** A downstream progress collector failed. Carry its exception through the device-error handlers, then rethrow it. */
private class ProgressDeliveryFailed(val original: Exception) : CancellationException()

/** Preserve a dispatched action across a failed readback, and propagate a failure delivering its progress. */
internal suspend fun withActionFacts(
    onFact: suspend (ActionFact) -> Unit,
    run: suspend (suspend (ActionFact) -> Unit) -> ToolResult,
): ToolResult {
    var lastFact: ActionFact? = null
    val result = try {
        run { fact ->
            if (fact === ActionFact.Interrupted && lastFact != null) return@run
            lastFact = fact
            try {
                onFact(fact)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw ProgressDeliveryFailed(e)
            }
        }
    } catch (e: ProgressDeliveryFailed) {
        throw e.original
    }
    return when (result.fact) {
        ActionFact.Failed, ActionFact.Interrupted -> lastFact?.let { result.copy(fact = it) } ?: result
        else -> result
    }
}

/** The element the model chose is no longer on the live screen [fresh]; nothing was done. */
private class StaleTarget(val fresh: CompressedScreen, val fact: ActionFact = ActionFact.TargetChanged) : Exception("screen changed")
private class WithheldScreen(val screen: CompressedScreen) : Exception("screen capture failed")

/**
 * [trustUserAuthorized] false (a run started from a card button, whose text the user did not write) makes
 * every SEND ask for confirmation even when the model sets user_authorized.
 */
class ToolExecutor(
    private val device: DeviceController,
    private val gate: UserGate,
    files: FileTools? = null,
    private val trustUserAuthorized: Boolean = true,
    memory: MemoryAccess? = null,
    phone: PhoneAccess? = null,
    /** Tools of connected MCP servers and Google for this run (see [ConnectorTools]); null = none. */
    private val connectors: ConnectorTools? = null,
    /** Notification and text-message tools (see [MessagingAccess]); null = none. */
    messaging: MessagingAccess? = null,
    /** make_routine; null leaves it out. */
    routines: RoutineAccess? = null,
    /**
     * Settings "메시지 보내기 전 확인" (see [ConfirmPolicy]): false lets SEND and CHANGE go without a card. It applies
     * only where the user wrote the request ([trustUserAuthorized]); send_sms, MONEY and SECURITY always ask, and
     * DELETE asks unless the user asked for that single, undoable deletion (see [requiredConfirmation]).
     */
    confirmSend: Boolean = true,
    /** Settings "모델에 보내는 화면 내용: 글자만": false keeps screenshots out of the run (the screen tree still goes). */
    private val screenshots: Boolean = true,
    /**
     * An earlier run of this conversation read third-party text (ChatRepository.thirdPartySeen): its
     * history may carry that text, so remember only guesses, user_authorized is ignored, the confirm setting
     * does not skip cards and a typed confirmed write is refused. The card's own button still saves.
     */
    private val historyTainted: Boolean = false,
    /** A routine run's saved message: user_authorized then skips SEND only for exactly it (see [FixedSend]). */
    val fixedSend: FixedSend? = null,
    /** The app context, for modules that read the phone themselves (see [ToolDeps.context]); null in unit tests. */
    appContext: android.content.Context? = null,
    /** How this run's model takes screenshots and names points on them. */
    private val vision: VisionProfile = VisionProfile.UNSCALED,
    /** Builds the run's tool modules; tests may add one (see [ToolRegistry] for adding a module for real). */
    registry: (ToolDeps) -> List<ToolModule> = ToolRegistry::modules,
) {
    /**
     * The gate for every confirmation the setting may skip; send_sms keeps [gate] (it always asks). Decided at each
     * confirmation: a card is skipped only while the switch is off, the user wrote the request, the history is clean
     * and this run has not read third-party text so far (a screen, a notification, a mail). A routine run ignores the
     * switch (its only skip is its own [fixedSend] match; the runner also passes confirmSend for every routine).
     */
    private val confirming: UserGate = ConfirmPolicyGate(gate) {
        confirmSend || !trustUserAuthorized || historyTainted || runThirdParty || fixedSend != null
    }
    /** Third-party text entered this run itself (history aside). */
    @Volatile private var runThirdParty = false

    /** True once text the user did not write entered the run, here or in an earlier run (see [markThirdParty]). */
    val thirdPartySeen: Boolean get() = historyTainted || runThirdParty

    /**
     * Records that text the user did not write entered the run (e.g. a hosted web search, reported by the loop);
     * from then on remember only stores guesses. Tool outputs and screens mark it by themselves.
     */
    fun markThirdParty() {
        runThirdParty = true
    }

    /** What the user wrote in this run (the message and any instruction sent while it works), normalized. */
    private val userWords = StringBuilder()

    /**
     * Records [text] as the user's own words for this run. Once the run has read third-party text, user_authorized
     * only counts for a send whose text appears in them verbatim (see [userAuthorized]).
     */
    fun userSaid(text: String) {
        userWords.append(' ').append(norm(text))
    }

    /**
     * Whether the user's own words in this run fix both [to] and exactly [body]: the text appears verbatim and the
     * recipient's number or name does too, as a number or a word of its own ([saysNumber], [saysName]). Such a send
     * was decided by the user, so it needs no card whatever the run read since. Never in a routine or card-started
     * run, and never for the helper.
     */
    fun userFixedSend(to: String, body: String): Boolean {
        if (!trustUserAuthorized || helperCall || fixedSend != null) return false
        val words = userWords.toString()
        val text = norm(body)
        if (text.isEmpty() || !words.contains(text)) return false
        return if (to.none(Char::isLetter)) saysNumber(words, to) else saysName(words, to)
    }

    /**
     * Whether a step's user_authorized may count at all: the user wrote this run's request, and this is not the
     * helper, which never saw it. It is still only the model's word, so it never spares a card for money, security, or
     * a permanent or bulk deletion, and a send is checked further ([userAuthorized]).
     */
    private fun claimCounts(): Boolean = trustUserAuthorized && !helperCall && fixedSend == null && userWords.isNotBlank()

    /** A phone tool's user_authorized, where it may count. */
    internal fun userAsked(args: JsonObject): Boolean = args.bool(RiskDeclaration.REQUESTED) == true && claimCounts()

    /** Whether the user's own words in this run name this recipient: [number], or one of [names] as a word of its own. */
    internal fun userNamed(names: List<String>, number: String): Boolean =
        userWords.toString().let { words -> saysNumber(words, number) || names.any { saysName(words, it) } }

    /**
     * Whether the user's own words in this run give this contact: [number] (6+ digits) as a number of its own, the
     * [name], and the [email] when there is one. A name or an address the model chose still gets the card.
     */
    fun userGaveContact(name: String, number: String, email: String?): Boolean {
        if (!trustUserAuthorized || helperCall || fixedSend != null) return false
        val words = userWords.toString()
        return number.count(Char::isDigit) >= 6 && saysNumber(words, number) && saysName(words, name) &&
            (email == null || norm(email).let { it.isNotEmpty() && it in words })
    }

    /** True while the delegate helper's call runs: the helper never saw the user's words (see [userAuthorized]). */
    private var helperCall = false

    /** This run's tool modules, from [ToolRegistry] unless a test passes its own list. */
    private val modules: List<ToolModule> = registry(
        ToolDeps(
            device, gate, confirming, files, memory, phone, messaging, routines, connectors,
            runTainted = { runThirdParty }, historyTainted = historyTainted, screen = ScreenModule(), context = appContext,
            userFixedSend = ::userFixedSend, userAsked = ::userAsked, userNamed = ::userNamed,
            userGaveContact = ::userGaveContact, claimCounts = { claimCounts() && !historyTainted },
        ),
    )

    /** Tools whose output is the user's own words or data (see [ToolModule.userText]). */
    private val userText: Set<String> = modules.flatMapTo(HashSet()) { it.userText }

    /** Every module's offered tools, in registry order (the model prompt; see ToolSpecsPinTest). */
    val specs: List<ToolSpec> = modules.flatMap { m -> m.offered.let { offered -> m.specs.filter { it.name in offered } } }

    /** [DeviceController.interruptions] when the screen was last read; a newer count makes indices stale. */
    private var seenInterruptions: Int? = null
    // A later re-read can belong to the user who took over the screen, even if it shows the same app.
    private var actionSession: Int? = null

    /** The app the last open_app / open_route opened; its settle is short when that app was already in front. */
    private var launchedPackage: String? = null

    /** Settle and screen-read time of the calls since the loop last reset it (step timing log). */
    val clock = ToolClock()

    /** Set by a quick settle (see [Speculation]); the loop takes it after each step. */
    private var watch: ScreenWatch? = null

    /** Apps checked this run (see [checkedScreen]): true for a confirmed block, false for a previous success. */
    private val protectedApps = HashMap<String, Boolean>()

    private class ScreenRead(val tree: ScreenSnapshot, val session: Int?) {
        val screen = TreeCompressor.compress(tree)
        var captureSucceeded = false
    }

    private var lastRead: ScreenRead? = null

    /** What the last batch's steps named by label turned out to be, by step number; for [RouteRecorder]. */
    internal val namedControls = HashMap<Int, RouteRecorder.Control>()

    /** The pending [ScreenWatch] of the last screen read, if that read ended early; clears it. */
    fun takeWatch(): ScreenWatch? = watch.also { watch = null }

    fun playingOrInCall(): Boolean = device.playingOrInCall()

    /** The live screen's hash (see [DeviceController.screenHash]). */
    suspend fun liveScreenHash(): Int? = device.screenHash()

    suspend fun observe(): ToolResult {
        markThirdParty()
        return screenResult("", refresh())
    }

    /**
     * [current] may be null; a tool that needs the screen then observes first. [fromHelper]: the delegate helper
     * made the call; its user_authorized never counts (it did not see what the user wrote).
     */
    suspend fun execute(
        call: InputItem.FunctionCall, current: CompressedScreen?, fromHelper: Boolean = false,
        onFact: suspend (ActionFact) -> Unit = {},
    ): ToolResult {
        helperCall = fromHelper
        if (call.name in DEVICE_TOOLS) actionSession = device.interruptions()
        return try {
            val result = withActionFacts(onFact) { record -> executeInner(call, current, record) }
            // Any output but the user's own answer, a memory tool's echo or the user's own contacts and alarms is text the user did not write.
            if (call.name !in userText) markThirdParty()
            result.copy(deviceTool = call.name in DEVICE_TOOLS)
        } finally {
            helperCall = false
        }
    }

    private suspend fun executeInner(
        call: InputItem.FunctionCall, current: CompressedScreen?, onFact: suspend (ActionFact) -> Unit,
    ): ToolResult =
        try {
            if (current != null && call.name in SCREEN_TOOLS && interruptedSinceRead()) return interrupted(onFact)
            var args = parseArgs(call.argumentsJson)
            if (call.name in TWO_FINGER_TOOLS) checkGestureTarget(args)
            if (current == null && call.name in SCREEN_TOOLS) markThirdParty()
            if (current == null && call.name in SCREEN_TOOLS && namesSpot(call.name, args)) {
                // An element number or point chosen before any screen was seen (a guess, or one remembered from an
                // earlier run) would hit whatever is there now: show the screen instead.
                onFact(ActionFact.ScreenUnavailable)
                return screenResult("STOPPED: $UNSEEN Nothing was done.", refresh()).copy(fact = ActionFact.ScreenUnavailable)
            }
            val screen = current ?: if (call.name in SCREEN_TOOLS) refresh() else null
            // An app that hides its screen from capture is never operated (see PROTECTED); leaving it is still allowed.
            if (screen != null && call.name in SCREEN_TOOLS &&
                (screen.captureBlocked || protectedApps[screen.packageName] == true)
            ) {
                throw WithheldScreen(screen)
            }
            checkDeclared(call.name, args)
            args = toDisplay(call.name, args, screen?.space)
            dispatch(call, args, CallContext(screen, onFact))
        } catch (e: ScreenInterruptedException) {
            interrupted(onFact)
        } catch (e: WithheldScreen) {
            withheldResult("STOPPED: nothing was done.\n\n# Screen\n", e.screen)
        } catch (e: StaleTarget) {
            onFact(e.fact)
            screenResult("STOPPED: $STALE Nothing was done.", e.fresh).copy(fact = e.fact)
        } catch (e: ServiceUnavailableException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: ArgException) {
            error("invalid arguments: ${e.message}")
        } catch (e: CoordinateRangeException) {
            error("invalid arguments: ${e.message}. Nothing was done")
        } catch (e: StepFail) {
            error(e.message ?: "failed").copy(fact = e.fact)
        } catch (e: Exception) {
            error(e.message ?: e.toString())
        }

    /** Every judged step says its risk before anything runs, so a batch never stops halfway over a missing one. */
    private fun checkDeclared(tool: String, args: JsonObject) {
        if (tool in RiskDeclaration.JUDGED_TOOLS) RiskDeclaration.parse(args, claimNeeded = !helperCall)
        if (tool == "batch") forEachStep(args) { n, name, step ->
            try {
                checkDeclared(name, step)
            } catch (e: ArgException) {
                throw ArgException("step $n ($name): ${e.message}")
            }
            step
        }
    }

    /** [args] with the model's coordinates, inside a batch too, as display pixels. The only place they are converted. */
    private fun toDisplay(tool: String, args: JsonObject, space: CoordinateSpace?): JsonObject = when {
        space == null -> args
        tool == "batch" -> forEachStep(args) { _, name, step -> toDisplay(name, step, space) }
        tool !in POINT_TOOLS -> args
        else -> JsonObject(args.mapValues { (key, value) ->
            when (key) {
                "x", "x1", "x2" -> args.int(key)?.let { JsonPrimitive(space.xToDisplay(it, key)) }
                "y", "y1", "y2" -> args.int(key)?.let { JsonPrimitive(space.yToDisplay(it, key)) }
                "spread_px" -> (value as? JsonPrimitive)?.takeUnless { it.isString }?.let { args.int(key) }?.takeIf { it > 0 }
                    ?.let { JsonPrimitive(space.spanToDisplay(it)) }
                else -> null
            } ?: value
        })
    }

    /** A batch's [args] with each well-formed step's arguments replaced by [change]; the batch reports the others itself. */
    private fun forEachStep(args: JsonObject, change: (n: Int, tool: String, step: JsonObject) -> JsonObject): JsonObject {
        val actions = args["actions"] as? JsonArray ?: return args
        val changed = actions.mapIndexed { i, action ->
            val step = action as? JsonObject
            val tool = (step?.get("tool") as? JsonPrimitive)?.content
            if (step == null || tool == null || tool !in BATCH_TOOLS) action
            else JsonObject(step + ("args" to change(i + 1, tool, step["args"] as? JsonObject ?: JsonObject(emptyMap()))))
        }
        return JsonObject(args + ("actions" to JsonArray(changed)))
    }

    /** Routes the call to the first module that takes it (a module refuses a tool this run does not offer). */
    private suspend fun dispatch(call: InputItem.FunctionCall, args: JsonObject, context: ToolContext): ToolResult {
        val module = modules.firstOrNull { it.handles(call.name) } ?: return error("unknown tool ${call.name}")
        return module.run(call.name, args, context)
    }

    private inner class CallContext(
        override val screen: CompressedScreen?, private val onFact: suspend (ActionFact) -> Unit,
    ) : ToolContext {
        override suspend fun recordFact(fact: ActionFact) = onFact(fact)

        override suspend fun settled(head: String, afterTool: String?, launched: String?): ToolResult {
            if (afterTool != null) launchedPackage = launched
            recordFact(if (afterTool == null) ActionFact.Returned else dispatchedFact(afterTool))
            val result = this@ToolExecutor.settled(head, afterTool)
            return if (afterTool == null) result.copy(fact = ActionFact.Returned)
                else result.copy(fact = dispatchedFact(afterTool, result))
        }
    }

    /**
     * The screen tools. They stay in the executor because they share its screen state: the last read and its
     * interruption count, the element a step acted on, the app last launched and the settle after each step.
     */
    private inner class ScreenModule : ToolModule {
        override val specs: List<ToolSpec> = ScreenToolSpecs.all(vision.format, screenshots)

        override suspend fun run(name: String, args: JsonObject, context: ToolContext): ToolResult {
            val current = context.screen
            return when (name) {
                "list_apps" -> listApps(args.str("query"))
                "screenshot" -> screenshotTool()
                "get_screen" -> observe()
                "batch" -> batch(args, current ?: return error("no screen"), context)
                in BATCH_TOOLS -> {
                    // The settle compares against the live screen the step acted on, when it read one.
                    val result = runStep(name, args, current, onPartial = context::recordFact) ?: return cancelled()
                    context.recordFact(dispatchedFact(name))
                    val clickedAt = clickFallback
                    val baseline = actedOn ?: current
                    var settled = settled(result, name, baseline)
                    if (unchanged(settled, baseline)) {
                        // An app may report a click as done and do nothing: touch the same spot for real, once. A slow
                        // app may still answer after the quick settle, so it looks once more before touching.
                        if (clickedAt != null) {
                            settled = settled(result, baseline = baseline)
                            if (unchanged(settled, baseline) && device.tap(clickedAt.first, clickedAt.second)) {
                                settled = settled(result, name, baseline)
                            }
                        }
                        if (unchanged(settled, baseline)) settled = settled.copy(output = NO_CHANGE_HEAD.replace("%s", result) + settled.output.removePrefix(result))
                    }
                    settled.copy(fact = dispatchedFact(name, settled))
                }
                // delegate is AgentLoop's (its helper model); it never reaches the executor while offered.
                else -> error("unknown tool $name")
            }
        }
    }

    // ---- single steps -------------------------------------------------------------------------

    /**
     * The live screen the last step acted on (read just before it), or null when it read none; the settle after
     * the step compares against it.
     */
    private var actedOn: CompressedScreen? = null
    private var tappedIndex: Int? = null

    // Keep the identifying data in this run only. The key carried by the UI event has no screen content.
    private data class TapTarget(val tool: String, val identity: Identity, val window: Int, val path: List<Int>, val viewId: String?, val session: Int?)
    private var lastTap: TapTarget? = null
    private var tapKey: Any? = null

    /** A checked result can back a step observation only when Android completed the underlying screen read. */
    internal fun canDescribeScreen(result: ToolResult): Boolean {
        val screen = result.screen ?: return false
        return actionSession == device.interruptions() && !screen.captureBlocked && lastRead?.tree?.truncated != true &&
            (result.screenshot != null || screen.elements.isNotEmpty())
    }

    private fun dispatchedFact(tool: String, result: ToolResult? = null): ActionFact {
        if (tool == "wait") return ActionFact.Waited
        val after = result?.screen
        val visible = result != null && canDescribeScreen(result)
        if (visible && tool == "open_app" && launchedPackage != null && after?.packageName == launchedPackage)
            return ActionFact.AppVisible
        val index = tappedIndex
        val before = actedOn
        if (tool !in setOf("tap", "long_press") || index == null || before == null)
            return ActionFact.Dispatched(tool, visible)
        val oldNode = before.elements.getValue(index)
        val id = identity(index, before) ?: return ActionFact.Dispatched(tool, visible)
        val target = TapTarget(tool, id, oldNode.windowId, oldNode.path, oldNode.viewId, actionSession)
        if (target != lastTap) tapKey = Any()
        lastTap = target
        if (visible && after != null && oldNode.checkable) {
            val next = sameElement(index, before, after)?.let { after.elements[it] }
            if (next != null && next.checkable && next.windowId == oldNode.windowId && next.path == oldNode.path &&
                next.viewId == oldNode.viewId && next.checked != oldNode.checked)
                return ActionFact.Checked(next.checked, tapKey)
        }
        val helperLabel = if (helperCall && visible && oldNode.visibleToUser && !containsPrivateField(oldNode)
        ) before.labels[index]?.takeIf { it.isNotBlank() } else null
        return ActionFact.Dispatched(tool, visible, tapKey, helperLabel)
    }

    // A container's displayed label can include its children's text. Never carry an input's contents with it.
    private fun containsPrivateField(node: UiNode): Boolean =
        node.editable || node.password || node.className?.endsWith("EditText") == true || isPasswordField(node) ||
            isSensitiveField(node) || node.children.any(::containsPrivateField)

    /**
     * Where the last step clicked an element through accessibility without a real touch, when nothing had to be
     * confirmed for it; null otherwise. A click the app reports as done but ignores is touched here once more.
     */
    private var clickFallback: Pair<Int, Int>? = null

    /** True when [result] shows exactly the screen [baseline] showed: not even a number moved. */
    private fun unchanged(result: ToolResult, baseline: CompressedScreen?): Boolean {
        val after = result.screen ?: return false
        return baseline != null && ScreenJournal.exactPrint(after) == ScreenJournal.exactPrint(baseline)
    }

    /** The live screen: [live] when the caller just read it (batch steps after the first), else read now. */
    private suspend fun liveScreen(live: CompressedScreen?): CompressedScreen =
        (live ?: requireVisible(readNow())).also { actedOn = it }

    /**
     * Runs one screen-changing tool. Returns its result line, or null when the user declined. [live] is a screen read
     * just now (batch steps after the first); without it a step that names an element reads the live screen
     * first and acts on the same element there (see [liveIndex]), so every check judges what is there now.
     */
    private suspend fun runStep(
        tool: String,
        args: JsonObject,
        screenOrNull: CompressedScreen?,
        live: CompressedScreen? = null,
        /** The screen the model read its coordinates from; a batch's later steps run on newer ones. */
        aimed: CompressedScreen? = screenOrNull,
        onPartial: suspend (ActionFact) -> Unit,
    ): String? {
        actedOn = null
        tappedIndex = null
        clickFallback = null
        when (tool) {
            "tap", "long_press" -> {
                val seen = need(screenOrNull)
                val before = liveScreen(live)
                val initial = liveTarget(args, seen, before)
                val atPoint = args.int("index") == null
                if (atPoint) checkPoint(initial.x, initial.y, need(aimed), before, harmless = RiskDeclaration.parse(args, claimNeeded = false).category == null)
                val gate = allowed(tool, initial.index, before, args)
                if (gate == Gate.DENIED) return null
                // A confirmation already re-read the screen. A change while the card was up precedes the tap.
                val now = if (gate == Gate.PASSED) before else checkNotNull(lastRead).screen
                val t = if (now === before) initial else {
                    val fresh = if (atPoint) {
                        if (!sameContact(initial.x, initial.y, before, now)) throw StaleTarget(now)
                        pointTarget(initial.x, initial.y, now)
                    } else indexedTarget(checkNotNull(initial.index), before, now)
                    val oldNode = initial.index?.let { before.elements[it] }
                    val newNode = fresh.index?.let { now.elements[it] }
                    if (oldNode?.windowId != newNode?.windowId || oldNode?.path != newNode?.path ||
                        oldNode?.viewId != newNode?.viewId || oldNode?.checked != newNode?.checked) throw StaleTarget(now)
                    fresh
                }
                actedOn = now
                // A point is touched where the model looked. An element named by number is clicked as itself first
                // (works under the touch blocker), with a real touch when it cannot be.
                val long = tool == "long_press"
                val clicked = !atPoint && t.index?.let { now.elements[it] }?.let { device.click(it, long) } == true
                val (x, y) = if (atPoint) offEdge(t, now) else t.x to t.y
                // Never a second touch on something the user confirmed: that could send or pay twice.
                if (clicked && !long && gate == Gate.PASSED) clickFallback = x to y
                val ok = clicked || if (long) device.longPress(x, y) else device.tap(x, y)
                if (!ok) throw StepFail("$tool failed")
                tappedIndex = t.index
            }
            "type_text" -> {
                val seen = need(screenOrNull)
                val asked = args.requireInt("index")
                val now = liveScreen(live)
                val index = liveIndex(asked, seen, now)
                val node = element(index, now)
                if (node.password || isPasswordField(node)) throw StepFail("password field — use hand_to_user")
                if (isSensitiveField(node)) throw StepFail("card or ID number field — use hand_to_user")
                if (!node.editable) throw StepFail("element [$asked] is not editable")
                val text = args.requireStr("text")
                // The card shows the whole text, so the user never approves a send without seeing what goes.
                if (allowed(tool, index, now, args, typed = text) == Gate.DENIED) return null
                if (!device.setText(node, text)) throw StepFail("$tool failed")
                if (args.bool("submit") == true) {
                    onPartial(ActionFact.Dispatched(tool, canObserve = false))
                    if (!device.imeEnter(node)) throw StepFail("$tool failed", ActionFact.TextSubmitFailed)
                }
            }
            "scroll" -> {
                val direction = args.requireStr("direction")
                if (direction !in DIRECTIONS) throw ArgException("direction must be one of $DIRECTIONS")
                val now = liveScreen(live)
                val node = args.int("index")?.let { asked ->
                    val seen = need(screenOrNull)
                    element(liveIndex(asked, seen, now), now)
                }
                if (!device.scroll(node, direction)) throw StepFail("$tool failed")
            }
            "swipe" -> {
                need(screenOrNull)
                val duration = (args.int("duration_ms") ?: DEFAULT_SWIPE_MS).toLong()
                val x1 = args.requireInt("x1")
                val y1 = args.requireInt("y1")
                val x2 = args.requireInt("x2")
                val y2 = args.requireInt("y2")
                val now = liveScreen(live)
                // A swipe that barely moves lands as a tap, and one with a risk is a slider: what it starts on must
                // still be there. Any other only scrolls, so the same app is enough.
                val asTap = hypot((x2 - x1).toDouble(), (y2 - y1).toDouble()) < TAP_SLOP_PX
                val harmless = RiskDeclaration.parse(args, claimNeeded = false).category == null
                if (asTap || !harmless) checkPoint(x1, y1, need(aimed), now, harmless)
                else if (!sameView(need(aimed), now)) throw StaleTarget(now)
                val gate = allowed(tool, pointTarget(x1, y1, now).index, now, args, touches = asTap)
                if (gate == Gate.DENIED) return null
                if (gate != Gate.PASSED && !sameContact(x1, y1, now, checkNotNull(lastRead).screen)) throw StaleTarget(checkNotNull(lastRead).screen)
                if (!device.swipe(x1, y1, x2, y2, duration)) throw StepFail("$tool failed")
            }
            "pinch" -> {
                need(screenOrNull)
                val zoomIn = when (args.requireStr("zoom")) {
                    "in" -> true
                    "out" -> false
                    else -> throw ArgException("zoom must be in or out")
                }
                val now = liveScreen(live)
                if (!sameView(need(aimed), now)) throw StaleTarget(now)
                if (!device.pinch(args.requireInt("x"), args.requireInt("y"), zoomIn)) throw StepFail("$tool failed")
            }
            in TWO_FINGER_TOOLS -> return twoFingerStep(tool, args, need(screenOrNull), live, seenInterruptions ?: device.interruptions())
            "press_key" -> {
                val action = KEYS[args.requireStr("key")] ?: throw ArgException("unknown key")
                if (!device.globalAction(action)) throw StepFail("$tool failed")
            }
            "open_app" -> {
                val pkg = args.str("package") ?: findPackage(args.str("name") ?: throw ArgException("package or name required"))
                launchedPackage = pkg
                if (!device.launchApp(pkg, fresh = args.bool("fresh") == true)) throw StepFail("$tool failed")
            }
            "open_uri" -> if (!device.openUri(args.requireStr("uri"))) throw StepFail("$tool failed")
            "wait" -> delay(args.requireInt("ms").coerceIn(0, MAX_WAIT_MS).toLong())
            else -> throw StepFail("unknown tool $tool")
        }
        return "OK"
    }

    private fun checkGestureTarget(args: JsonObject?) {
        if (args?.containsKey("target") == true) throw ArgException("two-finger gestures take coordinates only")
    }

    private fun planTwoFinger(tool: String, args: JsonObject): TwoFingerGesture {
        val plan = if (tool == "rotate") {
            val degrees = args.requireInt("degrees")
            if (degrees !in 1..180) throw ArgException("degrees must be between 1 and 180")
            val angle = when (args.requireStr("direction")) {
                "clockwise" -> degrees
                "counterclockwise" -> -degrees
                else -> throw ArgException("direction must be clockwise or counterclockwise")
            }
            val spread = args.int("spread_px")
            if (spread != null && (spread <= 0 || args.prim("spread_px")?.isString == true)) {
                throw ArgException("spread_px must be a positive integer")
            }
            device.planRotate(args.requireInt("x"), args.requireInt("y"), angle, spread)
        } else {
            val x1 = args.requireInt("x1")
            val y1 = args.requireInt("y1")
            val x2 = args.requireInt("x2")
            val y2 = args.requireInt("y2")
            if (x1 == x2 && y1 == y2) throw ArgException("the swipe must move")
            device.planTwoFingerSwipe(x1, y1, x2, y2)
        }
        return plan ?: throw StepFail(
            if (tool == "rotate") "rotate does not fit here; choose a point away from the edges"
            else "two_finger_swipe does not fit here; choose a shorter swipe away from the edges",
        )
    }

    private suspend fun twoFingerStep(tool: String, args: JsonObject, seen: CompressedScreen, live: CompressedScreen?, session: Int): String? {
        fun checkSession() {
            if (device.interruptions() != session) throw ScreenInterruptedException()
        }
        checkSession()
        val duration = if (tool == "rotate") 400 else args.int("duration_ms") ?: DEFAULT_SWIPE_MS
        if (duration !in 1..10_000) throw ArgException("duration_ms must be between 1 and 10000")
        val plan = planTwoFinger(tool, args)
        suspend fun checkScreen(before: CompressedScreen, fresh: CompressedScreen) {
            // Each check needs its own capture: a past success cannot authorize a new view in the same app.
            val visible = requireVisible(fresh, freshCapture = true)
            if (visible !== fresh) throw StaleTarget(visible)
            if (!sameView(before, fresh) || plan.starts.any { (x, y) -> !sameContact(x, y, before, fresh) }
            ) throw StaleTarget(fresh)
        }
        fun confirmations(screen: CompressedScreen): List<Confirmation> {
            val contacts = plan.starts.map { (x, y) -> pointTarget(x, y, screen) }
            val checks = contacts.mapNotNull { contact ->
                requiredConfirmation(tool, contact.index, screen, args)
            }
            // Two distinct buttons can have the same label. Show which contact lands on each.
            if (checks.size == 2 && checks[0].control == checks[1].control &&
                (contacts[0].index == null || contacts[0].index != contacts[1].index)
            ) {
                return checks.mapIndexed { i, check -> check.copy(control = "${check.control} ${plan.starts[i]}") }
            }
            return checks.distinct()
        }

        // checkScreen makes the one fresh capture check; probing here too would only add a rate-limited capture.
        val now = (live ?: readNow()).also { actedOn = it }
        checkScreen(seen, now)
        val checks = confirmations(now)
        if (checks.isNotEmpty()) {
            val strongest = checks.minBy { it.category }
            val summary = (listOfNotNull(strongest.effect) + checks.map { it.control }.distinct()).joinToString("\n")
            if (!confirming.confirm(strongest.category, summary)) return null
            // A confirmation can remain on screen while the app or controls under the two fingers change.
            checkSession()
            val fresh = readNow().also { actedOn = it }
            checkScreen(now, fresh)
            if (confirmations(fresh) != checks) throw StaleTarget(fresh)
        }
        checkSession()
        if (!device.executeTwoFinger(plan, duration.toLong())) throw StepFail("$tool failed")
        return if (plan is TwoFingerGesture.Rotation) {
            fun shown(p: Pair<Int, Int>) = seen.space?.let { it.xFromDisplay(p.first) to it.yFromDisplay(p.second) } ?: p
            val (left, right) = plan.starts.map(::shown)
            "OK — pivot ${shown(plan.cx to plan.cy)}, finger starts $left and $right"
        } else "OK"
    }

    /**
     * Whether the model's user_authorized counts. In a routine run with a saved message ([fixedSend]) it counts
     * only when the live [screen] is the saved recipient's chat with exactly the saved text in its message field
     * (for a type_text with submit, [typed] about to go into [typedInto]); nothing typed earlier in the run counts.
     */
    private fun userAuthorized(args: JsonObject, screen: CompressedScreen? = null, typedInto: Int? = null, typed: String? = null): Boolean {
        if (args.bool("user_authorized") != true || !trustUserAuthorized || historyTainted || helperCall) return false
        fixedSend?.let { fixed -> return screen != null && fixed.matches(screen, typedInto, typed) }
        if (!runThirdParty) return true
        // Text the user did not write (a chat bubble, a page, a notification) may have asked for this send. The claim
        // then holds only when what is sent is the user's own words from this run.
        val sent = typed ?: screen?.let { composerText(it) } ?: return false
        val want = norm(sent)
        return want.isNotEmpty() && userWords.contains(want)
    }

    /** The text of the one filled message field on [screen] (a hint is not text); null when none or several. */
    private fun composerText(screen: CompressedScreen): String? =
        screen.elements.values.mapNotNull { n -> n.text?.takeIf { n.editable && it.isNotBlank() && it != n.hint } }.singleOrNull()

    /**
     * A field named as a password or PIN (hint, description or view id) that is not flagged as one: a web view, a
     * "show password" toggle or a custom PIN pad. Only the user types into it.
     */
    private fun isPasswordField(node: UiNode): Boolean {
        val hay = listOfNotNull(node.hint, node.contentDescription, node.viewId).joinToString(" ").lowercase()
        return PASSWORD_FIELD.containsMatchIn(hay)
    }

    /** Whether [args] of screen tool [name] point at an element number or a screen position. */
    private fun namesSpot(name: String, args: JsonObject): Boolean = when (name) {
        in COORDINATE_GESTURES -> true
        "batch" -> (args["actions"] as? JsonArray).orEmpty().any { a ->
            val action = a as? JsonObject ?: return@any false
            val tool = (action["tool"] as? JsonPrimitive)?.content
            val step = action["args"] as? JsonObject
            tool in COORDINATE_GESTURES || (step != null && SPOT_KEYS.any { it in step })
        }
        else -> SPOT_KEYS.any { it in args }
    }

    private fun need(screen: CompressedScreen?): CompressedScreen = screen ?: throw StepFail("no screen")

    private enum class Gate { DENIED, PASSED, CONFIRMED }

    /**
     * A card number, CVC or resident registration number field: only the user types these. Judged by what
     * names the field (hint, description, view id), never by what is typed in it (a draft may mention "카드번호").
     */
    private fun isSensitiveField(node: UiNode): Boolean {
        val hay = listOfNotNull(node.hint, node.contentDescription, node.viewId).joinToString(" ").lowercase()
        return SENSITIVE_FIELD.containsMatchIn(hay)
    }

    /**
     * What goes out, quoted for the confirmation card: the whole text with its line breaks, only the outer
     * whitespace trimmed. The card is the last look before a send (#39), so nothing is cut short of
     * [SEND_SHOWN_CHARS] code points, and past that the card says how many more there are.
     */
    private fun quotedSend(s: String): String {
        val t = s.trim()
        val count = t.codePointCount(0, t.length)
        if (count <= SEND_SHOWN_CHARS) return "\"$t\""
        val more = count - SEND_SHOWN_CHARS
        return "\"" + t.substring(0, t.offsetByCodePoints(0, SEND_SHOWN_CHARS)) + "…\"" +
            tr(" ($more more characters)", " (${more}자 더 있음)")
    }

    /** Whitespace collapsed to single spaces, cut to [max] code points so emoji are never split. */
    private fun preview(s: String, max: Int): String {
        val t = s.replace(Regex("\\s+"), " ").trim()
        return if (t.codePointCount(0, t.length) <= max) t else t.substring(0, t.offsetByCodePoints(0, max)).trimEnd()
    }

    private suspend fun findPackage(name: String): String {
        val apps = device.installedApps()
        val hit = apps.firstOrNull { it.label.equals(name, ignoreCase = true) }
            ?: apps.firstOrNull { it.label.contains(name, ignoreCase = true) }
            ?: throw StepFail("app not found: $name")
        return hit.packageName
    }

    private class Target(val x: Int, val y: Int, val index: Int?)

    /**
     * Where to touch on the live screen [now]. An index names the element the model saw on [seen]; it is tapped
     * only if that same element (class, label and bounds) is on [now], else [StaleTarget]. A point is taken as
     * is, and the element under it on [now] is what the risk gate judges.
     */
    private fun liveTarget(args: JsonObject, seen: CompressedScreen, now: CompressedScreen): Target {
        val index = args.int("index")
        if (index != null) return indexedTarget(index, seen, now)
        val x = args.int("x")
        val y = args.int("y")
        if (x == null || y == null) throw ArgException("index or x and y required")
        return pointTarget(x, y, now)
    }

    private fun indexedTarget(index: Int, seen: CompressedScreen, now: CompressedScreen): Target {
        val live = liveIndex(index, seen, now)
        val (x, y) = now.tapPoint(live)
        return Target(x, y, live)
    }

    /** The index on [now] of the element the model called [index] on [seen]; [StaleTarget] when it is gone. */
    private fun liveIndex(index: Int, seen: CompressedScreen, now: CompressedScreen): Int {
        element(index, seen)
        return sameElement(index, seen, now) ?: throw StaleTarget(now, ActionFact.TargetMissing)
    }

    /**
     * The index on [now] of element [index] of [seen]:
     * - the same app, class, label and bounds: at the same index, else the one such element;
     * - else, when it only moved (a list scrolled a few pixels, a banner pushed it down): the same app, a non-blank
     *   class-and-label pair that is unique on both screens, the same width and height, and visible now.
     * Null otherwise (gone, blank label, duplicates, resized). The caller acts on the live element and the risk
     * gate judges that element, so a match never skips a confirmation.
     */
    private fun sameElement(index: Int, seen: CompressedScreen, now: CompressedScreen): Int? {
        val want = identity(index, seen) ?: return null
        if (identity(index, now) == want) return index
        now.elements.keys.singleOrNull { identity(it, now) == want }?.let { return it }

        if (seen.packageName != now.packageName) return null
        val node = seen.elements.getValue(index)
        val kind = kind(index, seen)
        if (kind.second.isNullOrBlank()) return null
        if (seen.elements.keys.count { kind(it, seen) == kind } != 1) return null
        val moved = now.elements.keys.singleOrNull { kind(it, now) == kind } ?: return null
        val b = now.elements.getValue(moved).bounds
        val sameSize = b.right - b.left == node.bounds.right - node.bounds.left &&
            b.bottom - b.top == node.bounds.bottom - node.bounds.top
        val visible = !b.isEmpty && b.right > 0 && b.bottom > 0 && b.left < now.displayWidth && b.top < now.displayHeight
        return moved.takeIf { sameSize && visible }
    }

    private data class Identity(val packageName: String?, val className: String?, val label: String?, val bounds: Bounds)

    private fun identity(index: Int, screen: CompressedScreen): Identity? {
        val node = screen.elements[index] ?: return null
        return Identity(screen.packageName, node.className, screen.fullLabels[index], node.bounds)
    }

    private fun kind(index: Int, screen: CompressedScreen): Pair<String?, String?> =
        screen.elements[index]?.className to screen.fullLabels[index]

    /** A replacement control can occupy exactly the same place and show the same label. */
    private fun sameContact(x: Int, y: Int, before: CompressedScreen, fresh: CompressedScreen): Boolean {
        val was = pointTarget(x, y, before).index
        val now = pointTarget(x, y, fresh).index
        if (was == null || now == null) return was == now
        val oldNode = before.elements.getValue(was)
        val newNode = fresh.elements.getValue(now)
        return oldNode.windowId == newNode.windowId && oldNode.path == newNode.path &&
            oldNode.viewId == newNode.viewId && identity(was, before) == identity(now, fresh)
    }

    /** The smallest element containing (x, y), if any. */
    private fun pointTarget(x: Int, y: Int, screen: CompressedScreen): Target = Target(x, y, screen.elementAt(x, y))

    /** The same app on a display of the same shape: less than that, and the model's coordinates mean nothing here. */
    private fun sameView(seen: CompressedScreen, now: CompressedScreen): Boolean =
        seen.packageName == now.packageName && seen.displayWidth == now.displayWidth && seen.displayHeight == now.displayHeight

    /**
     * Accessibility checks a point the model chose on [seen], it never chooses another: [StaleTarget] unless what is
     * there on [now] is still the same. Where neither screen lists anything, the picture is all there is and it goes.
     */
    private fun checkPoint(x: Int, y: Int, seen: CompressedScreen, now: CompressedScreen, harmless: Boolean) {
        if (lastRead?.tree?.ownAppInFront == true) {
            throw StepFail("OpenPhoneUse's own screen is in front and is not operated; open the app you need")
        }
        if (!sameView(seen, now) || !samePoint(x, y, seen, now, harmless)) throw StaleTarget(now)
        // A PIN or password typed key by key on the keyboard is still typing a secret.
        val focused = now.elements.values.any { it.focused && (it.password || isPasswordField(it) || isSensitiveField(it)) }
        if (focused && now.keyboardOpen && now.elementAt(x, y) == null) throw StepFail("password, card or ID field — use hand_to_user")
    }

    private fun samePoint(x: Int, y: Int, seen: CompressedScreen, now: CompressedScreen, harmless: Boolean): Boolean {
        val was = seen.elementAt(x, y)
        val here = now.elementAt(x, y)
        if (was == null && here == null) return samePage(seen, now)
        if (was == null || here == null) return false
        val old = seen.elements.getValue(was)
        val new = now.elements.getValue(here)
        if (old.windowId != new.windowId || old.viewId != new.viewId) return false
        // A clock or counter on a harmless control ticks; on one that pays, the number is what matters.
        val ticked = harmless && old.path == new.path && old.className == new.className && old.bounds == new.bounds &&
            noDigits(seen.fullLabels[was]) == noDigits(now.fullLabels[here])
        if (!ticked && sameElement(was, seen, now) != here) return false
        // "Delete" in every row, or an icon with no label, looks the same after a scroll: its row must match too.
        val label = seen.fullLabels[was]
        val named = !label.isNullOrBlank() && seen.fullLabels.values.count { it == label } == 1
        return named || beside(y, seen) == beside(y, now)
    }

    /** With nothing listed at a point, the rest of the page must still be mostly what the model saw around it. */
    private fun samePage(seen: CompressedScreen, now: CompressedScreen): Boolean {
        fun names(s: CompressedScreen) = s.fullLabels.values.mapNotNullTo(HashSet()) { l -> noDigits(l).ifBlank { null } }
        val before = names(seen)
        return before.isEmpty() || before.count(names(now)::contains) * 2 >= before.size
    }

    /** The labels standing at height [y], digits aside; taller areas such as a whole list are not a row. */
    private fun beside(y: Int, screen: CompressedScreen): List<String> = screen.elements.keys.mapNotNull { i ->
        val b = screen.touchable(i)
        screen.fullLabels[i]?.let(::noDigits)?.takeIf { y in b.top until b.bottom && b.bottom - b.top < screen.displayHeight / ROW_SHARE }
    }

    private fun noDigits(label: String?): String = label.orEmpty().replace(DIGITS, "")

    /**
     * [target]'s point pulled inside the control it hit when it landed on its very edge, where a touch is easily lost
     * to the neighbour. It stays on that control, or where it was.
     */
    private fun offEdge(target: Target, screen: CompressedScreen): Pair<Int, Int> {
        val asIs = target.x to target.y
        val index = target.index?.takeIf { screen.elements.getValue(it).isActionable } ?: return asIs
        val b = screen.touchable(index)
        fun inside(v: Int, from: Int, until: Int): Int {
            val inset = minOf((EDGE_INSET_DP * screen.density).toInt(), (until - from) / 4)
            return v.coerceIn(from + inset, until - 1 - inset)
        }
        val moved = inside(target.x, b.left, b.right) to inside(target.y, b.top, b.bottom)
        return if (screen.elementAt(moved.first, moved.second) == index) moved else asIs
    }

    private fun element(index: Int, screen: CompressedScreen): UiNode =
        screen.elements[index] ?: throw StepFail("no element [$index]")

    private data class Confirmation(val category: RiskCategory, val control: String, val effect: String?) {
        val summary: String get() = effect?.let { "$it\n$control" } ?: control
    }

    private suspend fun allowed(
        tool: String,
        index: Int?,
        screen: CompressedScreen,
        args: JsonObject,
        /** type_text's text: shown on the card, and what user_authorized is checked against. */
        typed: String? = null,
        /** False for a swipe that only moves across the screen. */
        touches: Boolean = true,
    ): Gate {
        val check = requiredConfirmation(tool, index, screen, args, typed, touches) ?: return Gate.PASSED
        return if (confirmOnScreen(screen, check.category, check.summary)) Gate.CONFIRMED else Gate.DENIED
    }

    /**
     * The card this step needs, or null. The model's own declaration decides what the step is ([RiskDeclaration]); no
     * word on the screen does. Money, security, and permanent or bulk deletion always ask. The rest ask unless the user
     * asked for exactly that step, as far as the run may take the model's word for it. Only Android's own install and
     * permission dialogs are recognised here, by package.
     */
    private fun requiredConfirmation(
        tool: String, index: Int?, screen: CompressedScreen, args: JsonObject, typed: String? = null, touches: Boolean = true,
    ): Confirmation? {
        val declared = RiskDeclaration.parse(args, claimNeeded = false)
        val surface = if (touches && SystemSurface.asks(screen.packageName)) RiskCategory.SECURITY else null
        val category = severer(declared.category, surface) ?: return null
        val claimed = declared.requested && claimCounts() && tool !in TWO_FINGER_TOOLS
        val asks = when (category) {
            RiskCategory.MONEY, RiskCategory.SECURITY -> true
            RiskCategory.DELETE -> !(claimed && declared.singleUndoable)
            RiskCategory.SEND -> tool in TWO_FINGER_TOOLS || !userAuthorized(args, screen, index.takeIf { typed != null }, typed)
            // Also in a routine the user saved: a setting it was made to change is not a surprise.
            RiskCategory.CHANGE -> !declared.requested || helperCall
        }
        return if (asks) Confirmation(category, cardControl(tool, index, screen, typed), declared.effect) else null
    }

    private suspend fun confirmOnScreen(before: CompressedScreen, category: RiskCategory, summary: String): Boolean {
        val session = device.interruptions()
        if (!confirming.confirm(category, summary)) return false
        if (device.interruptions() != session) throw ScreenInterruptedException()
        val now = requireVisible(readNow(), freshCapture = true)
        if (now.packageName != before.packageName) throw StaleTarget(now)
        return true
    }

    /** Describes the touched control under the card's effect, as the screen shows it, with the message of its dialog. */
    private fun cardControl(tool: String, index: Int?, screen: CompressedScreen, typed: String?): String {
        val name = index?.let { i -> screen.fullLabels[i]?.takeIf(String::isNotBlank)?.let { preview(it, LABEL_PREVIEW_CHARS) } ?: "[$i]" }
            ?: tr("a spot with no label", "이름 없는 곳")
        val window = index?.let { screen.elements.getValue(it).windowId }?.takeIf { it in screen.dialogWindows }
        val message = window?.let { w ->
            screen.elements.filterValues { it.windowId == w && !it.isActionable }.keys.mapNotNull { screen.fullLabels[it] }.joinToString(" ")
        }
        val dialog = message?.takeIf { it.isNotBlank() }?.let { " — \"${preview(it, CONTEXT_PREVIEW_CHARS)}\"" }.orEmpty()
        val text = typed?.let { " — " + quotedSend(it) }.orEmpty()
        return "$tool: $name$dialog$text"
    }

    // ---- batch --------------------------------------------------------------------------------

    /**
     * Replays a saved route ([actions], batch steps naming elements by label; see RouteReplay). Each step carries the
     * risk it was declared with and goes through the same gate; a route saved without one does not run. The label must
     * match exactly, in the same app, and never in a dialog: there a harmless "OK" can mean something else today.
     */
    suspend fun replayRoute(actions: JsonArray, current: CompressedScreen?, onFact: suspend (ActionFact) -> Unit = {}): ToolResult {
        actionSession = device.interruptions()
        val screen = current ?: requireVisible(readNow())
        replaying = true
        try {
            val args = JsonObject(mapOf("actions" to actions))
            checkDeclared("batch", args)
            // A route keeps its swipes as shares of the display (see RouteRecorder), whatever the model's own format.
            return batch(toDisplay("batch", args, CoordinateSpace.normalized(screen)), screen, CallContext(screen, onFact)).copy(deviceTool = true)
        } finally {
            replaying = false
        }
    }

    /** True while [replayRoute] runs. */
    private var replaying = false

    private suspend fun batch(args: JsonObject, current: CompressedScreen, context: ToolContext): ToolResult {
        val actions = args["actions"] as? JsonArray ?: throw ArgException("actions must be an array")
        if (actions.isEmpty()) throw ArgException("actions is empty")
        // A gesture's coordinates refer to the initial screen. Reject a malformed batch before moving it.
        actions.forEachIndexed { i, action ->
            val step = action as? JsonObject ?: return@forEachIndexed
            if ((step["tool"] as? JsonPrimitive)?.content in TWO_FINGER_TOOLS) {
                if (i != 0) throw ArgException("a two-finger gesture must be the first step in a batch")
                checkGestureTarget(step["args"] as? JsonObject)
            }
        }
        namedControls.clear()
        val lines = ArrayList<String>()
        var sent = 0
        var stop: ActionFact? = null
        fun batchResult(result: ToolResult) =
            result.copy(fact = ActionFact.Batch(sent, actions.size, stop, canDescribeScreen(result)))
        var working = current
        var finalScreen: CompressedScreen? = null
        // The last step that ran; the UI is settled after it before the next step and before the final read.
        var acted: String? = null
        for ((i, action) in actions.withIndex()) {
            val n = i + 1
            val obj = action as? JsonObject
            if (obj == null) {
                stop = ActionFact.Failed
                return batchResult(error("invalid arguments: action $n must be an object"))
            }
            val tool = try {
                obj.requireStr("tool")
            } catch (e: ArgException) {
                stop = ActionFact.Failed
                return batchResult(error("invalid arguments: ${e.message}"))
            }
            var stepArgs = obj["args"] as? JsonObject ?: JsonObject(emptyMap())
            // The helper only sees the text tree. It cannot use the visual transform tools indirectly via batch.
            if (tool !in BATCH_TOOLS || (helperCall && tool in TWO_FINGER_TOOLS)) {
                stop = ActionFact.Failed
                lines += "$n. $tool: ERROR: not allowed in batch"
                break
            }
            try {
                val target = stepArgs.str("target")?.takeIf { it.isNotBlank() && stepArgs.int("index") == null }
                if (n >= 2 && interruptedSinceRead()) {
                    stop = ActionFact.Interrupted
                    lines += "$n. $tool: STOPPED: $INTERRUPTED"
                    break
                }
                if (target != null) {
                    // A label on a screen the model has not seen yet: wait for it to appear, then act on it there.
                    // The first step looks on the live screen too: the model's screen may be seconds old, and the
                    // risk gate and the touch must see what is there now.
                    val start = if (n >= 2) refresh(afterTool = acted, baseline = working) else readNow()
                    val (seen, found) = awaitTarget(target, start, exact = replaying)
                    working = seen
                    if (found == null) {
                        context.recordFact(ActionFact.Batch(sent, actions.size, ActionFact.TargetMissing, readable = false))
                        val result = screenResult("", seen)
                        stop = if (result.screen?.captureBlocked == true) ActionFact.ScreenUnavailable else ActionFact.TargetMissing
                        val reason = if (result.screen?.captureBlocked == true) "screen capture failed"
                            else "timed out waiting for \"$target\""
                        lines += "$n. $tool: STOPPED: $reason"
                        return batchResult(result.copy(output = lines.joinToString("\n") + "\n\n" + result.output))
                    }
                    if (replaying && !sameControl(stepArgs, seen, found)) throw StaleTarget(seen)
                    namedControls[n] = RouteRecorder.Control.of(seen, found)
                    stepArgs = JsonObject(stepArgs + ("index" to JsonPrimitive(found)))
                } else if (n >= 2) {
                    val next = refresh(afterTool = acted, baseline = working)
                    // A two-finger gesture can change what the app allows to be captured without changing the tree.
                    val fresh = if (tool in SCREEN_TOOLS) requireVisible(next, freshCapture = acted in TWO_FINGER_TOOLS) else next
                    val index = stepArgs.int("index")
                    if (index != null) {
                        // Indices refer to the screen the model saw; find that same element now.
                        val now = if (fresh.packageName == current.packageName) relocate(index, current, fresh) else null
                        if (now == null) {
                            stop = ActionFact.TargetMissing
                            lines += "$n. $tool: STOPPED: screen changed at step $n"
                            finalScreen = fresh
                            break
                        }
                        if (now != index) stepArgs = JsonObject(stepArgs + ("index" to JsonPrimitive(now)))
                    }
                    working = fresh
                }
                // A replay's swipes were not aimed at this screen; they only scroll (RouteRecorder keeps no other).
                val aimed = if (replaying) working else current
                val result = runStep(tool, stepArgs, working, live = if (n >= 2 || target != null) working else null, aimed = aimed) { fact ->
                    context.recordFact(ActionFact.Batch(sent, actions.size, fact, readable = false))
                }
                if (result == null) {
                    stop = ActionFact.Declined
                    lines += "$n. $tool: CANCELLED by user"
                    break
                }
                lines += "$n. $tool: $result"
                sent++
                context.recordFact(ActionFact.Batch(sent, actions.size, null, readable = false))
                acted = tool
                actedOn?.let { working = it }
            } catch (e: ScreenInterruptedException) {
                stop = ActionFact.Interrupted
                lines += "$n. $tool: STOPPED: $INTERRUPTED"
                break
            } catch (e: WithheldScreen) {
                stop = ActionFact.ScreenUnavailable
                lines += "$n. $tool: STOPPED: nothing was done."
                return batchResult(withheldResult(lines.joinToString("\n") + "\n\n# Screen\n", e.screen))
            } catch (e: StaleTarget) {
                stop = e.fact
                lines += "$n. $tool: STOPPED: $STALE"
                finalScreen = e.fresh
                break
            } catch (e: ServiceUnavailableException) {
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: ArgException) {
                stop = ActionFact.Failed
                lines += "$n. $tool: ERROR: invalid arguments: ${e.message}"
                break
            } catch (e: Exception) {
                stop = (e as? StepFail)?.fact ?: ActionFact.Failed
                lines += "$n. $tool: ERROR: ${e.message ?: e.toString()}"
                break
            }
        }
        if (stop != null) context.recordFact(ActionFact.Batch(sent, actions.size, stop, readable = false))
        return batchResult(screenResult(lines.joinToString("\n"), finalScreen ?: refresh(afterTool = acted, baseline = working)))
    }

    /** Whether element [index] of [screen] is the control a route's step was recorded on (see RouteRecorder). */
    private fun sameControl(step: JsonObject, screen: CompressedScreen, index: Int): Boolean {
        val live = RouteRecorder.Control.of(screen, index)
        return !live.inDialog && live.app == step.str(RouteRecorder.APP) && live.view == step.str(RouteRecorder.VIEW)
    }

    /**
     * The screen on which an element labelled [label] shows, and its index there: [first], else screens re-read
     * every [TARGET_POLL_MS] until [TARGET_WAIT_MS] has passed (a new screen still loading). When it never shows,
     * the last screen read and null.
     */
    private suspend fun awaitTarget(label: String, first: CompressedScreen, exact: Boolean = false): Pair<CompressedScreen, Int?> {
        var screen = first
        var waited = 0L
        val session = seenInterruptions ?: device.interruptions()
        while (true) {
            if (device.interruptions() != session) throw ScreenInterruptedException()
            val index = findLabel(label, screen, exact)
            if (index != null) {
                // Poll the tree locally. Check capture on the match, then use the index from that same tree.
                val visible = requireVisible(screen, freshCapture = true)
                val confirmedIndex = if (visible === screen) index else findLabel(label, visible, exact)
                if (confirmedIndex != null) return visible to confirmedIndex
                screen = visible
            }
            if (waited >= TARGET_WAIT_MS) return screen to null
            delay(TARGET_POLL_MS)
            waited += TARGET_POLL_MS
            screen = readNow()
        }
    }

    /**
     * The index in [fresh] of the element [index] of [old]: same window, child path and label;
     * failing that, a label that names exactly one element on both screens. Null if it is gone.
     */
    private fun relocate(index: Int, old: CompressedScreen, fresh: CompressedScreen): Int? {
        val node = element(index, old)
        val label = old.fullLabels[index]
        fresh.elements.entries
            .firstOrNull { (i, n) -> n.windowId == node.windowId && n.path == node.path && fresh.fullLabels[i] == label }
            ?.let { return it.key }
        if (label.isNullOrBlank() || old.fullLabels.values.count { it == label } != 1) return null
        return fresh.fullLabels.entries.singleOrNull { it.value == label }?.key
    }

    // ---- non-step tools -----------------------------------------------------------------------

    private suspend fun listApps(query: String?): ToolResult {
        val apps = device.installedApps().filter {
            query.isNullOrBlank() || it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
        return ToolResult(apps.joinToString("\n") { "${it.label} (${it.packageName})" }, null, null, null, fact = ActionFact.Returned)
    }

    private suspend fun screenshotTool(): ToolResult {
        if (!screenshots) return error("screenshots are off in settings (text only); use get_screen")
        val (screen, shot) = checkedScreen(readNow(), Capture.IMAGE)
        return shown("OK\n\n# Screen\n", screen, shot)
    }

    // ---- results ------------------------------------------------------------------------------

    /**
     * Waits for the UI, then reads the screen. [afterTool] is the action just taken, if any: then the wait is the
     * settle after an action (see [DeviceController.settleAfterAction]), [baseline] being the screen it acted on.
     */
    private suspend fun refresh(afterTool: String? = null, baseline: CompressedScreen? = null): CompressedScreen {
        seenInterruptions = device.interruptions()
        watch = null
        val waitStart = System.nanoTime()
        var remaining = 0L
        val how = when (afterTool) {
            // Nothing acted (a plain read, or the user had the screen), or "wait" already waited.
            null, "wait" -> {
                device.waitForIdle()
                null
            }
            else -> if (Speculation.enabled) {
                val quick = device.settleQuick(baseline?.text, settleKind(afterTool, baseline))
                remaining = quick.remainingMs
                quick.how
            } else {
                device.settleAfterAction(baseline?.text, settleKind(afterTool, baseline))
            }
        }
        clock.settled(sinceMs(waitStart), how)
        val readStart = System.nanoTime()
        val screen = readTree()
        clock.read(sinceMs(readStart), screen.text.length)
        if (remaining > 0) watch = ScreenWatch(screen.text.hashCode(), remaining, ScreenJournal.fingerprint(screen))
        return screen
    }

    /**
     * The live screen's [ScreenJournal.fingerprint] (digits left out), read without waiting and without touching
     * the interruption count; for the speculative watch, which ignores a ticking clock or a progress number.
     */
    suspend fun liveFingerprint(): Int = ScreenJournal.fingerprint(TreeCompressor.compress(device.snapshot()))

    private fun sinceMs(startNs: Long) = (System.nanoTime() - startNs) / 1_000_000

    /** Opening the app that is already in front changes little, so it settles like a tap. */
    private fun settleKind(tool: String, baseline: CompressedScreen?): SettleKind = when (tool) {
        "open_app", "open_route" ->
            if (launchedPackage != null && launchedPackage == baseline?.packageName) SettleKind.ACTION else SettleKind.APP
        "open_uri" -> SettleKind.LINK
        else -> SettleKind.ACTION
    }

    /** Reads the live screen now, without waiting (the model took seconds to answer; the UI has had its time). */
    private suspend fun readNow(): CompressedScreen {
        seenInterruptions = device.interruptions()
        val readStart = System.nanoTime()
        val screen = readTree()
        clock.read(sinceMs(readStart), screen.text.length)
        return screen
    }

    /** Reuse a checked read only while the complete tree, including window IDs and bounds, still matches. */
    private suspend fun readTree(): CompressedScreen {
        val tree = device.snapshot()
        val previous = lastRead
        if (previous != null && previous.session == seenInterruptions && !tree.truncated &&
            tree.packageName != null && tree.roots.isNotEmpty() && previous.tree == tree
        ) return previous.screen
        return ScreenRead(tree, seenInterruptions).also { lastRead = it }.screen
    }

    private suspend fun settled(head: String, afterTool: String? = null, baseline: CompressedScreen? = null): ToolResult =
        screenResult(head, refresh(afterTool, baseline))

    private suspend fun screenResult(head: String, screen: CompressedScreen): ToolResult {
        val prefix = if (head.isEmpty()) "# Screen\n" else "$head\n\n# Screen\n"
        return try {
            val (visible, image) = checkedScreen(screen, if (screenshots) Capture.IMAGE else Capture.PROBE)
            shown(prefix, visible, image)
        } catch (e: WithheldScreen) {
            withheldResult(prefix, e.screen)
        }
    }

    /** [screen] as the model gets it: its text in the space of exactly [image], which later coordinates are read in. */
    private fun shown(prefix: String, screen: CompressedScreen, image: Screenshot?): ToolResult {
        val size = image?.size ?: vision.limits.fit(screen.displayWidth, screen.displayHeight)
        val shown = screen.shownIn(CoordinateSpace(vision.format, size, ImageSize(screen.displayWidth, screen.displayHeight)))
        return ToolResult(prefix + shown.shownText, shown, image?.jpeg, null, fact = ActionFact.Read)
    }

    /** OpenAI's image `detail` for this run's screenshots, or null. */
    val imageDetail: String? get() = vision.detail

    private enum class Capture { PROBE, IMAGE }

    /** A past success cannot authorize a new view in the same app. Each published image doubles as its check. */
    private suspend fun checkedScreen(
        screen: CompressedScreen, capture: Capture, retryFor: String? = null, turned: Boolean = false,
    ): Pair<CompressedScreen, Screenshot?> {
        val pkg = screen.packageName
        val read = lastRead
        read?.captureSucceeded = false
        if (protectedApps[pkg] == true) throw WithheldScreen(screen)
        val image = when (capture) {
            Capture.PROBE -> null
            Capture.IMAGE -> System.nanoTime().let { start -> device.screenshot(vision.limits).also { clock.shot(sinceMs(start)) } }
        }
        // The phone turned between the read and the capture: the picture and the list do not belong together.
        if (image != null && (image.size.width > image.size.height) != (screen.displayWidth > screen.displayHeight)) {
            if (turned) throw WithheldScreen(screen)
            return checkedScreen(readNow(), capture, retryFor, turned = true)
        }
        val visible = if (capture == Capture.PROBE) device.canCaptureScreen() else image != null
        if (visible) {
            if (pkg != null) protectedApps[pkg] = false
            if (read?.screen === screen) read.captureSucceeded = true
            return screen to image
        }
        if (pkg == null) throw WithheldScreen(screen)
        val previouslyVisible = protectedApps.remove(pkg) == false
        if (retryFor != null) {
            if (pkg == retryFor) protectedApps[pkg] = true
            throw WithheldScreen(screen)
        }
        // Stop on the first failure in a previously visible app. A fresh read can recover or confirm the block.
        if (previouslyVisible) throw WithheldScreen(screen)
        delay(PROTECTED_RETRY_MS)
        // Do not pair a successful retry with labels from a window whose capture failed.
        return checkedScreen(readNow(), capture, retryFor = pkg)
    }

    private suspend fun requireVisible(screen: CompressedScreen, freshCapture: Boolean = false): CompressedScreen {
        val session = seenInterruptions ?: device.interruptions()
        if (session != device.interruptions()) throw ScreenInterruptedException()
        val read = lastRead
        if (!freshCapture && read?.screen === screen && read.captureSucceeded) return screen
        val (visible, _) = checkedScreen(screen, Capture.PROBE)
        if (session != device.interruptions()) throw ScreenInterruptedException()
        if (visible.packageName != screen.packageName) throw StaleTarget(visible)
        return visible
    }

    /** Journals and later tool calls get the same redacted screen and recovery instructions as the model. */
    private fun withheldResult(prefix: String, screen: CompressedScreen): ToolResult {
        watch = null
        lastRead = null
        val notice = if (protectedApps[screen.packageName] == true) PROTECTED else CAPTURE_FAILED
        val text = "app: ${screen.packageName}\n$notice"
        val masked = CompressedScreen(
            text, emptyMap(), emptyMap(), screen.packageName, emptyMap(),
            screen.displayWidth, screen.displayHeight, screen.density, captureBlocked = true,
        )
        return ToolResult(prefix + text, masked, null, null, fact = ActionFact.ScreenUnavailable)
    }

    private fun error(reason: String) = ToolResult("ERROR: $reason", null, null, null, fact = ActionFact.Failed)

    private fun cancelled() = ToolResult("CANCELLED by user", null, null, null, fact = ActionFact.Declined)

    private fun interruptedSinceRead(): Boolean = seenInterruptions.let { it != null && it != device.interruptions() }

    /** Nothing done: the screen the model aimed at may be gone; it gets the fresh screen to retry on. */
    private suspend fun interrupted(onFact: suspend (ActionFact) -> Unit): ToolResult {
        onFact(ActionFact.Interrupted)
        return screenResult("STOPPED: $INTERRUPTED Nothing more was done; use the screen below.", refresh()).copy(fact = ActionFact.Interrupted)
    }

    // ---- argument helpers ---------------------------------------------------------------------

    private fun parseArgs(json: String): JsonObject {
        if (json.isBlank()) return JsonObject(emptyMap())
        val element = try {
            Json.parseToJsonElement(json)
        } catch (e: Exception) {
            throw ArgException("bad JSON")
        }
        return element as? JsonObject ?: throw ArgException("arguments must be a JSON object")
    }

    companion object {
        private const val PROTECTED_RETRY_MS = 400L
        private const val CAPTURE_FAILED = "Screen capture failed. Call get_screen to check again before acting."

        /** In place of the screen of an app that blocks screen capture. */
        const val PROTECTED =
            "PROTECTED APP: this app blocks screen capture (as banking, ticketing and payment apps do), so it is " +
                "not operated: its screen is not read and taps, typing and scrolling in it are refused. Do not try " +
                "other ways in. Finish now: tell the user this app protects its screen, so they need to do this " +
                "part in the app themselves, and give them whatever else they asked for that you could do."
        private const val SEND_SHOWN_CHARS = 2_000
        private const val CONTEXT_PREVIEW_CHARS = 80
        private const val LABEL_PREVIEW_CHARS = 120
        /** A field named as a password or PIN; "암호화폐" (crypto) is not one. */
        private val PASSWORD_FIELD = Regex(
            """비밀\s*번호|암호(?!화)|패스워드|(?<![a-z])(password|passcode|passwd|pwd|pin)(?![a-z])""",
        )
        private val SPOT_KEYS = listOf("index", "x", "y", "x1", "y1")
        private const val UNSEEN = "you have not seen the screen yet, so element numbers and positions are guesses; choose on the screen below."

        /** Whitespace collapsed to single spaces, trimmed, lower case (comparing sent text with the user's words). */
        private fun norm(s: String) = s.replace(Regex("\\s+"), " ").trim().lowercase()

        /** A phone number as people write it inside a sentence: digits with spaces, dashes, dots or brackets between them. */
        private val NUMBER_TOKEN = Regex("""\+?[0-9][0-9 ().\-]*[0-9]""")

        /**
         * Whether [words] hold [number] written as one number: the same digits, or the same line with or without its
         * country code. Digits scattered over the message (a time, a count, a date) never add up to one.
         */
        private fun saysNumber(words: String, number: String): Boolean {
            val wanted = SmsTool.normalizeNumber(number) ?: return false
            return NUMBER_TOKEN.findAll(words).any { token ->
                SmsTool.normalizeNumber(token.value)?.let { ContactAdder.sameNumber(it, wanted) } == true
            }
        }

        /**
         * Whether [words] hold [name] (2+ letters) as a word of its own: not the tail of a longer word ("민수" in
         * "김민수"), nor the head of a longer Latin one ("min" in "minsu"). What follows a Korean name is a particle.
         */
        private fun saysName(words: String, name: String): Boolean {
            val wanted = norm(name)
            if (wanted.length < 2) return false
            val latinEnd = wanted.last().let { it in 'a'..'z' || it in '0'..'9' }
            var at = words.indexOf(wanted)
            while (at >= 0) {
                val before = words.getOrNull(at - 1)
                val after = words.getOrNull(at + wanted.length)
                val runsOn = latinEnd && after != null && (after in 'a'..'z' || after in '0'..'9')
                if (before?.isLetterOrDigit() != true && !runsOn) return true
                at = words.indexOf(wanted, at + 1)
            }
            return false
        }

        private val SENSITIVE_FIELD = Regex(
            """카드\s*번호|주민\s*(등록)?\s*번호|보안\s*코드|외국인\s*등록\s*번호|(?<![a-z])(cvc|cvv|card[\s_-]*(number|no)|security[\s_-]*code|ssn)(?![a-z])""",
        )
        private val DIGITS = Regex("[0-9]")

        /** A row is less than this share of the screen's height (see [beside]). */
        private const val ROW_SHARE = 4
        private const val EDGE_INSET_DP = 8
        private const val MAX_WAIT_MS = 5000
        private const val DEFAULT_SWIPE_MS = 300

        /** Swipes shorter than this land as taps, and the risk gate judges them as taps. */
        private const val TAP_SLOP_PX = 24.0
        private const val INTERRUPTED = "the user used voice input, so the screen may have changed and element numbers are stale."
        private val DIRECTIONS = setOf("up", "down", "left", "right")
        private val KEYS = mapOf(
            "back" to GlobalAction.BACK,
            "home" to GlobalAction.HOME,
            "recents" to GlobalAction.RECENTS,
            "notifications" to GlobalAction.NOTIFICATIONS,
            "quick_settings" to GlobalAction.QUICK_SETTINGS,
        )
        private const val STALE = "the screen changed since you read it, so element numbers are stale; choose again on the screen below."
        private val TWO_FINGER_TOOLS = setOf("rotate", "two_finger_swipe")
        private val COORDINATE_GESTURES = setOf("swipe", "pinch") + TWO_FINGER_TOOLS
        /** Tools whose arguments hold coordinates. */
        private val POINT_TOOLS = COORDINATE_GESTURES + setOf("tap", "long_press")
        private val SCREEN_TOOLS = setOf("tap", "long_press", "type_text", "scroll", "batch") + COORDINATE_GESTURES
        /** Tools that act on or read the phone screen; their results carry deviceTool=true. */
        val DEVICE_TOOLS: Set<String> = setOf(
            "tap", "long_press", "type_text", "scroll", "swipe", "pinch", "rotate", "two_finger_swipe", "press_key", "open_app", "open_uri", "batch",
            "get_screen", "screenshot", "wait", "open_route", "run_route",
        )
        /** How long a batch step's target label may take to appear, and how often the screen is re-read. */
        const val TARGET_WAIT_MS = 3000L
        const val TARGET_POLL_MS = 150L

        /**
         * The element labelled [label] on [screen]: an exact label (ignoring case and spacing) before one that
         * contains it, an actionable element before plain text, the first in reading order. Null if none.
         */
        /**
         * [exact] is a replay's search: the label must match one element only, compared as [labelKey] compares, or
         * nothing is found, so a replay stops rather than tap a look-alike ("Ann A" for "Anna", #63).
         */
        fun findLabel(label: String, screen: CompressedScreen, exact: Boolean = false): Int? {
            val want = labelKey(label)
            if (want.isEmpty()) return null
            val hits = screen.fullLabels.entries.filter { if (exact) labelKey(it.value) == want else labelKey(it.value).contains(want) }
            if (exact && hits.size != 1) return null
            return hits.sortedWith(
                compareBy<Map.Entry<Int, String>>(
                    { labelKey(it.value) != want },
                    { screen.elements[it.key]?.isActionable != true },
                ),
            ).firstOrNull()?.key
        }

        /** How labels are compared when a step finds one by name: case and spaces ignored. A route's labels use it too. */
        fun labelKey(t: String) = t.lowercase().replace(SPACES, "")

        private val SPACES = Regex("\\s+")

        /** The first line of a step's result when the screen did not change; %s is the usual line ("OK"). */
        private const val NO_CHANGE_HEAD = "%s (no visible change)"

        private val BATCH_TOOLS = setOf(
            "tap", "long_press", "type_text", "scroll", "swipe", "pinch", "rotate", "two_finger_swipe", "press_key", "open_app", "open_uri", "wait",
        )
    }
}
