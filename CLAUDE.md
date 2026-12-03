# Proyecto: Launcher Anual México (Fire TV / Android TV)

The user speaks Spanish (Mexico) and is not technical. Answer in plain Spanish with numbered steps.
This file is checked into the repo, which may become public. Device data and personal data go in
`CLAUDE.local.md`, which is gitignored and never committed.

## Goal

A home-screen launcher for Fire TV / Android TV whose look changes with:
- **the month**: 12 Mexican themes (see below);
- **the time of day**: day, afternoon, night;
- **the real weather**: sunny, cloudy, rain, storm.

It ships with a **default "México" theme**. Custom **theme packs** come later (for example, One Piece).

The project must be usable by anyone:
- to install it, download the APK from GitHub Releases;
- to build it, clone the repo and run one command, using Docker. Nothing else is installed on the PC.

## Rules for working here

1. **Work one phase at a time.** Each phase must compile and run before the next one starts. Wait for the user's OK between phases.
2. **Ask before you install anything** on the PC, pull Docker images, create the GitHub repo or publish releases. Say what it is, how big it is and why it is needed.
3. **Do not touch the TV from this project.** It only produces the APK. The house network project (`C:\Proyectos\WiFi`) installs it on the TV.
4. **Keep these files updated:**
   - `README.md`: what it is, install, build.
   - `docs/BITACORA.md`: every step taken, with the date. The user wants a record of how it was made.
   - `docs/PLAN.md`: phases and status.
5. Never commit personal data: the location, the IP, names or credentials.
6. Write code comments in Spanish where it helps. Use the log tag `MiLauncher`.

## Technical decisions (already agreed with the user)

| Topic | Decision | Reason |
|---|---|---|
| Build | **Docker**, with an image built from `eclipse-temurin:17-jdk` plus Google's official Android cmdline-tools. Run it with `build.ps1` / `build.sh`. | Java and the Android SDK are NOT installed on Windows. The user asked to use Docker. |
| Language / UI | Kotlin + Jetpack Compose for TV (`androidx.tv`) | |
| Libraries | Keep them minimal. **No Hilt, no Ktor in v1.** Use Lottie only if really needed. Draw effects with Compose Canvas. | The target TV has 2 GB RAM and runs with very little free memory. |
| minSdk / target | minSdk 28 (Android 9 / Fire OS 7). Target is whatever Fire OS / the Appstore accepts (33 or more). | |
| Package name | `io.github.granmasterjc.launcher` | Decided 03-dec-2026. Cannot change without reinstalling. |
| ABI | The APK must run on **armeabi-v7a** (32-bit). | |
| Install location | `android:installLocation="internalOnly"` | The TV has a slow USB adopted as storage. Moving apps there crashed the TV twice. |
| Weather | **Open-Meteo**: free, no API key. The location is set inside the app (default CDMX, 19.43, -99.13). | Not hardcoded, so anyone can use it. |
| Backgrounds | **Drawn in code** (sky, sun/moon, clouds, rain, snow, ornaments, papel picado…). Paint once to a bitmap and only animate transforms. | Light, and no copyright issues. |
| HOME button on Fire TV | **AccessibilityService** that detects `com.amazon.tv.launcher` in the foreground and launches ours (the same method Projectivy uses). Also declare LAUNCHER + HOME categories for Android TV. | **NEVER `pm disable-user com.amazon.tv.launcher`.** On a Fire **TV** set it also handles HDMI inputs, Live TV and Settings. Disabling it can brick the UX, and on Fire OS 7.7 it is protected anyway. |
| Google Play Services | Do not use them. | Fire TV does not have them. |
| License / repo | **PolyForm Noncommercial 1.0.0** since v0.4.1 (versions up to 0.4.0 were MIT). © 2026 pepecharly: free for study and non-commercial use, no selling. Public repo `github.com/pepecharly/launcher-anual-mexico`. Contributions grant the author rights, including commercial use (`CONTRIBUTING.md`). | Changed 03-dec-2026 by the user: v2 will be commercial (stores, paid templates and features). |

## Themes (Mexico)

| Month | Theme | Month | Theme |
|---|---|---|---|
| January | Día de Reyes | July | Verano |
| February | Amor y amistad | August | Regreso a clases |
| March | Primavera | September | Fiestas patrias |
| April | Día del Niño | October | Halloween |
| May | Día de las Madres | November | Día de Muertos |
| June | Día del Padre | December | Navidad: apps as hanging Christmas ornaments that sway, snowy village |

Time of day: **day** 06:00–17:00, **afternoon** 17:00–19:30, **night** 19:30–06:00.
Weather overlay: clear, cloudy, rain (animated drops), storm. Add snow and leaves where they fit the theme.

Each theme defines its palette, the app-icon decoration (gift, pumpkin, ornament…), its background, its font and its open-app animation.
Fonts must be OFL and bundled inside the app.

## Phases

- **Phase 1: MVP.**
  - Grid of installed apps (PackageManager, LAUNCHER category), launched with `getLaunchIntentForPackage`.
  - Top bar with the time (12 h, AM/PM), the date in Spanish and the real weather.
  - Solid D-pad focus handling with no focus traps.
  - HOME redirect service.
  - Static background.
  - Docker build plus `build.ps1` / `build.sh`.
- **Phase 2: themes.** `ThemeManager` by month and time of day, icon decorations, background crossfade.
- **Phase 3: animations.** Open-app animations per theme; rain, snow and leaves drawn on Canvas.
  - Pause all animation in onPause.
- **Phase 6 (packaging).** Signed release build, GitHub Release with the APK, install instructions.
- **Version 2 (later, do not start):**
  - Backend on the user's VPS (still in development): `/api/theme`, `/api/photos` from Immich, WebSocket.
  - Photo-frame ambient mode (Ken Burns), music with ExoPlayer, Alexa Skill and voice commands.

## Theme packs (custom)

Design the theme system so that a pack can be added without touching the core code (data plus drawables).
**Copyrighted themes (One Piece, etc.) are personal use only.** Never put them in a public repo or a public release.
Keep them in a gitignored folder or a private repo.
Reference for a One Piece design: https://github.com/kevinAcevedo240/grand-line-tv. It is a fan project, and its two images are © Toei / Shueisha.

## Deliverable to the Wi-Fi project

- Output: `dist/launcher-anual-mexico-<version>.apk` (armeabi-v7a, or universal).
- Report the package name and the AccessibilityService component name. The WiFi project needs them:
  - to install the APK with `adb install --install-location 1`;
  - to enable the service;
  - to switch off Projectivy's redirect service, so that the two do not fight.

## Decisions taken (03-dec-2026)

1. Docker build image: approved.
2. GitHub: Claude created the public repo through the GitHub API, using the login stored in Git Credential Manager.
3. Public repo. MIT at first; changed to PolyForm Noncommercial 1.0.0 on 03-dec-2026 (v0.4.1).
4. Package name: `io.github.granmasterjc.launcher`.

## PC inventory (03-dec-2026)

- Installed: Docker 29.8 (Docker Desktop, 6 CPU, 8 GB), Git 2.51, Node 25, Python 3.14, VS Code, WSL, ADB (winget Google.PlatformTools).
- Missing: Java, Android SDK (these go in Docker) and GitHub CLI.
- Disk: about 60 GB free on C:.
