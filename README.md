<p align="center"><b>English</b> · <a href="README.ko.md">한국어</a> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a></p>

<p align="center">
  <picture>
    <source media="(prefers-reduced-motion: reduce) and (prefers-color-scheme: dark)" srcset="docs/media/readme/hero-still-en-dark.webp">
    <source media="(prefers-reduced-motion: reduce)" srcset="docs/media/readme/hero-still-en-light.webp">
    <source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/hero-en-dark.webp">
    <img src="docs/media/readme/hero-en-light.webp" alt="OpenPhoneUse: say it, and your phone does it. Asked to set up for bed, the phone turns on dark mode and Do Not Disturb, dims the screen and sets a 6:40 alarm by itself." width="100%">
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

<!-- RELEASE 1.0.0: delete this line and the version paragraph in Install once 1.0.0 is published. -->
<p align="center"><sub>The download is version 0.0.10 for now. This page describes 1.0.0, which is coming next. <a href="#install">What is different</a></sub></p>

<p align="center"><sub>Android 11 or newer · No PC, root or ADB · <a href="#install">How to install</a> · <a href="https://joungminsung.github.io/OpenPhoneUse/">Website</a></sub></p>

## Say it once. It gets done.

It uses the screen the way you do, so it works in the apps you already have. No special integration needed.

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/prices-en-dark.webp"><img src="docs/media/readme/prices-en-light.webp" alt="You say: compare AirPods Pro 3 prices. It checks three stores and gives you a price table with links." width="264"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/bigger-en-dark.webp"><img src="docs/media/readme/bigger-en-light.webp" alt="You say: make it all bigger for my dad. It moves the sliders up and the phone has the largest text and display." width="264"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/sunset-en-dark.webp"><img src="docs/media/readme/sunset-en-light.webp" alt="You say: set an alarm 30 minutes before sunset. It checks when the sun sets and the alarm is set." width="264"></picture>
</p>

- **Compare prices.** It checks Amazon, Best Buy and Walmart, then answers with a table, links and the cheapest store.
- **Set up a phone for someone else.** It finds the right settings, then turns text and display size all the way up, with bold text on.
- **Look something up, then act on it.** It finds today's sunset time, then sets the alarm for you.

You can also ask for the fastest way across town by transit, or have every YouTube notification turned off. Speak or type. It remembers what you tell it to.

<sub>The examples are shortened from <a href="docs/BENCHMARK.md">the tasks we test it on</a>.</sub>

## See it in the app

Asked to order flowers for Mom, it opens the shop, stops to ask before paying, then tells you when they arrive.

<p align="center">
  <picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/media/readme/app-running-en-light.webp"><img src="docs/media/readme/app-demo-en.webp" alt="Screen recording of OpenPhoneUse: the request is typed, the agent opens a flower shop, asks before paying, places the order and reports back." width="264"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/app-chat-en-dark.webp"><img src="docs/media/readme/app-chat-en-light.webp" alt="The finished task in the chat: the spring bouquet is ordered and arrives tomorrow at 11 AM." width="264"></picture>
</p>

<sub>The phones here and in the next section show real screens of 1.0.0 on an emulator. The shop is made up and a stand-in model gives the answers, so the recording does not show how fast or how well a real model works. The other pictures on this page are drawings.</sub>

## You stay in control

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/app-confirm-en-dark.webp"><img src="docs/media/readme/app-confirm-en-light.webp" alt="The confirmation before a payment, with Deny and Allow payment" width="264"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/app-running-en-dark.webp"><img src="docs/media/readme/app-running-en-light.webp" alt="The agent working in Chrome, with the Stop button on screen" width="264"></picture>
</p>

- **It asks before it pays.** When it recognises a payment or a security change, it always asks, and you cannot turn that off. It can miss one, for example a button with no readable name, so watch it in shopping and banking apps.
- **It asks before it deletes or sends.** The exceptions are one recoverable item you asked it to delete, and a message where you gave both the recipient and the exact words. You can turn off the question about sending, but it still asks after reading text from outside, such as a web page.
- **You can stop it.** Stop stays on screen while it works.
- **You type the passwords.** It hands the phone to you and waits.

**What the accessibility permission means**

It lets OpenPhoneUse read what is on your screen and tap for you. That is strong access, and the app cannot operate your phone without it. You can turn it off at any time in Android's settings.

**What leaves your phone**

