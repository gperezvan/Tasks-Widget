# Spec: Google Tasks Productivity Widget

A home-screen widget on Android showing, for each day, how many Google Tasks were **new** and how many were **done**.

## Decisions

| Topic | Decision |
|---|---|
| Data source | Google Tasks (the checkbox tasks in Google Calendar), read-only |
| "New" on day D | The task's due date is D (the date picked when creating it; the API doesn't expose the hour) |
| "Done" on day D | Completed on D, in the script's time zone, whatever the due date |
| Tasks without a due date | Not counted as New (the API has no creation date); counted as Done |
| Task lists | All lists combined |
| Range | Last 7 days (`DAYS` in `WebApp.js`) |
| Chart | Per day, a New bar with a narrower Done bar in front, both counts, and Done ÷ New over the 7 days. The background color changes each month |
| Platform | Widget in the Claude app for Android → Apps Script web app → Google Tasks |
| Freshness | About every 30 minutes, or at once with the refresh button |
| Access | Anyone with the web app URL can read the counts (no task titles), so the URL stays out of this repository |

## Known limits

- Deleted tasks disappear from history.
- Done ÷ New can go above 100% (finishing overdue or undated tasks).
- Recurring tasks count as separate tasks, one per due date.
