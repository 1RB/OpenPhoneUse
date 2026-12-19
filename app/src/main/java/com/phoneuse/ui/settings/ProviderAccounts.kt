package com.phoneuse.ui.settings

import com.phoneuse.app.AppGraph
import com.phoneuse.app.AuthMode
import com.phoneuse.app.CompatibleEndpoints
import com.phoneuse.app.ModelProviders
import com.phoneuse.app.SettingsStore
import com.phoneuse.auth.PlanAuth
import com.phoneuse.auth.PlanTokenClient
import com.phoneuse.auth.SettingsPlanStore
import com.phoneuse.i18n.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/** Every model provider in the order the AI models page lists them. */
val PROVIDER_ORDER = listOf(AuthMode.CHATGPT, AuthMode.CLAUDE, AuthMode.GEMINI, AuthMode.API_KEY, AuthMode.GROK, AuthMode.COMPATIBLE)

/** What one provider has on this phone: a sign-in, a key or a server, and the model it would use. */
data class ProviderState(
    val mode: AuthMode,
    val connected: Boolean,
    /** The account, the key's last characters or the server's host; empty when not connected. */
    val detail: String = "",
    val model: String = "",
    val auto: Boolean = true,
    /** ChatGPT only: signed in but the plan's scope was not granted. */
    val needsPlanConsent: Boolean = false,
)

/** The provider's name on the AI models page. */
fun providerName(mode: AuthMode): String = when (mode) {
    AuthMode.CHATGPT -> "ChatGPT"
    AuthMode.API_KEY -> "OpenAI API"
    AuthMode.CLAUDE -> "Claude"
    AuthMode.GROK -> "Grok"
    AuthMode.GEMINI -> "Gemini"
    AuthMode.COMPATIBLE -> tr("Other server (OpenAI-compatible)", "다른 서버 (OpenAI 호환)")
}

/** Who makes it and how it connects, one short line. */
fun providerBlurb(mode: AuthMode): String = when (mode) {
    AuthMode.CHATGPT -> tr("Sign in with your ChatGPT plan. No API key needed.", "ChatGPT 요금제로 로그인해요. API 키가 필요 없어요.")
    AuthMode.API_KEY -> tr("OpenAI's GPT models, billed to your API key.", "OpenAI GPT 모델, API 키로 요금이 나가요.")
    AuthMode.CLAUDE -> tr("Anthropic's Claude, with an API key.", "Anthropic의 Claude, API 키로 연결해요.")
    AuthMode.GROK -> tr("xAI's Grok, with an API key.", "xAI의 Grok, API 키로 연결해요.")
    AuthMode.GEMINI -> tr("Google's Gemini, with an API key. Also used by Gemini Live.", "Google의 Gemini, API 키로 연결해요. Gemini Live도 이 키를 써요.")
    AuthMode.COMPATIBLE -> tr("OpenRouter, a local server or any OpenAI-style API.", "OpenRouter, 폰 안의 로컬 서버 등 OpenAI 방식 API.")
}

/** Where to get a key, said on the connect page (only the provider's own console, no other site). */
fun keyWhere(mode: AuthMode): String? = when (mode) {
    AuthMode.API_KEY -> tr("Create one at platform.openai.com › API keys.", "platform.openai.com › API keys에서 만들 수 있어요.")
    AuthMode.CLAUDE -> tr("Create one at console.anthropic.com › API keys.", "console.anthropic.com › API keys에서 만들 수 있어요.")
    AuthMode.GROK -> tr("Create one at console.x.ai.", "console.x.ai에서 만들 수 있어요.")
    AuthMode.GEMINI -> tr("Create one at aistudio.google.com › Get API key.", "aistudio.google.com › Get API key에서 만들 수 있어요.")
    else -> null
}

/** "sk-…a1b2": enough to tell keys apart, never the key. */
fun maskKey(key: String): String {
    val k = key.trim()
    if (k.length < 12) return tr("Saved key", "저장된 키")
    val dash = k.indexOf('-').takeIf { it in 1..6 }
    val head = if (dash != null) k.substring(0, dash + 1) else ""
    return head + "…" + k.takeLast(4)
}

/** Reads what each provider has. Off the main thread: secrets are opened with the Keystore. */
suspend fun loadProviders(settings: SettingsStore): List<ProviderState> = withContext(Dispatchers.Default) {
    val plan = runCatching { SettingsPlanStore(settings).load() }.getOrNull()
    PROVIDER_ORDER.map { mode ->
        val model = settings.modelFor(mode).first()
        val auto = settings.modelAutoFor(mode).first()
        when (mode) {
            AuthMode.CHATGPT -> ProviderState(
                mode, plan != null, plan?.email ?: if (plan != null) tr("Signed in", "로그인됨") else "",
                model, auto, needsPlanConsent = plan != null && !plan.canUsePlan,
            )
            AuthMode.COMPATIBLE -> {
                val url = settings.compatibleBaseUrl.first()
                ProviderState(mode, url.isNotBlank(), if (url.isBlank()) "" else CompatibleEndpoints.displayHost(url), model, auto)
            }
            else -> {
                val key = settings.providerKey(mode).first()
                ProviderState(mode, key.isNotBlank(), if (key.isBlank()) "" else maskKey(key), model, auto)
            }
        }
    }
}

