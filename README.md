# Uniz B561 Launcher — 2026 UI adaptation

Project goal: adapt the **B561 (2025) launcher** to visually resemble the **Uniz 2026 launchers**, while preserving B561 behavior and Android 9 compatibility.

## Source APKs

The user supplied these APKs in the project conversation:

- `B561_Launcher.apk` — target launcher; identified by the user as the 2025 / Android 9 build.
- `WT_CarLauncher.apk` — 2026 design reference; identified by the user as Android 11.
- `WT_NewLauncher.apk` — 2026 design reference; identified by the user as Android 11.

The binaries are not committed here. They are large (about 33 MiB, 74 MiB and 91 MiB) and may contain vendor-owned code/assets. Keep originals in a controlled workspace unless redistribution rights are confirmed.

## Requested design scope

- Main/home screen
- Icons and application drawer
- Animations and transitions
- Colors, typography, wallpapers and backgrounds
- Settings and secondary interfaces
- Consistent spacing, sizing and smooth transitions

## Compatibility and acceptance criteria

1. Preserve Android 9 (API 28) compatibility.
2. Preserve existing B561 launcher actions and integrations.
3. Prefer adapting B561 layouts/resources over replacing its underlying behavior.
4. Do not mark features complete until built and tested on an Android 9 device/emulator.
5. Compare screenshots of B561 and both 2026 references at matching resolution and density.

## Status

- [x] GitHub repository created and access verified.
- [x] README/project scope recorded.
- [x] APK ZIP archives inspected: manifests, DEX files, resources and native libraries are present.
- [ ] Decode manifests/resources; identify package names, SDK levels and launcher entry points.
- [ ] Compare 2025 and 2026 layouts, assets, colors and typography.
- [ ] Implement the visual adaptation.
- [ ] Build, sign and install on Android 9.
- [ ] Regression-test launcher features and animations.

## Current tooling limitation

The available workspace has Java, but does not currently have APK reverse-engineering/build tools such as JADX, Apktool or Android SDK build-tools, nor an Android device/emulator. No modified APK has been produced yet. Tooling and package/resource inspection must come before implementation.

## Repository visibility

The repository is currently private. Change its visibility in GitHub Settings → General → Danger Zone → Change repository visibility if public access is intended.
