package com.phoneuse.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.app.AuthMode
import com.phoneuse.app.ModelProviders
import com.phoneuse.app.ReasoningEffort
import com.phoneuse.app.SettingsStore
import com.phoneuse.i18n.tr
import com.phoneuse.ui.chat.EFFORT_OPTIONS
import com.phoneuse.ui.chat.FAST_MODE_LABEL
import com.phoneuse.ui.chat.REASONING_EFFORT_LABEL
import com.phoneuse.ui.chat.modelDisplayName
import com.phoneuse.ui.theme.BodyText
import com.phoneuse.ui.theme.PuDialog
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.pu
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** The small round mark of a provider: its first letter. */
@Composable
internal fun ProviderMark(mode: AuthMode, on: Boolean) {
    val c = pu
    Box(
        Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(if (on) c.primary else c.surface),
        contentAlignment = Alignment.Center,
    ) {
        val letter = when (mode) {
            AuthMode.COMPATIBLE -> "+"
            AuthMode.API_KEY -> "AI"
            else -> providerName(mode).take(1)
        }
        Text(letter, fontSize = if (letter.length > 1) 11.sp else 14.sp, fontWeight = FontWeight.Bold, color = if (on) c.onPrimary else c.text)
    }
}

/**
 * "AI 모델": the AI in use and its model, every connected provider (make it the default, open it to manage), the
 * ones not connected yet with one line each, and the options of the chosen model.
 */
@Composable
internal fun ModelsPage(
    settings: SettingsStore,
    account: AccountInfo,
    model: String,
    fast: Boolean,
    effort: ReasoningEffort,
    webSearch: Boolean,
    onOpenModelSheet: () -> Unit,
    onOpenProvider: (AuthMode) -> Unit,
    onAccountChanged: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pu
    val scope = rememberCoroutineScope()
    val providers by produceState(emptyList<ProviderState>(), account, model) { value = runCatching { loadProviders(settings) }.getOrDefault(value) }
    val modelAuto by settings.modelAuto.collectAsState(true)
    val helper by settings.helperModel.collectAsState(true)
    val routineLight by settings.routineLightModel.collectAsState(false)
    var effortDialog by remember { mutableStateOf(false) }

    SettingsPage(tr("AI models", "AI 모델"), onBack, modifier) {
        // The AI every task uses now.
        Section(tr("Default AI", "기본 AI"))
        Group {
            SettingRow(null, providerName(account.mode), anchor = "model.default", leading = { ProviderMark(account.mode, true) }, sub = if (account.ready) tr("Ready", "사용 가능") + " · " + account.summary else account.summary, subLines = 2,
                onClick = { onOpenProvider(account.mode) }) { ValueText(null) }
            val modelValue = when {
                model.isBlank() -> tr("Choose", "골라 주세요")
                modelAuto && account.mode != AuthMode.COMPATIBLE -> tr("Auto · ", "자동 · ") + modelDisplayName(model)
                else -> modelDisplayName(model)
            }
            NavRow(PuIcons.Cube, tr("Model", "모델"), modelValue, onClick = onOpenModelSheet)
        }

        val connected = providers.filter { it.connected }
        if (connected.isNotEmpty()) {
            Section(tr("Connected", "연결됨"))
            Group {
                connected.forEachIndexed { i, p ->
                    RowDivider(i == 0)
                    ProviderRow(p, active = p.mode == account.mode, onOpen = { onOpenProvider(p.mode) }, onMakeDefault = {
                        scope.launch {
                            settings.setAuthMode(p.mode)
                            onAccountChanged()
                        }
                    })
                }
            }
        }

        val rest = providers.filterNot { it.connected }
        if (rest.isNotEmpty()) {
            Section(tr("Add an AI", "AI 추가"))
            Group {
                rest.forEachIndexed { i, p ->
                    RowDivider(i == 0)
                    SettingRow(null, providerName(p.mode), leading = { ProviderMark(p.mode, false) }, sub = providerBlurb(p.mode), subLines = 2, anchor = if (i == 0) "model.add" else null, onClick = { onOpenProvider(p.mode) }) {
                        ChipButton(tr("Connect", "연결"), { onOpenProvider(p.mode) })
                    }
                }
            }
            Note(tr("Connect as many as you like; tasks use the default one. Keys are stored encrypted on this phone.", "여러 개를 연결해 두고 기본 AI만 바꿔 쓸 수 있어요. 키는 기기 안에 암호화해서 저장해요."))
        }

        Section(tr("Model options", "모델 옵션"))
        Group {
            var first = true
            if (ModelProviders.supportsFast(account.mode)) {
                SwitchRow(PuIcons.Bolt, FAST_MODE_LABEL, tr("Faster answers, uses your plan or credits faster", "답이 빨라지고 요금제나 크레딧을 더 빨리 써요"), fast, first = true, anchor = "model.fast") { v -> scope.launch { settings.setFastMode(v) } }
                first = false
            }
            NavRow(PuIcons.Spark, REASONING_EFFORT_LABEL, EFFORT_OPTIONS.first { it.first == effort }.second, onClick = { effortDialog = true }, first = first, anchor = "model.effort")
            if (ModelProviders.supportsWebSearch(account.mode)) {
                SwitchRow(PuIcons.Globe, tr("Web search", "웹 검색"), tr("Looks things up on the web when needed and shows sources", "필요하면 웹에서 찾아보고 출처를 보여줘요"), webSearch, anchor = "model.web") { v -> scope.launch { settings.setWebSearch(v) } }
            }
            if (ModelProviders.lightModel(account.mode) != null) {
                SwitchRow(PuIcons.Route, tr("Fast helper", "빠른 도우미"), tr("Hands simple phone work like scrolling to a lighter model; the main model still decides", "스크롤 같은 단순 조작은 가벼운 모델에 맡겨요. 판단은 기본 모델이 해요"), helper, anchor = "model.helper") { v -> scope.launch { settings.setHelperModel(v) } }
                SwitchRow(PuIcons.Clock, tr("Routines use the light model", "루틴은 가벼운 모델로"), tr("Cheaper and quicker for scheduled routines", "예약된 루틴을 더 싸고 빠르게 돌려요"), routineLight, anchor = "model.routineLight") { v -> scope.launch { settings.setRoutineLightModel(v) } }
            }
        }
        Note(tr("The model always sees the whole screen, screenshots included, so it can act reliably.", "정확하게 조작하도록 모델은 항상 화면 전체(스크린샷 포함)를 봐요."))
    }

    if (effortDialog) {
        ChoiceDialog(REASONING_EFFORT_LABEL, EFFORT_OPTIONS, effort, { effortDialog = false },
            note = tr("Higher thinks longer before acting: better on hard tasks, slower and uses more.", "높을수록 더 오래 생각해요. 어려운 일엔 낫지만 느리고 더 많이 써요."),
        ) { v -> scope.launch { settings.setReasoningEffort(v) } }
    }
}

