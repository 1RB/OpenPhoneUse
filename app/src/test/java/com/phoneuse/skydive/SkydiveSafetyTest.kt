package com.phoneuse.skydive

import com.phoneuse.risk.RiskCategory
import com.phoneuse.screen.Bounds
import com.phoneuse.screen.ScreenSnapshot
import com.phoneuse.screen.TreeCompressor
import com.phoneuse.screen.UiNode
import com.phoneuse.skydive.SkydiveSafety.Check
import com.phoneuse.skydive.control.ScreenPoint
import com.phoneuse.skydive.control.ScreenPrimitives
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkydiveSafetyTest {
    private fun node(text: String?, top: Int, editable: Boolean = false, hint: String? = null, focused: Boolean = false, password: Boolean = false) =
        UiNode(
            windowId = 1, path = listOf(0, top), className = if (editable) "android.widget.EditText" else "android.widget.Button",
            text = text, contentDescription = null, hint = hint, viewId = null, bounds = Bounds(0, top, 1000, top + 100),
            clickable = true, editable = editable, focused = focused, password = password,
        )

    private fun screen(vararg nodes: UiNode) = TreeCompressor.compress(ScreenSnapshot("com.example", 1000, 2000, nodes.toList()))

    private val enter = ScreenPrimitives.key(ScreenPrimitives.KEYCODE_ENTER)

    @Test
    fun `a tap on pay asks and an ordinary tap does not`() {
        val s = screen(node("결제하기", 100), node("날씨", 1500))
        assertEquals(RiskCategory.MONEY, (SkydiveSafety.check(s, ScreenPrimitives.tap(ScreenPoint(500, 150))) as Check.Ask).category)
        assertEquals(Check.Ok, SkydiveSafety.check(s, ScreenPrimitives.tap(ScreenPoint(500, 1550))))
    }

    @Test
    fun `a long press and a slide that start on a risky control ask too`() {
        val s = screen(node("삭제", 100), node("밀어서 결제", 1000))
        val at = ScreenPoint(500, 150)
        assertTrue(SkydiveSafety.check(s, ScreenPrimitives.swipe(at, at, 1000)) is Check.Ask)
        assertTrue(SkydiveSafety.check(s, ScreenPrimitives.swipe(ScreenPoint(50, 1050), ScreenPoint(900, 1050), 300)) is Check.Ask)
    }

    @Test
    fun `enter sends a message only after asking with its text but searches at once`() {
        val message = SkydiveSafety.check(screen(node("곧 도착해", 100, editable = true, hint = "메시지", focused = true)), enter) as Check.Ask
        assertEquals(RiskCategory.SEND, message.category)
        assertTrue("곧 도착해" in message.summary)
        assertEquals(Check.Ok, SkydiveSafety.check(screen(node("날씨", 100, editable = true, hint = "검색", focused = true)), enter))
    }

    @Test
    fun `typing needs a focused field that is not private`() {
        val typing = ScreenPrimitives.inputCommand("1234", clear = false)
        assertTrue(SkydiveSafety.check(screen(node("", 100, editable = true, hint = "이름")), typing) is Check.Reject)
        assertEquals(Check.Ok, SkydiveSafety.check(screen(node("", 100, editable = true, hint = "이름", focused = true)), typing))
        assertTrue(SkydiveSafety.check(screen(node("", 100, editable = true, hint = "카드 번호", focused = true)), typing) is Check.Reject)
        assertTrue(SkydiveSafety.check(screen(node("", 100, editable = true, focused = true, password = true)), typing) is Check.Reject)
    }
}
