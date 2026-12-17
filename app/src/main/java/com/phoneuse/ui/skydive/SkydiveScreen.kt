package com.phoneuse.ui.skydive

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.app.AppGraph
import com.phoneuse.i18n.tr
import com.phoneuse.service.PhoneUseAccessibilityService
import com.phoneuse.skydive.SkydiveRuntime
import com.phoneuse.skydive.SkydiveService
import com.phoneuse.skydive.auth.SignInState
import com.phoneuse.ui.theme.ButtonKind
import com.phoneuse.ui.theme.IconBtn
import com.phoneuse.ui.theme.MonoStyle
import com.phoneuse.ui.theme.PuButton
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.pu

/** Live Skydive sessions (experiment): sign in, type or speak a request, read how the last session ended. */
@Composable
fun SkydiveScreen(goal: String, onGoal: (String) -> Unit, resumeTick: Int, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = pu
    val activity = LocalActivity.current ?: return
    val connected by PhoneUseAccessibilityService.connected.collectAsState()
    val account by SkydiveRuntime.account.label.collectAsState()
    val running by SkydiveRuntime.running.collectAsState()
    val agentRunning by AppGraph.runner.running.collectAsState()
    val progress by SkydiveRuntime.progress.collectAsState()
    val result by SkydiveRuntime.result.collectAsState()
    fun hasMicrophone() = activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    var microphone by remember { mutableStateOf(hasMicrophone()) }
    LaunchedEffect(resumeTick) { microphone = hasMicrophone() }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { microphone = hasMicrophone() }

    Column(
        modifier.fillMaxSize().background(c.bg)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom)),
    ) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(start = 6.dp, end = 6.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(PuIcons.Back, tr("Back", "뒤로"), onBack)
            Text("Skydive", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text, textAlign = TextAlign.Center)
            Spacer(Modifier.width(44.dp))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                tr(
                    "An unofficial experiment over an access path OpenAI has not published. Your account could be restricted, and it uses your ChatGPT limits. During a session, other apps' screens and the microphone are sent to OpenAI, so close anything sensitive.",
                    "OpenAI가 공개하지 않은 접속 방식을 쓰는 비공식 실험이에요. 계정이 제한될 수 있고 ChatGPT 사용량을 써요. 세션 중에는 다른 앱의 화면과 마이크 소리가 OpenAI로 전송되니 민감한 화면은 닫아 주세요.",
                ),
                fontSize = 13.sp, lineHeight = 19.sp, color = c.danger,
            )
            if (!connected) {
                Setup(tr("The accessibility service is off.", "접근성 서비스가 꺼져 있어요."), tr("Open accessibility settings", "접근성 설정 열기")) {
                    activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            }
            if (!microphone) {
                Setup(tr("Allow the microphone to give instructions by voice.", "마이크를 허용하면 말로 지시할 수 있어요."), tr("Allow microphone", "마이크 허용")) {
                    permissions.launch(
                        listOfNotNull(
                            Manifest.permission.RECORD_AUDIO,
                            Manifest.permission.POST_NOTIFICATIONS.takeIf { Build.VERSION.SDK_INT >= 33 },
                        ).toTypedArray(),
                    )
                }
            }
            account?.let { Setup(it, tr("Sign out", "로그아웃")) { SkydiveRuntime.signOut() } } ?: SignIn()

            val placeholder = when {
                running -> tr("Another instruction", "추가 지시")
                microphone -> tr("What to do (leave empty to say it)", "할 일 (비우면 말로 지시)")
                else -> tr("What to do", "할 일")
            }
            val field = RoundedCornerShape(14.dp)
            BasicTextField(
                goal, onGoal,
                Modifier.fillMaxWidth().semantics { contentDescription = placeholder },
                textStyle = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, color = c.text),
                cursorBrush = SolidColor(c.text),
                decorationBox = { inner ->
                    Box(
                        Modifier.heightIn(min = 52.dp).background(c.surface, field).border(1.dp, c.inputBorder, field).padding(horizontal = 14.dp, vertical = 14.dp),
                    ) {
                        if (goal.isEmpty()) Text(placeholder, fontSize = 15.sp, color = c.textSub)
                        inner()
                    }
                },
            )
            if (running) {
                Text(progress?.statusLine ?: tr("It starts when you switch to another app.", "다른 앱으로 이동하면 시작돼요."), fontSize = 14.sp, color = c.text2)
                PuButton(tr("Send instruction", "지시 보내기"), {
                    SkydiveRuntime.followUp(goal)
                    onGoal("")
                    activity.moveTaskToBack(true)
                }, Modifier.fillMaxWidth(), enabled = goal.isNotBlank())
                PuButton(tr("Stop", "중지"), { SkydiveRuntime.stop() }, Modifier.fillMaxWidth(), kind = ButtonKind.OUTLINE)
            } else {
                fun begin(offline: Boolean) {
                    val blocked = SkydiveRuntime.blocker(offline)
                    if (blocked != null) {
                        Toast.makeText(activity, blocked, Toast.LENGTH_SHORT).show()
                        return
                    }
                    when {
                        offline -> SkydiveRuntime.start(activity, "check", microphone = false, offline = true) {}
                        // The microphone service may only start while the app is in front.
                        microphone -> SkydiveService.start(activity, goal.trim())
                        else -> SkydiveRuntime.start(activity, goal.trim(), microphone = false) {}
                    }
                    if (!offline) onGoal("")
                    activity.moveTaskToBack(true)
                }
                PuButton(
                    tr("Start", "시작"), { begin(offline = false) }, Modifier.fillMaxWidth(),
                    enabled = connected && account != null && !agentRunning && (microphone || goal.isNotBlank()),
                )
                PuButton(
                    tr("Offline check (nothing is sent)", "오프라인 점검 (전송 없음)"), { begin(offline = true) }, Modifier.fillMaxWidth(),
                    kind = ButtonKind.OUTLINE, enabled = connected && !agentRunning,
                )
            }
            result?.let { r ->
                Text(tr("Last session", "마지막 세션"), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = c.textSub)
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(r.summary, fontSize = 14.5.sp, lineHeight = 21.sp, color = c.text)
                        r.latestReply?.let { Text(it, fontSize = 14.5.sp, lineHeight = 21.sp, color = c.text) }
                        r.steps.takeLast(30).forEach { Text("${it.number}. ${it.detail} · ${it.status}", fontSize = 12.5.sp, color = c.textSub) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Setup(text: String, action: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 20.sp, color = pu.text2)
        PuButton(action, onClick, kind = ButtonKind.OUTLINE)
    }
}

