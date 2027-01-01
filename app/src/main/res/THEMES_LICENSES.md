# Theme resources and licenses

- AOSP frameworks/base, Apache License 2.0:
  - Android 2.3.7 Gingerbread 9-patch assets already present in `res/drawable-hdpi/`.
  - Android 4.4 Holo theme attributes and color conventions were used as reference.
- CyanogenMod `android_frameworks_base`, Apache License 2.0:
  - CyanogenMod Settings layout and title-bar appearance were used as reference.
  - The `cm_toolbar` and `cm_dialog_bg` drawables are newly created approximations, not copied CM assets.
- Material Components for Android 1.12.0, Apache License 2.0:
  - Material Design 1 theme conventions and Material 3 / Material You dynamic color APIs.
- AndroidX AppCompat, Apache License 2.0.

## Provenance of theme resources (original vs. recreated)

| Resource | Status |
| --- | --- |
| Gingerbread 9-patches in `drawable-hdpi/` (`btn_default_*`, `btn_check_*`, `btn_radio_*`, ...) | Adapted from AOSP 2.3.7 (Apache 2.0) |
| `gb_*` XML drawables | Recreations / approximations |
| `holo_*` XML drawables | Recreations of Holo conventions; not copied from AOSP |
| `holo_light_*` XML drawables, `Theme.Eggster.HoloLight` | Recreations (added); not copied from AOSP |
| `cm_*` XML drawables (button, switch, radio, selector, category header, toolbar, dialog) | Recreations. Not copied from CyanogenMod, and not yet verified against CyanogenMod Settings sources or screenshots |
| `paper_*` drawables, `colors_paper.xml`, `Theme.Eggster.Material` | Recreation of the Android 5.x dark Material look using AppCompat. Palette values were written from memory of the Lollipop framework defaults and have NOT been diffed against `colors_material.xml` |
| `Theme.Eggster.MaterialYou` | Material Components 1.12.0 (Apache 2.0) |
