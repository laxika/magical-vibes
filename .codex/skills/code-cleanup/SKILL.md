---
name: code-cleanup
description: >-
  Remove unused Java imports, fields, and methods in magical-vibes with Spotless
  and IntelliJ IDEA's project-wide Unused declaration inspection. Use for Java
  cleanup requests in this repository; the frontend is out of scope.
metadata:
  short-description: Clean unused Java code
---

# Code cleanup

Apply this skill only to Java sources in this repository. It removes unused imports, fields, and methods; it does not remove classes, constructors, parameters, or local variables. Do not touch the frontend, run tests, or commit changes.

## Workflow

1. Confirm the current branch is `main` and inspect `git status`. Preserve existing changes; do not switch branches or overwrite user edits. If a candidate is in a file with pre-existing edits, inspect and preserve those edits.
2. Run `./gradlew spotlessApply` from the repository root. Spotless is configured here to remove unused Java imports, and the frontend is not part of this Gradle configuration.
3. Run IntelliJ IDEA's project-wide Java **Unused declaration** inspection using [the bundled profile](references/unused-members-profile.xml). Write the report to a temporary directory, not the repository:

   ```bash
   CLEANUP_REPORT_DIR="$(mktemp -d /tmp/magical-vibes-cleanup.XXXXXX)"
   idea inspect "$PWD" "$PWD/.codex/skills/code-cleanup/references/unused-members-profile.xml" "$CLEANUP_REPORT_DIR" -format xml
   ```

   Inspect the whole project so references across Gradle modules count. Read only `Unused declaration` findings for fields and methods; ignore findings for other declaration kinds. This profile includes all member visibilities, including public methods, while excluding classes, constructors, parameters, and locals from removal.

   If `idea inspect` cannot start because the IDE is already running, do not kill it. Run **Code → Inspect Code** in the open IDE with the same profile and whole-project scope. If sandbox restrictions prevent the inspector from accessing IntelliJ's settings, request the needed command approval; do not work around the restriction by changing global IDE settings.
4. For each reported field or method, verify the use graph before deleting it. Check Java references and relevant annotations/configuration/string-based lookups. Keep candidates that may be used through reflection, framework wiring, serialization, routes, callbacks, registries, `ServiceLoader`, or other runtime entry points. In this repository, pay particular attention to Spring/Jackson integration, `@CardRegistration`, and engine registries. A public method exposed to consumers outside this repository is not safe to delete based only on an internal no-usage report. Record uncertain candidates instead of removing them.
5. Remove every remaining definite unused field or method, using IntelliJ Safe Delete when available or an equivalent source edit after confirming there are no references. Do not remove a containing class just because IntelliJ reports it unused.
6. Run `./gradlew spotlessApply` again, rerun the same IntelliJ inspection, and review `git diff` plus `git diff --check`. Continue until no definite unused field/method findings remain. Report any uncertain findings that were retained. Do not run tests or commit.