@Composable
private fun ProviderRow(p: ProviderState, active: Boolean, onOpen: () -> Unit, onMakeDefault: () -> Unit) {
    val c = pu
    run {
        SettingRow(
            null, providerName(p.mode), leading = { ProviderMark(p.mode, active) },
            sub = listOf(p.detail, if (p.model.isBlank()) tr("No model chosen", "모델 미선택") else modelDisplayName(p.model)).filter { it.isNotBlank() }.joinToString(" · ") +
                if (p.needsPlanConsent) tr(" · plan use not allowed", " · 요금제 사용 미허용") else "",
            subLines = 1,
            onClick = onOpen,
        ) {
            if (active) Tag(tr("Default", "기본"), c.onPrimary, c.primary) else ChipButton(tr("Use", "기본으로"), onMakeDefault)
            Spacer(Modifier.width(2.dp))
            ValueText(null)
        }
    }
}

/**
 * One provider: how it connects, and once connected its account or key, model, "use as default" and disconnect.
 * Connecting checks the key with the provider's own model list before saving it.
 */
@Composable
internal fun ProviderPage(
    mode: AuthMode,
    settings: SettingsStore,
    http: OkHttpClient,
    account: AccountInfo,
    onOpenModelSheet: () -> Unit,
    onAccountChanged: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pu
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableStateOf(0) }
    val state by produceState<ProviderState?>(null, account, tick) {
        value = runCatching { loadProviders(settings).first { it.mode == mode } }.getOrNull()
    }
    val refresh = {
        tick++
        onAccountChanged()
    }
    var confirmRemove by remember { mutableStateOf(false) }
    var modelDialog by remember { mutableStateOf(false) }
    var replacing by remember { mutableStateOf(false) }
    val active = account.mode == mode
    // A newly connected provider becomes the default when the current one can't run a task.
    val connectedNow: () -> Unit = {
        scope.launch {
            if (!account.ready || account.mode == mode) settings.setAuthMode(mode)
            replacing = false
            refresh()
        }
    }

    SettingsPage(providerName(mode), onBack, modifier) {
        Note(providerBlurb(mode), Modifier.padding(top = 4.dp))
        val s = state
        if (s == null) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(20.dp), color = c.text, strokeWidth = 2.dp) }
            return@SettingsPage
        }
        if (s.connected) {
            Section(tr("Status", "상태"))
            Group {
                SettingRow(PuIcons.Check, if (active) tr("Connected · default", "연결됨 · 기본") else tr("Connected", "연결됨"), sub = s.detail.ifBlank { null }) {
                    if (active) Tag(tr("Default", "기본"), c.onPrimary, c.primary)
                    else ChipButton(tr("Use as default", "기본으로 사용"), {
                        scope.launch {
                            settings.setAuthMode(mode)
                            refresh()
                        }
                    }, kind = ChipKind.PRIMARY)
                }
                val value = when {
                    s.model.isBlank() -> tr("Choose", "골라 주세요")
                    s.auto && mode != AuthMode.COMPATIBLE -> tr("Auto · ", "자동 · ") + modelDisplayName(s.model)
                    else -> modelDisplayName(s.model)
                }
                NavRow(PuIcons.Cube, tr("Model", "모델"), value, onClick = { if (active) onOpenModelSheet() else modelDialog = true })
            }
        }

        when (mode) {
            AuthMode.CHATGPT -> {
                Section(tr("Account", "계정"))
                Card { ChatGptSignInSection(settings, http, account, onChanged = { refresh() }, onSignedIn = connectedNow) }
            }
            AuthMode.COMPATIBLE -> {
                Section(if (s.connected) tr("Server", "서버") else tr("Connect", "연결하기"))
                Card { CompatibleServerFields(settings, http, account, onSaved = connectedNow) }
            }
            else -> {
                if (!s.connected || replacing) {
                    Section(if (s.connected) tr("Replace key", "키 바꾸기") else tr("Connect", "연결하기"))
                    Card { ApiKeyForm(mode, settings, http, onSaved = connectedNow) }
                } else {
                    Group(Modifier.padding(top = 10.dp)) {
                        NavRow(PuIcons.Lock, tr("Replace key", "키 바꾸기"), s.detail, onClick = { replacing = true }, first = true)
                    }
                }
            }
        }

        if (s.connected) {
            Spacer(Modifier.size(14.dp))
            Group {
                SettingRow(PuIcons.Trash, if (mode == AuthMode.CHATGPT) tr("Sign out and remove", "로그아웃하고 삭제") else tr("Disconnect and delete key", "연결 해제하고 키 삭제"), color = c.danger, onClick = { confirmRemove = true })
            }
            if (mode == AuthMode.GEMINI) Note(tr("Gemini Live uses this key too.", "Gemini Live도 이 키를 써요."))
        }
    }

    if (confirmRemove) {
        val s = state
        PuDialog(
            tr("Disconnect ${providerName(mode)}?", "${providerName(mode)} 연결을 해제할까요?"),
            { confirmRemove = false },
            tr("Disconnect", "해제"),
            {
                confirmRemove = false
                if (s != null) scope.launch {
                    val ok = removeCredential(settings, http, credentialOf(s))
                    refresh()
                    if (!ok) Toast.makeText(context, tr("Removed on this phone, but the provider didn't confirm. You can also end the session on its website.", "이 폰에서는 지웠지만 제공자가 확인해 주지 않았어요. 웹사이트에서도 세션을 끝낼 수 있어요."), Toast.LENGTH_LONG).show()
                }
            },
            danger = true,
        ) {
            BodyText(
                if (active) tr("This is the default AI: tasks can't run until you pick another one. The sign-in or key is deleted from this phone.", "지금 기본 AI라서 다른 AI를 고를 때까지 작업을 할 수 없어요. 로그인이나 키는 이 폰에서 지워져요.")
                else tr("The sign-in or key is deleted from this phone.", "로그인이나 키는 이 폰에서 지워져요."),
            )
        }
    }
    if (modelDialog) {
        ProviderModelDialog(mode, settings, http, onDismiss = { modelDialog = false; tick++ })
    }
}

