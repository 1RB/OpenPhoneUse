package com.phoneuse.skydive

import com.phoneuse.agent.PointRisk
import com.phoneuse.i18n.tr
import com.phoneuse.risk.RiskCategory
import com.phoneuse.screen.CompressedScreen
import com.phoneuse.screen.UiNode
import com.phoneuse.skydive.control.PortalCommand
import com.phoneuse.skydive.control.ScreenPrimitives
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.hypot

/**
 * What a Skydive command may do on the live screen. Skydive sends bare coordinates and never declares a risk as our
 * own model does, so every keyword match asks, weak ones too.
 */
internal object SkydiveSafety {
    sealed interface Check {
        data object Ok : Check

        data class Ask(val category: RiskCategory, val summary: String) : Check

        data class Reject(val reason: String) : Check
    }

    fun check(screen: CompressedScreen, command: PortalCommand): Check {
        fun int(key: String) = command.params.getValue(key).jsonPrimitive.int
        return when (command.method) {
            "tap" -> point(screen, int("x"), int("y"), swipe = false)
            "swipe" -> {
                val x = int("startX")
                val y = int("startY")
                val moved = hypot((int("endX") - x).toDouble(), (int("endY") - y).toDouble())
                point(screen, x, y, swipe = moved >= TAP_SLOP_PX)
            }
            "pinch" -> {
                val a = point(screen, int("startAX"), int("startAY"), swipe = true)
                if (a != Check.Ok) a else point(screen, int("startBX"), int("startBY"), swipe = true)
            }
            "keyboard/input" -> field(screen)
            "keyboard/key" -> key(screen, int("key_code"))
            "global" -> Check.Ok
            else -> Check.Reject("unsupported input")
        }
    }

    private fun point(screen: CompressedScreen, x: Int, y: Int, swipe: Boolean): Check {
        val risk = PointRisk.judge(screen, x, y, swipe) ?: return Check.Ok
        val name = risk.name.replace(Regex("\\s+"), " ").trim().take(NAME_CHARS)
        val around = risk.context?.let { " (" + it.replace(Regex("\\s+"), " ").trim().take(NAME_CHARS) + ")" }.orEmpty()
        return Check.Ask(risk.category, (if (swipe) tr("Slide", "밀기") else tr("Tap", "누르기")) + ": $name$around")
    }

    private fun field(screen: CompressedScreen): Check {
        val node = focusedField(screen) ?: return Check.Reject("no text field is focused; tap one first")
        return if (isPrivate(node)) Check.Reject("only the user may type in a password, card or ID number field") else Check.Ok
    }

    private fun key(screen: CompressedScreen, code: Int): Check {
        if (code != ScreenPrimitives.KEYCODE_ENTER && code != KEYCODE_BACKSPACE) return Check.Reject("that key is unavailable on this phone")
        val blocked = field(screen)
        if (blocked != Check.Ok || code == KEYCODE_BACKSPACE) return blocked
        val node = checkNotNull(focusedField(screen))
        val text = node.text?.takeIf { it.isNotBlank() && it != node.hint }
        return if (text == null || isSearch(node)) Check.Ok else Check.Ask(RiskCategory.SEND, tr("Type and send", "입력 후 전송") + ": \"$text\"")
    }

    private fun focusedField(screen: CompressedScreen): UiNode? = screen.elements.values.firstOrNull { it.focused && it.editable }

    private fun names(n: UiNode) = listOfNotNull(n.hint, n.contentDescription, n.viewId).joinToString(" ").lowercase()

    private fun isPrivate(n: UiNode) = n.password || PRIVATE.containsMatchIn(names(n))

    private fun isSearch(n: UiNode) = SEARCH.containsMatchIn(names(n) + " " + n.className.orEmpty().lowercase())

    const val KEYCODE_BACKSPACE = 67
    private const val TAP_SLOP_PX = 24.0
    private const val NAME_CHARS = 120
    private val PRIVATE = Regex(
        """비밀\s*번호|암호(?!화)|패스워드|주민\s*(등록)?\s*번호|카드\s*번호|계좌\s*번호|(?<![a-z])(password|passcode|passwd|pwd|pin|cvc|cvv|otp)(?![a-z])|card[\s_-]*num""",
    )
    private val SEARCH = Regex("""검색|search|query|url|address_bar|주소창""")
}
