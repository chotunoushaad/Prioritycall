# Google Play Data Safety Declaration Draft for PriorityCall

This document provides the exact question-by-question responses required for completing the **Data Safety** questionnaire in the **Google Play Console** for **PriorityCall** (`com.prioritycall`).

---

## 1. Overview & High-Level Declarations

| Play Console Question | Response | Technical Rationale |
| :--- | :--- | :--- |
| **Does your app collect or share any of the required user data types?** | **No** | PriorityCall processes all data (contacts, caller phone numbers, call events) strictly locally on the Android device. No data is transmitted over the network to external servers. |
| **Is all of the user data collected by your app encrypted in transit?** | **Not Applicable** (or **Yes** if required by form) | No user data leaves the device or is transmitted over a network. |
| **Do you provide a way for users to request that their data be deleted?** | **Yes** | Users can delete contacts and history entries directly within the app UI or clear all data via Android system settings (*Settings > Apps > PriorityCall > Storage > Clear Data*). |

---

## 2. Detailed Data Type Disclosures

### A. Location
- **Collected**: **No**
- **Shared**: **No**

### B. Personal Info (Name, Email, Phone Number, Address)
- **Collected**: **No** (Processed locally on-device only)
- **Shared**: **No**
- **Explanation**: User-selected contact names and phone numbers are stored locally in the application's private SQLite database to identify incoming calls from emergency contacts. They are never transmitted off the user's phone.

### C. Financial Info
- **Collected**: **No**
- **Shared**: **No**

### D. Health and Fitness
- **Collected**: **No**
- **Shared**: **No**

### E. Messages (SMS, MMS)
- **Collected**: **No**
- **Shared**: **No**

### F. Photos and Videos
- **Collected**: **No**
- **Shared**: **No**

### G. Audio Files (Voice or Sound Recordings)
- **Collected**: **No**
- **Shared**: **No**
- **Explanation**: PriorityCall operates as a telecom dialer service that connects live hardware audio streams. **PriorityCall does NOT record, capture, store, or transmit call audio or voice data.**

### H. Files and Docs
- **Collected**: **No**
- **Shared**: **No**

### I. Calendar
- **Collected**: **No**
- **Shared**: **No**

### J. Contacts (`android.permission.READ_CONTACTS`)
- **Collected**: **No** (Processed locally on-device)
- **Shared**: **No**
- **Ephemeral Processing**: The user initiates a contact picker to import chosen emergency contacts. The address book is never synced, scraped, or uploaded.
- **Purpose**: App functionality (whitelist priority filtering).

### K. Device or Other IDs
- **Collected**: **No**
- **Shared**: **No**

---

## 3. Play Console Summary Text for Data Safety Form

When prompted for explanatory disclosures or notes in the Play Console:

> **Data Safety Submission Statement**:  
> *"PriorityCall is an on-device utility designed for urgent priority contact filtering and automated call handling. The app accesses device contacts only when explicitly prompted by the user to select trusted contacts. Incoming phone numbers are matched locally against the user's selected contacts. PriorityCall contains no tracking libraries, records no call audio, maintains no external servers, and transmits zero user data off the device."*
