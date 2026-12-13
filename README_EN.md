# KeyDesk

[繁體中文](README.md) | [简体中文](README_ZH_CN.md) | **English** | [日本語](README_JA.md)

The author's home screen was always a bit of a mess—until one day a routine tinkering reboot scrambled the entire icon layout beyond recovery. Rather than painfully dragging icons back into folders, the tilted author decided to team up with Gemini and build a launcher with **zero cluttered app icons and widgets**. Since the author also loves staring at live wallpapers, wanted app launching to be as frictionless as possible, and dislikes bloated OEM launchers, **KeyDesk** (named by Gemini, working title) was born: an ultra-minimal, lightweight Android keyboard launcher with **zero background services** and **zero network permissions**. Built by a busy college student and updated casually whenever inspiration strikes—feedback and discussions are warmly welcome!

> **Test Device Disclaimer**: The author's sole real-device test phone is a **realme Neo8 running realme UI 7.0 (not updated to ColorOS 17)**. Compatibility with other brands or OS versions is not guaranteed—polite bug reports and PRs are welcome.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.jpg" width="245" alt="KeyDesk Home Screen" />
  <img src="docs/screenshots/bindings.jpg" width="245" alt="Key Bindings List" />
  <img src="docs/screenshots/preview.jpg" width="245" alt="Live Wallpaper Preview & Drag" />
</p>

---

## Core Features

- **Pure Single-Page Wallpaper**: No default app icons, no horizontal page swiping—your live wallpaper stays completely unobstructed. **0 internet permission, 0 persistent background services**.
- **Fast Keyboard Launch Logic**:
  - **2-Key Instant Launch (no Enter needed)**: Type any 2-character alphanumeric code (e.g., `v1`, `v2`, `t1`, `t2`, `ht`, `sz`) to launch an app or action immediately.
  - **Single-Key + Enter**: Type one character followed by Enter `↵` to launch.
  - **F1–Fn Quick Bar**: Optional 1–10 one-tap keys placed at the **Top / Bottom / Left / Right / Split Sides** of the keyboard for your most-used apps.
- **Customizable Settings Shortcut (Anti-Lockout Safe)**: Alongside long-pressing Enter `↵` (0.6 s), you can bind **"Open KeyDesk Settings"** to any custom key code (e.g., `sz`, `kd`). Long-press Enter can only be turned off while a custom settings binding exists, and automatically re-enables if you delete all custom settings bindings.
- **Optional Swipe-Up App Drawer (with Search)**: Enable upward swipe on empty wallpaper outside the keyboard (avoiding the bottom system gesture zone) to search and launch unbound apps or jump to Settings.
- **Optional Desktop Text Box**: Place custom text anywhere on your wallpaper (**Horizontal / Vertical RTL / Vertical LTR**) with selectable fonts, size, faux-bold stroke thickening (great for ultra-thin `.ttf` calligraphy fonts), letter spacing, alpha, color, and optional idle dimming.
- **Rich Customization & Accidental-Drag Protection**:
  - Three built-in keycap presets (*Smoked Glass*, *Frameless Shadow*, *Wireframe*), keycap scale (70%–140%), drag-anywhere positioning on live wallpaper, and adjustable transparency.
  - **Sticky Slider Lock** pinned at the top of the Appearance tab (locked by default on entry) so scrolling never accidentally changes your values.
  - 3 system fonts + **10 bundled open-source SIL OFL 1.1 fonts** (see [FONTS_LICENSE.md](FONTS_LICENSE.md)), plus local `.ttf` / `.otf` import via Android's document picker (no storage permission needed).
  - Independent main key & F-key colors (swatches, 6-digit hex, follow wallpaper, or follow main keys) with automatic contrast shadows.
  - Idle auto-dimming, manual **Dark Mode** (System / Light / Dark), and **5 instant zero-restart UI languages** (System / 简体中文 / 繁體中文 / English / 日本語).
