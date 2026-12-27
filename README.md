# RealmePods

**OnePods-style open-source Android companion for realme Buds Air 6 and 50+ supported realme & DIZO TWS earbuds.**

Check per-earbud and charging case battery levels, switch noise cancellation modes, tune EQ & Dynamic Bass Engine, customize touch controls, manage dual connection, and get a sleek floating Live Connection Alert — completely **rootless**, **ad-free**, **account-free**, and **offline**.

## Download

- **[Download RealmePods-1.0.0.apk (2.4 MB)](https://github.com/RickDas32k/RealmePods/raw/main/releases/RealmePods-1.0.0.apk)** — Signed, R8-minified APK for Android 12+ (`minSdk = 31`).
- *(Close realme Link before connecting so RealmePods can open the earbuds' `079A` RFCOMM channel.)*

## Features

- **OnePods-inspired OLED Glass UI**: Pitch-black background, dark frosted glass cards with specular rim highlights, sculpted realme Buds Air 6 artwork, smooth spring toggles, and selectable accent themes (**Electric Blue**, **realme Gold**, **Jade Mint**).
- **Floating Bottom Listening Mode Bar**: One-tap switching between **Off · Ambient (Transparency) · Smart · ANC** (automatically adapts to your model's ANC slots).
- **Verified OPPO / OnePlus / realme RFCOMM Protocol**:
  - Live Left, Right, and Charging Case battery levels + charging bolt indicators (`0x0106` / push `0x01`).
  - ANC Intensity: **Max (Deep)**, **Moderate (Medium)**, **Mild (Light)**, and **Smart ANC** with live auto-selected level (`0x010C` / `0x0404`).
  - **Wind Noise Reduction** (`0x1A`), **Personalized ANC** (`0x0412` on Air 6 Pro & supported models).
  - **Equalizer & Dynamic Bass Engine**: 4 built-in realme presets (*Nature Balance*, *Bass Boost*, *Clear Vocals*, *Clear Bass*), 6-band custom EQ curves (`0x0418`), and BassWave / 3-band Dynamic Sound sliders (`0x041B`).
  - **Hi-Res Audio** (LHDC 5.0 / LDAC, `0x18`) & codec picker (`0x041A`).
  - **Game Mode (Low Latency)** (`0x06` / `0x28`), **3D Spatial Audio** (`0x1B` / `0x0422`), **Vocal Enhancement** (`0x09`), **Auto-Answer Calls** (`0x08`), **Alert Sound Volume** (`0x0427`), **Tap Sensitivity** (`0x042D`), **Volume Enhancer** (`0x0407`).
  - **Touch Controls**: Per-bud Double Tap, Triple Tap, Press & Hold + ANC Hold Cycle checkboxes (`0x0108` / `0x0401` / `0x0404 02`).
  - **In-Ear Wear Detection** (`0x04` / `0x0109` / push `0x02`) with fall-detection bit handling.
  - **Dual Connection** (`0x11`) with paired device list (`0x0112`) and Connect / Disconnect / Forget actions (`0x040B` / `0x0429`).
  - **Find My Earbuds** (`0x0400`) with loud-chime safety warning.
- **Live Connection Alert & Bottom Sheet Popup**: Compact notch capsule pops down for 4 seconds on connect, expands on tap into 3 glowing battery bars + inline ANC buttons, and swipes up to dismiss. Includes an in-app preview button.
- **Home Screen Widgets & Quick Settings Tile**:
  - **Battery Widget** (Left, Right, Case, optional Phone battery).
  - **Noise Control Widget** (one-tap Off / Ambient / ANC).
  - **Quick Settings Tile** cycling Off → Ambient → ANC with live battery subtitle.
- **51 Supported realme & DIZO Models**: Bundled `assets/realme_models.json` with auto-detection (name + product ID → name → product ID) and manual model override selector:
  - realme Buds Air 6, Air 6 Pro, Air 5, Air 5 Pro, Air 7, Air 7 Pro, Air 8, Air 8 Pro, Air 3, Air 3S, Air 3 Neo, Air 2, Air 2 Neo, Air Pro, Air Neo, Air
  - realme Buds T01, T100, T110, T200, T200 Lite, T200x, T300, T310, T500, T500 Pro, N1, N1 Pro, Q2, Q2s, Clip
  - realme Buds Wireless 2, 2S, 2 Neo, 3, 3 Neo, 5 ANC, 6, 6 Neo, 6 ANC, Pro
  - DIZO GoPods, GoPods D, Wireless, realme Cobble/Brick/Pocket Speakers
- **Interactive Demo Mode** & **Live Protocol Log Viewer** built in.

## Build locally

Requires JDK 21 and Android SDK platform 35 (Build Tools 35.0.0). No NDK or CMake required.

```sh
cd RealmePods
gradle testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## License & Credits

Distributed under the **GNU General Public License v3.0 or later (GPLv3+)**.
- UI aesthetic and user experience inspired by [OnePods](https://github.com/karukapur/OnePods) / [LibrePods](https://github.com/librepods-org/librepods).
- OPPO / OnePlus / realme RFCOMM wire format and model catalog based on open interoperability research from [QuickBuds](https://github.com/spizganed/QuickBuds) (GPLv3).
- `realme` is a trademark of Realme Chongqing Mobile Telecommunications Corp., Ltd. RealmePods is an independent open-source project and is not affiliated with realme.
