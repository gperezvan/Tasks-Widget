# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

An Android home-screen widget showing Google Tasks per day (New vs Done, last 7 days), with a productivity percentage. The widget (`widget/`) runs in the Claude app on the phone and calls a Google Apps Script web app (`src/`, pasted into script.google.com), which counts the tasks at each request. There is no spreadsheet, timer, server or build step. Setup steps are in `README.md`; product decisions are in `SPEC.md`.

**This repository is public.** Never commit the web app URL: whoever has it can read the daily counts. `widget/widget.js` holds a placeholder instead.

Earlier versions used an hourly Google Sheets chart shown in KWGT, and before that a web page (an Apps Script HtmlService page, then GitHub Pages + a JSON API). They were dropped: web-widget apps snapshot the page before JavaScript draws the chart, KWGT can't render web pages, and Apps Script HTML pages carry a Google banner. Don't reintroduce a web page for the widget.

## Commands

- `npm test` runs the Node unit tests (`node --test "tests/*.test.js"`). Run one test with `node --test --test-name-pattern "<name>" "tests/*.test.js"`.
- `node --check src/<file>.js` is the only local check for the Apps Script files. They only run in Apps Script (run `doPost` from the editor).

## Architecture

- `widget/widget.js`: fetches the counts every 30 minutes (GET) and on the refresh button (POST), then draws the widget. `widget/widget.json` lists the hosts that it may reach. The live copy is a private artifact in Claude.
- `android/`: a standalone app with the same widget, in plain Java with no libraries. `Painter` holds the design and draws through `Pen` (no Android in either, nor in `Week`); keep it in step with `widget/widget.js`. `TasksWidget` turns it into a picture per size, `LoadJob` fetches, `MainActivity` asks for the URL. GitHub Actions builds and tests it.
- `src/WebApp.js`: `doGet` and `doPost` return `{values: [["Day","New","Done"], ["12-25","6","2"], ...]}`. The result is cached for 10 seconds. Keep this shape: the widget depends on it.
- `src/Code.js`: Google Tasks access through the **Tasks advanced service**. For each list it runs two queries (due in range, completed in range) with `showHidden: true` so cleared completed tasks are included; `getStats` feeds them to Stats.
- `src/Stats.js`: pure counting logic, shared by Apps Script (global scope) and Node (via the `typeof module` guard). Keep it free of `Utilities`/`Session`; the time zone conversion is passed in as `toLocalDate`.
- `src/appsscript.json`: V8, scope `tasks.readonly` only, Tasks advanced service.

## Domain rules (non-obvious)

- **New** = the task's `due` date. The Tasks API keeps only the date (always midnight UTC; the hour set in Calendar is not exposed), so take `due.slice(0, 10)` with **no** time zone conversion.
- **Done** = the `completed` timestamp converted to the script time zone (`Session.getScriptTimeZone()`, from the manifest `timeZone`).
- The Tasks API has **no creation date**. Undated tasks therefore never count as New; completed undated tasks still count in Done.
- Apps Script files share one global scope: top-level names across `src/*.js` must not collide.
