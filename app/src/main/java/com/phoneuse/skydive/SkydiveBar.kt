package com.phoneuse.skydive

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.phoneuse.i18n.tr
import com.phoneuse.overlay.AgentUiState
import com.phoneuse.overlay.CardSink
import com.phoneuse.overlay.DockCard
import com.phoneuse.overlay.OverlayUserGate
import com.phoneuse.skydive.overlay.OverlayPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The session's small bar over other apps: status, the last reply, mute, Stop, and the confirmation card. The user
 * can drag it by its text. Skydive does not see it ([AccessibilitySkydiveSession] paints what is under it into the
 * video) and gestures go through it ([passThrough]), so it never has to be moved for the agent. Main thread only.
 */
internal class SkydiveBar(
    private val service: AccessibilityService,
    private val onMute: () -> Unit,
    private val onStop: () -> Unit,
) : CardSink {
    override val state = MutableStateFlow(AgentUiState())
    override var onCardResult: (id: Long, result: String) -> Boolean = { _, _ -> false }
    override var onClosed: () -> Unit = {}

    @Volatile
    override var isClosed = false
        private set

    override fun setBlocking(enabled: Boolean) = Unit

    private val manager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var cards: Job? = null
    private var hideReply: Job? = null
    private var scope: CoroutineScope? = null

    private val status = text(14f, OverlayPalette.TEXT, lines = 1).apply {
        maxWidth = dp(150)
        minHeight = dp(48)
        gravity = Gravity.CENTER_VERTICAL
    }
    private val reply = text(14f, OverlayPalette.REPLY, lines = 3).apply {
        maxWidth = dp(260)
        visibility = View.GONE
    }
    private val mute = button("🎤") { onMute() }
    private val question = text(16f, OverlayPalette.TEXT, lines = Int.MAX_VALUE).apply { width = dp(300) }
    private val questionScroll = ScrollView(service).apply { addView(question) }
    private val answers = LinearLayout(service).apply {
        gravity = Gravity.END
        addView(button(tr("Cancel", "취소")) { answer(OverlayUserGate.CONFIRM_NO) })
        addView(button(tr("Do it", "실행")) { answer(OverlayUserGate.CONFIRM_YES) })
    }
    private val card = LinearLayout(service).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
        addView(questionScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(answers)
    }
    private val root = LinearLayout(service).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(6), dp(8), dp(6))
        background = GradientDrawable().apply {
            setColor(OverlayPalette.SURFACE)
            setStroke(dp(1), OverlayPalette.BORDER)
            cornerRadius = dp(18).toFloat()
        }
        val row = LinearLayout(service).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(status)
            addView(mute)
            addView(button(tr("Stop", "중지")) { onStop() })
        }
        addView(row)
        addView(reply)
        addView(card)
        setOnTouchListener(Drag())
    }
    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        y = dp(8)
        title = "Skydive"
    }

    /** Where the bar is on the screen now; null while it is not shown. */
    fun bounds(): Rect? {
        if (isClosed || !root.isAttachedToWindow || root.visibility != View.VISIBLE || root.width == 0) return null
        val at = IntArray(2)
        root.getLocationOnScreen(at)
        return Rect(at[0], at[1], at[0] + root.width, at[1] + root.height)
    }

    /** Runs [block] (a gesture) while touches on the bar go to the app underneath, so Skydive can never press it. */
    suspend fun <T> passThrough(block: suspend () -> T): T {
        setTouchable(false)
        try {
            delay(FLAGS_APPLY_MS)
            return block()
        } finally {
            setTouchable(true)
        }
    }

    /** Moves the bar to the other half of the screen, off whatever it covers. */
    fun stepAside() {
        val here = bounds() ?: return
        val screen = manager.currentWindowMetrics.bounds
        params.x = 0
        params.y = if (here.centerY() < screen.centerY()) screen.height() - here.height() - dp(160) else dp(8)
        update()
    }

    private fun setTouchable(touchable: Boolean) {
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        params.flags = if (touchable) params.flags and flag.inv() else params.flags or flag
        update()
    }

    private fun update() {
        if (!isClosed && root.isAttachedToWindow) runCatching { manager.updateViewLayout(root, params) }
    }

    /** Dragging the bar's text or padding; its buttons keep their own taps. */
    private inner class Drag : View.OnTouchListener {
        private var fromX = 0f
        private var fromY = 0f

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_MOVE) {
                val screen = manager.currentWindowMetrics.bounds
                val side = ((screen.width() - root.width) / 2).coerceAtLeast(0)
                params.x = (params.x + (e.rawX - fromX).toInt()).coerceIn(-side, side)
                params.y = (params.y + (e.rawY - fromY).toInt()).coerceIn(0, (screen.height() - root.height).coerceAtLeast(0))
                update()
            }
            fromX = e.rawX
            fromY = e.rawY
            return true
        }
    }

    fun show(scope: CoroutineScope) {
        this.scope = scope
        manager.addView(root, params)
        cards = scope.launch { state.map { it.card }.collect(::render) }
    }

    fun setStatus(line: String) {
        status.text = line
    }

    fun setReply(line: String?) {
        reply.text = line.orEmpty()
        reply.visibility = if (line.isNullOrBlank()) View.GONE else View.VISIBLE
        hideReply?.cancel()
        // The bar goes back to one line by itself, so it covers little of the app.
        hideReply = scope?.launch {
            delay(REPLY_MS)
            reply.visibility = View.GONE
        }
    }

    fun setMuted(muted: Boolean) {
        mute.text = if (muted) "🔇" else "🎤"
    }

    fun setVisible(visible: Boolean) {
        root.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun close() {
        if (isClosed) return
        isClosed = true
        onClosed()
        cards?.cancel()
        runCatching { manager.removeViewImmediate(root) }
    }

    private fun render(current: DockCard?) {
        val confirm = current as? DockCard.Confirm
        card.visibility = if (confirm == null) View.GONE else View.VISIBLE
        question.text = confirm?.summary.orEmpty()
        // A long message scrolls, so the buttons never leave the screen.
        questionScroll.layoutParams = questionScroll.layoutParams.apply {
            height = if (question.text.length > 300) dp(200) else LinearLayout.LayoutParams.WRAP_CONTENT
        }
    }

    private fun answer(result: String) {
        state.value.card?.let { onCardResult(it.id, result) }
    }

    private fun text(size: Float, color: Int, lines: Int) = TextView(service).apply {
        textSize = size
        setTextColor(color)
        maxLines = lines
        ellipsize = if (lines == Int.MAX_VALUE) null else TextUtils.TruncateAt.END
        setPadding(0, dp(4), dp(6), dp(4))
    }

    private fun button(label: String, action: () -> Unit) = Button(service, null, android.R.attr.borderlessButtonStyle).apply {
        text = label
        isAllCaps = false
        minWidth = dp(48)
        minimumWidth = dp(48)
        minHeight = dp(48)
        setTextColor(OverlayPalette.BLUE)
        setOnClickListener { action() }
    }

    private fun dp(v: Int) = (v * service.resources.displayMetrics.density).toInt()

    private companion object {
        /** Time for the input dispatcher to take the new window flags (OverlayManager waits the same way). */
        const val FLAGS_APPLY_MS = 60L
        const val REPLY_MS = 10_000L
    }
}
