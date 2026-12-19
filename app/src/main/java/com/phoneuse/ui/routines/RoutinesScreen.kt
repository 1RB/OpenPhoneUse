package com.phoneuse.ui.routines

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.i18n.tr
import com.phoneuse.routine.Routine
import com.phoneuse.routine.RoutineDraft
import com.phoneuse.routine.RoutinePermissions
import com.phoneuse.routine.RoutineSystem
import com.phoneuse.routine.RoutineText
import com.phoneuse.routine.Trigger
import com.phoneuse.ui.cards.CardButton
import com.phoneuse.ui.cards.PermissionCardView
import com.phoneuse.ui.cards.rememberCardActionRunner
import com.phoneuse.ui.theme.Buddy
import com.phoneuse.ui.theme.GroupShape
import com.phoneuse.ui.theme.IconTile
import com.phoneuse.ui.theme.MonoStyle
import com.phoneuse.ui.theme.Panel
import com.phoneuse.ui.theme.PanelDivider
import com.phoneuse.ui.theme.PuButton
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.PuSwitch
import com.phoneuse.ui.theme.ScreenBar
import com.phoneuse.ui.theme.SectionLabel
import com.phoneuse.ui.theme.TabTitle
import com.phoneuse.ui.theme.floating
import com.phoneuse.ui.theme.pu
import com.phoneuse.ui.theme.scrollFade
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Board Routines: a sentence box (drafted by the model in the builder, see [RoutineComposer]) and the routines with
 * their switches, last result and "지금 실행". No canned templates: every routine starts from the user's own words
 * (or the form). Tapping a routine opens the builder. [resumeTick] re-reads permissions when the user comes back
 * from settings.
 */