- **To the AI provider you chose:** your messages, the text and a screenshot of the screens it works on, and whatever the task needs, such as photos, file names, contacts, calendar events, texts, notifications, your location or saved memories.
- **To OpenStreetMap:** place searches and the map areas you view.
- **To your phone's speech service:** what you say when you use voice input. Depending on the phone, that service may be online.
- **To services you connect yourself:** what is sent to them.
- **To us:** nothing. We have no server.

An AI can still make mistakes, and no check catches everything. Watch it when it works in accounts that matter. [Privacy policy](docs/PRIVACY.md) · [How the safety checks work](docs/ARCHITECTURE.md#safety) · [Report a security problem](SECURITY.md)

## Use the AI you choose

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/models-en-dark.webp"><img src="docs/media/readme/models-en-light.webp" alt="Pick an AI: ChatGPT, Claude, Gemini, Grok, OpenRouter or Ollama" width="100%"></picture>
</p>

Sign in with your ChatGPT plan, or bring a key for OpenAI, Claude, Gemini, Grok or [another service](docs/MODELS.md). What a task needs goes from your phone straight to that provider. There is no OpenPhoneUse account, server or analytics, and the code is public under the MIT license.

## Ask once, and it repeats

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/routines-en-dark.webp"><img src="docs/media/readme/routines-en-light.webp" alt="Routine: when I get to work, go silent. Routines can start by time, place, notification, device or calendar event." width="100%"></picture>
</p>

Say *"when I get to work, go silent"* and it becomes a routine. It can start at a time, at a place, on a notification, when a device connects, or before a calendar event.

## Skydive: talk while it watches

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/skydive-en-dark.webp"><img src="docs/media/readme/skydive-en-light.webp" alt="Skydive floats over a map, hears the request to zoom in over there, and circles the spot" width="100%"></picture>
</p>

If your ChatGPT plan includes OpenAI Skydive, you can float it over any app, talk or type, and let it work while it watches the screen live.

> [!WARNING]
> **Skydive in OpenPhoneUse is unofficial.** It uses a connection OpenAI has not published. It can stop working at any time, and **OpenAI could restrict the account you sign in with**. During a session, OpenAI receives live video of your other apps, and your microphone while you talk.

It is optional, and nothing connects until you sign in and give it an instruction. It checks for payments and deletions only by the words on screen, so watch it closely. [Read this before you use Skydive](docs/SKYDIVE.md)

## Install

<!-- RELEASE 1.0.0 -->
The download is version **0.0.10**, the latest release. This page describes **1.0.0**, which is not out yet. Skydive arrives with 1.0.0, and the app will look different.

To try 1.0.0 early, **1.0.0-beta.1** is on the [Releases page](https://github.com/joungminsung/openphoneuse/releases) as a pre-release. It is a test version, so expect rough edges.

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

## OpenPhoneUse, Click, ChatGPT dots and Pickle compared

OpenPhoneUse and Click operate the apps on your own phone. ChatGPT dots and Pickle mainly work from the cloud. OpenPhoneUse does not make calls with a number of its own, and it cannot work while your phone is off.

<table>
<tr><th></th><th nowrap>OpenPhoneUse</th><th nowrap>Click</th><th nowrap>ChatGPT dots</th><th nowrap>Pickle</th></tr>
<tr><th align="left" nowrap>Works on</th><td nowrap><b>Your phone's<br>own apps</b></td><td nowrap>Your phone's own<br>apps, plus calls</td><td nowrap>Its own cloud<br>computer; yours<br>if you allow it</td><td nowrap>Calls, and a<br>browser apart<br>from your device</td></tr>
<tr><th align="left" nowrap>Which AI</th><td nowrap><b>You choose</b></td><td nowrap>"Latest AI<br>models"</td><td nowrap>OpenAI</td><td nowrap>Not stated</td></tr>
<tr><th align="left" nowrap>Price</th><td nowrap><b>App is free,<br>AI costs extra</b></td><td nowrap>Free, with a<br>daily limit</td><td nowrap>Included in Plus,<br>Pro and Business</td><td nowrap>Usage limits<br>and plans</td></tr>
<tr><th align="left" nowrap>Get it</th><td nowrap><b>APK only, not<br>on Google Play</b></td><td nowrap>Google Play</td><td nowrap>ChatGPT app<br>or web</td><td nowrap>App Store,<br>Google Play</td></tr>
<tr><th align="left" nowrap>Asks before<br>paying</th><td nowrap><b>Yes, when it<br>recognises one</b></td><td nowrap>Yes</td><td nowrap>Yes, for ChatGPT<br>Wallet</td><td nowrap>Yes</td></tr>
<tr><th align="left" nowrap>Source code</th><td nowrap><b>Open (MIT)</b></td><td nowrap>Not stated</td><td nowrap>Not stated</td><td nowrap>Vault code<br>is public</td></tr>
</table>

<sub>Written by the OpenPhoneUse developer from official pages on December 17, 2026, without testing the other products. "Not stated" means we did not find it on those pages. Sources: Click (<a href="https://clickapp.io/">site</a>, <a href="https://play.google.com/store/apps/details?id=com.trymiller.mobile&hl=en">Google Play</a>), ChatGPT dots (<a href="https://help.openai.com/en/articles/20001530-getting-started-with-your-dot">help</a>, <a href="https://openai.com/index/bringing-dots-to-more-people-in-chatgpt/">announcement</a>), Pickle (<a href="https://pickle.com/">site</a>, <a href="https://pickle.com/privacy/isolation">isolation</a>, <a href="https://play.google.com/store/apps/details?id=com.pickle.client&hl=en">Google Play</a>). See also <a href="docs/ARCHITECTURE.md#compared-with-other-ways-to-automate-android">macros, ADB and root tools</a>.</sub>

## FAQ

### What is OpenPhoneUse?
OpenPhoneUse is a free, open-source Android app that lets an AI agent operate your phone. You describe a task in plain words, and it reads the screen, taps, types and switches apps to finish it.

### Do I need a PC, root, ADB or Shizuku?
No. OpenPhoneUse runs on the phone by itself. You turn on one Android accessibility permission and connect an AI.

### How much does OpenPhoneUse cost?
The app is free. The AI is paid to the provider you choose: a ChatGPT sign-in uses your plan's usage, and an API key is billed for what you use. [Models and cost](docs/MODELS.md)

### Does it work with every app?
Almost every app, including games and maps. It does not operate apps that block screen capture, such as some banking, ticketing and payment apps. It tells you to do that part yourself.

### Is it safe to let AI control my phone?
It is an AI acting on your real phone, and it can make mistakes. It asks before the payments and security changes it recognises, never types your passwords, and stops when you press Stop. It can miss a risky step, so watch it in accounts that matter.

### Is it on iPhone or the Play Store?
Neither. OpenPhoneUse is for Android 11 and newer, and you install it from GitHub.

<details>
<summary><b>More questions</b></summary>

### What is an AI phone agent?
An AI phone agent is an AI that completes tasks on a smartphone by using its apps the way a person does. It looks at the screen, decides what to tap or type, checks the result and repeats until the task is done. It is also called a mobile use agent or phone use agent.

### Is there an open-source alternative to Click or ChatGPT dots?
Yes. OpenPhoneUse is an open-source app that operates the apps on your Android phone, and you choose the AI it runs on. It has no phone number for calls, and it does not work in the cloud while your phone is off. If you need those, look at the other products above.

### Which AI models does it work with?
ChatGPT, Claude, Gemini, Grok and services compatible with OpenAI's API, such as OpenRouter and Groq. It can also use a model server running on the phone, such as Ollama. The model must support tool calling.

### Can I use my phone while it works?
It works on the screen in front of you, not hidden in the background. With split screen, you can use another app in the other half while a small window shows its progress.

### How fast is it?
Half of the tasks in our test finished within 42 seconds. That was one run of 31 tasks on an Android emulator on November 3, 2026, before 1.0.0, and it scored 94.5 out of 100. [Results and method](docs/BENCHMARK.md)

### Which languages does it support?
The app's menus are in English and Korean. You can ask in your own language, and the agent is told to answer in it.

</details>

## For developers

OpenPhoneUse is written in Kotlin with Jetpack Compose. Issues and pull requests are welcome.

[Architecture](docs/ARCHITECTURE.md) · [Build and contribute](CONTRIBUTING.md) · [Benchmark](docs/BENCHMARK.md) · [Models](docs/MODELS.md) · [Changelog](CHANGELOG.md) · [Security](SECURITY.md) · [Cite](CITATION.cff)

## License

[MIT](LICENSE). OpenPhoneUse is an independent project, not affiliated with or endorsed by OpenAI, Anthropic, xAI, Google, Samsung, or the makers of Click and Pickle. Use it with your own accounts and at your own risk.
