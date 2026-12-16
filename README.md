# Agami — Notes & Plan

Liquid glass personal productivity and life organizer for Android, built with **Kotlin + Jetpack Compose**.

## Features

- **Tasks & Eisenhower matrix planner** — quadrant-based task organization with kanban statuses, reminders, and daily repeats
- **Notes & checklists** — pastel glass note cards with tags, pinning, and checklist items
- **Focus timer** — focus/break modes with presets, ambient sounds, and task linking
- **Budget tracker** — monthly budgets, quick expense logging, and categories
- **Routines & occasions** — daily habit streaks and occasion planning with prep lists
- **Grocery price tracking**
- **Customizable bottom dock** — up to 4 middle tabs
- **Google Sign-In + cloud sync (optional)** — Firebase Auth/Firestore when a `google-services.json` is present; otherwise the app runs fully offline in local mode (data stored on-device)

## Getting started

```powershell
# Prerequisites: Android SDK + JDK 21
.\gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

### Cloud sync (optional)

Add a `google-services.json` for your Firebase project into `app/` and remove the placeholder
`default_web_client_id` line from `app/src/main/res/values/strings.xml` (the plugin generates it).
Sign-in and Firestore sync then activate automatically; without it, the app uses on-device storage.

## Project layout

| Path | Purpose |
| --- | --- |
| `app/src/main/java/com/example/` | App source (UI screens, view model, local + Firestore repositories) |
| `design/` | HTML design mockups for each screen |
| `firebase-blueprint.json` | Firestore data model (schema) |
| `firestore.rules` | Firestore security rules |
