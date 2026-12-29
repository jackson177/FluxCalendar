# Flux Calendar

An offline Android planner with calendar, agenda and task views, recurring events, free time and local backups. System colors follow Flux Weather. All dates and times are local to the device.

Open in Android Studio with SDK 35 and JDK 17, or use Gradle 8.9 to run `gradle assembleDebug`. Run `node tests/logic.cjs` with Node 22 or later.

The app uses a local WebView with a bundled interface. It requests no Internet permission. Back up local items from Menu before clearing app storage or uninstalling.

## Android features

- Month, week, day and year, 31-day agenda, tasks and recurring series with exceptions.
- Optional read-only device calendars for the previous 30 days and next 365 days, up to 2,000 entries. No Google login or network access. Copying a local occurrence to a different calendar opens Android's confirmation screen.
- Local notifications use inexact Android alarms. Android battery management can delay delivery. All-day reminders use 9 am. Repeating monthly events skip shorter months and Feb 29 birthdays use leap years.
- Flux agenda widget shows two upcoming local items from the next seven days. Profile photos and device events are excluded from backup. The backup text contains private event data, so keep it somewhere safe.
- Wallpaper palette on Android 12+, optional static colors, light, dark, OLED and system themes.

## CI

GitHub Actions tests the JS model and Android 15 WebView in an emulator. It verifies persistence across restart, task completion, one-occurrence edits, deletion, optional calendar access, alarm registration and a native widget render. Debugging and the widget test activity are limited to debug builds. Release signing uses repository secrets and checks the signed APK with apksigner.

## Calendar 1.1

The daily date icon activates on first launch and follows local time. Android can defer background updates, and some launchers cache icons or reset pinned shortcuts on alias changes. Menu → Daily launcher icon switches to a fixed icon. The calendar button beside New event always jumps to today.

Star a task to keep it in the Starred filter. The task editor accepts one checklist step per line. Repeat occurrences track their own checklists. Changing the checklist or repeat schedule resets the step history. Search includes hidden calendars. Switch the time filter from Any time to see individual occurrences.
