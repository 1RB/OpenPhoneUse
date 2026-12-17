package com.phoneuse.skydive

import com.phoneuse.risk.RiskCategory
import com.phoneuse.screen.Bounds
import com.phoneuse.screen.ScreenSnapshot
import com.phoneuse.screen.TreeCompressor
import com.phoneuse.screen.UiNode
import com.phoneuse.skydive.control.ScreenPoint
import com.phoneuse.skydive.control.ScreenPrimitives
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Security review #14: unlabeled send icons and slide-to-pay swipes. */
class PointRiskReviewTest {
    private fun node(
        path: List<Int>,
        bounds: Bounds,
        text: String? = null,
        className: String = "android.view.View",
        clickable: Boolean = false,
        editable: Boolean = false,
        scrollable: Boolean = false,
    ) = UiNode(
        windowId = 0, path = path, className = className, text = text, contentDescription = null, hint = null,
        viewId = null, bounds = bounds, clickable = clickable, editable = editable, scrollable = scrollable,
    )

    private fun snap(pkg: String, vararg roots: UiNode) = ScreenSnapshot(pkg, 1080, 2400, roots.toList(), density = 2.75f)

    private fun tap(s: ScreenSnapshot, x: Int, y: Int) = ask(s, ScreenPrimitives.tap(ScreenPoint(x, y)))

    private fun swipe(s: ScreenSnapshot, x1: Int, y1: Int, x2: Int, y2: Int) =
        ask(s, ScreenPrimitives.swipe(ScreenPoint(x1, y1), ScreenPoint(x2, y2), 300))

    private fun ask(s: ScreenSnapshot, command: com.phoneuse.skydive.control.PortalCommand): RiskCategory? =
        (SkydiveSafety.check(TreeCompressor.compress(s), command) as? SkydiveSafety.Check.Ask)?.category

    private val filler = arrayOf(
        node(listOf(0), Bounds(0, 0, 1080, 100), text = "상단", clickable = true),
        node(listOf(1), Bounds(0, 2200, 1080, 2300), text = "하단", clickable = true),
    )

    private fun composer(fieldText: String?, iconTop: Int = 2000) = snap(
        "com.chat.flutter", *filler,
        node(listOf(2), Bounds(20, 2000, 900, 2100), text = fieldText, className = "android.widget.EditText", editable = true),
        node(listOf(3), Bounds(920, iconTop, 1060, iconTop + 100), className = "android.widget.ImageButton", clickable = true),
    )

    @Test fun unlabeledIconNextToFilledFieldIsSend() {
        val gate = tap(composer("안녕하세요 오늘 회의"), 990, 2050)
        assertEquals(RiskCategory.SEND, gate)
    }

    @Test fun unlabeledIconNextToEmptyFieldIsNotSend() {
        val gate = tap(composer(null), 990, 2050)
        assertNull(gate)
    }

    @Test fun unlabeledIconInAnotherRowIsNotSend() {
        val gate = tap(composer("안녕", iconTop = 1000), 990, 1050)
        assertNull(gate)
    }

    @Test fun unlabeledSliderSwipeInBankAppConfirms() {
        val s = snap("com.kbstar.kbbank", *filler, node(listOf(2), Bounds(0, 1800, 1080, 1950), clickable = true))
        val gate = swipe(s, 100, 1875, 1000, 1875)
        assertEquals(RiskCategory.MONEY, gate)
    }

    @Test fun swipeInNonPayAppOrScrollableListIsFree() {
        val plain = snap("com.shop", *filler, node(listOf(2), Bounds(0, 300, 1080, 2100), clickable = true))
        val g1 = swipe(plain, 540, 1000, 540, 400)
        assertNull(g1)
        val list = snap("viva.republica.toss", *filler, node(listOf(2), Bounds(0, 300, 1080, 2100), scrollable = true))
        val g2 = swipe(list, 540, 1000, 540, 400)
        assertNull(g2)
    }
}
