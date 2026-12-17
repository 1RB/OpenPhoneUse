<p align="center"><b>English</b> · <a href="README.ko.md">한국어</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/hero-en-dark.webp">
    <img src="docs/media/readme/hero-en-light.webp" alt="OpenPhoneUse: say it, and your phone does it. An AI agent for Android that uses your apps for you." width="100%">
  </picture>
</p>

<h1 align="center">OpenPhoneUse: the AI agent that uses your Android phone for you</h1>

<p align="center">
  <b>OpenPhoneUse is a free, open-source Android app that lets AI control your phone.</b><br>
  Say what you want in plain words. It reads the screen, taps, types and moves between your apps until it is done.
</p>

<p align="center">
  <a href="https://github.com/joungminsung/OpenPhoneUse/releases/latest/download/OpenPhoneUse.apk"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/download-en-dark.webp"><img src="docs/media/readme/download-en-light.webp" alt="Download OpenPhoneUse for Android" height="56"></picture></a>
</p>

<p align="center"><sub>Android 11 or newer · No PC, root or ADB · <a href="#install">How to install</a> · <a href="https://joungminsung.github.io/OpenPhoneUse/">Website</a></sub></p>

<!-- RELEASE 1.0.0: delete this note once 1.0.0 is published. -->
> [!NOTE]
> The download is currently version 0.0.10. This page describes 1.0.0, which is not out yet. Skydive arrives with 1.0.0, and the app will look different.

## Ask once. Get it done.

| You say | What you get |
|---|---|
| *"Set me up for bed: dark mode, Do Not Disturb, dimmest screen, alarm at 6:40."* | All four, from one message. |
| *"Compare AirPods Pro 3 prices at Amazon, Best Buy and Walmart."* | A price table with links, and which store is cheapest. |
| *"This phone is for my dad. Make everything as big as it goes."* | The largest text and display size, with bold text on. |
| *"What's the fastest way from Seoul Station to Gangnam by transit?"* | The best route from Google Maps, the alternatives, and when to leave. |
| *"Set an alarm 30 minutes before sunset."* | It looks up today's sunset, then sets the alarm. |
| *"I get too many YouTube notifications. Turn them all off."* | Off, without digging through Settings. |

These are shortened from the tasks we [test the agent on](docs/BENCHMARK.md).

<!-- APP-CAPTURE 1 (real 1.0.0 app, after the redesign): a finished request in the chat with its answer.
     Files: docs/media/readme/app-chat-en-light.png and app-chat-en-dark.png. Do not use the pre-1.0.0 images in docs/media/en/. -->

## Why OpenPhoneUse

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/apps-en-dark.webp"><img src="docs/media/readme/apps-en-light.webp" alt="Works in the apps you already have" width="400"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/ask-en-dark.webp"><img src="docs/media/readme/ask-en-light.webp" alt="Asks you before it pays" width="400"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/models-en-dark.webp"><img src="docs/media/readme/models-en-light.webp" alt="Use the AI you choose" width="400"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/open-en-dark.webp"><img src="docs/media/readme/open-en-light.webp" alt="Open source, with no server of ours" width="400"></picture>
</p>

- **Works in the apps you already have.** It uses the screen the way you do, so an app does not need a special integration.
- **Asks before it matters.** Paying always waits for your tap. You can press Stop at any moment.
- **Runs on the AI you choose.** Sign in with your ChatGPT plan, or bring a key for OpenAI, Claude, Gemini, Grok or [another service](docs/MODELS.md).
- **Open from end to end.** The code is public under the MIT license. There is no OpenPhoneUse account, server or analytics.

It also takes requests by voice, remembers what you tell it, and runs routines such as *"when I get to work, go silent"*.

<!-- APP-CAPTURE 2 (real 1.0.0 app): the panel with Stop while the agent works inside another app.
     Files: docs/media/readme/app-running-en-light.png and app-running-en-dark.png. -->

## Install

<table>
<tr>
<td align="center" width="150"><a href="https://github.com/joungminsung/OpenPhoneUse/releases/latest/download/OpenPhoneUse.apk"><img src="docs/media/download-qr.png" alt="QR code to download the OpenPhoneUse APK" width="130"></a></td>
<td><b>On your phone:</b> <a href="https://github.com/joungminsung/OpenPhoneUse/releases/latest/download/OpenPhoneUse.apk">download the APK</a>.<br><b>On a computer:</b> scan the code with your phone.<br><sub>Always the latest release. <a href="https://github.com/joungminsung/OpenPhoneUse/releases">All versions and checksums</a></sub></td>
</tr>
</table>

