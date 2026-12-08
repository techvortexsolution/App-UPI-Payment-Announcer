package com.vortex.upipaymentannouncer.data

import androidx.compose.ui.graphics.Color

enum class ItemType(val key: String, val label: String) {
    THEME("theme", "Themes"), CHIME("chime", "Chimes"), VOICE("voice", "Voices"), STYLE("style", "Styles")
}

data class ThemeSpec(
    val id: String,
    val name: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val gradient: List<Color>,
    val forceDark: Boolean = false,
)

data class ChimeSpec(val id: String, val name: String, val description: String)
data class VoiceSpec(val id: String, val name: String, val rate: Float, val pitch: Float, val description: String)
data class StyleSpec(val id: String, val name: String, val example: String)

object Catalog {
    val themes = listOf(
        ThemeSpec("saffron", "Saffron Sunrise", Color(0xFFF26B1D), Color(0xFFF2386B), Color(0xFF6A2FD6),
            listOf(Color(0xFFFF9A1F), Color(0xFFF2386B), Color(0xFF6A2FD6))),
        ThemeSpec("indigo", "Royal Indigo", Color(0xFF4F46E5), Color(0xFF06B6D4), Color(0xFF7C3AED),
            listOf(Color(0xFF4F46E5), Color(0xFF7C3AED))),
        ThemeSpec("mint", "Mint Fresh", Color(0xFF059669), Color(0xFF0EA5E9), Color(0xFF14B8A6),
            listOf(Color(0xFF10B981), Color(0xFF0EA5E9))),
        ThemeSpec("ocean", "Ocean Breeze", Color(0xFF0284C7), Color(0xFF2563EB), Color(0xFF06B6D4),
            listOf(Color(0xFF22D3EE), Color(0xFF2563EB))),
        ThemeSpec("rose", "Rose Petal", Color(0xFFDB2777), Color(0xFFE11D48), Color(0xFFF472B6),
            listOf(Color(0xFFF472B6), Color(0xFFE11D48))),
        ThemeSpec("forest", "Forest Chai", Color(0xFF4D7C0F), Color(0xFF854D0E), Color(0xFF65A30D),
            listOf(Color(0xFF65A30D), Color(0xFF854D0E))),
        ThemeSpec("midnight", "Midnight Neon", Color(0xFFA855F7), Color(0xFF22D3EE), Color(0xFFDB2777),
            listOf(Color(0xFF7C3AED), Color(0xFFDB2777)), forceDark = true),
        ThemeSpec("diwali", "Diwali Gold", Color(0xFFB45309), Color(0xFFB91C1C), Color(0xFFF59E0B),
            listOf(Color(0xFFF59E0B), Color(0xFFB91C1C))),
        ThemeSpec("holi", "Holi Splash", Color(0xFFC026D3), Color(0xFFF59E0B), Color(0xFF10B981),
            listOf(Color(0xFFF43F5E), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFF3B82F6))),
        ThemeSpec("carbon", "Carbon Pro", Color(0xFFF97316), Color(0xFFFACC15), Color(0xFF94A3B8),
            listOf(Color(0xFF111827), Color(0xFF374151), Color(0xFFF97316)), forceDark = true),
    )

    val chimes = listOf(
        ChimeSpec("beep", "Soundbox Beep", "Classic two-tone counter beep"),
        ChimeSpec("kaching", "Ka-Ching!", "Cash register sparkle"),
        ChimeSpec("none", "Silent", "Voice only, no chime"),
        ChimeSpec("ding", "Digital Ding", "Clean modern notification"),
        ChimeSpec("coin", "Coin Drop", "Bouncing coins on the counter"),
        ChimeSpec("bell", "Shop Bell", "Bright bell over the door"),
        ChimeSpec("tabla", "Tabla Tap", "Two quick tabla strokes"),
        ChimeSpec("temple", "Temple Bell", "Deep, long resonant bell"),
    )

    val voices = listOf(
        VoiceSpec("natural", "Natural", 1.0f, 1.0f, "Balanced everyday voice"),
        VoiceSpec("calm", "Calm", 0.88f, 0.95f, "Slower and relaxed"),
        VoiceSpec("energetic", "Energetic", 1.15f, 1.1f, "Quick and lively for busy counters"),
        VoiceSpec("deep", "Deep", 0.95f, 0.72f, "Low, authoritative tone"),
        VoiceSpec("cheerful", "Cheerful", 1.05f, 1.3f, "Bright and friendly"),
    )

    val styles = listOf(
        StyleSpec("classic", "Classic", "Received 250 rupees from Rahul"),
        StyleSpec("short", "Short", "250 rupees received"),
        StyleSpec("detailed", "Detailed", "Received 250 rupees from Rahul on PhonePe"),
        StyleSpec("shopkeeper", "Shopkeeper", "Received 250 rupees. Thank you, visit again!"),
    )

    fun theme(id: String) = themes.firstOrNull { it.id == id } ?: themes.first()
    fun chime(id: String) = chimes.firstOrNull { it.id == id } ?: chimes.first()
    fun voice(id: String) = voices.firstOrNull { it.id == id } ?: voices.first()
    fun style(id: String) = styles.firstOrNull { it.id == id } ?: styles.first()

}
