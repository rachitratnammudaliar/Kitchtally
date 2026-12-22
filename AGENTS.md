# AGENTS.md — Kitchtally

Instructions for any AI coding agent (Codex, Claude Code, Copilot, Cursor and others) working in this repository.

## What this is
Kitchtally: an offline grocery, pantry and household-items tracker for Android and iPhone. Current release v1.32.0. Features include Pantry tiles with his own order and hidden items, kits (Medicine kit via "Add many"), brands inside an item, shop trips, barcodes, Inventory with totals by type (Food, Medical, Household, Personal care), Weekly (bought and consumed with values), and "Fix with AI" (paste change lines; preview; apply). App page: https://rachitratnammudaliar.github.io/Kitchtally/

## Stack
- Android: Kotlin, Jetpack Compose, Room (`app/`). Gradle wrapper: `./gradlew`.
- iPhone: Swift, SwiftUI (`ios/`).
- Version in `version.txt`; history in `CHANGELOG.md`; privacy in `PRIVACY.md`.

## Rules for this app
- **Android first, then iOS.** Ship and verify Android, then bring the same change to the iPhone app.
- **Fully offline:** no internet permission, no accounts, no analytics. CI fails the build if the APK asks for `android.permission.INTERNET`. Data lives only on the phone; backups are files the user exports.
- Database: Room, currently version 14. Every schema change needs a migration plus a case in `MigrationTest`; never drop his data.
- Kit values and free items count as "already had", never as money spent.
- Keep `README.md`, `CHANGELOG.md` and the in-app "What's new" in step with every release.
- No new libraries without a reason Rachit agrees with.

## Build, test, release
- Android tests and build (as CI runs them): `./gradlew --no-daemon :app:testDebugUnitTest :app:assembleRelease`. iOS: `ios/test.sh`, then `ios/build-ipa.sh` (needs `brew install xcodegen`).
- Work on a branch named `update/<version>`, open a pull request to `main`.
- `.github/workflows/release.yml` builds and tests every push and pull request. When `version.txt` on `main` holds a version that has no release yet, it publishes GitHub release `v<version>` with the Android APK (and the iOS build).
- Emulator lab: push to `update/**` runs `.github/workflows/lab.yml` (`connectedDebugAndroidTest` with `MigrationTest`, then `scripts/lab.sh`, about 150 real-user checks). Results go to branch `lab/<branch>`. All checks must pass before merging; a failing check is either a real bug to fix or a test-script problem to fix, never ignored.
- Test like a real user across many real-life scenarios before releasing. Bundle changes into one good release, not many tiny ones.
- Rachit's standing permission: for a finished release whose tests pass, merge and publish without asking, then send him the release link and a short report (changes, tests, issues, suggestions).
- His phone updates apps from GitHub releases through Obtainium, so the APK file name and release tag pattern must not change.

## Working with Rachit (applies to every task in this repo)

- **Owner:** Rachit Ratnam Mudaliar, Software Systems student at Kauno Kolegija (Kaunas, Lithuania) and freelance developer. Works on a MacBook Air (macOS, Safari, Terminal) and a Samsung Galaxy A36 (Android).
- **Commits:** every commit is credited only to him: `git -c user.name="Rachit Ratnam Mudaliar" -c user.email="rachitratnam@gmail.com" commit ...`. Never add AI co-author lines, "Generated with" lines or bot committers. AI showing up in Contributors looks unprofessional to him.
- **Secrets:** never read, print, commit or ask for keystores, signing keys, passwords, tokens or `.env` files. If one is pasted, tell him to rotate it.
- **Costs:** zero. No paid services, plans or upgrades without his explicit yes.
- **Talking to him:** short, direct, step by step. Commands and drafts in copyable code blocks, one per step. Actionable advice over explanation.
- **Done means checked:** run the tests and look at the result before saying anything works. Report what changed, what was tested, issues found and suggestions.
- **Ask first** before anything irreversible, anything that sends messages or spends money, or anything outside this repo.
