package com.phoneuse.skydive

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputType
import android.os.Build
import android.graphics.text.LineBreakConfig
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ImageSpan
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.phoneuse.R
import com.phoneuse.app.AppGraph
import com.phoneuse.app.ThemeMode
import com.phoneuse.i18n.tr
import com.phoneuse.overlay.AgentUiState
import com.phoneuse.overlay.CardSink
import com.phoneuse.overlay.DockCard
import com.phoneuse.overlay.OverlayUserGate
import com.phoneuse.ui.theme.BuddyMood
import com.phoneuse.ui.theme.BuddyTone
import com.phoneuse.ui.theme.DarkPu
import com.phoneuse.ui.theme.LightPu
import com.phoneuse.ui.theme.buddyFrame
import com.phoneuse.ui.theme.drawBuddy
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Skydive over the other apps: a floating orb that stays between sessions. A tap opens the panel (type, talk, stop),
 * a long press talks at once, and a drag moves it. The last reply and the confirmation card show beside the orb.
 * Skydive does not see any of it ([AccessibilitySkydiveSession] paints what is under it into the video) and gestures
 * go through it ([passThrough]), so it never has to be moved for the agent. Main thread only.
 */
internal class SkydiveBubble(
    private val service: AccessibilityService,
    private val actions: Actions,
    /** How loud the microphone is now, 0 to 1. */
    private val level: () -> Float,
) : CardSink {
    interface Actions {
        fun submit(text: String)
        fun toggleVoice()
        fun stop()
        fun openChat()
        fun openSettings()
        fun close()
    }

    override val state = MutableStateFlow(AgentUiState())
    override var onCardResult: (id: Long, result: String) -> Boolean = { _, _ -> false }
    override var onClosed: () -> Unit = {}

    @Volatile
    override var isClosed = false
        private set

    override fun setBlocking(enabled: Boolean) = Unit

    private val manager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val keyboard = service.getSystemService(InputMethodManager::class.java)
    private var scope: CoroutineScope? = null
    private var cards: Job? = null
    private var hideReply: Job? = null
    private var expanded = false
    private var running = false
    private var voice = false
    private var lastReply: String? = null

    private val _typing = MutableStateFlow(false)

    /** The user is writing in the panel: it holds the keyboard, so Skydive waits with its own input. */
    val typing: StateFlow<Boolean> = _typing.asStateFlow()

    /** The app's own colours, for the theme in use when the bubble opens. */
    private val pal = if (dark()) DarkPu else LightPu
    private val ink = pal.text.toArgb()
    private val quiet = pal.textSub.toArgb()

    private val orb = OrbView(service)
    private val status = text(15.5f, ink, lines = 2, bold = true).apply {
        setPadding(dp(10), 0, dp(6), 0)
        // Korean breaks between words here, not inside one.
        if (Build.VERSION.SDK_INT >= 33) lineBreakWordStyle = LineBreakConfig.LINE_BREAK_WORD_STYLE_PHRASE
    }
    private val stop = button(tr("Stop", "중지"), pal.danger.toArgb(), pal.dangerSoft.toArgb(), R.drawable.ic_panel_stop) { actions.stop() }
    private val close = iconButton(R.drawable.ic_panel_close, tr("Close Skydive", "Skydive 닫기"), quiet) { actions.close() }
    private val header = LinearLayout(service).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(orb, LinearLayout.LayoutParams(dp(ORB), dp(ORB)))
        addView(status, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        addView(stop)
        addView(close, LinearLayout.LayoutParams(dp(48), dp(48)))
    }
    private val reply = text(16f, ink, lines = Int.MAX_VALUE)
    private val replyScroll = ScrollView(service).apply {
        addView(reply)
        background = rounded(pal.sunken.toArgb(), 20)
        setPadding(dp(4), dp(6), dp(4), dp(6))
    }
    private val field = EditText(service).apply {
        hint = tr("What should I do?", "무엇을 할까요?")
        textSize = 16f
        setTextColor(ink)
        setHintTextColor(quiet)
        background = null
        setPadding(dp(16), dp(10), dp(8), dp(10))
        minHeight = dp(48)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        imeOptions = EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_FULLSCREEN
        maxLines = 3
        setHorizontallyScrolling(false)
        setOnEditorActionListener { _, _, _ ->
            submit()
            true
        }
        setOnFocusChangeListener { _, focused -> if (!focused) releaseKeyboard() }
    }
    private val send = iconButton(R.drawable.ic_panel_send, tr("Send", "보내기"), pal.onPrimary.toArgb(), pal.primary.toArgb()) { submit() }
    private val talk = button("", pal.accentText.toArgb(), pal.accentSoft.toArgb(), R.drawable.ic_panel_mic) { actions.toggleVoice() }
    private val links = LinearLayout(service).apply {
        addView(button(tr("Show chat", "대화 보기"), quiet) { actions.openChat() }, half())
        addView(button(tr("Settings", "설정"), quiet) { actions.openSettings() }, half())
    }
    private val panel = LinearLayout(service).apply {
        orientation = LinearLayout.VERTICAL
        val row = LinearLayout(service).apply {
            gravity = Gravity.BOTTOM
            background = rounded(pal.sunken.toArgb(), 28)
            setPadding(dp(4), dp(4), dp(4), dp(4))
            addView(field, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(send, LinearLayout.LayoutParams(dp(48), dp(48)))
        }
        addView(row, wide().apply { topMargin = dp(8) })
        addView(talk, wide().apply { topMargin = dp(8) })
        addView(links, wide().apply { topMargin = dp(4) })
    }
    private val question = text(18f, ink, lines = Int.MAX_VALUE, bold = true)
    private val questionScroll = ScrollView(service).apply { addView(question) }
    private val card = LinearLayout(service).apply {
        orientation = LinearLayout.VERTICAL
        addView(questionScroll, wide())
        addView(
            LinearLayout(service).apply {
                addView(button(tr("Cancel", "취소"), ink, pal.bubble.toArgb()) { answer(OverlayUserGate.CONFIRM_NO) }, half())
                addView(button(tr("Do it", "실행"), pal.onPrimary.toArgb(), pal.primary.toArgb()) { answer(OverlayUserGate.CONFIRM_YES) }, half().apply { marginStart = dp(8) })
            },
            wide().apply { topMargin = dp(10) },
        )
    }
    private val root = object : LinearLayout(service) {
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) collapse()
            return true
        }
    }.apply {
        orientation = LinearLayout.VERTICAL
        addView(header)
        addView(replyScroll)
        addView(card)
        addView(panel)
    }

    /** Left or right edge: [params]' x counts from there, so the window grows inward from the orb. */
    private var onRight = true
    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
        PixelFormat.TRANSLUCENT,
    ).apply {
        title = "Skydive"
        x = dp(EDGE)
        y = manager.currentWindowMetrics.bounds.height() / 3
    }

    /** Where it was before the keyboard moved it up. */
    private var restingY: Int? = null

    fun show(scope: CoroutineScope) {
        this.scope = scope
        orb.setOnTouchListener(OrbTouch())
        orb.defaultFocusHighlightEnabled = false
        orb.contentDescription = tr("Skydive. Tap to open, hold to talk", "Skydive. 누르면 열리고 길게 누르면 말할 수 있어요")
        orb.setOnClickListener { if (expanded) collapse() else expand() }
        refresh()
        manager.addView(root, params)
        cards = scope.launch { state.map { it.card }.collect { refresh() } }
    }

    /** Where the bubble is on the screen now; null while it is not shown. */
    fun bounds(): Rect? {
        if (isClosed || !root.isAttachedToWindow || root.visibility != View.VISIBLE || root.width == 0) return null
        val at = IntArray(2)
        root.getLocationOnScreen(at)
        return Rect(at[0], at[1], at[0] + root.width, at[1] + root.height)
    }

    /** Runs [block] (a gesture) while touches on the bubble go to the app underneath, so Skydive can never press it. */
    suspend fun <T> passThrough(block: suspend () -> T): T {
        setFlag(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, true)
        try {
            delay(FLAGS_APPLY_MS)
            return block()
        } finally {
            setFlag(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, false)
        }
    }

    /** Moves to the other half of the screen, off whatever it covers. */
    fun stepAside() {
        val here = bounds() ?: return
        val height = manager.currentWindowMetrics.bounds.height()
        params.y = if (here.centerY() < height / 2) height * 2 / 3 else height / 8
        collapse()
        update()
    }

    fun setRunning(on: Boolean) {
        running = on
        if (on) lastReply = null
        setFlag(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON, on)
        refresh()
    }

    fun setVoice(on: Boolean) {
        voice = on
        refresh()
    }

    fun setStatus(line: String, busy: Boolean) {
        status.text = line
        orb.busy = busy
    }

    /** Null: the reply is drawn on the screen itself now, so the orb stays small; the panel still has the last one. */
    fun setReply(line: String?) {
        if (line != null) lastReply = line
        showReply = !line.isNullOrBlank()
        refresh()
        hideReply?.cancel()
        hideReply = scope?.launch {
            delay(REPLY_MS)
            showReply = false
            refresh()
        }
    }

    private var showReply = false

    fun setVisible(visible: Boolean) {
        if (!visible) collapse()
        root.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun close() {
        if (isClosed) return
        isClosed = true
        onClosed()
        cards?.cancel()
        hideReply?.cancel()
        _typing.value = false
        runCatching { manager.removeViewImmediate(root) }
    }

    private fun expand() {
        expanded = true
        refresh()
    }

    fun collapse() {
        releaseKeyboard()
        if (!expanded) return
        expanded = false
        refresh()
    }

    private fun submit() {
        val text = field.text.toString().trim()
        if (text.isEmpty()) return
        field.setText("")
        collapse()
        actions.submit(text)
    }

    /** The window takes the keyboard only while the field is in use; otherwise it stays with the app underneath. */
    @SuppressLint("ClickableViewAccessibility")
    private fun takeKeyboard() {
        if (_typing.value) return
        _typing.value = true
        restingY = params.y
        // At the top, where no keyboard covers it.
        params.y = dp(8)
        setFlag(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, false)
        scope?.launch {
            delay(FOCUS_MS)
            field.requestFocus()
            keyboard.showSoftInput(field, 0)
        }
    }

    private fun releaseKeyboard() {
        if (!_typing.value) return
        _typing.value = false
        keyboard.hideSoftInputFromWindow(field.windowToken, 0)
        field.clearFocus()
        restingY?.let { params.y = it }
        restingY = null
        setFlag(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, true)
    }

    private fun refresh() {
        if (isClosed) return
        val confirm = state.value.card as? DockCard.Confirm
        val open = expanded
        val filled = open || confirm != null || (showReply && lastReply != null)
        orb.running = running
        orb.voice = voice
        status.visibility = shown(open)
        stop.visibility = shown(open && running)
        close.visibility = shown(open)
        panel.visibility = shown(open)
        card.visibility = shown(confirm != null)
        question.text = confirm?.summary.orEmpty()
        reply.text = lastReply.orEmpty()
        replyScroll.visibility = shown(confirm == null && !lastReply.isNullOrBlank() && (open || showReply))
        // Long text scrolls, so the buttons never leave the screen.
        limit(questionScroll, question.text, 300)
        limit(replyScroll, reply.text, 220)
        label(talk, if (voice) tr("Stop listening", "듣기 끝내기") else tr("Talk", "말하기"), (if (voice) pal.onAccent else pal.accentText).toArgb(), (if (voice) pal.accent else pal.accentSoft).toArgb(), if (voice) R.drawable.ic_panel_stop else R.drawable.ic_panel_mic)
        if (!running && open) status.text = tr("Type or talk", "쓰거나 말해 주세요")
        root.background = if (filled) rounded(pal.surface.toArgb(), 34, pal.line.toArgb()) else null
        val pad = if (filled) dp(12) else 0
        root.setPadding(pad, pad, pad, pad)
        val side = if (onRight) Gravity.RIGHT else Gravity.LEFT
        root.gravity = side
        // The orb stays at the edge it was on, so tapping it twice never lands on the close button.
        header.layoutDirection = if (onRight) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        params.gravity = Gravity.TOP or side
        params.width = if (filled) minOf(dp(PANEL), manager.currentWindowMetrics.bounds.width() - dp(2 * EDGE)) else WindowManager.LayoutParams.WRAP_CONTENT
        header.layoutParams = LinearLayout.LayoutParams(
            if (open) LinearLayout.LayoutParams.MATCH_PARENT else LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        update()
    }

    private fun limit(scroll: ScrollView, text: CharSequence, chars: Int) {
        scroll.layoutParams = wide().apply { if (text.length > chars) height = dp(180) }
    }

    private fun setFlag(flag: Int, on: Boolean) {
        params.flags = if (on) params.flags or flag else params.flags and flag.inv()
        update()
    }

    private fun update() {
        if (!isClosed && root.isAttachedToWindow) runCatching { manager.updateViewLayout(root, params) }
    }

    private fun answer(result: String) {
        state.value.card?.let { onCardResult(it.id, result) }
    }

    /** Drag, tap (the click listener, so accessibility tools can use it too) and long press. */
    private inner class OrbTouch : View.OnTouchListener {
        private val slop = ViewConfiguration.get(service).scaledTouchSlop
        private var downX = 0f
        private var downY = 0f
        private var lastX = 0f
        private var lastY = 0f
        private var dragging = false
        private var held = false
        private val hold = Runnable {
            held = true
            orb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            actions.toggleVoice()
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    dragging = false
                    held = false
                    v.postDelayed(hold, ViewConfiguration.getLongPressTimeout().toLong())
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!dragging && !held && (abs(e.rawX - downX) > slop || abs(e.rawY - downY) > slop)) {
                        dragging = true
                        v.removeCallbacks(hold)
                    }
                    if (dragging) {
                        val dx = (e.rawX - lastX).toInt()
                        val screen = manager.currentWindowMetrics.bounds
                        params.x = (params.x + if (onRight) -dx else dx).coerceIn(0, (screen.width() - root.width).coerceAtLeast(0))
                        params.y = (params.y + (e.rawY - lastY).toInt()).coerceIn(0, (screen.height() - root.height).coerceAtLeast(0))
                        update()
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.removeCallbacks(hold)
                    if (dragging) {
                        onRight = e.rawX > manager.currentWindowMetrics.bounds.width() / 2
                        params.x = dp(EDGE)
                        refresh()
                    } else if (!held && e.actionMasked == MotionEvent.ACTION_UP) {
                        v.performClick()
                    }
                }
            }
            lastX = e.rawX
            lastY = e.rawY
            return true
        }
    }

    /** The agent in Skydive's lighter body. Its face says what it is doing; a ring follows the voice, an arc turns while it works. */
    private inner class OrbView(context: Context) : View(context) {
        var running = false
            set(value) { if (field != value) { field = value; invalidate() } }
        var voice = false
            set(value) { if (field != value) { field = value; invalidate() } }
        var busy = false
            set(value) { if (field != value) { field = value; invalidate() } }
        private val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.surface.toArgb() }
        private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(1).toFloat()
            color = pal.line.toArgb()
        }
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            color = pal.accent.toArgb()
        }
        private val scope = CanvasDrawScope()

        override fun onDraw(canvas: Canvas) {
            val c = width / 2f
            val t = System.currentTimeMillis()
            val loud = if (voice) level() else 0f
            val working = running && busy
            canvas.drawCircle(c, c, c - dp(2), disc)
            canvas.drawCircle(c, c, c - dp(2), edge)
            if (voice) {
                val breath = 0.5f + 0.5f * sin(t / 400.0).toFloat()
                ring.strokeWidth = dp(2) + loud * dp(4)
                ring.alpha = (120 + 135 * maxOf(loud, breath * 0.4f)).toInt().coerceAtMost(255)
                canvas.drawCircle(c, c, c - dp(1) - ring.strokeWidth / 2, ring)
            } else if (working) {
                ring.strokeWidth = dp(3).toFloat()
                ring.alpha = 255
                val inset = dp(3).toFloat()
                canvas.drawArc(inset, inset, width - inset, height - inset, (t / 3 % 360).toFloat(), 90f, false, ring)
            }
            val mood = when {
                state.value.card != null -> BuddyMood.ASKING
                voice -> BuddyMood.LISTENING
                working -> BuddyMood.WORKING
                else -> BuddyMood.IDLE
            }
            // Still while it has nothing to do: no frames are drawn over the app underneath.
            val sway = if (working) sin(t / 300.0).toFloat() else 0f
            val side = width * 0.66f
            canvas.save()
            canvas.translate((width - side) / 2, (height - side) / 2)
            scope.draw(Density(resources.displayMetrics.density), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(canvas), Size(side, side)) {
                drawBuddy(buddyFrame(mood, 1f, sway, loud), BuddyTone.SKY)
            }
            canvas.restore()
            if (voice || working) postInvalidateDelayed(FRAME_MS)
        }
    }

    private fun shown(on: Boolean) = if (on) View.VISIBLE else View.GONE

    private fun wide() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun rounded(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        stroke?.let { setStroke(dp(1), it) }
    }

    private fun half() = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

    private fun text(size: Float, color: Int, lines: Int, bold: Boolean = false) = TextView(service).apply {
        textSize = size
        setTextColor(color)
        maxLines = lines
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setLineSpacing(0f, 1.12f)
        ellipsize = if (lines == Int.MAX_VALUE) null else TextUtils.TruncateAt.END
        setPadding(dp(10), dp(6), dp(10), dp(6))
    }

    private fun button(words: String, color: Int, fill: Int? = null, icon: Int? = null, action: () -> Unit) = Button(service, null, android.R.attr.borderlessButtonStyle).apply {
        textSize = 15.5f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        isAllCaps = false
        letterSpacing = 0f
        minWidth = dp(48)
        minimumWidth = dp(48)
        minHeight = dp(48)
        setPadding(dp(16), dp(6), dp(16), dp(6))
        label(this, words, color, fill, icon)
        setOnClickListener { action() }
    }

    /** A pill of [fill] with [icon] and [words] in [color], kept together in the middle. */
    private fun label(view: Button, words: String, color: Int, fill: Int?, icon: Int?) {
        val drawable = icon?.let { service.getDrawable(it)?.mutate()?.apply { setTint(color); setBounds(0, 0, dp(20), dp(20)) } }
        view.text = if (drawable == null) words else SpannableString("i  $words").apply { setSpan(ImageSpan(drawable, ImageSpan.ALIGN_CENTER), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        view.contentDescription = words
        view.setTextColor(color)
        view.background = pressable(color, fill)
    }

    private fun iconButton(icon: Int, label: String, color: Int, fill: Int? = null, action: () -> Unit) = ImageButton(service).apply {
        setImageResource(icon)
        setColorFilter(color)
        contentDescription = label
        background = pressable(color, fill)
        setOnClickListener { action() }
    }

    private fun pressable(color: Int, fill: Int?) = RippleDrawable(
        ColorStateList.valueOf((color and 0xFFFFFF) or 0x29000000),
        fill?.let { rounded(it, 24) },
        rounded(Color.WHITE, 24),
    )

    private fun dark(): Boolean = when (AppGraph.themeMode.value) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        else -> service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    private fun dp(v: Int) = (v * service.resources.displayMetrics.density).toInt()

    init {
        @SuppressLint("ClickableViewAccessibility")
        field.setOnTouchListener { _, e ->
            if (e.actionMasked == MotionEvent.ACTION_UP) takeKeyboard()
            false
        }
    }

    private companion object {
        const val ORB = 60
        const val PANEL = 330
        const val EDGE = 8

        /** Time for the input dispatcher to take the new window flags (OverlayManager waits the same way). */
        const val FLAGS_APPLY_MS = 60L
        const val FOCUS_MS = 120L
        const val REPLY_MS = 12_000L
        const val FRAME_MS = 33L
    }
}
