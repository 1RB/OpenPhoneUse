// Ported from freefall (https://github.com/colonelpanic8/freefall, 96edb63), MIT, Copyright (c) 2026 Ivan Malison.
// See app/src/main/java/com/phoneuse/skydive/LICENSE-freefall.
package com.phoneuse.skydive.overlay

import android.graphics.Color

/** Fixed night palette for overlays floating over arbitrary apps (from OpenPhoneUse Android design spec). */
internal object OverlayPalette {
    const val SURFACE = 0xFF0B1626.toInt()
    const val LIGHT_CARD = 0xFFF8FAFD.toInt()
    const val BORDER = 0xFF2E3F5C.toInt()
    const val LIGHT_BORDER = 0xFF415163.toInt()
    const val RAISED = 0xFF1A2740.toInt()

    const val TEXT = 0xFFF4F8FF.toInt()
    const val DARK_TEXT = 0xFF141F32.toInt()
    const val MUTED = 0xFF9FB0C8.toInt()
    const val REPLY = 0xFFDCE8F8.toInt()

    const val BLUE = 0xFF73B4FF.toInt()
    const val BRAND_COBALT = 0xFF096BFA.toInt()
    const val ORANGE = 0xFFFF873E.toInt()
    const val BRAND_ORANGE = 0xFFFF702D.toInt()
    const val AMBER = 0xFFF2A33A.toInt()
    const val STOP = 0xFFD63A3A.toInt()
    const val ERROR_BORDER = 0xFFFF8C8C.toInt()

    const val TOGGLE_ON_FILL = 0xFF14325C.toInt()
    const val TOGGLE_ON_BORDER = 0xFF2B5FA6.toInt()
    const val TOGGLE_ON_TEXT = 0xFF9CCBFF.toInt()

    const val FEEDBACK_RING = 0xFF4D9BFF.toInt()
    const val FEEDBACK_HALO = 0xB3FFFFFF.toInt()
    const val FEEDBACK_DOT = 0xFFFF702D.toInt()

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
