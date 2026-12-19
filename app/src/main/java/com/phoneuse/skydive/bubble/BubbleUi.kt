package com.phoneuse.skydive.bubble

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.i18n.tr
import com.phoneuse.overlay.DockCard
import com.phoneuse.overlay.OverlayUserGate
import com.phoneuse.skydive.overlay.Reading
import com.phoneuse.ui.theme.ButtonKind
import com.phoneuse.ui.theme.ButtonPair
import com.phoneuse.ui.theme.IconBtn
import com.phoneuse.ui.theme.PuButton
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.PuSans
import com.phoneuse.ui.theme.SendCircle
import com.phoneuse.ui.theme.pu

/** The corner of the screen the orb is in, so everything opens away from it. */
internal data class OrbSide(val right: Boolean, val bottom: Boolean)

/** What the user can do in the bubble. */
internal class BubbleInput(
    val draft: TextFieldValue,
    val onDraft: (TextFieldValue) -> Unit,
    val onSend: (String) -> Unit,
    val onFocus: (Boolean) -> Unit,
    val onVoice: () -> Unit,
    val onStop: () -> Unit,
    val onOpen: () -> Unit,
    val onShowChat: () -> Unit,
    val onSettings: () -> Unit,
    val onClose: () -> Unit,
    val onAnswer: (String) -> Unit,
)

/** What opens at the orb: a question to answer, the panel, or what Skydive just said. */
@Composable
internal fun BubbleCard(state: BubbleState, confirm: DockCard.Confirm?, side: OrbSide, maxWidth: Dp, maxHeight: Dp, input: BubbleInput, orb: @Composable (Dp) -> Unit) {
    val text = LocalLayoutDirection.current
    // Mirrored at the right edge; what is inside the cards keeps the language's own direction.
    CompositionLocalProvider(LocalLayoutDirection provides if (side.right) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(Modifier.padding(ROOM)) {
            val beside = maxWidth - BESIDE - ROOM * 2
            val peeked = state.peeked
            when {
                confirm != null -> FromOrb("confirm ${confirm.id}", side) { ConfirmCard(confirm, text, minOf(beside, 300.dp), side, input.onAnswer) }
                state.open -> FromOrb("panel", side) { Panel(state, text, minOf(maxWidth - ROOM * 2, 348.dp), maxHeight, input, orb) }
                peeked != null -> FromOrb("said ${peeked.id}", side) { Speech(peeked, text, minOf(beside, 272.dp), side, input.onOpen) }
            }
        }
    }
}

/** Grows out of the orb. Only drawing changes: the window has its final size at once. */
@Composable
private fun FromOrb(what: String, side: OrbSide, content: @Composable () -> Unit) {
    val seen = remember(what) { MutableTransitionState(false).apply { targetState = true } }
    key(what) { AnimatedVisibility(
        seen,
        enter = fadeIn(spring(stiffness = 500f)) + scaleIn(spring(dampingRatio = 0.75f, stiffness = 420f), 0.82f, TransformOrigin(if (side.right) 1f else 0f, if (side.bottom) 0.88f else 0.12f)),
    ) { content() } }
}

/** Plainly rounded, with the corner at the orb drawn in: it is the orb that speaks. */
private fun speechShape(side: OrbSide): Shape = androidx.compose.foundation.shape.AbsoluteRoundedCornerShape(
    topLeft = if (!side.right && !side.bottom) 4.dp else 16.dp,
    topRight = if (side.right && !side.bottom) 4.dp else 16.dp,
    bottomRight = if (side.right && side.bottom) 4.dp else 16.dp,
    bottomLeft = if (!side.right && side.bottom) 4.dp else 16.dp,
)

/**
 * A card over someone else's app: a hairline and a short, faint shadow. The soft glow of the app's own cards
 * looked like a template here.
 */
@Composable
private fun Modifier.flat(shape: Shape): Modifier =
    if (pu.dark) {
        border(1.dp, pu.line, shape)
    } else {
        dropShadow(shape, Shadow(radius = 6.dp, color = Color(0xFF0B0C0F).copy(alpha = 0.10f), offset = DpOffset(0.dp, 2.dp))).border(1.dp, pu.line, shape)
    }

