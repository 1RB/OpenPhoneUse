// Ported from freefall (https://github.com/colonelpanic8/freefall, 96edb63), MIT, Copyright (c) 2026 Ivan Malison.
// See app/src/main/java/com/phoneuse/skydive/LICENSE-freefall.
package com.phoneuse.skydive

import com.phoneuse.skydive.control.PortalCommand
import com.phoneuse.skydive.control.ScreenPoint
import kotlinx.coroutines.channels.ReceiveChannel

/** One fixed mapping for a session. Rotation or folding requires a new offer and cursor. */
data class SkydiveDisplay(
    val width: Int,
    val height: Int,
    val screenWidth: Int,
    val screenHeight: Int,
) {
    init {
        require(width > 0 && height > 0 && screenWidth > 0 && screenHeight > 0)
    }
}

fun interface SkydiveSignaler {
    suspend fun answer(
        offer: String,
        goal: String,
        display: SkydiveDisplay,
        supportsPinch: Boolean,
    ): String
}

/** Brief visual cue rendered on the click-through overlay when Skydive performs a touch action. */
sealed interface InputVisual {
    data class Tap(
        val at: ScreenPoint,
        val longPress: Boolean = false,
    ) : InputVisual

    data class Swipe(
        val start: ScreenPoint,
        val end: ScreenPoint,
        val durationMs: Int,
    ) : InputVisual

    data class Pinch(
        val startA: ScreenPoint,
        val endA: ScreenPoint,
        val startB: ScreenPoint,
        val endB: ScreenPoint,
        val durationMs: Int,
        val zoomIn: Boolean,
    ) : InputVisual
}

/** A live Skydive screen session. */
interface SkydiveSession {
    val backend: String
    val events: ReceiveChannel<String>

    /** Whether the active control route supports local @ff pinch-to-zoom gestures. */
    val supportsPinch: Boolean get() = false

    /** Why the user cannot be heard, or null while the microphone is streaming. */
    val microphoneProblem: String? get() = "This session has no microphone."

    /** A locally observed problem delivering the screen or microphone to the service. */
    val streamProblem: String? get() = null

    /** Null pauses commands until the target app is visible and has supplied a frame. */
    val visibleSinceMillis: Long? get() = 0L

    /** Text can still be delivered in OpenPhoneUse when the overlay is unavailable. */
    val overlayProblem: String? get() = "OpenPhoneUse is open".takeIf { visibleSinceMillis == null }

    /** Service status labels are independent of positioned ink. */
    suspend fun showLabel(text: String?) {}

    /** Latest full reply text for the overlay HUD pill peek card. */
    suspend fun showReply(text: String?) {}

    /** Brief local notice shown over the target app when a session stops unexpectedly. */
    suspend fun showStopReason(reason: String) {}

    /** Optional visual touch feedback on the click-through layer. */
    suspend fun showInput(visual: InputVisual) {}

    /** A pointer action needs an image captured after the previous input was delivered. */
    val frameAfterInput: Boolean get() = true

    /** Returns why nothing was drawn, or null once the mark is on screen. */
    suspend fun draw(ink: SkydiveInk): String? = "Drawing is unavailable."

    suspend fun connect(goal: String): SkydiveDisplay

    suspend fun stream()

    fun send(event: String): Boolean

    fun moveCursor(
        x: Int,
        y: Int,
    )

    /**
     * OpenPhoneUse: judges [command] on the live screen before it is dispatched, asking the user when it is risky.
     * Throws [SkydiveRejected] when it must not run; [SkydiveDeclined] when the user said no.
     */
    suspend fun approve(command: PortalCommand) {}

    /** OpenPhoneUse: shows Skydive's own confirmation request; true only when the user explicitly approved. */
    suspend fun confirm(
        title: String,
        detail: String?,
    ): Boolean = false

    suspend fun perform(command: PortalCommand)

    suspend fun close()
}

open class SkydiveFailure(
    message: String,
) : Exception(message)

open class SkydiveRejected(
    val reason: String,
) : IllegalArgumentException(reason)

/** The user declined a confirmation. */
class SkydiveDeclined : SkydiveRejected("the user declined it")

class SkydiveDisconnected : SkydiveFailure("Skydive disconnected before reporting a result.")
