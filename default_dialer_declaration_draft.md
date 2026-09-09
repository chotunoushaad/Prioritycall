# Google Play Default Dialer (`ROLE_DIALER`) Declaration Draft

This document provides the official declaration text, technical rationale, policy justifications, and video demonstration requirements needed for the **Sensitive Permissions and APIs / Default Handler** policy review in the **Google Play Console** for **PriorityCall** (`com.prioritycall`).

---

## 1. Core Functionality Declaration

### Play Console Question: Primary Purpose of the App
**Selected Category**: Default Phone App / Telecom Call Management (`ROLE_DIALER`).

### Play Console Field: Core Functionality Description
> **Official Declaration Text**:  
> *"PriorityCall is a specialized telecom utility designed to ensure urgent and emergency calls from user-designated trusted contacts are never missed. The app’s primary and core functionality is automated, hands-free answering of incoming phone calls from whitelisted contacts after a user-configured delay, accompanied by an accessible active in-call interface (speakerphone, mute, and DTMF dialpad controls).*
>
> *Under Android’s security and Telecom framework (API 29+), an application cannot bind to `android.telecom.InCallService` to receive incoming calls, execute `Call.answer()`, or present an active in-call interface without holding `RoleManager.ROLE_DIALER`. Without this role, the core functionality of PriorityCall is technically impossible."*

---

## 2. Technical Justification & Feature Interdependence

| Architectural Component | Why `ROLE_DIALER` is Strictly Mandatory | Impact if `ROLE_DIALER` is Denied |
| :--- | :--- | :--- |
| **`InCallService` Binding** | Android Telecom requires `ROLE_DIALER` to bind a third-party `InCallService` declaring `IN_CALL_SERVICE_UI = true`. | App never receives incoming call sessions; cannot inspect incoming caller number. |
| **`Call.answer()` Execution** | Telecom restricts automated answering permissions strictly to the active default phone app. | The app cannot answer the incoming emergency call; auto-answer fails completely. |
| **`InCallActivity` Presentation** | The system delegates in-call UI presentation over the lock screen to the default dialer. | Screen remains blank or shows OEM dialer without priority controls. |
| **Hardware Audio Control** | `InCallService.setAudioRoute()` and `setMuted()` require active default dialer session binding. | Cannot toggle loudspeaker or mute microphone during urgent calls. |

---

## 3. Prominent In-App Disclosure & User Consent

In accordance with Google Play's Prominent Disclosure & Consent requirements:
1. **No Silent Role Requests**: PriorityCall never requests `ROLE_DIALER` at boot or immediately upon application launch.
2. **Pre-Prompt Rationale Dialog**: When the user taps "Grant Default Phone Role" on the Home Screen, an explicit rationale dialog is displayed:
   > *"Set Default Phone App: PriorityCall must be set as your default phone app so it can automatically intercept and answer calls from your trusted contacts. All call matching is processed locally on your device. If you decline, auto-answering will remain disabled."*
3. **Explicit Consent & Decline Path**:
   - Tapping "Proceed" launches the system role prompt (`RoleManager.createRequestRoleIntent`).
   - Tapping "Cancel" dismisses the dialog and keeps automation safely disabled.

---

## 4. Policy Review Video & Evidence (Recommended Preparation for Review Inquiries)

*Official Policy Clarification*: Under Google Play's Permissions Declaration Policy, an in-form video link is strictly mandatory when requesting restricted **Call Log or SMS runtime permissions** (`READ_CALL_LOG`, `WRITE_CALL_LOG`, `PROCESS_OUTGOING_CALLS`, `READ_SMS`, `SEND_SMS`). PriorityCall **does not request any Call Log or SMS permissions**, so a video link is not an automated form requirement for the initial Internal Testing track upload.

However, Google Play policy reviewers frequently request video evidence during manual compliance reviews or appeals for apps declaring the **Default Phone App (ROLE_DIALER)** core functionality. Having this demonstration video recorded and ready on an unlisted link (YouTube or Google Drive) avoids review delays:

### Recommended Video Script (Duration: ~60–90 seconds)
1. **Scene 1: App Launch & Clean State** (0:00 – 0:15)
   - Launch PriorityCall on a physical device.
   - Show the initial Home Screen displaying the "Default Phone Role Required" card.
2. **Scene 2: Prominent Rationale & Role Grant** (0:15 – 0:30)
   - Tap "Grant Default Phone Role".
   - Show the in-app rationale dialog explaining why the role is required.
   - Tap "Proceed". Show the native Android system dialog (*"Set PriorityCall as your default phone app?"*).
   - Select PriorityCall and confirm "Set as default".
   - Show the Home Screen updating: warning card dismisses, master switch turns active.
3. **Scene 3: Trusted Contact Setup** (0:30 – 0:45)
   - Navigate to the Trusted Contacts tab.
   - Show a test phone number added as a trusted contact with a 3-second auto-answer delay.
4. **Scene 4: Live Incoming Call & Auto-Answer** (0:45 – 1:10)
   - Place a live cellular call to the test device from the trusted phone.
   - Show the device ringing for 3 seconds, then automatically answering without human touch.
   - Show `InCallActivity` rendering live with caller details, active timer, mute button, speaker button, and 12-key DTMF keypad.
   - Demonstrate pressing a DTMF key and toggling speakerphone.
5. **Scene 5: Remote Disconnect & History Verification** (1:10 – 1:25)
   - End the call from the remote caller's phone.
   - Show the timer stopping immediately, status displaying "Call ended", and the screen dismissing cleanly within 1 second.
   - Open History tab to show the completed call event logged with duration and `AUTO_ANSWERED` outcome.

---

## 5. Device & Policy Boundaries Disclosure

In Google Play Console declarations, state clearly:
- **Enterprise / Work Profiles**: Devices managed by enterprise MDM / EMM policies or Samsung Knox may prevent non-admin users from changing default phone applications.
- **Parental Controls**: Accounts managed via Google Family Link may require guardian authorization.
- PriorityCall respects all operating system and administrative boundaries and does not attempt to bypass MDM or parental controls.