/** Something stored on the phone that lets the app act as the user somewhere: a sign-in, a key or a token. */
sealed class StoredCredential {
    abstract val id: String
    abstract val title: String
    abstract val detail: String

    data class Plan(override val detail: String) : StoredCredential() {
        override val id = "plan"
        override val title get() = tr("ChatGPT sign-in", "ChatGPT 로그인")
    }
    data class Key(val mode: AuthMode, override val detail: String) : StoredCredential() {
        override val id = "key.${mode.name}"
        override val title get() = providerName(mode) + tr(" API key", " API 키")
    }
    data class Server(override val detail: String) : StoredCredential() {
        override val id = "compatible"
        override val title get() = providerName(AuthMode.COMPATIBLE)
    }
    data class Skydive(override val detail: String) : StoredCredential() {
        override val id = "skydive"
        override val title get() = tr("Skydive ChatGPT sign-in", "Skydive ChatGPT 로그인")
    }
    data class Google(override val detail: String) : StoredCredential() {
        override val id = "google"
        override val title get() = tr("Google connector", "Google 커넥터")
    }
    data class Mcp(val serverId: String, val name: String, override val detail: String) : StoredCredential() {
        override val id = "mcp.$serverId"
        override val title get() = name
    }
}

/** Every stored sign-in, key and token, provider by provider, then the connectors. */
suspend fun loadCredentials(settings: SettingsStore): List<StoredCredential> = withContext(Dispatchers.Default) {
    val out = mutableListOf<StoredCredential>()
    for (p in loadProviders(settings)) {
        if (!p.connected) continue
        out += when (p.mode) {
            AuthMode.CHATGPT -> StoredCredential.Plan(p.detail)
            AuthMode.COMPATIBLE -> StoredCredential.Server(p.detail)
            else -> StoredCredential.Key(p.mode, p.detail)
        }
    }
    runCatching {
        val skydive = com.phoneuse.skydive.SkydiveRuntime.account
        skydive.load()
        skydive.label.value?.let { out += StoredCredential.Skydive(it) }
    }
    runCatching {
        val store = AppGraph.connectors.store
        store.load()
        store.google.value?.takeIf { it.connected }?.let { out += StoredCredential.Google(it.email ?: tr("Connected", "연결됨")) }
        for (s in store.servers.value) {
            val how = when {
                s.oauth != null -> tr("Signed in · MCP", "로그인됨 · MCP")
                s.token != null -> tr("Access token · MCP", "액세스 토큰 · MCP")
                else -> continue
            }
            out += StoredCredential.Mcp(s.id, s.name, how)
        }
    }
    out
}

/**
 * Removes one credential from the phone. A run using the model sign-in or key stops first; the ChatGPT and Google
 * sign-ins are also revoked at the provider (best effort). Returns false when the provider didn't confirm.
 */
suspend fun removeCredential(settings: SettingsStore, http: OkHttpClient, credential: StoredCredential): Boolean = withContext(NonCancellable) {
    try {
        when (credential) {
            is StoredCredential.Plan -> {
                AppGraph.runner.stop()
                PlanAuth(SettingsPlanStore(settings), PlanTokenClient(http)).signOut()
            }
            is StoredCredential.Key -> {
                if (settings.authMode.first() == credential.mode) AppGraph.runner.stop()
                settings.setProviderKey(credential.mode, "")
                true
            }
            is StoredCredential.Server -> {
                if (settings.authMode.first() == AuthMode.COMPATIBLE) AppGraph.runner.stop()
                settings.clearCompatibleServer()
                true
            }
            is StoredCredential.Skydive -> {
                com.phoneuse.skydive.SkydiveRuntime.account.signOut()
                true
            }
            is StoredCredential.Google -> {
                AppGraph.connectors.google.disconnect()
                true
            }
            is StoredCredential.Mcp -> {
                AppGraph.connectors.setToken(credential.serverId, null)
                true
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }
}

/** The credential of [mode], as the permissions page lists it. */
fun credentialOf(p: ProviderState): StoredCredential = when (p.mode) {
    AuthMode.CHATGPT -> StoredCredential.Plan(p.detail)
    AuthMode.COMPATIBLE -> StoredCredential.Server(p.detail)
    else -> StoredCredential.Key(p.mode, p.detail)
}

/** The provider's label where the app shows the chosen one elsewhere (kept in step with [ModelProviders.label]). */
fun providerShort(mode: AuthMode): String = if (mode == AuthMode.COMPATIBLE) ModelProviders.label(mode) else providerName(mode)
