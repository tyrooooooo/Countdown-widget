<img width="1275" height="475" alt="image" src="https://github.com/user-attachments/assets/6c462be8-4a5c-45d2-b323-4fb8b667e6cc" />

# Material You Countdown Widget

An ultra-lightweight, open-source Android home screen countdown widget styled with native **Material You** dynamic wallpaper colors. Built with **zero third-party dependencies** and **zero Android permissions**, producing an R8-minified release APK well under 1 MB (typically ~35–60 KB).

## Features

- **Native Material You Dynamic Colors**: Uses Android 12+ framework tonal tokens (`@android:color/system_accent1_*`, `system_accent2_*`, `system_neutral1_*`, `system_neutral2_*`) with automatic light/dark mode support and a Material 3 fallback palette for Android 8.0–11 (API 26–30).
- **No App Drawer Icon**: Contains no `LAUNCHER` activity—install it and add widgets straight from your home screen widget picker.
- **Simple Popup Editor**: Placing a new widget or tapping any existing widget opens a floating Material You popup dialog to enter a custom title and pick a target date.
- **Multiple Independent Widgets**: Each widget instance stores its own title and target date keyed by `appWidgetId`, and cleans up automatically when removed.
- **Permission-Free Daily Updates**: Refreshes automatically at local midnight (via an inexact `AlarmManager` trigger) and whenever the system date or timezone changes—no special permissions or background services required.
- **Resizable & Reconfigurable**: Defaults to `2×2` cells with responsive resizing (`horizontal|vertical`), Android 12+ live widget picker preview (`previewLayout`), and native `reconfigurable` support.

## Project Structure

```text
material-you-countdown-widget/
├── .github/workflows/build-apk.yml        # Automated CI build + <1 MB size check
├── app/
│   ├── build.gradle.kts                   # Zero-dependency config with R8 full-mode shrinking
│   ├── proguard-rules.pro                 # Keep rules for widget provider & config dialog
│   └── src/main/
│       ├── AndroidManifest.xml            # Widget receiver + popup config activity (no LAUNCHER)
│       ├── java/com/countdownwidget/
│       │   ├── CountdownConfigActivity.java
│       │   ├── CountdownWidgetProvider.java
│       │   └── WidgetPrefs.java
│       └── res/
│           ├── drawable/                  # Vector icon & rounded Material You shapes
│           ├── layout/                    # Widget, preview, and popup dialog layouts
│           ├── mipmap-anydpi-v26/         # Adaptive & monochrome icon
│           ├── values/                    # Fallback colors, strings, styles, dimens
│           ├── values-night/              # Dark fallback colors
│           ├── values-v31/                # Material You light colors & system corner radius
│           ├── values-night-v31/          # Material You dark colors
│           └── xml/countdown_widget_info.xml
├── gradle/wrapper/gradle-wrapper.properties
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
└── LICENSE
```

## Building Locally

Requires **JDK 17**, **Gradle 8.11.1+** (or Android Studio), and the **Android SDK (API 35)**.

```bash
# Build the minified release APK
gradle assembleRelease
```

The APK is output to `app/build/outputs/apk/release/`.

> **Tip:** To generate local Gradle wrapper scripts (`./gradlew`), run `gradle wrapper --gradle-version 8.11.1` once.

## Automated Builds via GitHub Actions

Push this repository to GitHub with default branch `main` (or trigger manually via **Actions → Build Ultra-Lightweight APK → Run workflow**). The workflow:

1. Sets up JDK 17 and Gradle 8.11.1 (no binary `gradle-wrapper.jar` needed).
2. Builds the R8-minified, resource-shrunk release APK.
3. Enforces a hard **< 1 MB** (`1,048,576` bytes) size gate.
4. Uploads the installable APK as a workflow artifact (and attaches it to a GitHub Release when you push a `v*` tag).

### Optional Release Signing in CI

By default, if no keystore secrets are configured, the release build falls back to Android's debug keystore so you can sideload and test the CI artifact right away. For production releases, add these repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Description |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded `.jks` keystore (`base64 -w 0 release.jks`) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias inside the keystore |
| `KEY_PASSWORD` | Key password |

## Technical References

- [Enhance your widget (Android Developers)](https://developer.android.com/develop/ui/views/appwidgets/enhance) — Android 12+ Material You dynamic colors and `values-v31` qualifiers
- [Material You design (Android Open Source Project)](https://source.android.com/docs/core/display/material) — System tonal palettes (`system_accent1`–`3`, `system_neutral1`–`2`)
- [Provide flexible widget layouts (Android Developers)](https://developer.android.com/develop/ui/views/appwidgets/layouts) — `targetCellWidth`, `targetCellHeight`, and responsive sizing
- [Android Gradle Plugin 8.9.0 release notes](https://developer.android.com/build/releases/agp-8-9-0-release-notes) — Gradle 8.11.1 and JDK 17 compatibility

## License

MIT — see [LICENSE](LICENSE).