@Composable
private fun Speech(line: TalkLine, direction: LayoutDirection, width: Dp, side: OrbSide, onOpen: () -> Unit) {
    val c = pu
    val shape = speechShape(side)
    val notice = line.from == TalkLine.From.NOTICE
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Row(
            Modifier
                .padding(vertical = 4.dp)
                .widthIn(max = width)
                .flat(shape)
                .clip(shape)
                .background(c.surface)
                .clickable(role = Role.Button, onClickLabel = tr("Open Skydive", "Skydive 열기"), onClick = onOpen)
                .heightIn(min = 48.dp, max = 260.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (notice) {
                Icon(PuIcons.Info, null, tint = c.danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(line.text, style = Reading, color = c.text, maxLines = 9, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Skydive's own question before it goes on. */
@Composable
private fun ConfirmCard(card: DockCard.Confirm, direction: LayoutDirection, width: Dp, side: OrbSide, onAnswer: (String) -> Unit) {
    val c = pu
    val shape = speechShape(side)
    val lines = card.summary.split('\n', limit = 2)
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Column(
            Modifier.padding(vertical = 4.dp).width(width).flat(shape).clip(shape).background(c.surface).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(lines.first(), Modifier.semantics { heading() }, style = Reading.copy(fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold), color = c.text)
                lines.getOrNull(1)?.let { Text(it, style = Reading.copy(fontSize = 14.sp, lineHeight = 20.sp), color = c.textSub) }
            }
            ButtonPair {
                PuButton(tr("Cancel", "취소"), { onAnswer(OverlayUserGate.CONFIRM_NO) }, Modifier.weight(1f), ButtonKind.OUTLINE, height = 44.dp)
                PuButton(tr("Go ahead", "진행"), { onAnswer(OverlayUserGate.CONFIRM_YES) }, Modifier.weight(1f), height = 44.dp)
            }
        }
    }
}

@Composable
private fun Panel(state: BubbleState, direction: LayoutDirection, width: Dp, maxHeight: Dp, input: BubbleInput, orb: @Composable (Dp) -> Unit) {
    val c = pu
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.width(width).flat(shape).clip(shape).background(c.surface).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            orb(52.dp)
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("Skydive", Modifier.semantics { heading() }, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    if (state.running) {
                        Text(state.status, fontSize = 13.sp, lineHeight = 18.sp, color = c.textSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (state.running) {
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = input.onStop).heightIn(min = 44.dp).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(tr("Stop", "중단"), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = c.danger) }
            }
            IconBtn(PuIcons.Close, tr("Close Skydive", "Skydive 닫기"), input.onClose, tint = c.textSub, iconSize = 20.dp)
        }
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            if (state.talk.isNotEmpty()) Talk(state.talk, (maxHeight - AROUND_TALK).coerceIn(72.dp, 264.dp))
            Composer(state.voice, input)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Link(tr("Chat history", "대화 기록"), input.onShowChat)
                Link(tr("Settings", "설정"), input.onSettings)
            }
        }
    }
}

/** What has been said, newest at the bottom. */
@Composable
private fun Talk(talk: List<TalkLine>, maxHeight: Dp) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = talk.lastIndex)
    LaunchedEffect(talk.last()) { list.animateScrollToItem(talk.lastIndex) }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = maxHeight), list, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(talk, key = { it.id }) { line ->
            val c = pu
            when (line.from) {
                TalkLine.From.USER -> Box(Modifier.fillMaxWidth().padding(start = 44.dp), contentAlignment = Alignment.CenterEnd) {
                    Text(line.text, Modifier.clip(UserShape).background(c.sunken).padding(horizontal = 14.dp, vertical = 9.dp), style = Reading, color = c.text)
                }
                // Skydive's own words need no box: a transcript, not a row of chat bubbles.
                TalkLine.From.SKYDIVE ->
                    Text(line.text, Modifier.padding(start = 6.dp, end = 28.dp, top = 4.dp, bottom = 4.dp), style = Reading, color = c.text)
                TalkLine.From.NOTICE -> Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Icon(PuIcons.Info, null, tint = c.danger, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                    Text(line.text, Modifier.padding(start = 8.dp), fontSize = 14.sp, lineHeight = 20.sp, color = c.textSub)
                }
            }
        }
    }
}

@Composable
private fun Composer(voice: Boolean, input: BubbleInput) {
    val c = pu
    val hint = if (voice) tr("Listening", "듣는 중") else tr("Message", "메시지")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.sunken).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp)) {
            if (input.draft.text.isEmpty()) Text(hint, fontSize = 16.sp, lineHeight = 22.sp, color = c.textSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                input.draft, input.onDraft,
                Modifier.fillMaxWidth().onFocusChanged { input.onFocus(it.isFocused) }.semantics { contentDescription = hint },
                textStyle = TextStyle(fontFamily = PuSans, fontSize = 16.sp, lineHeight = 22.sp, color = c.text),
                cursorBrush = SolidColor(c.accent), maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { input.onSend(input.draft.text) }),
            )
        }
        // One place for the main thing: talk while the field is empty, send once there are words.
        if (input.draft.text.isBlank()) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (voice) c.accent else Color.Transparent)
                    .clickable(role = Role.Button, onClick = input.onVoice)
                    .semantics { contentDescription = if (voice) tr("Stop listening", "듣기 끝내기") else tr("Talk", "말하기") },
                contentAlignment = Alignment.Center,
            ) {
                if (voice) {
                    Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(c.onAccent))
                } else {
                    Icon(PuIcons.Mic, null, tint = c.textSub, modifier = Modifier.size(22.dp))
                }
            }
        } else {
            SendCircle({ input.onSend(input.draft.text) }, enabled = true)
        }
    }
}

@Composable
private fun Link(label: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 44.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 13.sp, lineHeight = 18.sp, color = pu.textSub)
    }
}

private val UserShape = RoundedCornerShape(14.dp)

internal val ORB = 60.dp

/** The panel without the conversation: header, field, links and the space around them. */
private val AROUND_TALK = 210.dp

/** How far from the edge a card beside the orb starts. */
internal val BESIDE = ORB + 8.dp

/** Room for the shadows inside the window. */
internal val ROOM = 12.dp
