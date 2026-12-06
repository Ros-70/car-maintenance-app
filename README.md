# Car Maintenance

A native Android app for tracking everything about one car: service
schedule, insurance/PUC/RC/warranty expiry, fuel and mileage, running
expenses, and a date/weekday-aware detailing and care checklist (built
around a black, PPF-wrapped, ceramic-coated daily driver in Kolkata, but
every schedule and interval is editable).

Fully offline — no account, no server, no internet permission. All data
stays on the phone it's installed on, in the app's own private storage,
with backup/restore to a single `.json` file you control.

This app is a thin native wrapper around a single, complete, already-
tested web app (`app/src/main/assets/www/index.html`) shown full-screen —
see `DECISIONS.md` for why, and exactly what (little) was changed to make
it work as an installed app rather than a page in a browser tab.

## Building it yourself

You don't need to — GitHub Actions builds a signed, installable APK
automatically on every push to `main` (see `.github/workflows/build.yml`),
and attaches it to a GitHub Release. See `HANDOVER.md` for the one-time
setup this needs, and where to find the built APK afterwards.

If you do want to build it locally with Android Studio: open this folder
as a project, let it install the Android SDK components it asks for, and
build/run the `app` module as normal. There is no committed Gradle
wrapper (see `DECISIONS.md`, point 6) — Android Studio downloads and
manages Gradle itself the first time you open the project, so this makes
no difference there.
