package com.phoneuse.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.app.ModelProviders
import com.phoneuse.app.SettingsStore
import com.phoneuse.i18n.tr
import com.phoneuse.ui.settings.AccountInfo
import com.phoneuse.ui.settings.ConnectFlow
import com.phoneuse.ui.settings.ModelOptionList
import com.phoneuse.ui.settings.ProviderHeader
import com.phoneuse.ui.settings.SheetChrome
import com.phoneuse.ui.settings.rememberProviderMenus
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.PuSwitch
import com.phoneuse.ui.theme.SheetGrip
import com.phoneuse.ui.theme.SheetShape
import com.phoneuse.ui.theme.pu
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** The name of fast mode, wherever it is offered. */
val FAST_MODE_LABEL get() = tr("Fast mode", "빠른 모드")

/**
 * The model sheet, opened from the model name at the top of the chat: every connected AI with its models, the one in
 * use checked. One tap switches AI and model together and closes the sheet. Below them: fast mode where the AI in use
 * has it (OpenAI's priority tier), and "AI 연결하기". With nothing connected the sheet is the connect flow itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSheet(
    settings: SettingsStore,
    http: OkHttpClient,
    account: AccountInfo,
    fast: Boolean,
    onAccountChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = pu.surface,
        scrimColor = pu.scrim,
        dragHandle = { SheetGrip() },
    ) {
        ModelSheetContent(settings, http, account, fast, onAccountChanged, onDismiss)
    }
}

@Composable
private fun ModelSheetContent(
    settings: SettingsStore,
    http: OkHttpClient,
    account: AccountInfo,
    fast: Boolean,
    onAccountChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = pu
    val scope = rememberCoroutineScope()
    var version by remember { mutableIntStateOf(0) }
    val menus by rememberProviderMenus(settings, http, account, version)
    // Once in the flow it stays there until it ends, though its first connection fills the list behind it.
    var connecting by rememberSaveable { mutableStateOf(false) }
    val list = menus
    LaunchedEffect(list?.isEmpty()) { if (list?.isEmpty() == true) connecting = true }

    when {
        list == null -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { com.phoneuse.ui.settings.Spinner() }
        connecting || list.isEmpty() -> ConnectFlow(
            settings, http, account, onAccountChanged = { version++; onAccountChanged() },
            onClose = if (list.isEmpty()) null else ({ connecting = false }),
            onDone = { connecting = false; onDismiss() },
            chrome = { title, back, body -> SheetChrome(title, back, body) },
        )
        else -> SheetChrome(tr("Model", "모델"), null) {
            for (menu in list) {
                ProviderHeader(menu)
                ModelOptionList(
                    menu.options,
                    onPick = { o ->
                        scope.launch {
                            settings.useModel(menu.mode, o.model)
                            onAccountChanged()
                            onDismiss()
                        }
                    },
                    onCustom = { id ->
                        scope.launch {
                            settings.useModel(menu.mode, id)
                            onAccountChanged()
                            onDismiss()
                        }
                    },
                    loading = menu.loading,
                    error = menu.error,
                )
            }
            Box(Modifier.padding(horizontal = 4.dp, vertical = 10.dp).fillMaxWidth().height(1.dp).background(c.lineSoft))
            // OpenAI's priority tier is the only fast mode there is; other AIs get no switch.
            if (ModelProviders.supportsFast(account.mode)) Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(PuIcons.Bolt, null, tint = c.accentText, modifier = Modifier.size(18.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(FAST_MODE_LABEL, fontSize = 15.sp, lineHeight = 20.sp, color = c.text)
                    Text(tr("About 1.5x faster, uses your plan or credits faster", "약 1.5배 빠르게, 요금제나 크레딧을 더 빨리 써요"), fontSize = 12.sp, lineHeight = 16.sp, color = c.textSub)
                }
                PuSwitch(fast, { v -> scope.launch { settings.setFastMode(v) } }, FAST_MODE_LABEL, width = 44.dp, height = 26.dp)
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { connecting = true }
                    .heightIn(min = 48.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(c.segmentBg), contentAlignment = Alignment.Center) {
                    Icon(PuIcons.Plus, null, tint = c.text, modifier = Modifier.size(15.dp))
                }
                Spacer(Modifier.size(12.dp))
                Text(tr("Connect an AI", "AI 연결하기"), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = c.text)
            }
        }
    }
}
