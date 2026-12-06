# Blockers needing your action

## 1. Add the release signing secrets

GitHub's own security model does not let an automated session add
repository secrets on your behalf (the command that would do this,
`gh secret set`, is blocked for exactly this reason). You add these once,
by hand, in the GitHub web UI on your phone. Full step-by-step is in
HANDOVER.md, under "Step 1 — add the signing key as four secrets".

Until this is done, the automatic build still runs but produces an
**unsigned** APK (Android will refuse to install it). Once the four
secrets are added, re-run the workflow (Actions tab → Build Car
Maintenance APK → Run workflow) to get a signed, installable build and a
proper GitHub Release.

(Pushing this code to GitHub, which was the other blocker here, turned
out not to be one — the push went through on the first attempt.)
