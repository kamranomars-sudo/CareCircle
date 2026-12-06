# CareCircle

COMP3074 final implementation: a standalone Android app for organizing family care tasks, appointments, medications, care plans, contacts, and daily check-ins.

Project: [kamranomars-sudo/CareCircle](https://github.com/kamranomars-sudo/CareCircle)

Team: Kamran Omar · Student ID 101564373 · Group P4

## Features

| Screen | Working behavior |
| --- | --- |
| Welcome / Home | App logo, entry point, and navigation to every care feature |
| Care Tasks | Multiple saved tasks, search by title/assignee/notes/date, All/Open/Completed filters, completion toggles, add/edit/delete, saved notes |
| Care Profile | Save the person's name, date of birth, and primary caregiver; navigate to their care information |
| Care Plan | Edit and save care needs, morning/afternoon/evening routines, and notes |
| Medications | Multiple saved medications with dosage, time, and instructions; search, edit, delete, and share |
| Appointments | Multiple saved appointments with date/time pickers, address, and notes; search, edit, delete, and share |
| Appointment Location | Open the entered address on Google Maps or request directions from the current location |
| Emergency Contacts | Add/edit/delete/search contacts; open the dialer or SMS composer; share a saved contact; emergency dialer shortcut |
| Daily Check-In | Save mood, care checklist, and notes by date; view history, reopen/update a date, and delete a check-in |
| About | Project purpose, team, student ID, group, and course information |

All saved care information uses a local Room database. Records survive closing and reopening the app. Version 2 migrates existing version 1 tasks without deleting them, and imports the functional prototype's saved medication on first opening Medications.

Maps and directions use Google Maps URLs, with no embedded map placeholder or required API key. They require internet access and a browser or map app. Maps obtains the route's starting location. Dialing and messaging open the device's apps; CareCircle does not automatically place calls or send messages. Sharing uses the Android share sheet and offers apps installed on the device.

The final implementation follows the capstone-app option in the project specification. The restaurant-guide and scavenger-hunt features in that document describe alternative projects.

## Build and run

1. Open the repository in Android Studio with support for the configured Android Gradle Plugin (9.4.1).
2. Use Android Studio's bundled JDK and install Android SDK 37. The minimum supported device version is Android 9 / API 28.
3. Allow Gradle to sync the versions declared in `gradle/libs.versions.toml`.
4. Select an emulator or Android device and run the `app` configuration.

Windows commands from the repository root:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest lintDebug --no-configuration-cache
.\gradlew.bat connectedDebugAndroidTest --no-configuration-cache
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. Connected tests require a running emulator or attached device. The UI walkthrough uses fictional demo records in that device's app database; run it on a test emulator.

## Implementation structure

- `CareCircleDatabase`, `TaskDao`, and `CareEntryDao`: coroutine-based Room data access and version 1 → 2 migration.
- `Task`: care task fields, completion, and notes.
- `CareEntry`: supporting records separated by kind (`appointment`, `medication`, `contact`, `profile`, `plan`, `checkin`). Each screen validates and maps its own form fields.
- `CareUi` / `CareActivity`: shared Material controls, layout spacing, colors, and system-bar/keyboard insets.
- `RecordScreens`: shared searchable lists and validated editors for appointments, medications, and contacts.
- Dedicated profile, plan, task, and check-in activities implement their own workflows.

## Verification

- Unit tests: combined task search/completion filtering and phone validation.
- Device tests: upgrade a version 1 database, retain tasks, reopen every record type, update/delete records, and run the complete UI workflow.
- External-action tests: verify map/route URLs, dialer/SMS destinations, and shared saved details while intercepting the action so no call or message is sent.

Reports are generated under `app/build/reports/`. The final APK and newly recorded demonstration are prepared locally under `submission/` and are intentionally excluded from source control, along with local SDK paths and media-processing tools.

## Submission walkthrough

1. Launch CareCircle and open the home screen.
2. Create tasks, search/filter them, mark completion, edit notes, reopen the task screen, and delete a task.
3. Create an appointment, select its date and time, save it, reopen and update it, open its location/directions, share it, and delete it.
4. Create, reopen, update, share, and delete a medication.
5. Create a contact, validate its phone number, reopen it, demonstrate dialer/SMS/share actions, and delete it.
6. Save and reopen a care profile and care plan.
7. Save a daily check-in, review its history, reopen it, and update it.
8. Show About and return to Home.

Submit the GitHub link and the final implementation video to D2L. The older functional-prototype video predates these implementation changes.
