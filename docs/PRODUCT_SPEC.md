# Tempo — Product Specification

## Product goal
A dark-mode, native Android routine planner that helps users build repeatable schedules, execute activities for their full intended duration, and understand what to do now.

## Core decisions
- Native Android: Kotlin, Jetpack Compose, Jetpack Glance.
- Local-first storage with Room.
- Routine activities support title, category, start/end, duration, selected weekdays, fixed/flexible status, optional notes and optional focus-session template.
- Templates can be reused; activities can also be configured independently.
- Flexible activities are automatically shifted when delays occur.
- Fixed activities are not moved by automatic rescheduling.
- Bedtime is a soft preference; show a warning when the plan would exceed it.
- Preserve the full planned work and break durations when an activity starts late.
- Built-in activity-linked focus timer and standalone Pomodoro.
- Water intake tracker with configurable daily target and quick-add amounts.
- Notifications for activity transitions, reminders and bedtime.
- Home-screen widgets: current/next activity and today's agenda.
- App should remain useful offline.

## Scheduling policy
1. Keep completed and currently-running activity history.
2. Calculate remaining duration from the activity/session plan, not from the originally scheduled end time.
3. Never silently shorten work sessions or breaks.
4. Keep fixed blocks at their scheduled times.
5. Place flexible blocks in the next available gaps, preserving order where possible.
6. If all remaining work cannot fit before bedtime, keep bedtime soft and notify the user that the plan extends beyond it.
7. Ask before discarding, skipping or marking an activity as missed.

## Initial implementation status
The first repository scaffold includes:
- Gradle Android project structure.
- Dark Compose starter screen and navigation shell.
- Room entities, DAO and database declaration.
- Initial routine rescheduler model.
- Basic Glance widget skeleton.
- GitHub Actions workflow to build a debug APK.

## Not yet complete
- Full activity create/edit/delete screens.
- Day-of-week editor and reusable templates UI.
- Persisted execution state and session timer.
- Complete scheduling algorithm and automated tests.
- Notification channels, exact alarm handling and permission UX.
- Dynamic widget data and refresh actions.
- Water tracker screens and reporting.
- End-to-end build validation and installation testing.
