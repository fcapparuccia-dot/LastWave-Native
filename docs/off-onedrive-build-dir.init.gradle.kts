// Redirects every module's build directory outside the synced OneDrive tree.
//
// NOTE (2026-12-30): the repo has been moved out of OneDrive to
// E:\Progetti Web\LastWave-Native, where the normal build writes into the
// project's own build/ and this script is NOT needed. It is kept because it is
// still the way to build from a OneDrive-synced copy, or to move the output
// tree to another disk (LASTWAVE_BUILD_DIR / -Dlastwave.buildDir=).
//
// The repo used to live inside OneDrive. Files-On-Demand dehydrates generated files
// into read-only cloud placeholders (reparse tag 0x9000e01a), after which AGP
// fails with AccessDeniedException in generateDebugBuildConfig or "Unable to
// delete directory" in packageDebug. Building into <home>/lastwave-build instead
// of build/ removes that failure on every machine, without changing any path in
// the project files.
//
//   gradlew.bat -I docs/off-onedrive-build-dir.init.gradle.kts assembleDebug
//
// Override the location with LASTWAVE_BUILD_DIR (environment) or
// -Dlastwave.buildDir=... inside GRADLE_OPTS.
val outRoot = java.io.File(
    System.getenv("LASTWAVE_BUILD_DIR")
        ?: System.getProperty("lastwave.buildDir")
        ?: java.io.File(System.getProperty("user.home"), "lastwave-build").path,
)

gradle.beforeProject {
    val rel = if (path == ":") "root" else path.removePrefix(":").replace(':', '-')
    layout.buildDirectory.set(java.io.File(outRoot, rel))
}
