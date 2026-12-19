package com.example.orbittap.themes

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class PlayerIdentity(val label: String) {
    Female("Female"),
    Male("Male"),
    NonBinary("Non-binary"),
    PreferNotToSay("Prefer not to say"),
}

enum class OrbitThemeId {
    PeacefulGrove,
    SkullNeon,
    Synthwave,
    MinimalDark,
    SpaceConsole,
    HeavenHellSplit,
    AngelicHeaven,
    DemonicHell,
    IceDragon,
}

enum class OrbitMotif {
    Grove,
    Skull,
    Synthwave,
    Minimal,
    Console,
    Split,
    Angelic,
    Demonic,
    Ice,
}

data class OrbitTheme(
    val id: OrbitThemeId,
    val displayName: String,
    val backgroundColors: List<Color>,
    val frameColors: List<Color>,
    val trayColors: List<Color>,
    val trayBorder: Color,
    val trayInnerBorder: Color,
    val glow: Color,
    val accent: Color,
    val secondaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val hudFill: Color,
    val hudBorder: Color,
    val timerBezelColors: List<Color>,
    val timerRing: Color,
    val motif: OrbitMotif,
    val frameCornerDp: Int = 32,
    val trayCornerDp: Int = 24,
)

object OrbitThemes {
    val PeacefulGrove = OrbitTheme(
        id = OrbitThemeId.PeacefulGrove,
        displayName = "Peaceful Grove",
        backgroundColors = listOf(Color(0xFF09231F), Color(0xFF145440), Color(0xFF6F8F55), Color(0xFF1C3A2B)),
        frameColors = listOf(Color(0xFFFFF0B8), Color(0xFFB98A3A), Color(0xFF5D3E1D), Color(0xFFD7B46A)),
        trayColors = listOf(Color(0xE63B2D1D), Color(0xF21D2D22)),
        trayBorder = Color(0xFFD8B56A),
        trayInnerBorder = Color(0xFF6B4A24),
        glow = Color(0xFFFFE8A3),
        accent = Color(0xFF8BE7C7),
        secondaryAccent = Color(0xFFFFD982),
        textPrimary = Color(0xFFF8FCFF),
        textSecondary = Color(0xFFD7E9D2),
        hudFill = Color(0xCC20372E),
        hudBorder = Color(0xFFD7B46A),
        timerBezelColors = listOf(Color(0xFFFFF0B8), Color(0xFF8B642C), Color(0xFF3D2815)),
        timerRing = Color(0xFF61F2B2),
        motif = OrbitMotif.Grove,
    )

    val SkullNeon = OrbitTheme(
        id = OrbitThemeId.SkullNeon,
        displayName = "Skull Neon",
        backgroundColors = listOf(Color(0xFF050711), Color(0xFF111427), Color(0xFF1A0B2E)),
        frameColors = listOf(Color(0xFFA8B5C7), Color(0xFF3A4358), Color(0xFF121828), Color(0xFF5CF4FF)),
        trayColors = listOf(Color(0xF20D111D), Color(0xFA080A12)),
        trayBorder = Color(0xFF52657F),
        trayInnerBorder = Color(0xFF111827),
        glow = Color(0xFF5CF4FF),
        accent = Color(0xFFFF2D92),
        secondaryAccent = Color(0xFF00E5FF),
        textPrimary = Color(0xFFF2F0FF),
        textSecondary = Color(0xFF9FB1D1),
        hudFill = Color(0xD9101422),
        hudBorder = Color(0xFF5CF4FF),
        timerBezelColors = listOf(Color(0xFFB8C7D9), Color(0xFF39445A), Color(0xFF101622)),
        timerRing = Color(0xFF2DFFB3),
        motif = OrbitMotif.Skull,
    )