/**
 * The model of a provider that is not the default: "자동" (where the provider has one), its presets, then what
 * its own model list returns for the saved key.
 */
@Composable
private fun ProviderModelDialog(mode: AuthMode, settings: SettingsStore, http: OkHttpClient, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val current by settings.modelFor(mode).collectAsState("")
    val auto by settings.modelAutoFor(mode).collectAsState(true)
    val listed by produceState<List<String>?>(null) {
        value = runCatching {
            when (mode) {
                AuthMode.CHATGPT -> emptyList()
                AuthMode.COMPATIBLE -> {
                    val (url, key) = settings.compatibleCredentials()
                    ModelProviders.listModels(mode, key, http, url)
                }
                else -> ModelProviders.listModels(mode, settings.providerKey(mode).first(), http)
            }
        }.getOrDefault(emptyList())
    }
    val autoKey = "\u0000auto"
    val options = buildList {
        if (mode != AuthMode.COMPATIBLE) add(autoKey to tr("Auto (newest supported)", "자동 (지원되는 최신)"))
        (ModelProviders.presets(mode) + listed.orEmpty()).distinct().forEach { add(it to modelDisplayName(it)) }
    }
    ChoiceDialog(
        tr("Model for ${providerName(mode)}", "${providerName(mode)} 모델"), options, if (auto && mode != AuthMode.COMPATIBLE) autoKey else current, onDismiss,
        note = if (listed == null) tr("Loading the provider's models…", "모델 목록을 불러오는 중…") else null,
    ) { v ->
        scope.launch { if (v == autoKey) settings.setModelAuto(mode) else settings.setModel(v, mode) }
    }
}

