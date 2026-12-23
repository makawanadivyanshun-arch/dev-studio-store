# Dev Studio Store

**From Dev Studio** — created by **મકવાણા દિવ્યાંશુ**. Android package: `com.fromdevstudio.devstudiostore`.

## Included
- Unified F-Droid and Supabase catalog with deterministic filtering/ranking.
- GitHub release URL parser and APK asset metadata lookup.
- HTTPS APK download with observable progress, pause/resume/cancel, retries and optional SHA-256 verification.
- FileProvider installer handoff and Android unknown-app install permission flow.
- Supabase views/download counters and validated reviews.
- English, Gujarati and Hindi Android string resource sets.

## Requirements
Android Studio, JDK 17 and Android SDK Platform 35. The project is pinned to Android Gradle Plugin 8.7.3, Kotlin 2.0.21 and Gradle 8.9. Open the project root folder (the folder containing `settings.gradle.kts`).

Create an untracked `local.properties` in that root:
```properties
sdk.dir=/absolute/path/to/Android/Sdk
SUPABASE_URL=https://YOUR_PROJECT.supabase.co
SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_KEY
GITHUB_TOKEN=
```
The Supabase values may be empty for offline Supabase behavior. GitHub token is optional and only improves API rate limits. Never embed a Supabase service-role key in the app.

## Gradle Wrapper setup (one-time)

The wrapper launch scripts and `gradle/wrapper/gradle-wrapper.properties` are included and pinned to Gradle 8.9. The wrapper JAR could not be downloaded in the archive-editing environment, so generate it once using an installed Gradle 8.9 distribution:

```bash
gradle wrapper --gradle-version 8.9 --distribution-type bin
```

Run that command from the project root (the directory containing `settings.gradle.kts`). It creates `gradle/wrapper/gradle-wrapper.jar` and refreshes the wrapper scripts. Commit the generated JAR to source control. On Windows, run the command in PowerShell or Command Prompt; on macOS/Linux, run it in a terminal. After generation, use `./gradlew` (macOS/Linux) or `gradlew.bat` (Windows).

GitHub Actions prefers the wrapper. Until the wrapper JAR is committed, the workflow detects its absence and uses the explicitly pinned Gradle 8.9 fallback. It also caches Gradle dependencies.

## Build
```bash
./gradlew --no-daemon clean assembleDebug
./gradlew --no-daemon clean assembleRelease
```
On Windows use `gradlew.bat` in place of `./gradlew`. If the wrapper JAR has not yet been generated, complete the one-time setup above first.
Debug output: `app/build/outputs/apk/debug/app-debug.apk`. Release output is unsigned unless signing is explicitly configured. No keystore or passwords are supplied by this project; configure your own signing credentials securely before distribution.

## Supabase
Run `backend/supabase/schema.sql` in the Supabase SQL editor. Public anonymous access is limited by RLS policies. Client-side validation is not a substitute for server-side rate limiting; use an Edge Function or gateway if public review spam becomes an issue.

## Important platform notes
- Android 8.0+ requires the user to explicitly allow this app to install unknown apps.
- The installer opens Android's package installer; it never silently installs an APK.
- The app can only verify SHA-256 when a trusted expected hash is provided by metadata.
- F-Droid index is cached on disk and parsed with `JsonReader`; the 48 MiB / 5,000-app caps protect memory and storage.
- Runtime locale selection is persisted and applied through AppCompat application locales; all screen copy still needs ongoing resource-key coverage as screens evolve.
