<h1><img src="fastlane/metadata/android/en-US/images/icon.png" width="50" align="absmiddle" alt="icon">&nbsp;MinimalSF Extended</h1>

**Power-user actions and extra options for the [MinimalSF launcher](https://github.com/DHIRAJ-J-S/MinimalSF_Launcher).**

A tiny plugin that adds force stop, clear data, freeze and more to MinimalSF's long press menu, plus apps' built-in shortcuts in search, so the launcher itself stays minimal. Install it only if you want these; without it, MinimalSF is unchanged.

<a href="https://github.com/DHIRAJ-J-S/MinimalSF_Extended/releases/latest"><img src="https://raw.githubusercontent.com/Kunzisoft/Github-badge/main/get-it-on-github.png" alt="Get it on GitHub" height="54"></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/DHIRAJ-J-S/MinimalSF_Extended"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="54"></a>

[![Latest release](https://img.shields.io/github/v/release/DHIRAJ-J-S/MinimalSF_Extended?label=release)](https://github.com/DHIRAJ-J-S/MinimalSF_Extended/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/DHIRAJ-J-S/MinimalSF_Extended/total?label=downloads)](https://github.com/DHIRAJ-J-S/MinimalSF_Extended/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](LICENSE)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
[![VirusTotal: v1.2.2, 0 detections](https://img.shields.io/badge/VirusTotal-v1.2.2%20%C2%B7%200%20detections-brightgreen?logo=virustotal&logoColor=white)](https://www.virustotal.com/gui/file/d1381271ba1f2a5569f735e35e995bf226198b148d26afd8c0aee0d3b286ab97/detection)

<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01_long_press.png" width="19%" alt="Long press menu with extended…">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02_actions.png" width="19%" alt="Extended actions">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04_extended_menu.png" width="19%" alt="Extended menu in MinimalSF settings">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06_coloured_icons.png" width="19%" alt="Coloured app icons">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/07_plugin_app.png" width="19%" alt="The plugin's screen">
</p>

---

## ⚡ Actions

Long press any app in MinimalSF → **extended…**

| Action | What it does |
|---|---|
| 🪟 Open in freeform | Opens the app in a floating window |
| 📑 Show activities | Lists the app's screens (activities), with a search box; tap one to open it, or hold one to add it to MinimalSF's all apps under your own name. Works without Shizuku or root, except for private activities, which need root |
| ⏹️ Force stop | Closes the app completely |
| 🧹 Clear cache | Deletes the app's temporary files (root only) |
| 🗑️ Clear data | Resets the app like a fresh install (asks first) |
| ❄️ Freeze | Disables the app without uninstalling it; its files and data are kept |

**Clear all caches** clears every app's temporary files at once, with a button on the plugin's own screen. Unlike clearing one app's cache, it works with Shizuku alone.

Frozen apps disappear from the launcher, so the plugin's own screen lists them, with an **unfreeze** button for each. The list is read from Android, so it's still there after clearing or reinstalling the plugin (except for apps in a work profile or dual apps: unfreeze those before you do).

---

## 🧩 Extended Menu

In MinimalSF's settings:

| Option | Where | What it does |
|---|---|---|
| Actions in the long press menu | settings → long press menu | Each action **[on / off]** and **[main / ext]**: right next to app info, or under "extended…" (MinimalSF 1.3.4+; [#3](https://github.com/DHIRAJ-J-S/MinimalSF_Extended/issues/3)) |
| Apps' built-in shortcuts in search | settings → extended menu | Search finds every app's own shortcuts too, like WhatsApp's "new chat" or Chrome's "new incognito tab" ([#2](https://github.com/DHIRAJ-J-S/MinimalSF_Launcher/issues/2)) |
| Open MinimalSF Extended | settings → extended menu | Opens this app (setup, root mode, frozen apps) |

These don't need Shizuku or root. Coloured icons, the hidden search bar and auto-launch on / off used to be here; since MinimalSF 1.3.4 they're built into MinimalSF (settings → look, home screen, search), and your choices carry over.

---

## 📋 Requirements

- **MinimalSF 1.3.2 or newer.** That's all the [extended menu](#-extended-menu) needs.
- For the **actions** (all but show activities), one of these:
  - **[Shizuku](https://shizuku.rikka.app/)**, a fork of it, or **Sui**: works without root (wireless debugging)
  - **Root** (Magisk, KernelSU, APatch...), using the plugin's **root mode**

Clearing a single app's cache needs root: root mode, or Shizuku started with root.

---

## 🚀 Setup

1. Install MinimalSF Extended and open it. The extended menu works right away; steps 2 and 3 are for the actions.
2. Either:
   - **Shizuku:** start Shizuku, then tap **allow** in MinimalSF Extended and allow it in Shizuku's prompt.
   - **Root:** tap **turn on** under root mode and grant root. KernelSU and APatch don't ask: allow MinimalSF Extended in their app first.
3. In MinimalSF, long press any app → **extended…**, or open **settings → extended menu**

Shizuku is used whenever it's running; root mode is the fallback. The menu only shows what works right now. With neither, it offers **set up Shizuku or root…**, which opens the plugin.

---

## 🛡️ Safety

- **Only MinimalSF can use it.** Its action screen and menu are locked to apps signed with the same key. Anything else, including `adb`, is refused, and each app checks the other's signature at run time.
- **A fixed list of commands.** It can only run `am force-stop`, `pm clear`, `pm disable-user`, `pm enable` and `am start` (one named activity, normally or with `--windowingMode 5`), for one checked app at a time, and `pm trim-caches` for clear all caches. Nothing else gets through, even if something got past the lock above.
- **No shell tricks.** App names are checked before use, and commands run without a shell (Shizuku) or with every value quoted (root).
- **Clear cache never follows links,** so an app can't point its cache at system files.
- **Extra warning for system apps** before freezing one or clearing its data.
- **Off limits:** core parts of Android (System UI, Settings, the phone service), Shizuku and its forks, and MinimalSF can't be stopped, cleared or frozen.
- **No tapjacking:** buttons ignore taps while another app draws over the screen.
- 🚫 **No internet permission**, no ads, no tracking, backups off.
- 🧪 **Scanned on [VirusTotal](https://www.virustotal.com/gui/file/d1381271ba1f2a5569f735e35e995bf226198b148d26afd8c0aee0d3b286ab97/detection):** 0 detections (v1.2.2).

---

## ❓ FAQ

**Why a separate app?**
Most people never need these, and they need Shizuku or root. Keeping them out of MinimalSF keeps the launcher small and simple ([#3](https://github.com/DHIRAJ-J-S/MinimalSF_Launcher/issues/3)).

**Does freeform work without Shizuku or root?**
No. Android doesn't let a normal app open another app in a window. Tested on Android 15 with every freeform developer option on.

**Do I need the "freeform windows" developer option?**
Not on the phones tested: One UI (Samsung) through Shizuku, and EvolutionX (Android 15) through Shizuku and root. Some other ROMs, and stock Android, need it; the app opens full screen otherwise, and the plugin tells you.

**New actions and options?**
They arrive with plugin updates alone: MinimalSF reads both the actions and the extended menu from the plugin. Only options that change how the launcher itself behaves also need a MinimalSF update.

---

## 📦 Install

- **Obtainium** (recommended): tap the Obtainium badge at the top on your phone, or add `https://github.com/DHIRAJ-J-S/MinimalSF_Extended` in [Obtainium](https://github.com/ImranR98/Obtainium). You get updates automatically from each new release.
- **Direct download:** get the latest APK from [Releases](https://github.com/DHIRAJ-J-S/MinimalSF_Extended/releases/latest).

---

## 🔨 Build

Open in Android Studio, or run `./gradlew assembleRelease`.

MinimalSF and the plugin must be signed with the **same key** for them to work together. Releases are built and signed by GitHub Actions; see [.github/RELEASING.md](.github/RELEASING.md).

---

## 📄 License

MIT License
```
You’re free to use, tweak, and build on this project.
Have fun with it, break things, improve things 😁
```