@Composable
fun RoutinesScreen(
    onBack: (() -> Unit)?,
    /**
     * Kept for the caller's signature: the sentence used to go to a new chat (make_routine). It is now drafted
     * in the builder with the model directly, so this is no longer called.
     */
    @Suppress("UNUSED_PARAMETER") onMakeFromSentence: (String) -> Boolean,
    onOpenConversation: (Long) -> Unit,
    resumeTick: Int,
    modifier: Modifier = Modifier,
) {
    val c = pu
    val context = LocalContext.current
    val system = remember(context) { RoutineSystem.get(context) }
    val scope = rememberCoroutineScope()
    val routines by system.store.routines.collectAsState()
    val placesOk = remember(context) { system.geofences.available() }
    var editing by remember { mutableStateOf<RoutineDraft?>(null) }
    // The sentence the builder drafts from as it opens; null for the + button and for editing.
    var request by remember { mutableStateOf<String?>(null) }
    var sentence by rememberSaveable { mutableStateOf("") }
    // After a permission is allowed, register geofences again instead of starting an agent run.
    val onCardAction = rememberCardActionRunner { system.changed() }
    val placesPaused by system.store.paused.collectAsState()
    // Back from Settings (a permission or location turned on there): register geofences if anything changed.
    LaunchedEffect(resumeTick) { system.changed() }

    editing?.let { draft ->
        BackHandler { editing = null }
        RoutineBuilderScreen(
            initial = draft,
            placesSupported = placesOk,
            onClose = { editing = null },
            onSaved = { editing = null },
            modifier = modifier,
            request = request,
        )
        return
    }

    Column(
        modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom)),
    ) {
        if (onBack != null) ScreenBar(tr("Routines", "루틴"), onBack) else TabTitle(tr("Routines", "루틴"))
        LazyColumn(
            Modifier.fillMaxSize().scrollFade(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "input") {
                Column {
                    SentenceBox(sentence, { sentence = it }) {
                        val text = sentence.trim()
                        if (text.isNotEmpty()) {
                            request = text
                            editing = RoutineDraft()
                            sentence = ""
                        }
                    }
                    // The form, without AI: what the old + button opened.
                    Text(
                        tr("Make it yourself", "직접 만들기"),
                        Modifier
                            .padding(start = 8.dp, top = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { request = null; editing = RoutineDraft() }
                            .heightIn(min = 36.dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.textSub,
                    )
                }
            }
            system.store.brokenAside?.let { aside ->
                item(key = "broken") {
                    Text(system.brokenText(aside), Modifier.padding(horizontal = 8.dp, vertical = 8.dp), fontSize = 15.sp, lineHeight = 22.sp, color = c.textSub)
                }
            }
            if (routines.isEmpty()) {
                // A few ideas to start from: a tap fills the box above, it does not send.
                item(key = "examples") {
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (example in ROUTINE_EXAMPLES) {
                            val text = tr(example.first, example.second)
                            Text(
                                text,
                                Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(c.surface)
                                    .clickable(role = Role.Button) { sentence = text }
                                    .heightIn(min = 36.dp)
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                fontSize = 14.sp, lineHeight = 19.sp, color = c.text,
                            )
                        }
                    }
                }
                item(key = "empty") {
                    Text(
                        tr(
                            "No routines yet. Describe one above in your own words and AI drafts it for you to check and adjust.",
                            "아직 루틴이 없어요. 위에 원하는 걸 말로 적으면 AI가 초안을 만들고, 확인하고 다듬을 수 있어요.",
                        ),
                        Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        fontSize = 15.sp, lineHeight = 22.sp,
                        color = c.textSub,
                    )
                }
            }
            items(routines, key = { "r${it.id}" }) { r ->
                // Re-read with resumeTick: the user may have just granted a permission in settings.
                val missing = remember(r, resumeTick) { if (r.enabled) system.missingPermission(r) else null }
                // A routine that cannot fire even so (accessibility service off, location off) says why.
                val warning = remember(r, resumeTick, placesPaused) { if (r.enabled) system.warning(r) else null }
                RoutineRow(
                    r,
                    placesOk = placesOk,
                    onToggle = { on ->
                        scope.launch {
                            if (!system.edit { update(r.id) { it.copy(enabled = on) } }) Toast.makeText(context, tr("Couldn't save", "저장하지 못했어요"), Toast.LENGTH_SHORT).show()
                        }
                    },
                    onOpen = { request = null; editing = RoutineDraft.from(r) },
                    onRunNow = {
                        system.runNow(r.id)
                        Toast.makeText(context, tr("Running it", "실행할게요"), Toast.LENGTH_SHORT).show()
                    },
                    onOpenConversation = r.conversationId?.let { id -> { onOpenConversation(id) } },
                )
                if (warning != null && (r.trigger !is Trigger.Place || placesOk)) {
                    Text(warning, Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp), fontSize = 13.5.sp, lineHeight = 19.sp, color = c.textSub)
                }
                if (missing != null && (r.trigger !is Trigger.Place || placesOk)) {
                    Column(Modifier.padding(top = 6.dp)) {
                        PermissionCardView(missing, onCardAction)
                        if (missing.label == RoutinePermissions.ALWAYS_LABEL) {
                            Text(RoutinePermissions.ALWAYS_HINT, Modifier.padding(4.dp), fontSize = 13.5.sp, lineHeight = 19.sp, color = c.textSub)
                        }
                    }
                }
            }
        }
    }
}

/** Ideas shown while there are no routines (English, Korean). */
private val ROUTINE_EXAMPLES = listOf(
    "Silence my phone when I get to work" to "회사 도착하면 무음",
    "Every night at 11, tell me tomorrow's schedule" to "매일 밤 11시에 내일 일정 알려줘",
    "Sort out delivery texts when they arrive" to "택배 문자 오면 정리해줘",
)

@Composable
private fun SentenceBox(value: String, onChange: (String) -> Unit, onMake: () -> Unit) {
    val c = pu
    val shape = RoundedCornerShape(30.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .floating(shape)
            .clip(shape)
            .background(c.surface)
            .padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).padding(end = 8.dp), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(tr("Describe a routine, e.g. silence my phone at work", "원하는 루틴을 말해 보세요 (예: 회사 도착하면 무음)"), fontSize = 16.sp, lineHeight = 22.sp, color = c.textSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            androidx.compose.foundation.text.BasicTextField(
                value,
                onChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = com.phoneuse.ui.theme.PuSans, fontSize = 16.sp, color = c.text),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            )
        }
        PuButton(tr("Draft", "만들기"), onMake, height = 44.dp, fontSize = 14, enabled = value.isNotBlank(), icon = PuIcons.Spark)
    }
}

private fun Trigger.icon(): ImageVector = when (this) {
    is Trigger.Time -> PuIcons.Clock
    is Trigger.Place -> PuIcons.Pin
    is Trigger.Notification -> PuIcons.Bell
    is Trigger.Device -> PuIcons.Plug
    is Trigger.BeforeEvent -> PuIcons.Calendar
}

