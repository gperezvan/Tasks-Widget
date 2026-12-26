# Tasks Productivity Widget

An Android home-screen widget with your Google Tasks for today and the 6 days before:

- **New**: tasks due that day (the date you pick when creating the task).
- **Done**: tasks you completed that day.
- **Productive**: Done ÷ New over the 7 days.

## How it works

```
Widget (Claude app, on the phone) ──▶ Apps Script web app ──▶ Google Tasks
```

The widget asks for the numbers about every 30 minutes, and when you tap the refresh button. The script counts the tasks at that moment and returns one row per day.

| Folder | What it holds | Where it runs |
|---|---|---|
| `widget/` | The widget's code and settings | In the Claude app on the phone |
| `src/` | The Apps Script project | On Google's servers |
| `android/` | An app with the same widget, without Claude | On the phone |

This repository is a copy: a change here updates neither the widget nor the script.

## Setup

1. Go to https://script.google.com and create a **New project**.
2. **Project Settings**: tick **Show "appsscript.json" manifest file in editor**.
3. In the **Editor**, create `Code.gs`, `Stats.gs`, `WebApp.gs` and `appsscript.json`, and paste in the files of `src/`. Set `timeZone` to yours if it isn't `Europe/Madrid`.
4. Select **`doPost`**, click **Run**, and approve read-only access to Tasks.
5. **Deploy → New deployment → Web app**: execute as **Me**, access **Anyone**. Copy the URL, which ends in `/exec`.
6. In your own copy of `widget/widget.js`, replace `PASTE_YOUR_WEB_APP_URL_HERE` with that URL. **Don't commit it.** The widget is added to the phone from Claude.

## The same widget without the Claude app

`android/` is a small Android app (Android 12 or later) that draws the same widget and asks the same script. It depends on no other app.

1. Open the latest **Android app** run under **Actions**, download `tasks-widget` and unzip it.
2. Open the APK on the phone and allow installing from that source.
3. Open **Tasks Productivity**, paste the web app URL, tap **Save and test**, then add the widget.

The URL is kept only on the phone: it is neither in this repository nor in the APK.

`personal.p12` is a public key that lets a new version install over the old one. Because anyone could sign with it, install only APKs built by this repository.

## Changing the script

Paste the change into the editor, then **Deploy → Manage deployments → Edit → New version**. This keeps the same URL.

## Privacy

Anyone who has the web app URL can read the daily counts, never the task titles. To stop it, archive the deployment.

## Tests

`npm test` runs Node unit tests for the counting logic in `src/Stats.js`.
