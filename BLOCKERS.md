# Blockers needing your action

Everything below needs something only you can do — your approval, your
GitHub account, or a value only you should hold. Nothing else in this build
is waiting on you.

## 1. Pushing this code to GitHub is currently refused

When this session connected to `Ros-70/car-maintenance-app`, GitHub
refused the push side (read-only access was granted; write access was
not), with this exact reason:

> Claude doesn't have GitHub access to ros-70/car-maintenance-app for your
> organization.

This isn't something I can fix from here — three different approaches
don't apply; it's a one-step authorization only you can grant, via one of:

- Install the Claude GitHub App on this repository (or all repos):
  https://github.com/apps/claude/installations/select_target
- Or reconnect GitHub from claude.ai's connector settings, which re-links
  an existing installation:
  https://claude.ai/customize/connectors?auth_start=github&auth_start_force=1

Once either is done, tell me to push and I will — everything below is
already built, committed locally, and ready to go the moment that happens.

## 2. The release signing secrets need to be added by you

GitHub's own security model does not let an automated session add
repository secrets on your behalf (the command that would do this,
`gh secret set`, is blocked for exactly this reason). You add these once,
by hand, in the GitHub web UI on your phone. Full step-by-step is in
HANDOVER.md, under "One-time setup after this reaches GitHub".
