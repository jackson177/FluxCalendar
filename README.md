# Flux Calendar

[**Download Flux Calendar 2.0.2 APK**](https://github.com/jackson177/FluxCalendar/releases/download/v2.0.2/FluxCalendar-2.0.2.apk) · [Release notes](https://github.com/jackson177/FluxCalendar/releases/tag/v2.0.2)

**Android 8.0+ · Version 2.0.2** · [Builds](https://github.com/jackson177/FluxCalendar/actions/workflows/build.yml) · [Report an issue](https://github.com/jackson177/FluxCalendar/issues)

Plan your week, find free time and track tasks in one place. Events and tasks work offline without an account. Switch between month, week, day and year views, or follow the next 31 days in Agenda.

## Screenshots

<table>
  <tr>
    <td align="center" width="33%"><a href="docs/screenshots/month.png"><img src="docs/screenshots/month.png" width="250" alt="Month grid with Gregorian and Hijri dates and event markers"></a><br><strong>Month</strong></td>
    <td align="center" width="33%"><a href="docs/screenshots/week.png"><img src="docs/screenshots/week.png" width="250" alt="Weekly overview with a daily workload chart"></a><br><strong>Week</strong></td>
    <td align="center" width="33%"><a href="docs/screenshots/agenda.png"><img src="docs/screenshots/agenda.png" width="250" alt="Agenda timeline with a meeting, lunch and a task"></a><br><strong>Agenda</strong></td>
  </tr>
  <tr>
    <td align="center" width="33%"><a href="docs/screenshots/tasks.png"><img src="docs/screenshots/tasks.png" width="250" alt="Task list with completion progress and filters"></a><br><strong>Tasks</strong></td>
    <td align="center" width="33%"><a href="docs/screenshots/editor.png"><img src="docs/screenshots/editor.png" width="250" alt="Event editor with date, time, recurrence and reminders"></a><br><strong>Event editor</strong></td>
    <td align="center" width="33%"><a href="docs/screenshots/insights.png"><img src="docs/screenshots/insights.png" width="250" alt="Weekly insights for busy hours, free time and task completion"></a><br><strong>Insights</strong></td>
  </tr>
</table>

Captured on Android 15 with sample data. Select any image to see it at full size.

## What changed in 2.0.2

- The navigation indicator expands from the center while the icons stay in place. Calendar rows adapt to larger system fonts.
- Conflict warnings include travel time and appointments that cross midnight.
- Recurring reminders continue after long runs of skipped or completed dates. Monthly reminders keep their original day after short months.
- Completed tasks no longer appear in the Overdue filter.

## Install

[Download the signed APK](https://github.com/jackson177/FluxCalendar/releases/download/v2.0.2/FluxCalendar-2.0.2.apk) and open it on your Android phone. You can install it over an earlier version signed with the same key.

Back up local items from Menu before uninstalling or clearing app storage. The first launch after upgrading checks older local storage for events, settings and profile data.

## Planning tools

- **Events and tasks** — Add reminders, recurring schedules and exceptions. Star tasks or break them into checklist steps. Each occurrence tracks its own checklist. Changing the checklist or repeat schedule resets step history.
- **Free time** — Set your planning hours to see available blocks. Insights shows how much time is booked and which days are busiest.
- **Dates** — Show Hijri dates alongside Gregorian dates. The Islamic calendar uses Umm al-Qura with a local adjustment of up to two days in either direction. Observances are estimates.
- **Search** — Find entries across hidden calendars too. Choose a time filter to see individual occurrences.
- **Appearance** — Use wallpaper colors on Android 12+, a fixed palette, or system, light, dark and OLED themes.
- **Home screen** — The agenda widget shows two upcoming local items from the next seven days. The daily launcher icon follows local time. Some launchers delay updates or reset pinned shortcuts when the icon changes. Choose **Menu → Daily launcher icon** to use a fixed icon.

## Reminders and imports

Android can delay inexact alarms to conserve battery. All-day reminders use 9 am local time. Monthly events skip months that lack the chosen date. February 29 birthdays appear in leap years.

**Menu → Import from Google** accepts Calendar ICS, Tasks JSON and ZIP exports up to 8 MB uncompressed. Review your selection before saving. These imports are one-time copies. Unsupported recurrence rules are skipped.

Device calendars are optional and read-only. Flux Calendar reads up to 2,000 entries from the previous 30 days through the next 365 days. Copying an occurrence to another calendar opens Android’s confirmation screen.

## Connected features and privacy

Local planning needs no internet connection. Backups contain private event data and exclude profile photos and device calendar entries. Keep backup files somewhere safe.

- Calendar subscriptions fetch events from the HTTPS feed addresses you add. Treat private subscription links like passwords.
- Weather sends the configured latitude and longitude to Open-Meteo when enabled.
- Connecting Google Tasks lets the app fetch tasks and update their completion status. Contact birthdays are read from the device with permission.
- The optional Gemini assistant sends your request and the selected day’s event titles, times and free blocks to Google when you tap Summarize or Suggest time. The API key stays in memory for that sheet.

## Build and test

Open the project in Android Studio with SDK 35 and JDK 17, or use Gradle 8.9.

```sh
gradle testDebugUnitTest assembleDebug assembleRelease
```

The app uses Kotlin, Jetpack Compose, Room and Preferences DataStore. GitHub Actions runs the model and import tests, installs a debug build over a populated 1.2.0 installation on an Android 15 emulator, and checks migration, navigation and widgets. The workflow signs the release APK on `main` when signing credentials are configured and verifies it with `apksigner`.
