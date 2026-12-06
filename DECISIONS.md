# Build decisions

Choices made without stopping to ask, and why, so you know they were
deliberate rather than overlooked.

1. **Architecture: native WebView wrapper, not a Flutter rewrite.**
   The existing `car-maintenance-app-v2.html` is already a complete, tested
   app. Rewriting it in Flutter/Dart would mean re-implementing every
   screen from scratch with a real risk of introducing new bugs, for no
   feature benefit. Instead, the HTML/CSS/JS file ships unchanged (aside
   from the three small items below) inside the APK as
   `app/src/main/assets/www/index.html`, shown full-screen in a WebView.
   This matches the pattern already used for your other HTML-prototype
   apps that became native Android builds.

2. **Package name:** `com.ros70.carmaintenance`. This is only an internal
   identifier (Android uses it to recognise "this app" across updates) —
   it is never shown to you and does not need to be a real domain, since
   this app is sideloaded rather than published to the Play Store.

3. **Minimum Android version: 7.0 (API 24).** Covers effectively all
   phones still in use. Target/compile SDK 34 (Android 14), the current
   standard.

4. **No internet permission at all.** The app never had one in its HTML
   form and still doesn't — it's fully offline. The only other permission
   is `WRITE_EXTERNAL_STORAGE`, and only on Android 9 and below (it doesn't
   exist as a concept on Android 10+, which uses a different, permission-
   free API for saving to Downloads — see MainActivity.kt).

5. **Three small, additive changes to the HTML**, none of which change how
   the app looks or behaves when opened in an ordinary browser:
   - Reworded three sentences that said "browser" / "browser storage" /
     "site data" (About screen, print note) to plain device/app wording,
     since this is now an installed app, not a browser tab.
   - `backupData()` now checks for a native bridge first (`window.
     AndroidBridge`) and saves straight to the phone's Downloads folder
     when present; it falls back to the original blob-download behaviour
     otherwise, so the same file still works as a plain web page too.
   - Nothing else in the HTML changed. Photo/file pickers and the print
     button needed zero HTML changes — they're intercepted natively (see
     MainActivity.kt's `onShowFileChooser` and the injected `window.print`
     override).

6. **No committed Gradle wrapper (`gradlew`).** This cloud workspace's
   network access is restricted to a short allow-list (GitHub, npm, PyPI,
   etc.) and does not reach `services.gradle.org`, so a wrapper jar
   couldn't be generated or verified from here. GitHub Actions has full
   internet access, so the workflow instead uses the `gradle/actions/
   setup-gradle` action to install Gradle 8.9 on the runner directly. This
   has no effect on the app and needs no action from you — it only means
   there's no `./gradlew` file in the repo; the one CI workflow included
   here is the only thing that needs to build this project.

7. **App icon layers generated from the image you uploaded**, split
   into a clipboard shape and a car shape and recomposed with the
   clipboard slightly smaller and the car slightly larger (your Option 1:
   a radial dark-grey-to-black glow), as a proper Android adaptive icon
   (separate foreground/background layers) plus flattened fallback icons
   for older phones. Source files are under `app/src/main/res/drawable/`
   and `mipmap-*/`.

8. **Release signing key generated here, not committed to git.** See
   HANDOVER.md for the full explanation and what you need to do with it.

9. **Versioning:** `version.properties` at the repo root is the single
   source of truth for both the Android `versionCode`/`versionName` and
   the APK's file name (`car-maintenance-v1.0.apk`). Bump it the same way
   you already version the HTML app (v1.1 for a small change, v2.0 for a
   bigger one) — see the comments inside that file.

10. **CI verified end-to-end.** A push-triggered GitHub Actions run has
    successfully compiled and packaged the app (unsigned, since the
    signing secrets aren't added yet — see BLOCKERS.md). Once those
    secrets are added and the workflow is re-run, the same pipeline
    produces a signed, installable, released APK.
