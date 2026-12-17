// Ported from freefall (https://github.com/colonelpanic8/freefall, 96edb63), MIT, Copyright (c) 2026 Ivan Malison.
// See app/src/main/java/com/phoneuse/skydive/LICENSE-freefall.
package com.phoneuse.skydive.overlay

import android.graphics.Color

/** Fixed night palette for overlays floating over arbitrary apps (the app's dark theme). */
internal object OverlayPalette {
    const val SURFACE = 0xFF17191E.toInt()
    const val LIGHT_CARD = 0xFFFFFFFF.toInt()

    const val TEXT = 0xFFF4F5F7.toInt()
    const val DARK_TEXT = 0xFF0F1216.toInt()

    const val BLUE = 0xFF6E88FF.toInt()
    const val ORANGE = 0xFFFF873E.toInt()

    const val FEEDBACK_RING = 0xFF3D5CFF.toInt()
    const val FEEDBACK_DOT = 0xFFFFB38A.toInt()

    val INK_PALETTE =
        mapOf(
            "primary" to BLUE,
            "cyan" to Color.CYAN,
            "blue" to 0xFF4094FF.toInt(),
            "green" to 0xFF33D973.toInt(),
            "red" to 0xFFFF4040.toInt(),
            "yellow" to 0xFFFFD926.toInt(),
            "orange" to ORANGE,
            "purple" to 0xFFB859FF.toInt(),
            "pink" to 0xFFFF6BB8.toInt(),
            "magenta" to Color.MAGENTA,
            "white" to Color.WHITE,
            "black" to Color.BLACK,
            "gray" to Color.GRAY,
        )
}
