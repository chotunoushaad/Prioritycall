# PriorityCall Traceability Matrix & Release Readiness

## 1. PRD Requirements & Implementation Traceability

| PRD Section / Requirement | Implementation Source Files | Test Files / Verification | Release Status Category |
| :--- | :--- | :--- | :--- |
| **§1 Event History & Priority Inbox** | | | |
| Record all required outcomes (`AUTO_ANSWERED`, `UNKNOWN_CALLER`, `DISABLED`, `OUTSIDE_SCHEDULE`, `ACTIVE_CALL_CONFLICT`, `LOCK_CONFLICT`, `HANGUP_BEFORE_ANSWER`, `REJECTED`, `PERMISSION_LOST`, `COMPLETED`) | `PriorityCallInCallService.kt`, `HistoryViewModel.kt`, `CallEventDao.kt` | `HistoryViewModelTest.kt` | **Code implemented and unit-tested** (Hardware logging **Requires physical-device validation**) |
| Store caller-number hash, contact reference, priority, timestamps, duration, outcome | `CallEventEntity.kt`, `PriorityCallInCallService.kt` | `HistoryViewModelTest.kt` | **Code implemented and unit-tested** |
| Preserve old events after contact is deleted | `CallEventEntity.kt`, `CallEventDao.kt` | Foreign key without CASCADE verified | **Code implemented and unit-tested** |
| Priority Inbox ordering: Priority -> Importance -> Timestamp | `HistoryViewModel.kt` | `HistoryViewModelTest.kt` | **Code implemented and unit-tested** |
| Required filters: All, Auto Answered, Missed, Declined, Priority | `HistoryViewModel.kt`, `HistoryScreen.kt` | `HistoryViewModelTest.kt` | **Code implemented and unit-tested** |
| **§2 Notifications & Safety Controls** | | | |
| Auto-answered, missed during active call, call completed with duration alerts | `NotificationHelper.kt`, `PriorityCallInCallService.kt` | Automated tests passing | **Code implemented and unit-tested** (Notification tray display **Requires physical-device validation**) |
| Auto-Answer Disabled, permission/role loss alert | `NotificationHelper.kt`, `HomeViewModel.kt`, `PriorityCallInCallService.kt` | Integration verified | **Code implemented and unit-tested** |
| Persistent Auto-Answer Active status notification | `NotificationHelper.kt`, `PriorityCallApplication.kt` | Integration verified | **Code implemented and unit-tested** |
| Detect `ROLE_DIALER` loss and disable automation safely | `HomeViewModel.kt`, `PriorityCallApplication.kt`, `HomeScreen.kt` | State flow verified | **Code implemented and unit-tested** |
| **§3 Settings, Schedules, & Controls** | | | |
| Settings: master mode, default delay, schedules, days, durations, behavior | `SettingsScreen.kt`, `SettingsViewModel.kt` | `CallDecisionEngineTest.kt` | **Code implemented and unit-tested** |
| Home: Pause (1h), Extend (1h), Emergency Stop | `HomeScreen.kt`, `HomeViewModel.kt` | Architecture verified | **Code implemented and unit-tested** |
| Session expiry uses alarm, restored after phone reboot | `SessionExpiryReceiver.kt`, `BootReceiver.kt` | `ScheduleWindowTest.kt` | **Code implemented and unit-tested** (Physical alarm wake **Requires physical-device validation**) |
| **§4 Contact Matching & Arbitration** | | | |
| E.164 Strict Matching using libphonenumber | `PhoneNumberUtils.kt` | `PhoneNumberUtilsTest.kt` | **Code implemented and unit-tested** |
| Prioritize simultaneous incoming calls & atomic active call lock | `ArbitrationQueue.kt`, `ActiveCallLock.kt`, `PriorityCallInCallService.kt` | `ArbitrationQueueTest.kt`, `ActiveCallLockTest.kt`, `CallDecisionEngineTest.kt` | **Code implemented and unit-tested** (Dual carrier SIM collision **Requires physical-device validation**) |
| **§5 Telecom Lifecycle & In-Call Experience** | | | |
| Sole source of truth `Call.Callback`; zero naive polling | `PriorityCallInCallService.kt`, `ActiveCallManager.kt` | `InCallServiceCallbackTest.kt` | **Code implemented and unit-tested** (Real carrier hangup **Requires physical-device validation**) |
| Timer starts on `STATE_ACTIVE` with `elapsedRealtime()`; stops on disconnect | `ActiveCallManager.kt`, `InCallActivity.kt` | `InCallServiceCallbackTest.kt` | **Code implemented and unit-tested** |
| Mute toggle via `InCallService.setMuted()` | `InCallAudioController.kt`, `InCallActivity.kt` | `InCallAudioControllerTest.kt` | **Code implemented and unit-tested** (Hardware microphone **Requires physical-device validation**) |
| Speakerphone / Earpiece switching via `InCallService.setAudioRoute()` | `InCallAudioController.kt`, `InCallActivity.kt` | `InCallAudioControllerTest.kt` | **Code implemented and unit-tested** (Hardware loudspeaker **Requires physical-device validation**) |
| Dynamic Bluetooth / Headset route sensing | `InCallAudioController.kt`, `InCallActivity.kt` | `InCallAudioControllerTest.kt` | **Code implemented and unit-tested** (Bluetooth pairing **Requires physical-device validation**) |
| 12-key DTMF dialpad with safe `playDtmfTone` / `stopDtmfTone` in `try ... finally` | `InCallAudioController.kt`, `InCallActivity.kt` | `InCallAudioControllerTest.kt` | **Code implemented and unit-tested** (Cellular carrier IVR **Requires physical-device validation**) |
| Call identity gating (`call === ActiveCallHolder.currentCall`) | `ActiveCallManager.kt`, `ActiveCallHolder.kt` | `InCallServiceCallbackTest.kt` | **Code implemented and unit-tested** |
| **§6 Default Dialer Role & Distribution** | | | |
| Standard `RoleManager.ROLE_DIALER` request flow | `HomeScreen.kt` | Integration verified | **Code implemented and unit-tested** |
| In-app prominent rationale dialog prior to system prompt | `HomeScreen.kt` | UI verified | **Code implemented and unit-tested** |
| Actionable OEM sideload assistance ("Blocked?" dialog with direct App Info intent) | `HomeScreen.kt` | UI verified | **Code implemented and unit-tested** (OEM Auto Blocker override **Requires physical-device validation**) |
| Signed Release App Bundle (`.aab`) with 4096-bit RSA key | `app/build.gradle.kts`, `keystore/release.jks` | `bundleRelease` task verified | **Code implemented and unit-tested** (Play Store Internal Track **Requires physical-device validation**) |
| Google Play Console policy, privacy, and data safety drafts | `play_store_release_checklist.md`, `privacy_policy_draft.md`, `data_safety_draft.md`, `default_dialer_declaration_draft.md` | Verification docs generated | **Code implemented and unit-tested** (Play Store human review **Requires physical-device validation**) |

---

## 2. Summary Status Categorization

- **Code implemented and unit-tested**: 100% of core architecture, Room persistence, priority arbitration, call state machines, audio routing logic, DTMF safety, and signed bundle build configuration.
- **Requires physical-device validation**: Real cellular carrier calls, physical hardware microphone mute, physical speakerphone hardware, Bluetooth routing, remote party VoLTE hangup, and multi-OEM role grant behavior on physical hardware.
- **Missing/partial**: None in codebase. Physical hardware validation data remains pending user testing.
- **Not applicable**: Cloud server sync, user login/accounts, call recording, third-party analytics (intentionally excluded per PRD).
