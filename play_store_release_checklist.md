# Google Play Store Release Checklist for PriorityCall

This checklist outlines the mandatory steps to prepare, configure, review, and distribute **PriorityCall** via the **Google Play Console**, initially targeting **Internal Testing** and progressing to **Production** only after empirical hardware verification.

---

## 1. Google Play Console Account & Target-SDK Prerequisites

- [ ] **Play Console Developer Account**: Verified Google Play Developer account with completed organization/individual identity verification.
- [ ] **Target-SDK Verification**:
  - **Current Artifact**: Targets Android 14 (`targetSdk = 34`).
  - **Internal Testing Track**: Google Play's Target API policy allows testing apps targeting any SDK on the **Internal Testing** track.
  - **Production Roadmap**: For future promotion to Closed/Open Testing or Production, Google Play requires targeting the latest API level (Android 15 / SDK 35 or Android 16 / SDK 36 depending on submission date). Upgrading `targetSdk` will require installing `platforms/android-35` or `android-36` via Android Studio SDK Manager on an internet-connected build host.
- [ ] **Create Application in Play Console**:
  - **App Name**: `PriorityCall`
  - **Default Language**: English (United States) [en-US]
  - **App Type**: App (not Game)
  - **Monetization**: Free
- [ ] **Play App Signing**:
  - Opt in to **Google Play App Signing**.
  - Upload `app-release.aab` signed with the upload key (`prioritycall-release`). Google Play manages the final delivery keys.

---

## 2. Store Listing Metadata & Graphical Assets

- [ ] **App Title**: `PriorityCall` (max 30 characters).
- [ ] **Short Description** (max 80 characters):
  *Urgent priority contact filtering, accessible in-call screen, and auto-answer.*
- [ ] **Full Description** (max 4000 characters):
  *Comprehensive explanation of core functionality: selective automated answering for whitelisted emergency contacts, local E.164 phone number matching, carrier-grade in-call controls (speaker, mute, DTMF keypad), and priority event logging.*
- [ ] **App Icon**: 512 × 512 px, 32-bit PNG with alpha channel (max 1024 KB).
- [ ] **Feature Graphic**: 1024 × 500 px, JPG or 24-bit PNG (no alpha).
- [ ] **Phone Screenshots**: Minimum 4 portrait screenshots (16:9 or 18:9 ratio) demonstrating:
  1. Home Screen with Default Phone status and Auto-Answer switch.
  2. Trusted Contacts management with priority and delay settings.
  3. Active In-Call Screen with live timer, mute, speaker, and DTMF keypad.
  4. Priority History Inbox with event details.
- [ ] **Support Contact Details**: Valid email address and support URL.

---

## 3. Mandatory Policy & Privacy Declarations

- [ ] **Host and Publish Privacy Policy**:
  - *Important*: `privacy_policy_draft.md` is a local markdown draft and cannot be uploaded as a file.
  - **Action Required**: The project owner must publish this policy to an active, publicly reachable **HTTPS URL** (e.g., via GitHub Pages, Netlify, or a project domain like `https://prioritycall.app/privacy`) before submitting the app in the Play Console.
- [ ] **Data Safety Form**:
  - Complete strictly in accordance with `data_safety_draft.md`.
  - Declares: No audio recording, no off-device data collection, contacts accessed solely for on-device priority matching, zero third-party data sharing.
- [ ] **App Access / Credentials**:
  - Declare: "All functionality is available without special access credentials or login."
- [ ] **Target Audience & Content Rating**:
  - Complete the IARC questionnaire.
  - Target audience set to **18 and older** (no primary targeting of children).
- [ ] **Ads Declaration**:
  - Declare: "No, my app does not contain ads."

---

## 4. Default Dialer (`ROLE_DIALER`) Sensitive Role Review

- [ ] **Core Functionality Declaration Form**:
  - Complete the declaration adhering to `default_dialer_declaration_draft.md`.
  - Core Use Case: Dedicated priority-call filtering, emergency auto-answer, and telecom call management.
- [ ] **Demonstration Video (On Standby for Policy Inquiries)**:
  - *Official Policy Clarification*: An in-form video link is strictly mandatory when requesting runtime Call Log or SMS permissions (`READ_CALL_LOG`/`WRITE_CALL_LOG`). PriorityCall does not request these permissions.
  - However, for apps requesting the **Default Phone App** role, reviewers may request video evidence during manual compliance reviews. Have an unlisted video link (YouTube or Google Drive) recorded according to the script in `default_dialer_declaration_draft.md` ready on standby.

---

## 5. Step-by-Step Google Play Internal Testing Deployment

### Step 5.1: Upload Release Bundle
1. In the Google Play Console, navigate to **Testing > Internal testing**.
2. Click **Create new release** in the top-right corner.
3. In the "App bundles" section, drag and drop:
   `app/build/outputs/bundle/release/app-release.aab`
4. Confirm upload details:
   - File size: ~10 MB
   - Checksum: `e42c7b67ff26f30defb66afbba15a52c0f13597ec311b8e2e76f41f235741be4`
   - Version: `1.0-phase1` (versionCode: `2`)
5. Enter release notes for internal testers:
   *Initial internal test build of PriorityCall featuring full in-call controls, emergency auto-answer, and telecom disconnect handling.*
6. Click **Next**, review any warnings, and click **Save and publish to Internal testing**.

### Step 5.2: Configure Tester Email List & Opt-In
1. Navigate to the **Testers** tab under Internal testing.
2. Under "Email lists", click **Create email list** (or select existing list).
3. Add the email addresses of the authorized internal testers.
4. Scroll to "How testers join your test" and copy the **Join on Android** / **Join on the web** opt-in URL.
5. Send the opt-in link to testers.

### Step 5.3: Critical Testing Protocol for Testers
- [ ] **Mandatory Installation Channel**: Testers **must install the app directly via Google Play Store** by tapping the opt-in link, clicking "Become a tester", and downloading through the Play Store app (`com.android.vending`).
- [ ] **Do NOT Test with Shared APKs**: Do not distribute APKs via WhatsApp, Google Drive download links, or file managers for this validation phase. Sideloaded APKs trigger Android 13/14+ "Restricted Settings" and Samsung Auto Blocker, which gives a false indication of failure. The Play Store installation path must be tested to verify the true end-user experience.

---

## 6. Production Promotion Gate (Mandatory Thresholds)

Before promoting from Internal Testing to Closed/Open Testing or Production:
- [ ] **100% Checklist Execution**: Every test case in `device_validation_checklist.md` must be completed on physical hardware and logged in `device_validation_results.md`.
- [ ] **Zero High-Severity Defects**: No unhandled exceptions, no ANRs, no stuck in-call screens, and no audio routing freezes.
- [ ] **Multi-OEM Confirmation**: Tested and verified on at least one Samsung device (One UI 6+) and at least one non-Samsung device (Google Pixel / Xiaomi / OnePlus).
- [ ] **Android Vitals**: Crash rate < 0.1% and ANR rate < 0.1% in Play Console.
