# PriorityCall Executable Hardware Validation Checklist

## 0. Build & Artifact Reference
- **Debug APK**: `/Users/apple/Desktop/ANTIGRAVITY/PriorityCall/app/build/outputs/apk/debug/app-debug.apk`
  - SHA-256: `9090c5a65483070dba11d78901a959d9f4e3984734f0df9834395dafd28ec8c6`
- **Release AAB (Play Store Track)**: `/Users/apple/Desktop/ANTIGRAVITY/PriorityCall/app/build/outputs/bundle/release/app-release.aab`
  - SHA-256: `e42c7b67ff26f30defb66afbba15a52c0f13597ec311b8e2e76f41f235741be4`
- **Testing Rule**: All checklist items are marked **Pending** until an authorized human tester conducts physical tests on real hardware and enters timestamps, device details, and pass/fail observations in `device_validation_results.md`.

---

## 1. Multi-Device Default Dialer Role Grant

### 1.1 Samsung Device (One UI 6+ / Android 14+)
- [ ] **Pending** — Clean install via ADB (`adb install -r ...`); verify app opens and explanatory rationale dialog appears before system prompt.
- [ ] **Pending** — Confirm "Proceed" launches system role sheet without OEM Auto Blocker rejection; grant `ROLE_DIALER`.
- [ ] **Pending** — Verify home screen warning card dismisses and auto-answer master switch becomes accessible.
- [ ] **Pending** — Sideload scenario: Sideload APK via file manager/messaging; verify "Blocked?" assistance dialog appears, opens App Info, and allows enabling "Restricted settings".

### 1.2 Non-Samsung Device (Google Pixel / Xiaomi HyperOS / OnePlus ColorOS)
- [ ] **Pending** — Install on second OEM device (Pixel / Xiaomi / OnePlus); launch PriorityCall.
- [ ] **Pending** — Verify prominent rationale dialog displays before system dialog.
- [ ] **Pending** — Grant `ROLE_DIALER` via native system picker; verify role state refreshes immediately.
- [ ] **Pending** — Verify OEM-specific background settings (e.g. HyperOS Autostart / Pixel battery optimization).

---

## 2. Incoming Call Handling & Auto-Answer

### 2.1 Trusted Contact Auto-Answer
- [ ] **Pending** — Add secondary test phone number as a **Trusted Contact** with a 3-second auto-answer delay.
- [ ] **Pending** — Place incoming call from trusted number while phone is unlocked.
- [ ] **Pending** — Verify phone rings for configured 3-second window, then automatically executes `Call.answer()` without manual touch.
- [ ] **Pending** — Verify in-call screen (`InCallActivity`) presents with caller's contact name, number, and "In call" status.

### 2.2 Unknown / Non-Trusted Caller Handling
- [ ] **Pending** — Place incoming call from a phone number NOT in the trusted list.
- [ ] **Pending** — Verify auto-answer does NOT trigger.
- [ ] **Pending** — Verify standard incoming call UI appears with manual Answer and Reject buttons.
- [ ] **Pending** — Tap Reject; verify call terminates without interfering with background services.

---

## 3. Call Controls, Audio Routing, & Keypad

### 3.1 Live Timer & Active State
- [ ] **Pending** — Verify duration timer begins counting strictly when `Call.STATE_ACTIVE` is established.
- [ ] **Pending** — Verify timer increments accurately every 1 second without drifting or lagging.

### 3.2 Microphone Mute
- [ ] **Pending** — Tap Mute button; verify button highlights as active.
- [ ] **Pending** — Speak into device microphone; confirm remote caller hears complete silence.
- [ ] **Pending** — Tap Mute again; confirm remote caller can hear voice clearly again.

### 3.3 Audio Routing (Earpiece & Speakerphone)
- [ ] **Pending** — Verify default call audio routes to handset earpiece.
- [ ] **Pending** — Tap Speaker button; verify audio immediately transfers to loudspeaker and button indicates active.
- [ ] **Pending** — Tap Speaker button again; verify audio returns to earpiece.

### 3.4 Bluetooth & Wired Headset Integration
- [ ] **Pending** — Pair a Bluetooth headset (or connect wired headset) during or prior to call.
- [ ] **Pending** — Verify audio route icon and label dynamically display "Bluetooth" / "Headset".
- [ ] **Pending** — Verify call audio routes to headset and microphone input captures from headset.

