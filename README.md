# TempRoot 0.3 — Diagnostics UI foundation

Android diagnostics prototype for Android 10–16.

## Included in 0.3
- Existing device diagnostics retained.
- TK session log screen with copy-to-clipboard.
- Fix Center reference catalog.
- Developer Pain Statistics easter egg (broken walls: -10).
- Main-screen entry point labelled “Создать TempRoot”.
- KernelSU-family direction documented (KernelSU, KernelSU Next, SukiSU Ultra).

## Build on GitHub Actions

The repository workflow installs the build tools on the GitHub runner automatically:
- JDK 17
- Gradle 8.9
- Android SDK Platform 35 and Build Tools 35.0.0

To build:
1. Upload/push this project to a GitHub repository.
2. Open the repository's **Actions** tab.
3. Select **Build TempRoot APK**.
4. Press **Run workflow** (or push to `main` / `master`).
5. Open the successful workflow run and download the **TempRoot-debug-APK** artifact.
6. Extract the artifact ZIP; the installable file is `app-debug.apk`.

The APK is produced by GitHub Actions. It is not included in this source archive.

## Important scope

The current build remains read-only. The “Создать TempRoot” entry prepares/copies a device report; it does not exploit vulnerabilities, bypass a bootloader, alter SELinux, patch a boot image, or install privileged code. TK currently logs actual diagnostics performed by this prototype; it is not yet connected to a root installer. Fix entries are reference templates, not claimed detections.
