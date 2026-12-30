# RESUME — pick this work up from another PC

Da qui si riprende il lavoro su un altro PC. Start here when the chat is opened on a different machine.

The repo lives at **`E:\Progetti Web\LastWave-Native`** and syncs through **GitHub**
(`https://github.com/fcapparuccia-dot/LastWave-Native.git`). It was moved out of the OneDrive folder on
2026-12-30, because Files-On-Demand placeholders broke AGP and CMake there (see
[docs/side-by-side-debug-build.md](docs/side-by-side-debug-build.md) §2 and §8). A new PC needs a clone
plus the four steps below; nothing else travels.

Context and full session state: [docs/side-by-side-debug-build.md](docs/side-by-side-debug-build.md).
House rules for agents: [AGENTS.md](AGENTS.md), [DESIGN.md](DESIGN.md) for UI.

**State at handoff (2026-12-30):** `main` = `51ffef7` (new "LW" icon artwork, blue/red/green/yellow
variants; `versionName` is still `5.4.2`, `versionCode` 41), `main...origin/main`, CI green — run
52731762135 built, signed and uploaded the release APK. On this PC a fresh toolchain was installed (§2)
and both `:app:assembleDebug` (`BUILD SUCCESSFUL in 4m 33s`, `app\build\outputs\apk\debug\app-debug.apk`,
137.7 MB, four ABIs) and the twelve unit-test classes the CI job runs (`85 tests, 0 failures, 0 errors,
0 skipped`) are green here. The only open item is still a real Android Auto run (see the end of this file).

Everything below assumes Windows, PowerShell and a phone on USB with USB debugging authorised.

```powershell
$repo  = 'E:\Progetti Web\LastWave-Native'       # outside OneDrive; the path contains a space
$sdk   = "$env:LOCALAPPDATA\Android\Sdk"         # here: C:\Users\fcapp\AppData\Local\Android\Sdk
# There is no java on PATH and JAVA_HOME is empty: the JDKs live under %USERPROFILE%\.jdks
#   jdk-21.0.13.1+2  -> JAVA_HOME for Gradle and the Android SDK tools
#   jdk-17.0.21.1+2  -> also required: app/build.gradle.kts pins the unit-test toolchain to Java 17
$java  = (Get-ChildItem "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue |
          Where-Object Name -like 'jdk-21*' | Select-Object -First 1).FullName
$jdk17 = (Get-ChildItem "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue |
          Where-Object Name -like 'jdk-17*' | Select-Object -First 1).FullName
$adb   = "$sdk\platform-tools\adb.exe"
```

Run that once per shell; steps 1–4 use those variables. Then confirm the four paths everything else
depends on — all must print `True` — and if `$sdk` does not, find the real SDK folder (Android Studio →
Settings → SDK) and set `$sdk` to it before going on:

```powershell
Test-Path "$sdk\platform-tools\adb.exe", "$repo\gradlew.bat", "$java\bin\java.exe", "$jdk17\bin\java.exe"
Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk", "$env:USERPROFILE\Android\Sdk" -ErrorAction SilentlyContinue
```

Do not assume either SDK default: the PC this file was first written on had it in
`C:\Users\fcapp\Android\Sdk`, this one only in `%LOCALAPPDATA%\Android\Sdk`.

## 1. Clone — no OneDrive step any more

```powershell
git clone https://github.com/fcapparuccia-dot/LastWave-Native.git $repo
git -C $repo status -sb        # expect: ## main...origin/main (clean)
```

