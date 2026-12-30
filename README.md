# TempRoot 0.4 — diagnostics foundation

Android diagnostics prototype targeting Android 10+ (minSdk 29).

## Changes in 0.4
- App version metadata aligned to `0.4` (`versionCode = 2`).
- TK now displays a session-backed list of diagnostic events with timestamps.
- Refreshing device information appends a new scan to the TK log.
- Log wording explicitly distinguishes diagnostics from successful root acquisition.
- Existing UI, Fix Center reference entries, and Developer Pain Statistics are retained.

## Build with GitHub Actions
The workflow installs JDK 17, Gradle 8.9, Android SDK Platform 35, and Build Tools 35.0.0.
Push the source to `main`/`master`, or run **Build TempRoot APK** manually from the Actions tab.
Download the `TempRoot-debug-APK` artifact from the completed workflow run.

## Current capability boundary
This version is still a read-only diagnostics prototype. It does not obtain root, exploit vulnerabilities,
bypass Android protections, modify system partitions, or install privileged code. The root indicator
is heuristic and is not proof of root access. Fix Center entries are reference guidance, not live
error detection. No exploit payloads or third-party executable components are included.
