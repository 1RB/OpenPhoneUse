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

/** Skydive only: coordinate taps and swipes are judged on the live node, its clickable container and nearby text. */
class PointRiskTest {
    private fun node(
        path: List<Int>,
        bounds: Bounds,
        text: String? = null,
        desc: String? = null,
        className: String = "android.view.View",
        clickable: Boolean = false,
        children: List<UiNode> = emptyList(),
    ) = UiNode(
        windowId = 0, path = path, className = className, text = text, contentDescription = desc, hint = null,
        viewId = null, bounds = bounds, clickable = clickable, children = children,
    )

    private fun snap(pkg: String, vararg roots: UiNode) = ScreenSnapshot(pkg, 1080, 2400, roots.toList(), density = 2.75f)

    private fun tap(s: ScreenSnapshot, x: Int, y: Int) = ask(s, ScreenPrimitives.tap(ScreenPoint(x, y)))

    private fun swipe(s: ScreenSnapshot, x1: Int, y1: Int, x2: Int, y2: Int) =
        ask(s, ScreenPrimitives.swipe(ScreenPoint(x1, y1), ScreenPoint(x2, y2), 300))

    private fun ask(s: ScreenSnapshot, command: com.phoneuse.skydive.control.PortalCommand): RiskCategory? =
        (SkydiveSafety.check(TreeCompressor.compress(s), command) as? SkydiveSafety.Check.Ask)?.category

    private val filler = listOf(
        node(listOf(0), Bounds(0, 0, 1080, 100), text = "상단", clickable = true),
        node(listOf(1), Bounds(0, 2200, 1080, 2300), text = "하단", clickable = true),
    )

    @Test fun unlabeledPointInAPayAppConfirmsAsMoney() {
        val s = snap("viva.republica.toss", *filler.toTypedArray())
        val gate = tap(s, 540, 1200)
        assertEquals(RiskCategory.MONEY, gate)
    }

    @Test fun unlabeledButtonNextToPayTextConfirms() {
        val s = snap(
            "com.shop",
            *filler.toTypedArray(),
            node(listOf(2), Bounds(100, 1000, 300, 1100), className = "android.widget.ImageButton", clickable = true),
            node(listOf(3), Bounds(320, 1000, 900, 1100), text = "10,000원 결제하기"),
        )
        val gate = tap(s, 200, 1050)
        assertEquals(RiskCategory.MONEY, gate)
    }

    @Test fun inAWebViewOnlyATextlessNodeLooksAround() {
        // The deepest node and its container decide; the radius counts only when that node has no text.
        val web = node(
            listOf(2), Bounds(0, 200, 1080, 2100), className = "android.webkit.WebView",
            children = listOf(
                node(listOf(2, 0), Bounds(100, 1000, 500, 1100), text = "다음", clickable = true),
                node(listOf(2, 1), Bounds(600, 1000, 980, 1100), clickable = true),
                node(listOf(2, 2), Bounds(100, 1150, 980, 1250), text = "총 32,000원 결제"),
            ),
        )
        val s = snap("com.browser", *filler.toTypedArray(), web)
        val labeled = tap(s, 300, 1050)
        assertNull(labeled)
        val bare = tap(s, 800, 1050)
        assertEquals(RiskCategory.MONEY, bare)
    }

    @Test fun anOrdinarySwipeIgnoresPayTextElsewhere() {
        // A swipe judges its start element and container only, never the text around it.
        val s = snap(
            "com.shop",
            *filler.toTypedArray(),
            node(listOf(2), Bounds(0, 300, 1080, 2100), className = "android.webkit.WebView"),
            node(listOf(3), Bounds(100, 1100, 900, 1160), text = "결제하기"),
        )
        val gate = swipe(s, 540, 1000, 540, 400)
        assertNull(gate)
    }

    @Test fun theRadiusIsAPhysicalSize() {
        // 96dp at the display's density, not a share of the screen width (the unfolded Fold is wide).
        assertEquals(192.0, PointRisk.radiusPx(2f), 0.01)
        assertEquals(288.0, PointRisk.radiusPx(3f), 0.01)
    }

    @Test fun onTheUnfoldedFoldDistantTextDoesNotCount() {
        // About 300px away at density 2.3 is ~130dp: outside the radius, though the old width-based one reached it.
        val fold = ScreenSnapshot(
            "com.shop", 1812, 2176,
            listOf(
                node(listOf(0), Bounds(0, 0, 1812, 100), text = "상단", clickable = true),
                node(listOf(1), Bounds(100, 1000, 300, 1100), className = "android.widget.ImageButton", clickable = true),
                node(listOf(2), Bounds(600, 1000, 1200, 1100), text = "결제하기"),
            ),
            density = 2.3f,
        )
        val gate = tap(fold, 200, 1050)
        assertNull(gate)
    }

    @Test fun containerTextDecidesForAPointOnItsUnlabeledPart() {
        val row = node(
            listOf(2), Bounds(0, 1000, 1080, 1200), desc = "항목", clickable = true,
            children = listOf(node(listOf(2, 0), Bounds(600, 1000, 1080, 1200), text = "주문 취소")),
        )
        val s = snap("com.shop", *filler.toTypedArray(), row)
        val gate = tap(s, 100, 1100)
        assertEquals(RiskCategory.MONEY, gate)
    }

    @Test fun longSwipeFromSlideToPayConfirms() {
        val slider = node(
            listOf(2), Bounds(0, 1800, 1080, 1950), desc = "슬라이더", clickable = true,
            children = listOf(node(listOf(2, 0), Bounds(300, 1800, 800, 1950), text = "밀어서 결제")),
        )
        val s = snap("com.shop", *filler.toTypedArray(), slider)
        val gate = swipe(s, 100, 1875, 1000, 1875)
        assertEquals(RiskCategory.MONEY, gate)
    }

    @Test fun harmlessUnlabeledPointAndLongSwipeGoThrough() {
        val s = snap(
            "com.news",
            *filler.toTypedArray(),
            node(listOf(2), Bounds(100, 1000, 300, 1100), className = "android.widget.ImageButton", clickable = true),
            node(listOf(3), Bounds(100, 1800, 900, 1900), text = "오늘의 뉴스"),
            // Risky text far away (> 150dp) from the point does not count.
            node(listOf(4), Bounds(100, 2120, 900, 2190), text = "구독 결제"),
        )
        val gate = tap(s, 200, 1050)
        assertNull(gate)
        val gate2 = swipe(s, 500, 1850, 500, 600)
        assertNull(gate2)
    }
}
