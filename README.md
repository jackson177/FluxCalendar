# Flux Calendar

An Android planner that works offline with calendar, agenda and task views, recurring events, free time and local backups. System colors follow Flux Weather. All dates and times are local to the device.

Open in Android Studio with SDK 35 and JDK 17, or use Gradle 8.9 to run `gradle assembleDebug`. Run `gradle testDebugUnitTest` for the Kotlin model and import tests.

The app uses Kotlin, Jetpack Compose, Room, and Preferences DataStore. On first launch after upgrading, a read-only importer checks the old private local storage for events, settings and profile data. Local planning works without a network connection. The optional services below use the internet. Back up local items from Menu before clearing app storage or uninstalling.

## Connected features and privacy

- Calendar subscriptions fetch events from the HTTPS feed addresses you add. Treat private subscription links like passwords.
- Weather sends the configured latitude and longitude to Open-Meteo when enabled.
- Connecting Google Tasks lets the app fetch tasks and update their completion status. Contact birthdays are read from the device with permission.
- The optional Gemini assistant sends your request and the selected day’s event titles, times and free blocks to Google when you tap Summarize or Suggest time. The API key stays in memory for that sheet.

## Android features

- Month, week, day and year, 31-day agenda, tasks and recurring series with exceptions.
- Optional read-only device calendars for the previous 30 days and next 365 days, up to 2,000 entries. Reading device calendars needs no separate Google login or internet connection. Copying a local occurrence to a different calendar opens Android's confirmation screen.
- Local notifications use inexact Android alarms. Android battery management can delay delivery. All-day reminders use 9 am. Repeating monthly events skip shorter months and Feb 29 birthdays use leap years.
- Flux agenda widget shows two upcoming local items from the next seven days. Profile photos and device events are excluded from backup. The backup text contains private event data, so keep it somewhere safe.
- Wallpaper palette on Android 12+, optional static colors, light, dark, OLED and system themes.

## CI

GitHub Actions runs Kotlin unit tests and an Android 15 upgrade test. The CI fixture builds the pinned 1.2.0 app in a separate worktree and populates it with sample data. The test then installs the new debug APK over it, checks migrated data through Android UI Automator, and exercises the Compose UI. Release signing uses repository secrets and verifies the APK with apksigner.

## Calendar 1.2

Menu → Import from Google accepts Calendar ICS, Tasks JSON and ZIP exports up to 8 MB uncompressed. Imports are one-time copies. Review selections before saving. Unsupported recurrence rules are skipped.

The Islamic calendar uses Umm al-Qura dates with a local adjustment of up to two days in either direction. Observances are estimates. Planning hours control free-time suggestions.

## Calendar 1.1

The daily date icon activates on first launch and follows local time. Android can defer background updates, and some launchers cache icons or reset pinned shortcuts on alias changes. Menu → Daily launcher icon switches to a fixed icon. The calendar button beside New event always jumps to today.

Star a task to keep it in the Starred filter. The task editor accepts one checklist step per line. Repeat occurrences track their own checklists. Changing the checklist or repeat schedule resets the step history. Search includes hidden calendars. Switch the time filter from Any time to see individual occurrences.