### 3.5 12-Key DTMF Dialpad & Tone Safety
- [ ] **Pending** — Tap Keypad button; verify 12-key DTMF keypad (0–9, *, #) expands cleanly below call status.
- [ ] **Pending** — Press and hold a digit (e.g. '5'); verify DTMF tone is transmitted to remote party / IVR system.
- [ ] **Pending** — Release digit; verify tone terminates immediately without lingering.
- [ ] **Pending** — Drag finger off key during press; verify tone terminates safely via `try ... finally`.
- [ ] **Pending** — Tap Keypad button to close; verify dialpad collapses without affecting active call or audio route.

---

## 4. Call Termination & Disconnect Lifecycle

### 4.1 Local User Hangup
- [ ] **Pending** — Tap "End Call" on test device; verify `Call.disconnect()` executes immediately.
- [ ] **Pending** — Verify status switches to "Call ended", timer freezes, and screen dismisses within 1 second.

### 4.2 Remote Party Hangup (Defect Verification)
- [ ] **Pending** — While call is active, terminate the call from the remote caller's phone.
- [ ] **Pending** — Verify `Call.Callback.onStateChanged` receives `STATE_DISCONNECTED`.
- [ ] **Pending** — Verify timer stops immediately, status displays "Call ended", and in-call screen dismisses cleanly.
- [ ] **Pending** — Verify no zombie coroutine or background timer loop continues running after dismissal.

---

## 5. Priority Arbitration & Competing Calls

### 5.1 Competing Call While Active
- [ ] **Pending** — Establish an active call with Contact A.
- [ ] **Pending** — While Contact A is on the line, initiate incoming call from Contact B.
- [ ] **Pending** — Verify ActiveCallLock blocks Contact B from auto-answering over Contact A.
- [ ] **Pending** — Verify Contact B call is queued or handled per priority arbitration rules without dropping Contact A.

### 5.2 Simultaneous Incoming Calls
- [ ] **Pending** — Trigger two incoming calls simultaneously from two different test phones.
- [ ] **Pending** — Verify higher-priority contact is processed first and lower-priority call does not collide.

---

## 6. System Integration, Power, & Environment States

### 6.1 Lock Screen & Screen-Off Wakeup
- [ ] **Pending** — Lock phone screen and put device to sleep (screen off).
- [ ] **Pending** — Place incoming call from trusted contact.
- [ ] **Pending** — Verify screen wakes up, displays `InCallActivity` over lock screen (`showWhenLocked`, `turnScreenOn`), and auto-answers without requiring PIN entry.

### 6.2 Do Not Disturb (DND) Mode
- [ ] **Pending** — Enable Android system Do Not Disturb (DND) mode.
- [ ] **Pending** — Place incoming call from trusted contact; verify auto-answer logic executes as configured.

### 6.3 Exact-Alarm Fallbacks & Session Expiry
- [ ] **Pending** — Start a temporary session (e.g. 1-hour session or pause for 1 hour).
- [ ] **Pending** — Verify exact alarm is scheduled via `AlarmManager`.
- [ ] **Pending** — Allow session to expire; verify `SessionExpiryReceiver` triggers, disables auto-answer, and posts alert notification.

### 6.4 Device Reboot Recovery
- [ ] **Pending** — Enable auto-answer with an active session expiry time.
- [ ] **Pending** — Reboot the physical device.
- [ ] **Pending** — Unlock device; verify `BootReceiver` restores session expiry alarm and app state remains consistent.

---

## 7. Event History & Notification Persistence

### 7.1 Event Logging
- [ ] **Pending** — Open PriorityCall History tab after test calls.
- [ ] **Pending** — Verify all call events are logged with correct caller name, number hash, timestamp, duration, and outcome (`AUTO_ANSWERED`, `COMPLETED`, or manual outcome).
- [ ] **Pending** — Verify filter chips (All, Auto Answered, Missed, Declined, Priority) correctly filter the inbox.

### 7.2 System Notifications
- [ ] **Pending** — Verify notification posted on auto-answered call with caller details.
- [ ] **Pending** — Verify notification posted on call completion with accurate duration.
- [ ] **Pending** — In Android Settings, temporarily revoke `ROLE_DIALER`; verify PriorityCall posts "Auto-Answer Disabled" alert and resets switch safely.