    val Synthwave = OrbitTheme(
        id = OrbitThemeId.Synthwave,
        displayName = "Synthwave Sunset",
        backgroundColors = listOf(Color(0xFF160735), Color(0xFF5B1688), Color(0xFFFF5E8A), Color(0xFF28104A)),
        frameColors = listOf(Color(0xFFFF4DA6), Color(0xFF7A38D8), Color(0xFF1B0B3B), Color(0xFF2DE2E6)),
        trayColors = listOf(Color(0xF2241040), Color(0xFA130722)),
        trayBorder = Color(0xFFFF4DA6),
        trayInnerBorder = Color(0xFF2DE2E6),
        glow = Color(0xFFFF9E4D),
        accent = Color(0xFFFF4DA6),
        secondaryAccent = Color(0xFF2DE2E6),
        textPrimary = Color(0xFFFFF3E8),
        textSecondary = Color(0xFFC9A8E8),
        hudFill = Color(0xD91C0C33),
        hudBorder = Color(0xFF2DE2E6),
        timerBezelColors = listOf(Color(0xFFFFB74D), Color(0xFF8B2ED8), Color(0xFF241040)),
        timerRing = Color(0xFF2DE2E6),
        motif = OrbitMotif.Synthwave,
    )

    val MinimalDark = OrbitTheme(
        id = OrbitThemeId.MinimalDark,
        displayName = "Minimal Dark",
        backgroundColors = listOf(Color(0xFF141820), Color(0xFF101318), Color(0xFF0B0E12)),
        frameColors = listOf(Color(0xFF59606D), Color(0xFF252B35), Color(0xFF101318), Color(0xFF3C4654)),
        trayColors = listOf(Color(0xF21B1E24), Color(0xFA12151A)),
        trayBorder = Color(0xFF3A414D),
        trayInnerBorder = Color(0xFF090B0E),
        glow = Color(0xFF45C7F2),
        accent = Color(0xFF45C7F2),
        secondaryAccent = Color(0xFF9AA6B8),
        textPrimary = Color(0xFFE8EAED),
        textSecondary = Color(0xFF8A919C),
        hudFill = Color(0xE6171A1F),
        hudBorder = Color(0xFF343B47),
        timerBezelColors = listOf(Color(0xFF697381), Color(0xFF242B35), Color(0xFF090B0E)),
        timerRing = Color(0xFF45C7F2),
        motif = OrbitMotif.Minimal,
    )

    val SpaceConsole = OrbitTheme(
        id = OrbitThemeId.SpaceConsole,
        displayName = "Space Console",
        backgroundColors = listOf(Color(0xFF06111D), Color(0xFF102B3D), Color(0xFF0A1824)),
        frameColors = listOf(Color(0xFF9FD8EF), Color(0xFF39596E), Color(0xFF132632), Color(0xFF35A7FF)),
        trayColors = listOf(Color(0xF2132632), Color(0xFA0A151E)),
        trayBorder = Color(0xFF4B7E96),
        trayInnerBorder = Color(0xFF081018),
        glow = Color(0xFF35A7FF),
        accent = Color(0xFF35A7FF),
        secondaryAccent = Color(0xFFFFC93C),
        textPrimary = Color(0xFFDFF4FF),
        textSecondary = Color(0xFF7FA8BC),
        hudFill = Color(0xD91B3442),
        hudBorder = Color(0xFF35A7FF),
        timerBezelColors = listOf(Color(0xFF9FD8EF), Color(0xFF2A4A5D), Color(0xFF081018)),
        timerRing = Color(0xFF35FFB8),
        motif = OrbitMotif.Console,
    )

    val HeavenHellSplit = OrbitTheme(
        id = OrbitThemeId.HeavenHellSplit,
        displayName = "Heaven & Hell",
        backgroundColors = listOf(Color(0xFF15264A), Color(0xFF6B2A18), Color(0xFF150506)),
        frameColors = listOf(Color(0xFFFFF3C4), Color(0xFF7B4E1D), Color(0xFF151006), Color(0xFFFF6A00)),
        trayColors = listOf(Color(0xE6251B17), Color(0xF2100908)),
        trayBorder = Color(0xFFD4AF37),
        trayInnerBorder = Color(0xFF4A1E12),
        glow = Color(0xFFFFD88A),
        accent = Color(0xFFFFD873),
        secondaryAccent = Color(0xFFFF6A00),
        textPrimary = Color(0xFFFFF6D8),
        textSecondary = Color(0xFFD8C4B0),
        hudFill = Color(0xD9181412),
        hudBorder = Color(0xFFC9A94E),
        timerBezelColors = listOf(Color(0xFFFFF3C4), Color(0xFF7B4E1D), Color(0xFF1A0505)),
        timerRing = Color(0xFF61F2B2),
        motif = OrbitMotif.Split,
    )

