package com.wasimaster.wmkeyboard.core.layout

/**
 * [siya-custom] item c — THE DEFAULT ENGLISH (QWERTY) BOTTOM ROW (swappable).
 *
 *   🌐  ,  ?123  [ space ]  .  ⏎
 *
 * Used by BuiltInLayouts.QWERTY's letters layer, which is marked
 * bottomRowAsLaidOut so the Bottom row settings leave this order alone
 * (the 按布局原样 / AS_LAID_OUT preset is also the default preset).
 * Widths add up to 10, like every other ten-column row.
 */
object SiyaEnglishBottomRow {
    fun row(): List<Key> = listOf(
        Key("🌐", action = KeyAction.LanguageSwitch, width = 1.1f),
        Key(",", role = KeyRole.Comma, longPress = listOf("!", "?"), width = 0.9f),
        Key("?123", action = KeyAction.Symbols, width = 1.3f),
        Key(" ", action = KeyAction.Space, width = 4f),
        Key(".", role = KeyRole.Period, longPress = listOf("…", ",", "?", "!", ":", ";"), width = 0.9f),
        Key("⏎", action = KeyAction.Enter, width = 1.8f),
    )
}