1. **Open the file** you downloaded and allow the install when Android asks.
2. **Let it use your screen.** Go to **Settings → Accessibility → OpenPhoneUse** and turn it on.
3. **Connect an AI.** In the app's Settings, choose **Continue with ChatGPT** or paste an API key.
4. **Ask for something.** Try *"Turn on Do Not Disturb"*.

<details>
<summary><b>The switch is grey, or Android shows a warning</b></summary>

- **The accessibility switch is grey.** Android 13 and newer often block it for apps installed outside the Play Store. Go to **Settings → Apps → OpenPhoneUse → ⋮ → Allow restricted settings**, then turn it on again.
- **"App scan recommended" or "Harmful app blocked".** Google Play Protect may show these. Google does not say why, but OpenPhoneUse does ask for strong access. Decide for yourself: compare the file with `OpenPhoneUse.apk.sha256` in the release, read the source, or [build it yourself](CONTRIBUTING.md#set-up-your-machine). If you go ahead, choose to install anyway and leave Play Protect on.
- **"App not installed".** Uninstall any earlier test build first.

</details>

## You stay in control

**It asks first**

- **Paying and changing security settings:** always. You cannot turn this off.
- **Deleting:** always, unless you asked for that one item and it can be recovered.
- **Sending:** it asks, unless you gave both the recipient and the exact words. You can turn this question off in Settings, but it still asks after the agent has read text from outside, such as a web page.
- **Passwords:** it never types them. It hands the phone to you and waits.

<!-- APP-CAPTURE 3 (real 1.0.0 app): the confirmation shown before a payment.
     Files: docs/media/readme/app-confirm-en-light.png and app-confirm-en-dark.png. -->

**What the accessibility permission means**

It lets OpenPhoneUse read what is on your screen and tap for you. That is strong access, and the app cannot operate your phone without it. You can turn it off at any time in Android's settings.

**What leaves your phone**

- **To the AI provider you chose:** your messages, the text and a screenshot of the screens it works on, and whatever the task needs, such as photos, file names, contacts, calendar events, texts, notifications, your location or saved memories.
- **To OpenStreetMap:** place searches and the map areas you view.
- **To your phone's speech service:** what you say when you use voice input. Depending on the phone, that service may be online.
- **To services you connect yourself:** what is sent to them.
- **To us:** nothing. We have no server.

An AI can still make mistakes, and no check catches everything. Watch it when it works in accounts that matter. [How the safety checks work](docs/ARCHITECTURE.md#safety) · [Report a security problem](SECURITY.md)

## Skydive: talk while it watches

If your ChatGPT plan includes OpenAI Skydive, you can float it over any app, talk or type, and let it work while it watches the screen live.

> [!WARNING]
> **Skydive in OpenPhoneUse is unofficial.** It uses a connection OpenAI has not published. It can stop working at any time, and **OpenAI could restrict the account you sign in with**. During a session, OpenAI receives live video of your other apps, and your microphone while you talk.

It is optional, and nothing connects until you sign in and give it an instruction. [Read this before you use Skydive](docs/SKYDIVE.md)

## OpenPhoneUse, Click, ChatGPT dots and Pickle compared

OpenPhoneUse and Click operate the apps on your own phone. ChatGPT dots and Pickle mainly work from the cloud.

<table>
<tr><th></th><th nowrap>OpenPhoneUse</th><th nowrap>Click</th><th nowrap>ChatGPT dots</th><th nowrap>Pickle</th></tr>
<tr><th align="left" nowrap>What it does</th><td nowrap>Operates your<br>phone's apps</td><td nowrap>Operates your<br>phone's apps, and<br>makes and takes<br>calls</td><td nowrap>Always-on<br>assistant in<br>ChatGPT</td><td nowrap>Makes calls,<br>orders and books</td></tr>
<tr><th align="left" nowrap>Where it works</th><td nowrap>On your phone's<br>screen</td><td nowrap>On your phone's<br>screen</td><td nowrap>Its own cloud<br>computer; your<br>computer if you<br>allow it</td><td nowrap>A browser separate<br>from your device</td></tr>
<tr><th align="left" nowrap>Get it from</th><td nowrap>APK on GitHub</td><td nowrap>Google Play</td><td nowrap>ChatGPT on mobile,<br>desktop or web</td><td nowrap>App Store, Google<br>Play</td></tr>
<tr><th align="left" nowrap>Which AI</th><td nowrap>You choose</td><td nowrap>"Latest AI models"</td><td nowrap>OpenAI</td><td nowrap>Not stated</td></tr>
<tr><th align="left" nowrap>Price</th><td nowrap>Free app; you pay<br>your AI provider</td><td nowrap>Free, with a daily<br>limit</td><td nowrap>Included in Plus,<br>Pro and Business</td><td nowrap>Usage limits and<br>plans</td></tr>
<tr><th align="left" nowrap>Asks before paying</th><td nowrap>Always</td><td nowrap>Yes</td><td nowrap>Yes, for ChatGPT<br>Wallet purchases</td><td nowrap>Yes</td></tr>
<tr><th align="left" nowrap>Source code</th><td nowrap>Open (MIT)</td><td nowrap>Not stated</td><td nowrap>Not stated</td><td nowrap>Vault code is<br>public</td></tr>
</table>

<sub>Written by the OpenPhoneUse developer from official pages on December 17, 2026, without testing the other products. "Not stated" means we did not find it on those pages. Sources: Click (<a href="https://clickapp.io/">site</a>, <a href="https://play.google.com/store/apps/details?id=com.trymiller.mobile&hl=en">Google Play</a>), ChatGPT dots (<a href="https://help.openai.com/en/articles/20001530-getting-started-with-your-dot">help</a>, <a href="https://openai.com/index/bringing-dots-to-more-people-in-chatgpt/">announcement</a>), Pickle (<a href="https://pickle.com/">site</a>, <a href="https://pickle.com/privacy/isolation">isolation</a>, <a href="https://play.google.com/store/apps/details?id=com.pickle.client&hl=en">Google Play</a>). See also <a href="docs/ARCHITECTURE.md#compared-with-other-ways-to-automate-android">macros, ADB and root tools</a>.</sub>

## FAQ

### What is OpenPhoneUse?
OpenPhoneUse is a free, open-source Android app that lets an AI agent operate your phone. You describe a task in plain words, and it reads the screen, taps, types and switches apps to finish it.

### What is an AI phone agent?
An AI phone agent is an AI that completes tasks on a smartphone by using its apps the way a person does. It looks at the screen, decides what to tap or type, checks the result and repeats until the task is done. It is also called a mobile use agent or phone use agent.

### Is there an open-source alternative to Click or ChatGPT dots?
Yes. OpenPhoneUse is an open-source app that operates the apps on your Android phone, and you choose the AI it runs on. It has no phone number for calls, and it does not work in the cloud while your phone is off. If you need those, look at the other products above.

### Do I need a PC, root, ADB or Shizuku?
No. OpenPhoneUse runs on the phone by itself. You turn on one Android accessibility permission and connect an AI.

### How much does OpenPhoneUse cost?
The app is free. The AI is paid to the provider you choose: a ChatGPT sign-in uses your plan's usage, and an API key is billed for what you use. [Models and cost](docs/MODELS.md)

### Which AI models does it work with?
ChatGPT, Claude, Gemini, Grok and services compatible with OpenAI's API, such as OpenRouter and Groq. It can also use a model server running on the phone, such as Ollama. The model must support tool calling.

### Does it work with every app?
Almost every app, including games and maps. It does not operate apps that block screen capture, such as some banking, ticketing and payment apps. It tells you to do that part yourself.

### Is it safe to let AI control my phone?
OpenPhoneUse always asks before paying or changing security settings, and it never types your passwords. It is still an AI acting on your real phone and can make mistakes, so watch it in accounts that matter.

### Can I use my phone while it works?
It works on the screen in front of you, not hidden in the background. With split screen or an unfolded foldable, you can use the other half.

### How fast is it?
Half of the tasks in our test finished within 42 seconds. That was one run of 31 tasks on an Android emulator on November 3, 2026, before 1.0.0, and it scored 94.5 out of 100. [Results and method](docs/BENCHMARK.md)

### Which languages does it support?
The app's menus are in English and Korean. You can ask in your own language, and the agent is told to answer in it.

### Is it on iPhone or the Play Store?
Neither. OpenPhoneUse is for Android 11 and newer, and you install it from GitHub.

## For developers

OpenPhoneUse is written in Kotlin with Jetpack Compose. Issues and pull requests are welcome.

[Architecture](docs/ARCHITECTURE.md) · [Build and contribute](CONTRIBUTING.md) · [Benchmark](docs/BENCHMARK.md) · [Models](docs/MODELS.md) · [Changelog](CHANGELOG.md) · [Security](SECURITY.md) · [Cite](CITATION.cff)

## License

[MIT](LICENSE). OpenPhoneUse is an independent project, not affiliated with or endorsed by OpenAI, Anthropic, xAI, Google, Samsung, or the makers of Click and Pickle. Use it with your own accounts and at your own risk.
