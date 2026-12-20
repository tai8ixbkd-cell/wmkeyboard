package com.wasimaster.wmkeyboard.ime.ui

/**
 * [siya-custom] item f: hold the space bar to talk, let go to stop and commit.
 *
 * The space bar's gesture (KeyboardScreen's pointerInputKey) calls [start] once
 * a still hold passes the space-hold delay and [stop] when the finger lifts or
 * the gesture is cancelled. The service binds both to its own voice engine
 * (the one Voice typing settings pick), dictating on the voice strip so the
 * keys under the finger stay where they are. With [enabled] off, the hold does
 * what upstream's settings say (cursor drag, language picker…).
 */
object SiyaSpaceTalk {
    @Volatile var enabled: Boolean = true
    @Volatile var onStart: () -> Unit = {}
    @Volatile var onStop: () -> Unit = {}

    fun start() = onStart()
    fun stop() = onStop()
}
