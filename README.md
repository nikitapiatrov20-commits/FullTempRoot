# TempRoot 0.6 — kernel fingerprint catalog

Android diagnostics prototype targeting Android 10+ (minSdk 29).

## Changes in 0.5
- Added a local JSON catalog for observed kernel/device fingerprints.
- Added exact fingerprint matching for the known HONOR HEY2-W09 / Android 14 / kernel 5.10.252 test device.
- The UI labels a match as an observed fingerprint only; root compatibility remains explicitly unverified.
- Existing device diagnostics and session-backed TK log remain.

## Build
GitHub Actions workflow builds the debug APK. Download the `TempRoot-debug-APK` artifact from the completed workflow run.

## Important
This version remains a read-only diagnostics prototype. It does not obtain root, exploit vulnerabilities,
bypass Android protections, modify system partitions, or install privileged code. A kernel fingerprint
match does not establish exploitability, root support, or compatibility with KernelSU-family managers.


## CI maintenance in 0.6
- Updated `actions/checkout` to v6 (Node.js 24 runtime).
- Updated `actions/setup-java` from v4 to v5 to address its deprecation warning.
- Updated `gradle/actions/setup-gradle` to v6 and `actions/upload-artifact` to v6 to use current Node.js 24-compatible releases.
- `android-actions/setup-android@v4` is retained; it is a composite action, not the deprecated Node.js 20 JavaScript runtime.