    val AngelicHeaven = OrbitTheme(
        id = OrbitThemeId.AngelicHeaven,
        displayName = "Angelic Heaven",
        backgroundColors = listOf(Color(0xFF294D7F), Color(0xFF8FB8E8), Color(0xFFF0DDA8), Color(0xFF315D92)),
        frameColors = listOf(Color(0xFFFFF8DC), Color(0xFFD4AF37), Color(0xFF7A5C14), Color(0xFFFFE08A)),
        trayColors = listOf(Color(0xE6F7EFD8), Color(0xF2D8C79A)),
        trayBorder = Color(0xFFD4AF37),
        trayInnerBorder = Color(0xFF8C6A1F),
        glow = Color(0xFFFFF3C4),
        accent = Color(0xFFFFD873),
        secondaryAccent = Color(0xFF8FE8FF),
        textPrimary = Color(0xFFFFF8E1),
        textSecondary = Color(0xFFE8DFC8),
        hudFill = Color(0xD9324970),
        hudBorder = Color(0xFFE9CF7F),
        timerBezelColors = listOf(Color(0xFFFFF8DC), Color(0xFFC9A227), Color(0xFF5C430F)),
        timerRing = Color(0xFF61F2B2),
        motif = OrbitMotif.Angelic,
    )

    val DemonicHell = OrbitTheme(
        id = OrbitThemeId.DemonicHell,
        displayName = "Demonic Hell",
        backgroundColors = listOf(Color(0xFF120608), Color(0xFF3A0E08), Color(0xFF8F260D), Color(0xFF160404)),
        frameColors = listOf(Color(0xFF8A8FA0), Color(0xFF23252E), Color(0xFF0F1014), Color(0xFFFF6A00)),
        trayColors = listOf(Color(0xF2160B0E), Color(0xFA080405)),
        trayBorder = Color(0xFF6E5A33),
        trayInnerBorder = Color(0xFF4A1E12),
        glow = Color(0xFFFF6A00),
        accent = Color(0xFFFF6A00),
        secondaryAccent = Color(0xFFFFC857),
        textPrimary = Color(0xFFF2E6C8),
        textSecondary = Color(0xFF9B8E7A),
        hudFill = Color(0xD91A1418),
        hudBorder = Color(0xFF6E5A33),
        timerBezelColors = listOf(Color(0xFF8A8FA0), Color(0xFF23252E), Color(0xFF0F1014)),
        timerRing = Color(0xFF61F2B2),
        motif = OrbitMotif.Demonic,
    )

    val IceDragon = OrbitTheme(
        id = OrbitThemeId.IceDragon,
        displayName = "Ice Dragon",
        backgroundColors = listOf(Color(0xFF050B16), Color(0xFF0B1E33), Color(0xFF1E4A70), Color(0xFF07111F)),
        frameColors = listOf(Color(0xFFEAF6FF), Color(0xFF6E8CA6), Color(0xFF2A3B4E), Color(0xFF8FD8FF)),
        trayColors = listOf(Color(0xE60A1826), Color(0xF20D2233)),
        trayBorder = Color(0xFF6E8CA6),
        trayInnerBorder = Color(0xFF0A1420),
        glow = Color(0xFF8FD8FF),
        accent = Color(0xFF7FEBD4),
        secondaryAccent = Color(0xFF7A5CFF),
        textPrimary = Color(0xFFEAF6FF),
        textSecondary = Color(0xFF9FC3DC),
        hudFill = Color(0xD9122A40),
        hudBorder = Color(0xFF4E7FA8),
        timerBezelColors = listOf(Color(0xFFEAF6FF), Color(0xFF4E7FA8), Color(0xFF0A1420)),
        timerRing = Color(0xFF61F2B2),
        motif = OrbitMotif.Ice,
    )

    val all = listOf(
        PeacefulGrove,
        SkullNeon,
        Synthwave,
        MinimalDark,
        SpaceConsole,
        HeavenHellSplit,
        AngelicHeaven,
        DemonicHell,
        IceDragon,
    )

    fun byIndex(index: Int): OrbitTheme = all[index.coerceIn(0, all.lastIndex)]

    fun recommendedIndex(identity: PlayerIdentity): Int {
        val theme = if (identity == PlayerIdentity.Male) SkullNeon else PeacefulGrove
        return all.indexOf(theme)
    }
}

val LocalOrbitTheme = staticCompositionLocalOf { OrbitThemes.PeacefulGrove }
