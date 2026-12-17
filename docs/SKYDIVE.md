# Skydive

Part of OpenPhoneUse from 1.0.0. It is optional: nothing connects until you sign in to it and give it an instruction.

OpenAI Skydive watches the screen as video, listens to the microphone, and answers by drawing on the screen and operating the phone. OpenAI ships it for macOS. OpenPhoneUse connects Android to it the way [freefall](https://github.com/colonelpanic8/freefall) does (MIT, Copyright (c) 2026 Ivan Malison; notice in [`LICENSE-freefall`](../app/src/main/java/com/phoneuse/skydive/LICENSE-freefall)).

## Before you use it

- **It is unofficial.** It uses an endpoint OpenAI has not published, and the request identifies itself as the macOS client. It can stop working at any time, and OpenAI could restrict the account you sign in with.
- **It sends a lot.** During a session, everything on screen in other apps goes to OpenAI, and so does the microphone while you talk. Nothing is sent while OpenPhoneUse itself is in front.
- **It needs a ChatGPT plan with Skydive** and uses that plan's limits. Its sign-in is separate from the app's own ChatGPT sign-in.

## Use

1. Turn on the OpenPhoneUse accessibility service.
2. Tap the blue orb at the top of the chat. The first time it opens Skydive's own settings (sign-in, microphone, quick settings tile); after that it floats the orb over your other apps. The tile does the same from any app, and **Settings → Skydive** opens those settings again.
3. Use the orb:
   - **Tap** it to open the panel: type an instruction, or press **Talk**.
   - **Hold** it to start or stop talking at once.
   - **Drag** it anywhere; it settles on the nearer edge.
   - **Stop** in the panel ends the session and leaves the orb. **✕** takes the orb away too.

Nothing connects while the orb only floats: the first instruction starts a session, and later ones go to the same session. A session with no activity ends after 3 minutes, or 5 while you are talking, because an open session counts toward your plan even when nothing happens. Typing needs no microphone permission, and the microphone is opened only while you talk.

The orb hides over OpenPhoneUse itself, on the lock screen, and during a normal task.

Each time the orb comes up, its sessions are kept as one new conversation: what you typed, what Skydive answered and what it did. Spoken instructions are not transcribed. **Show chat** in the panel opens it, and there a message you type during a session is passed on. Skydive gets only that session's messages. A later normal message in that conversation does see them, and treats Skydive's replies as text you did not write.

**Offline check** runs a fixed script inside the app, with no account and no network, to test capture, drawing, the confirmation and gestures.

## How it is put together

| Part | File (`app/src/main/java/com/phoneuse/skydive/`) |
|---|---|
| Protocol, WebRTC and sign-in, ported from freefall | `SkydiveAgent`, `SkydiveCommands`, `SkydivePeer`, `SkydiveSignaling`, `auth/` |
| Screen capture and gestures through the accessibility service | `AccessibilitySkydiveSession` |
| What may run, and what asks first | `SkydiveSafety` |
| The floating orb, its panel and the confirmation | `SkydiveBubble` |
| Opening it from outside the app | `SkydiveLaunch` (the tile) |
| Start, stop, and giving way to normal tasks | `SkydiveRuntime`, `SkydiveService` |
| Sessions as chat messages | `SkydiveChat` |

- **Confirmation.** Taps, long presses and slides are checked against risk words on the screen (`SkydiveKeywords`, `PointRisk`), and every match asks. Only Skydive does this: it sends bare coordinates and cannot say how risky a step is, while the agent's model declares that itself. Enter in a filled field that is not a search asks with its text. Password, card and ID fields are refused. A control with no readable label cannot be recognised.
- **The orb.** On Android 14 and newer, the app under the orb is captured on its own and painted into the video, and gestures pass through it, so it never blocks Skydive. Where that is not possible, it moves aside and Skydive looks again. While you type in the panel, Skydive waits.
- **The microphone service** runs for as long as the orb floats, because Android lets an app use the microphone over other apps only from a service started while the app was on screen. It records nothing by itself.
- **A session ends** when the screen locks, rotates or folds, when an app blocks capture, or when a normal OpenPhoneUse task starts.
