# Handover — what's done, and the few things only you can do

Everything in this repository is finished and ready. There are two things
only you can do (GitHub won't let an automated tool do them), both
one-time, both doable from your phone. Do them in this order.

---

## Step 0 — let me actually push this code

Right now I have read access to your `car-maintenance-app` repo but not
write access, so nothing has reached GitHub yet — it only exists in this
session. See `BLOCKERS.md` for the exact reason and the two links to fix
it (installing the Claude GitHub App, or reconnecting GitHub). Once you've
done either one, tell me and I'll push everything in the same message.

Everything from Step 1 onward assumes that's done and the code is now on
GitHub.

---

## Step 1 — add the signing key as four secrets

**What this is, in plain terms:** every Android app is "signed" with a
private key, which is how Android recognises that an update to an app
really came from the same place as the original. I generated this key for
you. It must never be stored inside the repository itself (anyone who
could see it could then publish fake updates to your app), so instead it
lives as four encrypted "secrets" attached to the repository, which only
GitHub Actions' own build process can read.

I'm sending you two files separately from this document:
- `car-maintenance-release.jks.base64` — a text file containing the key,
  encoded as text so it can be pasted into a GitHub secret box.
- `passwords.txt` — the three passwords/names that go with it.

**⚠️ Before you do anything else: save both of those files somewhere
safe and permanent** — your password manager, a private cloud folder, or
emailed to yourself. If this key is ever lost, there is no way to recover
it, and no way to issue an update to this app ever again — the only fix at
that point would be uninstalling it (which deletes its data — take a
backup first in that case) and installing a new copy signed with a brand
new key, which Android treats as a completely different app.

Now, on your phone:

1. Open **github.com** in your browser and go to your
   `car-maintenance-app` repository (sign in if it asks).
2. Tap **Settings** (if you don't see it as a tab, tap the "..." or menu
   icon first — on a phone browser you may need to request the "Desktop
   site" from your browser's menu for this one screen, as the Settings
   tab is sometimes hidden on the narrow mobile layout).
3. In the left-hand list, tap **Secrets and variables**, then tap
   **Actions**.
4. Tap the green **New repository secret** button.
5. You'll add four secrets, one at a time. For each one: type the **Name**
   exactly as shown (capital letters matter), paste the matching value
   into the **Value** box, then tap **Add secret**. Repeat for all four:

   | Name | Value |
   |---|---|
   | `CMA_KEYSTORE_BASE64` | the entire contents of `car-maintenance-release.jks.base64` |
   | `CMA_KEYSTORE_PASSWORD` | the `KEYSTORE_PASSWORD` value from `passwords.txt` |
   | `CMA_KEY_ALIAS` | the `KEY_ALIAS` value from `passwords.txt` (`carmaintenance`) |
   | `CMA_KEY_PASSWORD` | the `KEY_PASSWORD` value from `passwords.txt` (same as the keystore password) |

   For `CMA_KEYSTORE_BASE64`: open the `.base64` file, select all the
   text (long-press → Select All works in most phone text/file viewers),
   copy it, and paste it into the Value box. It's one long line of
   random-looking letters and numbers — that's correct, don't edit it.

That's it for this step — you won't need to touch these again unless you
ever regenerate the key.

---

## Step 2 — build, download, and install the app

Once the secrets are added, a build will happen automatically (either
right after I push in Step 0, or right after you finish Step 1, whichever
is later). If you ever want to re-run a build without changing anything
— e.g. right after adding the secrets — open the repo, tap the **Actions**
tab, tap **Build Car Maintenance APK** in the left list, tap **Run
workflow**, then **Run workflow** again to confirm.

To get the installable file once a build has finished:

1. In the repo, tap the **Releases** link (on the repo's main page, in the
   right-hand column on desktop view, or via **Code → Releases** on
   mobile — if you don't see it, go to `github.com/Ros-70/car-maintenance-
   app/releases` directly).
2. Tap the latest release (e.g. "Car Maintenance v1.0").
3. Under **Assets**, tap `car-maintenance-v1.0.apk` to download it — it
   downloads like any other file in your phone's browser.
4. Open your **Downloads** (or tap the download notification), then tap
   the `.apk` file to install it.
5. Android will very likely show a **Play Protect** warning, because this
   app didn't come from the Play Store — this is expected and normal for
   an app you built yourself. Tap **Install anyway** (wording varies by
   phone: sometimes "More details" first, then "Install anyway").
6. If this is the very first time you've installed an app from your
   browser, Android will ask for permission to "install unknown apps"
   from that browser — allow it (one-time, only for that browser app).

If you already had the old offline-HTML version "installed" (i.e. saved
as a shortcut/PWA), this native app is separate and starts with no data.
If you later rebuild and reinstall a *newer* version of this same native
app (same signing key, higher version number), it installs as a normal
update and keeps all its data — nothing to redo.

---

## Updating the app later

1. Open `version.properties` in the repo, bump `VERSION_NAME` (e.g. `1.0`
   → `1.1`) and `VERSION_CODE` by 1.
2. Push that change (or have me do it, in a future session).
3. Wait for the Actions build to finish (a couple of minutes), then repeat
   Step 2 above to download and install the new version — it replaces the
   old one in place, data intact.

## What's inside, if you're curious

- `DECISIONS.md` — every non-obvious choice made while building this, and
  why.
- `BLOCKERS.md` — the two things above, in short form.
- `app/src/main/assets/www/index.html` — the actual app (the same one you
  already reviewed as `car-maintenance-app-v2.html`), basically unchanged.
- `app/src/main/java/.../MainActivity.kt` — the small amount of native
  Android code: loads that HTML file full-screen, and adds photo/file
  picking, saving backups to Downloads, and native printing.
- `.github/workflows/build.yml` — the automatic build-and-release robot.
