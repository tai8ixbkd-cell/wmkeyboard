# siya-custom: where the built-in defaults live (swappable)

Every default this fork changes sits in one of these files, each marked
`[siya-custom]`. To adopt a layout/settings file exported from the phone,
replace the matching file (or import it in the app, which overrides the
built-in default without a rebuild).

| What | File |
|---|---|
| Chinese 9-key (T9) pinyin board (keys; long-press popup = digit pre-selected + the key's letters, no swipe arms; keys 2–9 carry `holdAsLaidOut` + `alternateColumns` so the number row / hold settings cannot strip the digit; popup look fixed by `Key.isSiyaT9DigitHold()` in `feature/ime/.../ui/KeyboardScreen.kt`; bottom row 中/En · 符 · 123 · space · ⏎) | `app/src/main/assets/layouts/zh_pinyin_t9.wmlayout.json` (plain `.wmlayout.json`: an exported layout file can be dropped in, keep `"id": "asset_zh_pinyin_t9"`) |
| Number pad (⌫ top right; `.`, wide 0, 符, 🎤, ⏎; 0 hold/swipe = back) | `core/language/src/main/java/com/wasimaster/wmkeyboard/core/layout/SiyaNumpad.kt` |
| English QWERTY bottom row (🌐 , ?123 space . ⏎) | `core/language/src/main/java/com/wasimaster/wmkeyboard/core/layout/SiyaEnglishBottomRow.kt` |
| Which boards a fresh install enables (zh T9 + en QWERTY) | `BuiltInLayouts.defaultEnabledIds`, `LanguageSuggestions.seedLayoutIds`, zh `layoutIds` order in `core/script/Language.kt` |
| Settings defaults (RIME on for zh, rime_ice / t9 schemas, key-popup off, Qwen endpoint; network audit: no auto currency/weather fetch while typing, GIF panel opens on Recent, no automatic language-data downloads) | `core/settings/.../SettingsRepository.kt` (search `[siya-custom]`) |
| Bundled RIME library + Rime Ice pack | `app/src/main/assets/siya_seed/` + `app/src/main/java/com/wasimaster/wmkeyboard/app/siya/SiyaBundledSeeds.kt` |
| Network audit switches (no GitHub update check/APK install, no Play-services downloadable fonts) | `app/src/main/java/com/wasimaster/wmkeyboard/app/updates/UpdateChannel.kt` (`SIYA_NO_SELF_UPDATE`), `app/src/github/java/.../updates/GithubAppUpdater.kt`, `app/src/github/AndroidManifest.xml` (install permissions removed), `core/common/.../core/util/PlayServices.kt` (`SIYA_NO_DOWNLOADABLE_FONTS`); full table in `NETWORK_AUDIT-siya.md` |
