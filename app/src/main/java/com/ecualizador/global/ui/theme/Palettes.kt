package com.ecualizador.global.ui.theme

import androidx.compose.ui.graphics.Color

data class EqPalette(
    val id: String,
    val name: String,
    val primary: Color,
    val secondary: Color,
    val accent: Color
)

/**
 * Paletas vibrantes para tema oscuro. El índice de esta lista se comparte con
 * los activity-alias de AndroidManifest.xml (mismo orden) para el ícono dinámico.
 */
val PALETTES: List<EqPalette> = listOf(
    EqPalette(
        id = "neon",
        name = "Neón",
        primary = Color(0xFFFF2E97),
        secondary = Color(0xFF22D3EE),
        accent = Color(0xFF2A0A22)
    ),
    EqPalette(
        id = "acido",
        name = "Verde ácido",
        primary = Color(0xFFA3E635),
        secondary = Color(0xFFFDE047),
        accent = Color(0xFF15240A)
    ),
    EqPalette(
        id = "electrico",
        name = "Azul eléctrico",
        primary = Color(0xFF3B82F6),
        secondary = Color(0xFF818CF8),
        accent = Color(0xFF0B1533)
    ),
    EqPalette(
        id = "fuego",
        name = "Naranja fuego",
        primary = Color(0xFFFB923C),
        secondary = Color(0xFFFBBF24),
        accent = Color(0xFF2B1408)
    ),
    EqPalette(
        id = "ultravioleta",
        name = "Ultravioleta",
        primary = Color(0xFFA855F7),
        secondary = Color(0xFFF472B6),
        accent = Color(0xFF1E0A2E)
    ),
    EqPalette(
        id = "turquesa",
        name = "Turquesa",
        primary = Color(0xFF2DD4BF),
        secondary = Color(0xFF6EE7B7),
        accent = Color(0xFF062A28)
    ),
    EqPalette(
        id = "laser",
        name = "Rojo láser",
        primary = Color(0xFFEF4444),
        secondary = Color(0xFFFB7185),
        accent = Color(0xFF2B0A0E)
    ),
    EqPalette(
        id = "dorado",
        name = "Dorado",
        primary = Color(0xFFFBBF24),
        secondary = Color(0xFFF97316),
        accent = Color(0xFF2A1B06)
    )
)

val PALETTE_COUNT: Int = PALETTES.size

fun paletteAt(index: Int): EqPalette = PALETTES.getOrElse(index) { PALETTES[0] }