The old copy lived in OneDrive and needed Explorer → right-click → **Always keep on this device** before
the first build, otherwise AGP died on dehydrated files (`AccessDeniedException` on
`generateDebugBuildConfig`, `Unable to delete directory` on `packageDebug`). That is gone with the move.
`docs/off-onedrive-build-dir.init.gradle.kts` is still in the repo and still works (`-I …` redirects every
module's `build/` to `%USERPROFILE%\lastwave-build`, overridable with `LASTWAVE_BUILD_DIR`), so keep it in
mind only if you build from a folder that OneDrive syncs. The normal build writes into `$repo\app\build`.

## 2. Install the toolchain

JDK 21 for Gradle, JDK 17 for the unit-test toolchain, and these SDK components — 37 is `compileSdk`, 36
is the `audio` module's, NDK/CMake are needed because the audio engine and USB driver are native:

```powershell
# cmdline-tools 23+ ships sdkmanager.bat as a thin wrapper around the new `android` CLI; on this PC it
# exited 1 without installing anything. Drive the classic CLI directly instead:
$sm = "$sdk\cmdline-tools\latest\lib\*"
& "$java\bin\java.exe" -cp $sm com.android.sdklib.tool.sdkmanager.SdkManagerCli --sdk_root=$sdk `
    'platforms;android-37.0' 'build-tools;37.0.0' 'ndk;28.2.13676358' 'cmake;3.22.1' 'platform-tools'
& "$java\bin\java.exe" -cp $sm com.android.sdklib.tool.sdkmanager.SdkManagerCli --sdk_root=$sdk --licenses
```

(`latest` may be a versioned folder such as `cmdline-tools\23.0`; if there is no `cmdline-tools` at all,
install it from Android Studio → SDK Manager → SDK Tools → "Android SDK Command-line Tools".)
`platforms;android-36` and `build-tools;36.0.0` are pulled by AGP on the first build. The Gradle daemon
itself is pinned to Java 25 (`gradle/gradle-daemon-jvm.properties`) and downloads it into
`%USERPROFILE%\.gradle\jdks` — nothing to install by hand.

Verify before going on:

```powershell
& "$java\bin\java.exe" -version          # 21
Get-ChildItem "$sdk\platforms", "$sdk\ndk", "$sdk\cmake" -Directory | Select-Object FullName
& $adb version
```

## 3. Point `local.properties` at this PC's SDK

It is gitignored, so a fresh clone has none at all and Gradle stops with `SDK location not found`. The
write is guarded, because writing a path that does not exist silently breaks every later build (that is
how this file was clobbered with a non-existent path once already):

```powershell
if (-not (Test-Path "$sdk\platform-tools")) { throw "No SDK at '$sdk' - fix `$sdk first (step 2)" }
Get-Content "$repo\local.properties" -ErrorAction SilentlyContinue    # keep a note of the old value
Set-Content "$repo\local.properties" "sdk.dir=$($sdk -replace '\\','/')"
Get-Content "$repo\local.properties"                                  # expect sdk.dir=<your path>; forward slashes or escaped backslashes both work
```

## 4. Build, install, launch

```powershell
Set-Location $repo
$env:JAVA_HOME = $java
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$env:PATH = "$java\bin;$sdk\platform-tools;$env:PATH"

.\gradlew.bat --no-daemon 'assembleDebug' '--console=plain'
# side-by-side debug app (blue icon, own package): add '-PapplicationId=com.lastwave.app.debug'

& $adb uninstall com.lastwave.app.debug          # only needed if an older debug build is installed
& $adb install -r "$repo\app\build\outputs\apk\debug\app-debug.apk"
& $adb shell am start -n com.lastwave.app.debug/com.lastwave.app.MainShellActivity
```

Expected result: `BUILD SUCCESSFUL` (≈4m 30s on a cold tree, most of it NDK/CMake for the four ABIs), the
APK in `$repo\app\build\outputs\apk\debug\app-debug.apk`, and both apps installed:

```powershell
& $adb shell pm list packages | Select-String 'lastwave'
& $adb shell dumpsys package com.lastwave.app.debug | Select-String 'versionName|versionCode'
```

The debug icon must read blue and the release icon the lime "LW" artwork; both apps are named "LastWave"
on the launcher — the debug one is labelled **LastWave Debug** (`app/src/debug/AndroidManifest.xml`),
which is the whole point of the side-by-side build.

### The unit tests the CI job runs

Twelve classes, split in two steps of `.github/workflows/build.yml`; they are the regression set and they
were green on this PC (`85 tests, 0 failures, 0 errors, 0 skipped`):

```powershell
& "$java\bin\java.exe" -classpath 'gradle\wrapper\gradle-wrapper.jar' `
    org.gradle.wrapper.GradleWrapperMain ':app:testDebugUnitTest' '--console=plain' `
    --tests 'com.lastwave.app.data.download.YouTubeDownloadResolverTest' `
    --tests 'com.lastwave.app.data.download.TrackDownloadTransferTest' `
    --tests 'com.lastwave.app.data.download.DownloadPayloadValidationTest' `
    --tests 'com.lastwave.app.data.music.AwaitSharedStreamTest' `
    --tests 'com.lastwave.app.data.download.ClearAllDownloadsTest' `
    --tests 'com.lastwave.app.data.download.AudioRestoreScanTest' `
    --tests 'com.lastwave.app.data.download.Mp4FlacRemuxerTest' `
    --tests 'com.lastwave.app.data.download.Fmp4IndexBuilderTest' `
    --tests 'com.lastwave.app.playback.ChunkedRangeDataSourceTest' `
    --tests 'com.lastwave.app.data.music.PlaybackCandidateRaceTest' `
    --tests 'com.lastwave.app.ui.feed.MoodChipsScreenTest' `
    --tests 'com.lastwave.app.ui.feed.FeedChipScreenTest'
```

The per-class XML results land in `app\build\test-results\testDebugUnitTest`. Do **not** expect the whole
`:app:testDebugUnitTest` to be green — see the traps.

### If the shell kills long commands

Some agent shells kill a command as soon as it returns no output, which aborts Gradle mid-build. Run it
detached and poll the log. The child `powershell.exe` inherits this shell's environment, so export
`JAVA_HOME`/`PATH` **before** `Start-Process` (step 4 already did) — a detached script that only sets the
location dies with `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH`,
`exit=9009`:

```powershell
$log = "$env:TEMP\lw-build.log"
$job = "$env:TEMP\lw-build.ps1"
@"
Set-Location '$repo'
& "$java\bin\java.exe" -classpath 'gradle\wrapper\gradle-wrapper.jar' org.gradle.wrapper.GradleWrapperMain 'assembleDebug' '-PapplicationId=com.lastwave.app.debug' '--console=plain' *> '$log'
"exit=`$LASTEXITCODE" | Out-File '$log' -Append
"@ | Set-Content $job -Encoding utf8

Start-Process powershell -WindowStyle Hidden -ArgumentList @('-NoProfile','-ExecutionPolicy','Bypass','-File',$job)
Get-Content $log -Tail 5                 # repeat until the line "exit=" appears; 0 means green
```

Two details in that script matter: the command line is one quoted string (`Start-Process -ArgumentList
<array>` does not quote arguments containing spaces, which breaks both `E:\Progetti Web\…` and the paths
under it), and `java -classpath gradle\wrapper\gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain`
replaces `gradlew.bat`, which can otherwise stop on `Terminare il processo batch (S/N)?` once its parent
shell is gone.

## Traps already paid for — do not rediscover them

* **Quote Gradle properties**: PowerShell 5.1 turns an unquoted `-PapplicationId=com.lastwave.app.debug` into `-PapplicationId=com` **and** `.lastwave.app.debug`, and Gradle answers `Task '.lastwave.app.debug' not found`. Always `'-PapplicationId=com.lastwave.app.debug'`.
* **Two JDKs are needed**: `JAVA_HOME` = JDK 21 for Gradle, but `app/build.gradle.kts` pins the unit-test launcher to `JavaLanguageVersion.of(17)`. With only one JDK the test task fails on toolchain provisioning; keep both under `%USERPROFILE%\.jdks`.
* **The first Robolectric run needs one 144 MB jar**: `org.robolectric:android-all-instrumented:14-robolectric-10818077-i7`. On this PC Gradle's own download failed and every Robolectric class came back `classMethod FAILED` / `Failed to fetch maven artifact`. Fix: drop the jar (plus `.pom` and `.sha1`, verify the `.sha1` matches) into `%USERPROFILE%\.m2\repository\org\robolectric\android-all-instrumented\14-robolectric-10818077-i7\`. CI caches `~/.m2/repository/org/robolectric` for exactly the same reason (`.github/workflows/build.yml`).
* **The full `:app:testDebugUnitTest` is red, and always was**: `testOptions { unitTests.isReturnDefaultValues = true }` is set without `isIncludeAndroidResources`, so Robolectric tests that reach resources throw `Resources$NotFoundException` (e.g. `radio_fm_title`, `FeedRepository.kt`). Pre-existing, unrelated to any code change, and the CI job runs only the twelve classes above. Do not chase it inside a feature commit.
* **`-I docs/off-onedrive-build-dir.init.gradle.kts` is optional now** (the repo is off OneDrive). It is still the way to move `build/` elsewhere: `LASTWAVE_BUILD_DIR` (or `-Dlastwave.buildDir=`) overrides the output root, default `%USERPROFILE%\lastwave-build`.
* **`Cannot snapshot …\liboboe.so: not a regular file`** only happens when sources or Gradle caches sit in OneDrive: delete that single `%USERPROFILE%\.gradle\caches\<ver>\transforms\<hash>` folder and rebuild; never the whole `.gradle`.
* **`INSTALL_FAILED_UPDATE_INCOMPATIBLE`** = the APK was signed with the other machine's `%USERPROFILE%\.android\debug.keystore`. `adb uninstall com.lastwave.app.debug` first, or copy that keystore across.
* No `release.keystore` travels with the repo: `assembleRelease`/`rawRelease` cannot be signed here. Debug builds need nothing.
* **Removing a built git worktree**: `git worktree remove` deletes tens of thousands of files one by one (tens of minutes); purge it first with `robocopy <empty dir> <worktree> /MIR`, then remove the directory.
* **Free disk on C:**: SDK + NDK ≈3 GB, `%USERPROFILE%\.gradle` ≈2.3 GB, plus the Gradle-downloaded JDK 25. A full disk shows up as `curl: (23) Failure writing output to destination` or odd compiler errors, never as a clean message.
* **Paths with spaces**: `E:\Progetti Web\LastWave-Native` has one, exactly like the old `Siti Web`. That is why `app/src/main/cpp/CMakeLists.txt` forces `BUILD_LSR_TESTS_ISSET 0` (soxr 0.1.3 hands a space-containing path to `cmake_dependent_option`). Keep that guard if you ever rename the folder.
* Keep every EOL as found: the workspace mixes CRLF and LF (all files of this doc set are CRLF).

## What is left to do

1. **Real Android Auto run** — the only unverified item. With the blue debug app: search bar query, voice search, "Popular now"/"Recently played" on an empty library, offline fallback in airplane mode, artwork fallback for a track without a cover. Capture with `adb logcat -c` then `adb logcat -s AndroidAutoMediaLibrary MusicPlaybackService* AndroidRuntime Car*` into a file and read it.
2. Decide a `CHANGELOG.md` entry for the `-PapplicationId` property and the debug icon override, and whether to keep the property or move it to the existing `docs/community-daily-discover.init.gradle` `applicationIdSuffix` pattern. Also decide whether the new "LW" artwork (already in `main`, `versionName` still `5.4.2`) ships as 5.5.0.
3. Optional: blue PNG `mipmap-*` overrides in `app/src/debug/res/` for the `-PminSdk=24` variant (Android 7/8 uses the legacy PNGs, which in debug still carry the release artwork).
4. Optional: Desktop Head Unit for a visual Auto check without a car — `sdkmanager "extras;google;auto"`, `adb forward tcp:5277 tcp:5277`, then `desktop-head-unit.exe -a`.
5. Done with the 5.5.0 artwork: every adaptive icon (`ic_launcher`, `_red`, `_green`, `_yellow` and their `_round` twins) points at the single `@drawable/ic_launcher_background`, so the debug override (`app/src/debug/res/drawable/ic_launcher_background.xml`, blue gradient, plus `ic_launcher_field` = `#FF2979FF` for the in-app previews) recolours all four variants at once. Only the legacy PNGs are left (point 3).

If the car still shows the old icon, it is showing the **release** app (`com.lastwave.app`, same display name) or a remembered bitmap: `adb shell am force-stop com.google.android.projection.gearhead`, and remember `versionCode` is 41 now (it was 33 during the 2026-11-18 session, which is why old notes mention 33).
