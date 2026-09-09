# OEM Role Restriction & Sideload Behavior Test Matrix

## Overview

This matrix documents the real-world behavior of modern Android OEM distributions when an application requests the sensitive **Default Phone (`ROLE_DIALER`)** role across three primary distribution channels:
1. **Untrusted Sideload**: APK shared via messaging apps (WhatsApp, Telegram), web browser downloads (Chrome, Samsung Internet), or local file managers (My Files, Files by Google).
2. **Authorized Developer Channel**: Direct installation via Android Studio or `adb install -r <apk>` over a USB/Wi-Fi developer session (`com.android.shell`).
3. **Trusted Store Channel**: Distribution via Google Play Store (Internal Testing track or Production) with native session package installation (`com.android.vending`).

---

## 1. Multi-OEM Role Grant Behavior Matrix

| OEM & OS Layer | Android Version | Distribution Channel | System Dialog / Prompt Observed | Role-Grant Result | Device-Specific Remediation / User Action If Blocked |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Samsung (One UI 6.0 / 6.1)** | Android 14 / 15 | **Untrusted Sideload** (WhatsApp / My Files) | *"App was denied access to be default Phone app. For your security, this setting is currently unavailable."* OR *"This app requests sensitive permissions, which could put your personal information at risk."* | **HARD BLOCKED** by default. System dialog will not allow selecting PriorityCall. | 1. Go to **Settings > Apps > PriorityCall**.<br>2. Tap **Three Dots (⋮)** in top-right.<br>3. Tap **Allow restricted settings**.<br>4. Enter Lock Screen PIN / Fingerprint.<br>5. Return to app and tap **Grant**.<br>*(If Auto Blocker is enabled: **Settings > Security and privacy > Auto Blocker** -> Turn Off temporarily).* |
| **Samsung (One UI 6.0 / 6.1)** | Android 14 / 15 | **Developer ADB** (`adb install`) | Standard system dialog: *"Set PriorityCall as your default phone app?"* with radio button selection. | **SUCCESSFUL**. Role granted directly without restricted-settings prompt. | None. ADB session (`UID 2000`) bypasses sideload restriction heuristics. |
| **Samsung (One UI 6.0 / 6.1)** | Android 14 / 15 | **Google Play** (Internal Testing) | Standard system dialog: *"Set PriorityCall as your default phone app?"* | **SUCCESSFUL**. Clean, 1-tap approval. | None. Package installer is verified `com.android.vending`. |
| **Samsung (One UI 5.0 / 5.1)** | Android 13 | **Untrusted Sideload** | *"Restricted setting: For your security, this setting is currently unavailable."* | **BLOCKED** until unrestricted. | Go to **Settings > Apps > PriorityCall > (⋮) > Allow restricted settings**. |
| **Samsung (One UI 5.0 / 5.1)** | Android 13 | **Developer ADB** | Standard Default Phone selection sheet. | **SUCCESSFUL**. | None. |
| **Samsung (One UI 5.0 / 5.1)** | Android 13 | **Google Play** | Standard Default Phone selection sheet. | **SUCCESSFUL**. | None. |
| **Google Pixel (Pixel UI)** | Android 14 / 15 | **Untrusted Sideload** (Chrome / Files) | *"Restricted setting: For your security, this setting is currently unavailable."* | **BLOCKED**. Role dialog grayed out or fails to list app. | 1. Long press app icon > **App info** (or **Settings > Apps > PriorityCall**).<br>2. Tap **Three Dots (⋮)** in top-right.<br>3. Tap **Allow restricted settings**.<br>4. Confirm device biometric/PIN.<br>5. Reopen PriorityCall and tap **Grant**. |
| **Google Pixel (Pixel UI)** | Android 14 / 15 | **Developer ADB** | Native Pixel default app picker modal sheet. | **SUCCESSFUL**. | None. |
| **Google Pixel (Pixel UI)** | Android 14 / 15 | **Google Play** (Internal Testing) | Native Pixel default app picker modal sheet. | **SUCCESSFUL**. | None. |
| **Xiaomi / POCO / Redmi (HyperOS 1.0 / 2.0)** | Android 14 / 15 | **Untrusted Sideload** | *"HyperOS Security Warning: High-risk application attempting to replace default telephony system."* (10-second countdown timer). | **BLOCKED / WARNING**. User must accept risk warning. | 1. Wait out 10-second countdown on Security app sheet.<br>2. Check "I am aware of the risks" and tap **OK**.<br>3. In HyperOS **Settings > Apps > Manage Apps > PriorityCall**:<br>   - Enable **Autostart**.<br>   - Set **Battery saver** to **No restrictions**.<br>   - Enable **Display pop-up windows while running in the background**. |
| **Xiaomi / POCO / Redmi (HyperOS / MIUI 14)** | Android 13 / 14 | **Developer ADB** | May prompt *"Install via USB"* and *"USB debugging (Security settings)"* confirmation on device. | **SUCCESSFUL** (once developer options permit ADB permissions). | Enable **USB debugging (Security settings)** in Developer Options; authenticate with Mi Account if prompted. |
| **Xiaomi / POCO / Redmi (HyperOS / MIUI 14)** | Android 13 / 14 | **Google Play** | Standard HyperOS default app confirmation sheet. | **SUCCESSFUL**. | None. Play Store installation trusted by MIUI/HyperOS Security daemon. |
| **OnePlus / OPPO / Realme (OxygenOS / ColorOS 13 / 14)** | Android 13 / 14 | **Untrusted Sideload** | *"Security Risk: This app requests system-level telephony access. Sourced from unknown installer."* | **BLOCKED**. "Set as default" disabled. | 1. Navigate to **Settings > Apps > App management > PriorityCall**.<br>2. Tap top-right **(⋮) > Allow restricted settings**.<br>3. Authenticate with fingerprint/passcode.<br>4. In **Battery usage**, enable **Allow background activity** and **Allow auto-launch**. |
| **OnePlus / OPPO / Realme (OxygenOS / ColorOS 13 / 14)** | Android 13 / 14 | **Developer ADB** | Standard ColorOS Default App dialog. | **SUCCESSFUL**. | None. |
| **OnePlus / OPPO / Realme (OxygenOS / ColorOS 13 / 14)** | Android 13 / 14 | **Google Play** | Standard ColorOS Default App dialog. | **SUCCESSFUL**. | None. |
| **Vivo / iQOO (Funtouch OS 13 / 14 / OriginOS)** | Android 13 / 14 | **Untrusted Sideload** | *"iManager Alert: Sensitive permission interception. Default dialer replacement prevented."* | **HARD BLOCKED**. Role sheet blocked until authenticated. | 1. Open **iManager** app on Vivo phone.<br>2. Go to **Security detection > Risk management**.<br>3. Select **PriorityCall** and tap **Add to trust list**.<br>4. In **Settings > Apps > PriorityCall > (⋮)**, tap **Allow restricted settings**.<br>5. Enter Vivo Account password or phone PIN. |
| **Vivo / iQOO (Funtouch OS 13 / 14 / OriginOS)** | Android 13 / 14 | **Developer ADB** | Standard Funtouch default app dialog. | **SUCCESSFUL**. | Confirm ADB installation prompt if prompted on screen. |
| **Vivo / iQOO (Funtouch OS 13 / 14 / OriginOS)** | Android 13 / 14 | **Google Play** | Standard Funtouch default app dialog. | **SUCCESSFUL**. | None. |

