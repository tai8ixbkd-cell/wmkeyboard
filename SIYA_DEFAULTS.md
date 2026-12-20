# siya-custom: where the built-in defaults live (swappable)

Every default this fork changes sits in one of these files, each marked
`[siya-custom]`. To adopt a layout/settings file exported from the phone,
replace the matching file (or import it in the app, which overrides the
built-in default without a rebuild).

| What | File |
|---|---|
| Chinese 9-key (T9) pinyin board (keys, long-press digits, swipe letters, bottom row 中/En · 符 · 123 · space · ⏎) | `app/src/main/assets/layouts/zh_pinyin_t9.wmlayout.json` (plain `.wmlayout.json`: an exported layout file can be dropped in, keep `"id": "asset_zh_pinyin_t9"`) |
| Number pad (⌫ top right; `.`, wide 0, 符, 🎤, ⏎; 0 hold/swipe = back) | `core/language/src/main/java/com/wasimaster/wmkeyboard/core/layout/SiyaNumpad.kt` |
| English QWERTY bottom row (🌐 , ?123 space . ⏎) | `core/language/src/main/java/com/wasimaster/wmkeyboard/core/layout/SiyaEnglishBottomRow.kt` |
| Which boards a fresh install enables (zh T9 + en QWERTY) | `BuiltInLayouts.defaultEnabledIds`, `LanguageSuggestions.seedLayoutIds`, zh `layoutIds` order in `core/script/Language.kt` |
| Settings defaults (RIME on for zh, rime_ice / t9 schemas, key-popup off, Qwen endpoint) | `core/settings/.../SettingsRepository.kt` (search `[siya-custom]`) |
| Bundled RIME library + Rime Ice pack | `app/src/main/assets/siya_seed/` + `app/src/main/java/com/wasimaster/wmkeyboard/app/siya/SiyaBundledSeeds.kt` |
