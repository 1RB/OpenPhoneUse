package com.phoneuse.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Simple one-color marks for the AIs and accounts the app connects to (24×24, tinted with `Icon(tint = …)`).
 * They are plain geometric hints of each brand, drawn for this app, not copies of the logos.
 */
object BrandMarks {
    private fun stroke(name: String, width: Float, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (d in paths) b.addPath(
            addPathNodes(d), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
        return b.build()
    }

    private fun fill(name: String, d: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(addPathNodes(d), fill = SolidColor(Color.Black)).build()

    /** ChatGPT / OpenAI: six hooked links turning around a hexagon. */
    val OpenAI by lazy {
        stroke(
            "openai", 1.45f,
            "M17.20 14.60L17.20 7.80A2.6 2.6 0 0 0 12.00 7.80L12.00 14.60",
            "M12.35 17.80L18.24 14.40A2.6 2.6 0 0 0 15.64 9.90L9.75 13.30",
            "M7.15 15.20L13.04 18.60A2.6 2.6 0 0 0 15.64 14.10L9.75 10.70",
            "M6.80 9.40L6.80 16.20A2.6 2.6 0 0 0 12.00 16.20L12.00 9.40",
            "M11.65 6.20L5.76 9.60A2.6 2.6 0 0 0 8.36 14.10L14.25 10.70",
            "M16.85 8.80L10.96 5.40A2.6 2.6 0 0 0 8.36 9.90L14.25 13.30",
        )
    }

    /** Claude / Anthropic: a starburst of uneven rays. */
    val Claude by lazy {
        stroke(
            "claude", 2f,
            "M12.59 12.08L21.51 13.34", "M12.47 12.37L17.83 16.56", "M12.22 12.56L15.37 20.34", "M11.92 12.59L10.89 19.92",
            "M11.63 12.47L6.09 19.56", "M11.44 12.22L5.51 14.62", "M11.41 11.92L2.89 10.72", "M11.53 11.63L5.85 7.20",
            "M11.78 11.44L8.40 3.10", "M12.08 11.41L13.00 4.87", "M12.37 11.53L17.42 5.07", "M12.56 11.78L19.42 9.00",
        )
    }

    /** Gemini: a four-point sparkle with curved sides. */
    val Gemini by lazy { fill("gemini", "M12 2C12.6 7.4 16.6 11.4 22 12C16.6 12.6 12.6 16.6 12 22C11.4 16.6 7.4 12.6 2 12C7.4 11.4 11.4 7.4 12 2Z") }

    /** Grok / xAI: an X whose second stroke is broken by the first. */
    val Grok by lazy { stroke("grok", 2.4f, "M5 4L19 20", "M19.5 3.5L13.6 10.2", "M10.4 13.8L4.5 20.5") }

    /** Google: a ring "G". */
    val Google by lazy { stroke("google", 2.6f, "M18.2 6.2A8.4 8.4 0 1 0 20.4 12H12.6") }

    /** Notion: an "N" in a rounded square. */
    val Notion by lazy {
        stroke("notion", 1.8f, "M6.5 3.5h11a3 3 0 0 1 3 3v11a3 3 0 0 1-3 3h-11a3 3 0 0 1-3-3v-11a3 3 0 0 1 3-3Z", "M9 16.5V7.5l6 9v-9")
    }

    /** A server of your own (OpenAI-compatible, MCP): two stacked units. */
    val Server by lazy {
        stroke(
            "server", 1.9f,
            "M6 4h12a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z",
            "M6 13h12a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2Z",
            "M8 7.5h.01", "M8 16.5h.01",
        )
    }
}
