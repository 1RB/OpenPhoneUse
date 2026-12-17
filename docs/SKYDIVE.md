# Skydive live sessions (experiment)

This lives on the `experiment/skydive-lab` branch only. It is not in `main` or in any release.

OpenAI Skydive watches the screen as video, listens to the microphone, and answers by drawing on the screen and operating the phone. OpenAI ships it for macOS. This branch connects Android to it the way [freefall](https://github.com/colonelpanic8/freefall) does (MIT, Copyright (c) 2026 Ivan Malison; notice in [`LICENSE-freefall`](../app/src/main/java/com/phoneuse/skydive/LICENSE-freefall)).

## Before you use it

- **It is unofficial.** It uses an endpoint OpenAI has not published, and the request identifies itself as the macOS client. It can stop working at any time, and OpenAI could restrict the account you sign in with.
- **It sends a lot.** During a session, everything on screen in other apps and the microphone go to OpenAI. Nothing is sent while OpenPhoneUse itself is in front.
- **It needs a ChatGPT plan with Skydive** and uses that plan's limits. Its sign-in is separate from the app's own ChatGPT sign-in.

## Use

1. Build and install: `./gradlew installDebug`. The debug build on this branch is `com.phoneuse.skydive`, so it sits beside the released app.
2. Turn on its accessibility service.
3. Open **Skydive** from the conversation list, or **+ → Do it live with Skydive** to bring along what you typed.
4. Sign in, then type a request, or leave it empty and speak.

**Offline check** runs a fixed script inside the app, with no account and no network, to test capture, drawing, the confirmation and gestures.

## How it is put together

| Part | File (`app/src/main/java/com/phoneuse/skydive/`) |
|---|---|
| Protocol, WebRTC and sign-in, ported from freefall | `SkydiveAgent`, `SkydiveCommands`, `SkydivePeer`, `SkydiveSignaling`, `auth/` |
| Screen capture and gestures through the accessibility service | `AccessibilitySkydiveSession` |
| What may run, and what asks first | `SkydiveSafety` |
| The floating bar and the confirmation | `SkydiveBar` |
| Start, stop, and giving way to normal tasks | `SkydiveRuntime`, `SkydiveService` |

- **Confirmation.** Taps, long presses and slides go through the same on-screen risk words as the agent (`PointRisk`), and every match asks. Enter in a filled field that is not a search asks with its text. Password, card and ID fields are refused. A control with no readable label cannot be recognised.
- **The bar.** On Android 14 and newer, the app under the bar is captured on its own and painted into the video, and gestures pass through the bar, so it never blocks Skydive. Where that is not possible, the bar moves aside and Skydive looks again.
- **A session ends** when the screen locks, rotates or folds, when an app blocks capture, or when a normal OpenPhoneUse task starts.
