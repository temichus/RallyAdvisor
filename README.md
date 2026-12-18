<p align="center">
  <img src="docs/assets/readme-features/app-icon.webp" alt="RallyAdvisor app icon" width="128">
</p>

<h1 align="center">RallyAdvisor</h1>

<p align="center">
A mobile app (Android and iOS) for rally drivers and co-drivers. 
</p>

<p align="center">
<b>No account, no ads, no in-app purchases, no internet access, no data sharing.</b>
</p>

Two modes:

- **Recce** - the phone is mounted on the steering wheel and the app turns the wheel angle into a turn grade; the grade scale is editable and can be saved, with your own labels.
- **Liaison** - for the road sections between stages: GPS trip meters (odometers), speedometer, clock, and arrival countdown. Cards can be re-ordered and recoloured.

<p align="center">
  <a href="https://apps.apple.com/app/rallyadvisor/id6841879783"><img src="docs/assets/readme-features/appstore-en.svg" alt="Download on the App Store" height="40"></a>
  <a href="https://play.google.com/apps/testing/com.kazimirau.rallyadvisor"><img src="docs/assets/readme-features/googleplay-en.svg" alt="Get it on Google Play" height="40"></a>
</p>

## Features

<table>
<tr>
<td width="50%" valign="middle">

### Recce mode

Mount the phone on the steering wheel. The app reads the wheel angle from the gravity and gyroscope sensors and shows the grade of the current turn in large type. 

**Peak hold** keeps the sharpest grade of the turn on screen; 

**Set straight** zeroes the angle when the wheel is centred (also on the volume buttons).

</td>
<td width="50%" align="center">
  <img src="docs/assets/readme-features/recce-mode.webp" alt="Recce mode: the steering-wheel angle becomes a turn grade" width="280" />
</td>
</tr>
<tr>
<td width="50%" valign="middle">

### Your own grade scale

Pick a ready-made scale (1 to 6, 6 to 1, 1 to 9, 9 to 1) or build your own. Your own labels and an angle threshold for each grade. Check the result in a live preview.
</td>
<td width="50%" align="center">
  <img src="docs/assets/readme-features/own-scale.webp" alt="Grade scale editor" width="280" />
</td>
</tr>
<tr>
<td width="50%" valign="middle">

### Liaison mode

For the road sections between stages: **two GPS trip meters**, **speedometer**, **clock** and a **countdown** to your target arrival time

Distance keeps counting while the app is minimised, and the screen can stay on.

Tap to reset **Odometer 1**.

Long tap to edit or reset **Odometer 2** digit by digit to match the route book. Also Long tap to edit any field.
</td>
<td width="50%" align="center">
  <img src="docs/assets/readme-features/liaison-mode.webp" alt="Liaison mode in portrait" width="280" />
</td>
</tr>
<tr>
<td width="50%" valign="middle">

### Re-order or change colors

Cards can be re-ordered and recoloured.

</td>
<td width="50%" align="center">
  <img src="docs/assets/readme-features/reorder-recolour.webp" alt="Re-ordering and recolouring Liaison cards" width="280" />
</td>
</tr>
<tr>
<td width="50%" valign="middle">

### Portrait and landscape

Both layouts are built for a quick glance from the seats. 

</td>
<td width="50%" align="center">
  <img src="docs/assets/readme-features/liaison-landscape.webp" alt="Liaison mode in landscape" width="420" />
</td>
</tr>
<tr>
<td width="50%" valign="middle">

### Odometers on the OsmAnd map (Android)

Navigating with OsmAnd? Both odometers show up as widgets on its map, so the trip meters stay in sight without switching apps.

Tap the **ODO 1** widget to reset Odometer 1, as in the app.

Allow RallyAdvisor once in OsmAnd's dialog, then add the widgets in OsmAnd: long tap on a widget, **Add widget**.
</td>
<td width="50%" align="center">
  <img src="docs/assets/readme-features/osmand-widget.webp" alt="Odometers as widgets on the OsmAnd map; a tap resets Odometer 1" width="280" />
</td>
</tr>
</table>

## 

## Layout

| Folder | What is in it |
|---|---|
| `shared/` | Kotlin Multiplatform module: logic and Compose UI in `commonMain` (`app/`, `liaison/`, `recce/`), English and Russian strings and fonts in `composeResources`, unit tests, iOS targets |
| `androidApp/` | Android host: `MainActivity`, sensors, storage, location service, resources, instrumented tests |
| `iosApp/` | iOS host: Swift entry point, assets, `project.yml` (the Xcode project is generated from it) |
| `third_party/` | Licences of the parts that are not RallyAdvisor's own: the bundled font (Roboto Condensed, SIL OFL 1.1) and the OsmAnd API files in the Android app (GPL 3.0), with a note on where those files come from |

Platform-free logic lives in `shared/commonMain`; Android-only code (sensors, SharedPreferences, services) lives in `androidApp`.

## Build and test

Needs JDK 17 and the Android SDK (`sdk.dir` in `local.properties`, which is git-ignored). Dependency versions are pinned in `gradle/libs.versions.toml`.

```
./gradlew :shared:testDebugUnitTest      # unit tests
./gradlew :androidApp:assembleDebug      # debug APK
./gradlew :androidApp:installDebug       # install on a connected device
```

Instrumented tests (`:androidApp:connectedDebugAndroidTest`) change the app's saved settings. Run them on an emulator, not on a phone you use.

Android: `minSdk` 24, `targetSdk` 36. Release signing reads the keystore path and password from the environment variables `RALLY_KEYSTORE_FILE` and `RALLY_KEYSTORE_PASSWORD`; without them the release build is left unsigned. No key is stored in this repository.

iOS: needs macOS, Xcode and [XcodeGen](https://github.com/yonaskolb/XcodeGen). Create `iosApp/local.xcconfig` containing `DEVELOPMENT_TEAM = <your team id>` (it is included by `iosApp/Version.xcconfig`, which holds the app version for both platforms), run `xcodegen` inside `iosApp/`, then open the generated project. The first build runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode`. The minimum iOS version is 16.0.

## Licence

Copyright (C) 2026 Siarhei Kazimirau.

RallyAdvisor is free software under the **GNU Affero General Public License, version 3** (see [LICENSE](LICENSE)). You may use, study, change and share it under those terms; if you distribute a modified version, or let users interact with one over a network, you must offer them its source under the same licence.

The Roboto Condensed font in `shared/src/commonMain/composeResources/font/` is licensed separately under the SIL Open Font License 1.1 (see [third_party/roboto-condensed/OFL.txt](third_party/roboto-condensed/OFL.txt)).

The OsmAnd API files in `androidApp/src/main/java/net/osmand/` and `androidApp/src/main/aidl/net/osmand/` are copyright OsmAnd BV and licensed separately under the GNU General Public License, version 3 (see [third_party/osmand-api/GPL-3.0.txt](third_party/osmand-api/GPL-3.0.txt)). They are part of the Android build only; [third_party/osmand-api/README.md](third_party/osmand-api/README.md) says where they come from.

Privacy policy: <https://siarheikazimirau.github.io/rallyadvisor-privacy/>
