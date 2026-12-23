# Local setup
1. Install Android Studio, JDK 17 and Android SDK Platform 35.
2. Open the `Dev Studio Store` directory in Android Studio and allow Gradle sync.
3. Add optional Supabase URL and anon key to the root `local.properties` file; never commit that file.
4. Execute `backend/supabase/schema.sql` in the Supabase SQL editor if backend reviews and view counters are wanted.
5. Run the app on Android 8.0+ with network access. APK installation requires user approval in Android's per-app unknown-source settings.

## CLI build
```bash
gradle --no-daemon clean assembleDebug
gradle --no-daemon assembleRelease
```

## GitHub Actions
Push the repository. Optional repository Actions secrets: `SUPABASE_URL`, `SUPABASE_ANON_KEY`; `GITHUB_TOKEN` is automatically available in Actions and can be used for GitHub API requests. The workflow uploads debug and release APK artifacts. Add release signing only through protected CI secrets and a separate signing configuration.