---

## 2. OEM Special Background & Telecom Caveats

Even after `ROLE_DIALER` is granted, certain aggressive OEM battery savers can terminate background services or kill `InCallService` bindings if the app is not whitelisted:

### Samsung One UI
- **Sleeping Apps Whitelist**: Ensure PriorityCall is added to **Never sleeping apps** (*Settings > Battery > Background usage limits > Never sleeping apps*).
- **Auto Blocker**: Located at *Settings > Security and privacy > Auto Blocker*. When set to maximum restrictions, sideloaded apps cannot execute USB commands or change default apps without manual unlock.

### Xiaomi HyperOS & MIUI
- **Autostart Permission**: Must be manually enabled in *App info > Autostart*.
- **Background Pop-ups**: Must enable *Display pop-up windows while running in the background* in *App info > Other permissions*, otherwise incoming call notifications may be suppressed while the device is unlocked.

### OnePlus / OPPO ColorOS
- **Auto-Launch & Background Activity**: Navigate to *App info > Battery usage* and enable both *Allow background activity* and *Allow auto-launch*.

### Vivo Funtouch OS
- **High Background Power Consumption**: Navigate to *Settings > Battery > Background power consumption management* and set PriorityCall to *Don't restrict background power usage*.

---

## 3. Enterprise & Managed Device Policy Matrix

| Device Management Context | Role Grant Outcome | Root Cause | Admin / User Action Required |
| :--- | :--- | :--- | :--- |
| **Unmanaged Consumer Device** | **Configurable by User** | Standard Android security model applies. | User grants role via rationale prompt or App Info override. |
| **Work Profile (BYOD / Android Enterprise)** | **Blocked in Work Profile** | Work profile isolates telephony to personal container. | App must be installed in Personal profile; Work profile cannot replace device dialer. |
| **Fully Managed Corporate Device (COBO / COPE)** | **Hard Blocked by Policy** | Enterprise EMM/MDM enforces `DISALLOW_SET_USER_RESTRICTION` or `DISALLOW_CONFIG_DEFAULT_APPS`. | IT Administrator must push PriorityCall as a managed default app through MDM console (Intune, Knox Manage). |
| **Samsung Knox Enterprise Device** | **Hard Blocked if Knox Attestation fails** | Knox Mobile Security blocks third-party dialers to prevent call data leakage. | Corporate Knox profile override required from IT security department. |
| **Parental Controls (Google Family Link)** | **Requires Parent Authentication** | Child accounts are restricted from modifying system handlers without guardian approval. | Parent must approve permission/role change via Family Link app or on-device PIN. |

---

## 4. Engineering Summary & Tester Instructions

1. **For Development / QA Teams**:
   - Always deploy using `adb install -r app-debug.apk` or Android Studio. Never distribute testing builds via WhatsApp or web links, as this triggers non-representative sideloading failure modes.
2. **For External Field Testers**:
   - Deploy exclusively through **Google Play Store Internal Testing**. This ensures the installation originates from `com.android.vending` with Google Play Protect clearance, providing the true end-user experience without OEM security blocks.
3. **For Sideloaded Fallbacks**:
   - Instruct testers on the exact 5-step **Settings > Apps > PriorityCall > (⋮) > Allow restricted settings** procedure tailored to their specific OEM manufacturer.
   - PriorityCall's in-app **"Blocked?"** button now provides a 1-tap shortcut directly to the device's App Info page (`Settings.ACTION_APPLICATION_DETAILS_SETTINGS`) to make this override as seamless as Android permits.

---

## 5. Official Compatibility Classification

- **Status**: **Partially Compatible; OEM or device-policy restrictions remain**
- **Justification**:
  - On Google Play-distributed installations and ADB developer sessions, the application is **fully compatible** and grants `ROLE_DIALER` seamlessly.
  - On sideloaded installations (WhatsApp, file downloads) on Samsung One UI 6+ / Android 14+, the OS enforces **Restricted Settings** and **Auto Blocker** by design. The app safely handles this by keeping automation disabled and providing direct, device-specific recovery instructions.

