# PriorityCall Open Gaps

List of unresolved requirements and current status.

- **Exact alarms and lifecycle safety (Phase 2)**: [COMPLETED] Alarm setup for pause/resume and temporary sessions now handles `SCHEDULE_EXACT_ALARM` permissions logic.
- **Real call arbitration (Phase 3)**: [COMPLETED] Prevent duplicate operations with `ActiveCallLock` integrated into the `Call.answer()` and `InCallActivity` paths. Arbitration Queue strictly enforces Priority.
- **Device Validation (Phase 5)**: Actual telecom connections and behaviors need to be manually validated on a physical device.


- **Remote Disconnect Tracking**: [CODE COMPLETE / PENDING HARDWARE] `Call.Callback` logic implemented and verified via unit tests; awaiting real-world VoLTE/cellular hangup confirmation on hardware.
- **Sideloading Restricted Settings & Role Protection**: [RESOLVED IN CODE / DOCUMENTED] Handled via an in-app "Blocked?" dialog with a direct shortcut to system App Info (`ACTION_APPLICATION_DETAILS_SETTINGS`). The master toggle is safety-gated to prevent automation when the role is missing.
- **Production Release Signing & AAB**: [COMPLETED] Signed release bundle `app-release.aab` generated with 4096-bit RSA certificate using secure `local.properties` / environment variable credential loading.
- **In-Call Controls & Audio Routing Validation**: [CODE COMPLETE / PENDING HARDWARE] Mute, speaker, Bluetooth routing, and DTMF dialpad implemented and 100% unit-tested; awaiting physical hardware carrier verification.
- **Target SDK Compliance for Production**: [INTERNAL TESTING READY / PRODUCTION PENDING OFFLINE SDK] `targetSdk = 34` is 100% accepted on Google Play Internal Testing tracks. Upgrading to SDK 35/36 for Production requires internet connectivity on the build host to download `platforms/android-35` via SDK Manager.
- **Physical Device Validation (Play Store Channel)**: [PENDING TESTER EXECUTION] Complete 7-section checklist in `device_validation_checklist.md` across Samsung One UI 6+ and secondary OEM devices installed via the Play Store Internal Testing track.
- **Google Play Console Submission**: [READY FOR OWNER ACTION] Release bundle `app-release.aab` verified; privacy policy draft, data safety draft, and default dialer declaration drafts ready for Play Console Internal Testing upload.



