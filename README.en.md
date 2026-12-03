# 🇲🇽 Launcher Anual México

[Español](README.md) · **English**

**Current version: [v1.0.0](https://github.com/pepecharly/launcher-anual-mexico/releases/latest)** (test release) · Fire TV and Android TV · Android 9 or newer

> [!CAUTION]
> **Use it at your own risk.** This is a test release provided "as is", with no warranty. Anyone who installs the APK, turns on the accessibility service or changes TV settings does so on their own. The author is not liable for failures, data loss or damage to any device.
> Before installing, read **[Before you install](#before-you-install)** (backup and setup) and **[How to put your TV back the way it was](#undo)**.

**Your TV changes with the year, the time of day and the weather in your city.**

🎯 **The goal:** a home screen **without the ads of the Amazon home screen**, friendlier and made your way: your apps, your agenda, your weather and your themes.

A home-screen launcher for **Fire TV** and **Android TV**, with a living landscape for every month. In December your apps are ornaments swinging from tinsel over a snowy village. In September, red-white-and-green *papel picado* flutters under fireworks. In November, marigolds (*cempasúchil*) bloom for the Day of the Dead. If it rains outside, it rains on your screen too.

> The app itself is in Spanish for now. Choosing the language (or using the TV's language) is planned for version 2.

![Christmas at night: apps are ornaments hanging from tinsel](docs/capturas/navidad-noche.jpg)

<p align="center">
  <img src="docs/capturas/muertos-tarde.jpg" width="49%" alt="Day of the Dead at sunset">
  <img src="docs/capturas/patrias-noche.jpg" width="49%" alt="Independence Day at night with papel picado">
  <img src="docs/capturas/amor-dia-nublado.jpg" width="49%" alt="Valentine's Day on a cloudy day">
  <img src="docs/capturas/halloween-tormenta.jpg" width="49%" alt="Halloween with a thunderstorm">
</p>

> The screenshots come from the included simulator, with sample apps and data.

## ✨ Features

| | |
|---|---|
| 🗓️ **12 Mexican themes** | Three Kings' Day, Valentine's, Spring, Children's Day, Mother's Day, Father's Day, Summer, Back to School, Independence Day, Halloween, Day of the Dead and Christmas. Each month brings its own landscape, ornaments, font and app-opening animation. |
| 🌅 **Day, afternoon and night** | The landscape follows the clock: bright sun, orange sunset, or moon and stars. |
| 🌦️ **Live real weather** | Clouds that move faster with more wind, rain, lightning, snow and fog, from real [Open-Meteo](https://open-meteo.com) data (no account or key). |
| 🎠 **PS3-style carousel** | Your apps slide by as the month's ornaments: baubles, gifts, hearts, balloons, pumpkins, flowers… The ones you use most come first. |
| 📅 **Daily agenda** | "Today: Juan's birthday", "Pay the power bill: on the 5th (in 2 days)", "Nothing scheduled today". Reads your Google Calendar and a list of fixed dates. |
| 📰 **Discreet news line** | Dollar, euro, the Mexican stock index (IPC) and headlines: general, local and sports. You choose what to show, or turn it off. |
| ⚙️ **Settings with live preview** | Font and app size, font family, 12/24-hour clock, °C or °F, hide and sort apps, effects… plus a small screen that shows how it will look. |
| 📺 **Inputs and connections** | HDMI, antenna and cable, Wi-Fi, Ethernet, audio and USB, each with its state: signal, standby or no cable. A console is shown together with its port ("HDMI 4 · PlayStation 4"), and you can rename them ("Cable · izzi"). HDMI plays inside the launcher, without going through Live TV or the Prime Video PIN, and it tries to wake a console in standby. It measures your internet speed and opens USB drives with VLC. |
| ☼ **TV properties** | Volume, plus shortcuts to picture (brightness, contrast), sound, network and Bluetooth settings. |
| 🪶 **Lightweight** | Made for a TV with 2 GB of RAM: landscapes are drawn once and only animated, and everything pauses when you open another app. |
| 🎨 **Your own themes** | Make your own theme pack with your images, without touching code ([`docs/TEMAS.md`](docs/TEMAS.md), in Spanish). |

<p align="center">
  <img src="docs/capturas/doce-meses.jpg" alt="The 12 themes of the year">
</p>

<p align="center">
  <img src="docs/capturas/ajustes-vista-previa.jpg" width="49%" alt="Settings with live preview: the yellow frame marks what changes">
  <img src="docs/capturas/entradas.jpg" width="49%" alt="Inputs and connections with their state">
</p>

<a id="before-you-install"></a>

## 🛡️ Before you install

Do it in this order. **Back up first, change things after.**

1. **Back up your stuff.** Fire TV has no full backup, so write down or take photos of:
   - your **picture and sound** settings;
   - the **names of your HDMI inputs**;
   - the **apps you have installed**, and the accounts and passwords of those apps.

   Purchased apps stay in your Amazon account. With ADB (step 4) you can save the list of apps:
   `adb shell pm list packages -3 > my-apps.txt`
2. **Turn on developer mode.** Fire TV has no "administrator mode"; this is the equivalent:
   - **Settings → My Fire TV → About**: press OK **7 times** on the device name, until it says you are a developer;
   - **Settings → My Fire TV → Developer options**: turn on **ADB debugging** and **Apps from unknown sources** (on some versions this is set per app, for the app you install with, such as *Downloader*).
3. **Write down the TV's address:** **Settings → My Fire TV → About → Network** (something like `192.168.x.x`).
4. **Connect your PC to the TV** (to install, and so an AI assistant on your PC can install and check errors for you):
   - on the PC: `adb connect <TV-address>:5555`;
   - on the TV, accept **"Always allow from this computer"**.

   This lets an assistant such as Claude Code reach the TV, but only from your PC and with your permission. When you are done, you can turn ADB debugging off.
5. **Don't install on a USB drive adopted as storage:** always use internal storage (`--install-location 1`).
6. **Never disable the Amazon home screen** (`pm disable-user com.amazon.tv.launcher`): on a Fire TV set it also handles HDMI inputs, Live TV and settings. This launcher does not need it.

<a id="undo"></a>

## ↩️ How to put your TV back the way it was

This launcher does not delete or change anything in the system. To remove it:

1. **Settings → Accessibility**: turn off **Launcher Anual**. The Home button opens the Amazon home screen again right away.
2. **Settings → Applications → Manage installed applications → Launcher Anual → Uninstall**. With ADB: `adb uninstall io.github.granmasterjc.launcher`.
3. If you no longer need them, turn off **ADB debugging** and **Apps from unknown sources** in Developer options.
4. **Only as a last resort:** **Settings → My Fire TV → Reset to factory defaults**. It erases everything, which is why the backup in step 1 matters.

## 📥 Install

Requirements: Fire TV or Android TV with Android 9 (Fire OS 7) or newer.

1. Download the APK from [**Releases**](https://github.com/pepecharly/launcher-anual-mexico/releases). It is a **test release**: use it at your own risk.
2. Install it on the TV's **internal storage**, for example with ADB:
   ```bash
   adb install --install-location 1 launcher-anual-mexico-<version>.apk
   ```
3. **Fire TV:** turn on the **Launcher Anual** accessibility service, so the Home button on the remote opens this launcher.
   Never disable the Amazon home screen: on a Fire TV set it also handles HDMI inputs and settings.
4. **Android TV:** choose it as your home screen.
5. In **Ajustes → Clima** (Settings → Weather), type your city.
6. Optional: to see the Wi-Fi name under **Entradas** (Inputs), Android 9 requires the location permission. It is requested when you press the button, or with `adb shell pm grant io.github.granmasterjc.launcher android.permission.ACCESS_COARSE_LOCATION`. The app does not use your location for anything else.

> The official APK is signed by the author. An APK you build yourself is signed with a test key and cannot be installed over the official one: uninstall one before installing the other.

## 🛠️ Build

You only need **Docker** and **Git**. No need to install Java or the Android SDK.

```bash
git clone https://github.com/pepecharly/launcher-anual-mexico.git
cd launcher-anual-mexico
./build.sh          # Linux / macOS
.\build.ps1         # Windows (PowerShell)
```

The APK ends up in `dist/`.

With `-Personal` (Windows) or `--personal` (Linux/macOS), the APK also includes your private themes and your agenda. That APK is for your own TV only.

## 🖥️ Monitor (for your PC)

A page that opens in your PC's browser to preview and customize everything without touching the TV. The code is in [`herramientas/monitor/`](herramientas/monitor/).

**What you need:** only **Python 3.8 or newer**, with no extra libraries. Docker is optional: it is only needed to build the APK from the monitor.

**Install it:**

1. Download the project: green **Code → Download ZIP** button and unzip it, or use `git clone`.
2. **Windows:** double-click **`instalar-monitor.bat`**. It checks for Python (and asks before installing it if missing), creates a **"Monitor Launcher Anual"** shortcut on the Desktop and opens it.
3. **Linux / macOS:** `sh herramientas/monitor/instalar-monitor.sh`, then `monitor-launcher`.
4. Without installing anything else: `python herramientas/monitor/monitor.py`. It opens at http://127.0.0.1:8765, which is only reachable from your PC.

**What it has:**

- **Preview:** a TV simulator. Arrow keys and Enter work like the remote. Choose the month, time of day, weather, clouds and wind, and see the Settings, All apps, Inputs and TV screens.
- **Themes:** the 12 months, with their day, afternoon and night backgrounds and their ornaments.
- **My images and Editor:** upload your images, crop them to 1920×1080 and use them as a month's background.
- **Agenda:** type your fixed dates (birthdays, bills, routines). They are saved in `privado/`, which is never uploaded.
- **Status:** plan phases, built APKs and build buttons.

**Customize it:**

| I want… | Where |
|---|---|
| My own backgrounds or ornaments | **Mis imágenes** tab, or a new theme pack in `temas/<name>/` ([`docs/TEMAS.md`](docs/TEMAS.md)). |
| Themes just for me (characters, family photos) | `themes-private/<name>/`. Never uploaded; included when building with `.\build.ps1 -Personal`. |
| My fixed agenda | **Agenda** tab (saved in `privado/agenda.json`). |
| Change the drawings of the Mexico theme | `herramientas/generar_tema_mexico.py` (needs Pillow), then regenerate. |
| Change the monitor itself | `herramientas/monitor/monitor.py` (server) and `pagina.html` (the page). Plain HTML and Python, no libraries. |

![Monitor: Agenda tab](docs/capturas/monitor-agenda.jpg)

## 🗺️ What's next

See [`docs/PLAN.md`](docs/PLAN.md) (in Spanish). Planned for version 2:

- touch screens and other smart TVs;
- a voice assistant;
- themes by country and by interest (anime, sports, gaming, science);
- YouTube and Spotify alerts;
- background music and a photo frame;
- choosing the language (Spanish, English…) or using the TV's language.

The whole build process is recorded in the [log](docs/BITACORA.md) (in Spanish).

## 🤝 Contributing

Ideas, new themes, fixes and translations are welcome:

- open an *issue* or a *discussion*;
- or send a *pull request*.

Read [`CONTRIBUTING.md`](CONTRIBUTING.md) first. Themes must be original: characters or copyrighted images are not accepted.

**Version 1 is kept intact.** Community improvements come in as **modules**: a theme pack, or a new feature in its own folder that is off by default. They are developed on the `main` branch. The published version 1 stays frozen in its tag (`v1.0.0`) and in the protected `version-1` branch. How to make a module: [`CONTRIBUTING.md`](CONTRIBUTING.md#modulos).

### 💛 Donations

For now the project is for **testing, improving and learning**, and no money is asked. When the **full version** (version 2, for app stores) arrives, there will be a way to **donate** to support its development.

## 🙌 Like it? Share it

- Give the repository a **⭐ star**: it helps more people find it.
- **Share it** with anyone who has a Fire TV or Android TV.
- If you install it, make a theme or show it in a video, **tag the author**. The author's social media will be added here soon; in the meantime, tell us in [Discussions](https://github.com/pepecharly/launcher-anual-mexico/discussions) and post a photo of your TV. We'd love to see it!

## 🙏 Credits

- **Launcher Anual México** is an open-source project by **pepecharly**. If it helped you, give it a star.
- Weather: [Open-Meteo](https://open-meteo.com) (free, no key).
- Exchange rates: [Frankfurter](https://www.frankfurter.app) (European Central Bank).
- IPC: Yahoo Finance.
- Headlines: Google News. Each piece of data belongs to its owner.
- Fonts: Lobster, Berkshire Swash, Pacifico, Creepster and Sniglet, from Google Fonts, under the [SIL OFL 1.1](docs/licencias-fuentes/).
- Built with Kotlin and Jetpack Compose for TV (Apache 2.0).
- The 12 Mexican themes are drawn in code: they use no one else's photos or characters.
- Fire TV is a trademark of Amazon and Android TV is a trademark of Google. This project is **not affiliated** with either.

## ⚖️ License and copyright

**© 2026 pepecharly (GranMasterJC). All copyrights belong to the author.**

Released under the [**PolyForm Noncommercial 1.0.0**](LICENSE) license ([Spanish summary](LICENCIA.md)):

- you may use, study, modify and share it **for free and for non-commercial purposes**;
- you may **not** sell it or use it in commercial products or services without the author's permission.

**No warranty:** it is provided "as is". Whoever installs, builds or modifies it does so at their own risk; the author is not liable for any damage or side effects (see the "No Liability" clause of the license).

The fonts are under the [SIL OFL 1.1](docs/licencias-fuentes/). Versions up to 0.4.0 were released under the MIT license.
