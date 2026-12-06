# NEXORA AI — Personal Bengali Android Voice Assistant

NEXORA AI is a private, Bengali-first (`bn-BD` / `bn-IN`) Android personal AI voice assistant built with Kotlin, Jetpack Compose (Material 3), Android `SpeechRecognizer`, `TextToSpeech`, `ConnectivityManager`, WorkManager, Room, DataStore, a draggable JARVIS-style Floating AI Orb (`SYSTEM_ALERT_WINDOW`), an optional `AccessibilityService`, and Firebase AI Logic (`Firebase.ai` with App Check).

---

## 1. Architecture Overview

| Module / Package | Responsibility |
| --- | --- |
| `com.example.nexora.ai` | `NexoraCommandBrain` (Bengali NLU, multi-turn dialog slots, offline command routing, wake-word stripping), `FirebaseAiRepository` (Gemini via Firebase AI Logic + App Check), `AppCheckInit.kt`. |
| `com.example.nexora.voice` | `VoiceEngine` (Bengali STT & TTS, `AtomicBoolean` single-session guard, auto-listen loop after action/TTS, pause/resume/mute controls, speech rate & pitch). |
| `com.example.nexora.orb` & `.services` | `JarvisOrbCoreView`, `FloatingOrbContainerView`, and `NexoraFloatingOrbService` (draggable overlay orb with 5 states: `IDLE`, `LISTENING`, `PROCESSING`, `SPEAKING`, `ERROR`, plus compact control panel). |
| `com.example.nexora.navigation` | `PhoneNavigationEngine` (Bengali/English app alias matching, installed app launching, Home/Back/Recents/App Switch via AccessibilityService, torch, volume, alarms, system settings). |
| `com.example.nexora.messaging` | `MessagingEngine` (SMS, WhatsApp, Messenger preparation, `READ_CONTACTS` lookup with duplicate disambiguation, explicit TTS read-back and owner confirmation). |
| `com.example.nexora.calling` | `CallingEngine` (confirmed `ACTION_CALL` / `ACTION_DIAL` fallback, `TelecomManager.acceptRingingCall()` / `endCall()` where permitted). |
| `com.example.nexora.device` | `PhoneController` (CameraManager torch, AudioManager volume, PackageManager launchables, AlarmClock intents, ContactsContract). |
| `com.example.nexora.accessibility` | `NexoraAccessibilityService` (optional user-enabled accessibility bridge for global Home, Back, Recents, Notifications, Quick Settings). |
| `com.example.nexora.security` | `SecurityManager` (blocks banking passwords, OTPs, PINs, card details, and transfers; enforces confirmation for calls, messages, and destructive actions). |
| `com.example.nexora.data` | Room database (`MemoryEntity`, `ReminderEntity`, `ChatMessageEntity`, `NotificationLogEntity`, `CommandUsageEntity`), `NexoraMemoryRepository`, `UserPreferencesRepository` (DataStore). |
| `com.example.nexora.automation` | `ConnectivityMonitor` (non-repeating offline-to-online Bengali greeting notification), `NexoraNotificationHelper`, `NexoraWorkScheduler` & WorkManager workers. |
| `com.example.nexora.ui` | `NexoraViewModel`, `NexoraNavGraph`, and 15 Material 3 dark JARVIS screens. |

---

## 2. Implemented Screens (15)

1. **Splash & Initialization Screen** (`SplashScreen`)
2. **AI Home Dashboard** (`HomeDashboardScreen`) — live JARVIS orb, online/offline badge, auto-listen toggle, pause/resume/mute, pending confirmation card, quick actions
3. **Floating AI Orb Control Screen** (`FloatingOrbScreen`) — overlay permission check, preview & service start/stop
4. **Voice Assistant Screen** (`VoiceAssistantScreen`) — full-screen waveform, Bengali command chips, pause/mute/TTS stop controls
5. **AI Chat Screen** (`AiChatScreen`) — multi-turn Bengali conversation with online Gemini AI or honest offline mode
6. **Phone Control Screen** (`PhoneControlScreen`) — flashlight, media volume slider, Home/Back/Recents, alarms, Wi-Fi/Bluetooth/Settings
7. **App Manager Screen** (`AppManagerScreen`) — searchable list of launchable installed apps
8. **Messaging Manager Screen** (`MessagingManagerScreen`) — contact lookup, SMS / WhatsApp / Messenger preparation with confirmation
9. **Calling Manager Screen** (`CallingManagerScreen`) — contact search, confirmed dial/call, answer/end active call controls
10. **Automation Manager Screen** (`AutomationManagerScreen`) — WorkManager reminders with spoken alert toggle & periodic announcements
11. **Notification Center Screen** (`NotificationCenterScreen`) — persisted alert history & online greeting test
12. **Permission Manager Screen** (`PermissionManagerScreen`) — live status and launchers for Mic, Contacts, Phone Call, Answer Calls, Notifications, Overlay, Accessibility
13. **AI & Voice Settings Screen** (`SettingsScreen`) — owner name, wake-word phrase, Bengali TTS voice selection, speech rate/pitch, online/offline preferences
14. **Memory Manager Screen** (`MemorySettingsScreen`) — private Room memory CRUD with credential blocking and clear-all confirmation
15. **About NEXORA AI Screen** (`AboutScreen`) — privacy guarantees and architecture summary

---

## 3. Target Device Notes: Redmi 8 / Android 10 (MIUI) & Android Policy Limits

- **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`)**: Required for the Floating JARVIS Orb. On MIUI (Redmi 8, Android 10), also enable *Display pop-up windows while running in the background* in MIUI App Info -> Other permissions if MIUI restricts overlay interaction.
- **Background Listening & Battery Optimization**: Android restricts continuous background microphone capture without a visible foreground notification (`NexoraFloatingOrbService` runs as a foreground service when the orb is active). Set MIUI Battery Saver to *No restrictions* for reliable WorkManager reminders and floating orb persistence.
- **Third-Party Messaging (WhatsApp / Messenger)**: Android does not provide a public API for third-party assistants to silently hit "Send" inside WhatsApp or Facebook Messenger. NEXORA AI transparently prepares and hands off the message to the target app and tells the owner to tap Send after confirmation.
- **No Unapproved Actions or Sensitive Data**: Banking PINs, OTPs, passwords, and payment details are never stored in Room memory; calls and messages always require confirmation; arbitrary third-party apps cannot be force-closed without root.

---

## 4. Firebase AI Logic & Build Instructions

Online AI uses **Firebase AI Logic** (`com.google.firebase:firebase-ai`) protected by **Firebase App Check** (debug provider for debug builds, Play Integrity / reCAPTCHA in release). No client `GEMINI_API_KEY` is required.

### Build Debug APK & Run Unit Tests

```bash
# Run Robolectric + unit tests
gradle :app:testDebugUnitTest

# Assemble debug APK
gradle :app:assembleDebug
```

Debug APK output path:
`app/build/outputs/apk/debug/app-debug.apk`