@Composable
private fun RoutineRow(
    r: Routine,
    placesOk: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onRunNow: () -> Unit,
    onOpenConversation: (() -> Unit)?,
) {
    val c = pu
    val context = LocalContext.current
    val unsupported = r.trigger is Trigger.Place && !placesOk
    val active = r.enabled && !unsupported
    Column(
        Modifier
            .fillMaxWidth()
            .clip(GroupShape)
            .background(c.surface)
            .clickable(role = Role.Button, onClickLabel = tr("Edit routine", "루틴 고치기"), onClick = onOpen)
            .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(r.trigger.icon(), if (active) c.accentText else c.textSub, if (active) c.accentSoft else c.chip, size = 44.dp)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(r.title, fontSize = 17.sp, lineHeight = 23.sp, letterSpacing = (-0.2).sp, fontWeight = FontWeight.SemiBold, color = c.text)
                WhenLine(r.trigger, context)
            }
            PuSwitch(
                active,
                onToggle,
                tr("${r.title} routine ${if (r.enabled) "on" else "off"}", "${r.title} 루틴 ${if (r.enabled) "켜짐" else "꺼짐"}"),
                enabled = !unsupported,
            )
        }
        val tags = RoutineText.steps(r.action) { appLabel(context, it) }.map { it.text } + RoutineText.conditionChips(r.conditions)
        if (tags.isNotEmpty()) Box(Modifier.padding(top = 14.dp)) { ActTags(tags) }
        if (unsupported) {
            Text(tr("Not available on this device · place routines need Google Play services", "이 기기에서 못 씀 · 장소 루틴은 Google Play 서비스가 필요해요"), Modifier.padding(top = 10.dp), fontSize = 14.sp, lineHeight = 20.sp, color = c.danger)
        }
        val last = r.lastRunAt
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                last?.let { tr("Last run ${whenRan(it)}", "마지막 실행 ${whenRan(it)}") + (r.lastResult?.let { res -> " · $res" } ?: "") } ?: tr("Hasn't run yet", "아직 실행 안 됨"),
                Modifier.weight(1f).padding(vertical = 6.dp),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = c.textSub,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (onOpenConversation != null) RowAction(tr("Chat", "대화"), onOpenConversation)
            RowAction(tr("Run now", "지금 실행"), onRunNow)
        }
    }
}

/** A text button at the end of a card's last line. */
@Composable
private fun RowAction(text: String, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = pu.accentText) }
}

@Composable
private fun WhenLine(t: Trigger, context: Context) {
    val c = pu
    if (t is Trigger.Time) {
        Row {
            Text(RoutineText.clock(t.hour, t.minute), fontSize = 14.sp, lineHeight = 20.sp, color = c.textSub, style = MonoStyle)
            Text(" · ${RoutineText.days(t.days)}", fontSize = 14.sp, lineHeight = 20.sp, color = c.textSub)
        }
    } else {
        Text(RoutineText.whenText(t) { appLabel(context, it) }, fontSize = 14.sp, lineHeight = 20.sp, color = c.textSub)
    }
}

/** "오늘 08:00", "11월 2일 08:00". */
private fun whenRan(at: Long): String {
    val zone = ZoneId.systemDefault()
    val t = Instant.ofEpochMilli(at).atZone(zone)
    val today = Instant.now().atZone(zone).toLocalDate()
    val clock = RoutineText.clock(t.hour, t.minute)
    return when (t.toLocalDate()) {
        today -> tr("Today $clock", "오늘 $clock")
        today.minusDays(1) -> tr("Yesterday $clock", "어제 $clock")
        else -> tr("${t.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} ${t.dayOfMonth} $clock", "${t.monthValue}월 ${t.dayOfMonth}일 $clock")
    }
}

/** The app's name for [pkg], or null when it is not installed. */
internal fun appLabel(context: Context, pkg: String): String? = try {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
} catch (e: Exception) {
    null
}

/** Launchable apps as (label, package), by label. */
internal fun launchableApps(context: Context): List<Pair<String, String>> {
    val pm = context.packageManager
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(main, 0)
        .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
        .filter { it.second != context.packageName }
        .distinctBy { it.second }
        .sortedBy { it.first }
}
