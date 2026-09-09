# Privacy Policy for PriorityCall

**Effective Date:** September 9, 2026  
**Last Updated:** September 9, 2026  

> [!IMPORTANT]
> **DRAFT NOTICE & PUBLIC HOSTING REQUIREMENT**:
> This document is a local draft. The Google Play Console requires a live, publicly accessible **HTTPS URL** (e.g. `https://prioritycall.app/privacy` or a public GitHub Pages URL like `https://<username>.github.io/PriorityCall/privacy.html`).
> The project owner must publish this text to a public HTTPS web page before submitting the app in the Google Play Console.

PriorityCall (“we”, “our”, or “the application”) is committed to protecting your privacy. This Privacy Policy outlines how PriorityCall accesses, processes, and stores data when you use the app.

---

### 1. Fundamental Privacy Principle: On-Device Processing

PriorityCall operates on a **strictly local, on-device architecture**. The app does **not** maintain remote servers, user accounts, cloud databases, or third-party telemetry services. All call analysis, contact matching, and priority handling occur entirely within the local hardware of your Android device.

---

### 2. Information We Access and How It Is Used

#### A. Phone Contacts (`READ_CONTACTS`)
- **Purpose**: PriorityCall accesses your device contacts solely to allow you to select and add specific contacts to your "Trusted Contacts" list.
- **Scope**: Only the contacts you explicitly choose to import are stored in the local application database. We do not access, export, or sync your entire address book.
- **Transmission**: Contact names and phone numbers are **never** transmitted off your device or shared with any third party.

#### B. Telephony & In-Call Operations (`InCallService`, `ROLE_DIALER`)
- **Purpose**: PriorityCall acts as an Android Telecom Default Phone application to identify incoming caller numbers, evaluate priority rules, answer approved priority calls automatically, and display an accessible in-call control interface.
- **Call Audio**: PriorityCall routes live call audio directly through the Android Telecom hardware stream (earpiece, speakerphone, or Bluetooth headset). **PriorityCall does NOT record, capture, process, store, or transmit call audio or voice conversations under any circumstances.**
- **Caller Numbers**: Incoming phone numbers are normalized locally into E.164 format and matched against your local trusted database. Non-trusted calls are either presented with standard manual controls or ignored based on your settings.

#### C. Notifications (`POST_NOTIFICATIONS`)
- **Purpose**: On Android 13 and above, PriorityCall requests notification access to alert you when an incoming call has been auto-answered, when an active session has expired, or if default phone status is lost.
- **Content**: Notification content is generated locally and does not transmit data externally.

#### D. Device Alarms & Boot Receiver (`SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`)
- **Purpose**: Used strictly to restore your temporary auto-answer schedules (e.g. 1-hour sessions or pause intervals) if your device restarts.

---

### 3. Data Storage, Retention, and Deletion

- **Local Database**: All settings, trusted contacts, and call history events are stored locally in an encrypted/sandboxed SQLite database on your device managed by Android Room.
- **Call Event History**: PriorityCall records local call history entries (timestamp, caller number hash or contact name, duration, and outcome such as `AUTO_ANSWERED` or `COMPLETED`).
- **User Control & Deletion**:
  - You may delete any contact or clear your entire call event history at any time directly within the app settings.
  - Uninstalling the application or selecting "Clear Data" in Android system settings permanently and irreversibly erases all stored data.

---

### 4. Third-Party Sharing and Tracking

- **No Third-Party Analytics**: PriorityCall contains no Google Analytics, Firebase Analytics, Mixpanel, or behavioral tracking SDKs.
- **No Advertisements**: PriorityCall is ad-free and contains no advertising SDKs or tracking pixels.
- **No Data Brokers**: We never sell, rent, license, or disclose your personal data, phone numbers, or calling history to third parties.

---

### 5. Operating System and Enterprise Limitations

- Modern Android versions (Android 13, 14, 15) and OEM layers (Samsung One UI, Xiaomi HyperOS, ColorOS) enforce security boundaries on default phone applications.
- Devices managed by enterprise policies (MDM / EMM / Android Enterprise), corporate Knox policies, or parental controls (Google Family Link) may restrict or disallow changing the default phone application. PriorityCall cannot bypass administrative or OEM restrictions.

---

### 6. Contact Information

If you have any questions or concerns regarding this Privacy Policy or PriorityCall’s on-device data handling practices, please contact:

**Developer Support**: `support@prioritycall.app`  
**Application**: PriorityCall (`com.prioritycall`)
