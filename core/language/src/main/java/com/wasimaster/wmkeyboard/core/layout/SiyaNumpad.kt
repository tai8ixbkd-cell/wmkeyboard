package com.wasimaster.wmkeyboard.core.layout

import com.wasimaster.wmkeyboard.core.settings.ToolbarTool

/**
 * [siya-custom] items b, f, g — THE DEFAULT NUMBER PAD (swappable).
 *
 * This file is the one place the customised number pad is defined, so a pad
 * exported from the phone later can replace it: either edit [spec] here, or
 * import the exported layout in the app (Layout & size → panel layouts), which
 * overrides this built-in default without a rebuild.
 *
 *   +   1   2   3   ⌫        ← delete key top right
 *   -   4   5   6   %
 *   *   7   8   9   ␣
 *   .  [   0   ]  符  🎤  ⏎   ← period, wide 0, symbols, voice, enter
 *
 * The 0 key: tap types 0; long-press, or a swipe left / right, goes back to
 * the board the pad was opened from (KeyAction.Letters closes the pad onto
 * the current letters board: the Chinese 9-key pad or the English board).
 */
object SiyaNumpad {

    private const val SIDE = 0.75f
    private const val DIGIT = 1.1f

    private val back = KeyAlternate(KeyAction.Letters, label = "返回")

    private fun digit(d: String) = Key(d, width = DIGIT)

    fun spec(): PanelLayoutSpec = PanelLayoutSpec(
        panel = PanelKind.NUMPAD,
        grid = LayerSpec(
            rows = listOf(
                listOf(
                    Key("+", width = SIDE, longPress = listOf("(", ")")),
                    digit("1"), digit("2"), digit("3"),
                    Key("⌫", action = KeyAction.Delete, width = SIDE),
                ),
                listOf(
                    Key("-", width = SIDE, longPress = listOf("^")),
                    digit("4"), digit("5"), digit("6"),
                    Key("%", width = SIDE, longPress = listOf("=", ",")),
                ),
                listOf(
                    Key("*", width = SIDE, longPress = listOf("/", "#")),
                    digit("7"), digit("8"), digit("9"),
                    Key("␣", action = KeyAction.Space, width = SIDE),
                ),
                listOf(
                    Key(".", width = SIDE, longPress = listOf(":", ",")),
                    Key(
                        "0",
                        width = 2.2f,
                        holdAction = back,
                        flickActions = mapOf(FlickDirection.LEFT to back, FlickDirection.RIGHT to back),
                    ),
                    Key("符", action = KeyAction.LayerSwitch(LayoutLayer.SYMBOLS.key), width = 0.6f),
                    Key("🎤", action = KeyAction.Tool(ToolbarTool.VOICE), width = 0.5f),
                    Key("⏎", action = KeyAction.Enter, width = SIDE),
                ),
            ),
            rowHeights = listOf(1f, 1f, 1f, 0.9f),
        ),
    )
}