/** The key of a key provider: typed, checked against the provider's model list, then saved. */
@Composable
private fun ApiKeyForm(mode: AuthMode, settings: SettingsStore, http: OkHttpClient, onSaved: () -> Unit) {
    val c = pu
    val scope = rememberCoroutineScope()
    var key by remember(mode) { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var offerAnyway by remember { mutableStateOf(false) }
    val save: (Boolean) -> Unit = { check ->
        val entered = key.trim()
        error = null
        offerAnyway = false
        checking = true
        scope.launch {
            try {
                if (check) {
                    val listed = try {
                        ModelProviders.listModels(mode, entered, http)
                    } catch (e: com.phoneuse.model.ModelException) {
                        val rejected = e.status == 401 || e.status == 403
                        error = if (rejected) tr("The provider rejected this key. Check it and try again.", "제공자가 이 키를 거절했어요. 확인하고 다시 넣어 주세요.")
                        else tr("Couldn't check the key: ", "키를 확인하지 못했어요: ") + (e.message ?: "").take(120)
                        offerAnyway = !rejected
                        return@launch
                    } catch (e: java.io.IOException) {
                        error = tr("Couldn't reach the provider. Check the network.", "제공자에 연결하지 못했어요. 네트워크를 확인해 주세요.")
                        offerAnyway = true
                        return@launch
                    }
                    settings.rememberListedModels(mode, listed)
                }
                settings.setProviderKey(mode, entered)
                if (settings.providerKey(mode).first() != entered) {
                    error = tr("Could not verify the saved key", "저장한 키를 확인하지 못했어요")
                    return@launch
                }
                key = ""
                onSaved()
            } finally {
                checking = false
            }
        }
    }
    Text(providerName(mode) + tr(" API key", " API 키"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text)
    keyWhere(mode)?.let { Text(it, fontSize = 12.5.sp, lineHeight = 17.sp, color = c.textSub) }
    FieldBox(key, { key = it; error = null; offerAnyway = false }, ModelProviders.keyHint(mode), tr("API key", "API 키"), secret = true, enabled = !checking)
    error?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = c.danger) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChipButton(if (checking) tr("Checking…", "확인 중…") else tr("Check and connect", "확인하고 연결"), { save(true) }, kind = ChipKind.PRIMARY, enabled = key.isNotBlank() && !checking)
        if (offerAnyway) ChipButton(tr("Save anyway", "그래도 저장"), { save(false) }, enabled = !checking)
    }
}

/** The line about routines said wherever the ChatGPT plan is offered: they run on their own, with nobody tapping. */
internal fun backgroundUseNote(): String =
    tr("Routines can also run in the background and use your plan without you tapping anything.", "루틴은 백그라운드에서도 실행되어 직접 누르지 않아도 요금제를 사용할 수 있어요.")