- **Experimental Audio Spectrum Visualizer**: Off by default. Supports directional **Bars** (*Up / Down / Up & Down / Left / Right / Left & Right*) and **Ring** (*Centered Halo without baseline circle / Outward Ring*), **Square / Rounded** caps, mirror symmetry, and full visual tuning. Runs strictly in the foreground while Home is visible and releases immediately on pause/screen-off (0 background drain).
- **Dual-Clone App Support**: Detects work/clone profiles via `LauncherApps` and labels cloned apps automatically (e.g., dual WeChat or TIM).
- **Direct App Shortcuts & URI Links**: Once set as default Home, bind specific App Shortcuts (like WeChat/Alipay/TIM *"Scan QR"*) directly to keys (e.g., `s0`, `s1`, `s4`), or bind experimental `https://` / app deep-link templates safely offline.
- **On-Demand Recents Cleaning via Shizuku**: Bindable `ht` system action clears background tasks only when triggered (0 persistent service) with a configurable protected-app whitelist.
- **Backup & Restore**: Export/import `.json` files via Android's file picker or copy/paste JSON via clipboard.
- **Anti-Lockout Safety**: Disabled by default on first install, auto-restores previous Home launcher after device reboot (toggleable), plus **5–8s long-press Backspace `⌫`** emergency exit back to the stock launcher.

---

## Product Scope (Why No T9 / Handwriting / Voice / 3rd-Party IME / Lyrics)

KeyDesk is a **transparent desktop hotkey pad**, not a full text IME or heavy media plugin:
- **No 3rd-party IMEs**: System keyboards cover most of the wallpaper, break custom translucency/idle dimming, and intercept keystrokes with candidate bars instead of instant 2-key launching.
- **No T9 / Handwriting / Voice**: Multi-letter T9 keys break unambiguous 2-key instant launches; handwriting/voice engines bloat APK size or require internet access.
- **No Built-in Desktop Lyrics**: Standard Android media APIs don't provide synced lyric lines and reading third-party player notifications requires invasive Notification Listener access; stack your player's own floating lyrics (e.g., `lx-music`) if desired.

---

## Compatibility & Disclaimers

- **Sole Test Device**: Tested long-term only on **realme Neo8 (realme UI 7.0, prior to ColorOS 17)**. Behavior on other OEM ROMs may vary.
- **Privacy, Permissions & Audio Visualizer Notes**:
  - KeyDesk declares **no `INTERNET` permission** and collects/uploads zero data.
  - **Experimental Visualizer**: Only requests `RECORD_AUDIO` dynamically when enabled. It never records, saves, or uploads audio, and runs only while the Home screen is visible (0 background battery). **Recommended sensitivity is around 80%–130%**—cranking sensitivity too high can push active bands into soft clipping and reduce visible bounce contrast. Behavior depends on Android 14–16 audio policies, Dolby/Spatial Audio effects, and Bluetooth codecs; some ROMs may briefly display a mic indicator dot when leaving Home.
- **Live Wallpaper Initial Crop (OPPO / OnePlus / realme)**: Some theme-store live wallpapers zoom/crop slightly on first switch to a third-party launcher; **locking and unlocking the screen once usually restores normal framing**.
- **ColorOS / realme UI Gestures & Shizuku**:
  - If system gesture navigation shows ~1s home-return touch delay on a third-party launcher, pairing [HomeSnap](https://github.com/mostrowski123/homesnap) + Shizuku resolves it.
  - To keep Shizuku alive when switching off Wi-Fi to mobile data: keep USB Debugging ON, set Default USB Configuration to *Charging only*, enable *Disable adb authorization timeout*, and set Shizuku battery usage to *Unrestricted*.
- **MIUI / HyperOS**: Some versions disable full-screen gestures when switching to a third-party launcher (OS restriction).
- **HarmonyOS**: HarmonyOS 5.0+ does not support Android APKs.

---

## Installation & License

- Download the latest signed `.apk` from **[Releases](../../releases)**.
- Source code is licensed under the [MIT License](LICENSE). Bundled font licenses are listed in [FONTS_LICENSE.md](FONTS_LICENSE.md).