@Composable
private fun SignIn() {
    val c = pu
    val activity = LocalActivity.current ?: return
    when (val state = SkydiveRuntime.signIn.state.collectAsState().value) {
        SignInState.Idle -> PuButton(tr("Sign in with ChatGPT", "ChatGPT로 로그인"), { SkydiveRuntime.startSignIn() }, Modifier.fillMaxWidth())
        SignInState.Requesting -> Text(tr("Getting a sign-in code…", "로그인 코드를 받는 중…"), fontSize = 14.sp, color = c.text2)
        is SignInState.Waiting -> {
            Text(tr("Enter this code in the browser. Never share it.", "브라우저에서 아래 코드를 입력해 주세요. 다른 사람에게 알려 주지 마세요."), fontSize = 14.sp, color = c.text2)
            Text(state.userCode, style = MonoStyle, fontSize = 26.sp, color = c.text)
            PuButton(tr("Copy code and open", "코드 복사하고 열기"), {
                activity.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("code", state.userCode))
                activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(state.verificationUrl)))
            }, Modifier.fillMaxWidth())
            PuButton(tr("Cancel", "취소"), { SkydiveRuntime.cancelSignIn() }, Modifier.fillMaxWidth(), kind = ButtonKind.OUTLINE)
        }
        is SignInState.Failed -> {
            Text(state.message, fontSize = 14.sp, color = c.danger)
            PuButton(tr("Try again", "다시 시도"), { SkydiveRuntime.startSignIn() }, Modifier.fillMaxWidth())
        }
    }
}
