package com.mayank.focuslab.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.R
import kotlinx.serialization.Serializable

/**
 * Exact bundled typography from res/font/ matching HTML Google Fonts:
 * Plus Jakarta Sans (400, 500, 600, 700, 800) & JetBrains Mono (500, 600, 700, 800, tabular numerals).
 */
val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
    Font(R.font.jetbrains_mono_extrabold, FontWeight.ExtraBold),
)

val TabularNumStyle = TextStyle(
    fontFamily = JetBrainsMono,
    fontFeatureSettings = "tnum",
)

@Immutable
data class FocusLabColors(
    val id: String,
    val label: String,
    val isDark: Boolean,
    val isAurora: Boolean = false,
    val bgPage: Color,
    val bgCard: Color,
    val bgElevated: Color,
    val bgSubtle: Color,
    val textMain: Color,
    val textSub: Color,
    val textMut: Color,
    val accent: Color,
    val accentHover: Color,
    val accentSoft: Color,
    val borderSoft: Color,
    val borderAccent: Color,
    val shadowCard: Color,
    val tactileLip: Color,
    val ctaLip: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val blue: Color,
    val blueSoft: Color,
    val purple: Color,
    val purpleSoft: Color,
)

@Serializable
data class ButtonGradientConfig(
    val id: String = "crimson",
    val name: String = "Crimson",
    val c1: String = "#DC2626",
    val c2: String = "#F97316",
    val angle: Float = 135f,
)

/**
 * Verbatim presets from www/index.html L9674-9682
 */
val BTN_GRAD_PRESETS: List<ButtonGradientConfig> = listOf(
    ButtonGradientConfig("crimson", "Crimson", "#DC2626", "#F97316", 135f),
    ButtonGradientConfig("ocean", "Ocean", "#2563EB", "#06B6D4", 135f),
    ButtonGradientConfig("emerald", "Emerald", "#059669", "#10B981", 135f),
    ButtonGradientConfig("royal", "Royal", "#7C3AED", "#EC4899", 135f),
    ButtonGradientConfig("amber", "Amber", "#D97706", "#F59E0B", 135f),
    ButtonGradientConfig("frost", "Frost", "#FFFFFF", "#CBD5E1", 135f),
    ButtonGradientConfig("slate", "Graphite", "#334155", "#0F172A", 135f),
)

/**
 * Verbatim swatches from www/index.html L9684-9689
 */
val SWATCH_COLORS: List<String> = listOf(
    "#FFFFFF", "#E2E8F0", "#DC2626", "#F43F5E",
    "#EA580C", "#F59E0B", "#10B981", "#0D9488",
    "#06B6D4", "#2563EB", "#6366F1", "#7C3AED",
    "#C026D3", "#64748B", "#334155", "#0F172A",
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFFDC2626)): Color {
    val clean = hex.trim().removePrefix("#")
    val full = if (clean.length == 3) {
        buildString { clean.forEach { append(it); append(it) } }
    } else clean
    val value = full.toLongOrNull(16) ?: return fallback
    return when (full.length) {
        6 -> Color(0xFF000000L or value)
        8 -> Color(value)
        else -> fallback
    }
}

fun isLightHex(hex: String): Boolean {
    val clean = hex.trim().removePrefix("#")
    val full = if (clean.length == 3) {
        buildString { clean.forEach { append(it); append(it) } }
    } else clean
    val num = full.toLongOrNull(16) ?: return false
    val r = (num shr 16) and 0xFF
    val g = (num shr 8) and 0xFF
    val b = num and 0xFF
    return (0.299 * r + 0.587 * g + 0.114 * b) > 188.0
}

/**
 * ALL 8 exact themes ported verbatim from www/index.html L23-99, L522-527, L695-750.
 */
object FocusLabPalettes {
    val Crimson = FocusLabColors(
        id = "crimson", label = "Crimson", isDark = false,
        bgPage = Color(0xFFF9FAFB), bgCard = Color(0xFFFFFFFF), bgElevated = Color(0xFFFFFFFF),
        bgSubtle = Color(0xFFF1F5F9), textMain = Color(0xFF0F172A), textSub = Color(0xFF475569),
        textMut = Color(0xFF94A3B8), accent = Color(0xFFDC2626), accentHover = Color(0xFFB91C1C),
        accentSoft = Color(0xFFFEF2F2), borderSoft = Color(0xFFE2E8F0),
        borderAccent = Color(0x47DC2626), shadowCard = Color(0x0D0F172A),
        tactileLip = Color(0xFFCBD5E1), ctaLip = Color(0xFF991B1B),
        emerald = Color(0xFF059669), emeraldSoft = Color(0xFFECFDF5),
        amber = Color(0xFFD97706), amberSoft = Color(0xFFFFFBEB),
        blue = Color(0xFF2563EB), blueSoft = Color(0xFFEFF6FF),
        purple = Color(0xFF7C3AED), purpleSoft = Color(0xFFF5F3FF),
    )

    val Cream = FocusLabColors(
        id = "cream", label = "Cream", isDark = false,
        bgPage = Color(0xFFF7F3EB), bgCard = Color(0xFFFFFDF9), bgElevated = Color(0xFFFFFFFF),
        bgSubtle = Color(0xFFEFE9DD), textMain = Color(0xFF1C211E), textSub = Color(0xFF525B56),
        textMut = Color(0xFF8C958F), accent = Color(0xFFC81E1E), accentHover = Color(0xFF9B1C1C),
        accentSoft = Color(0xFFFDF2F2), borderSoft = Color(0xFFE4DDD0),
        borderAccent = Color(0x47C81E1E), shadowCard = Color(0x0D1C211E),
        tactileLip = Color(0xFFD6CEC0), ctaLip = Color(0xFF7F1D1D),
        emerald = Color(0xFF059669), emeraldSoft = Color(0xFFECFDF5),
        amber = Color(0xFFD97706), amberSoft = Color(0xFFFFFBEB),
        blue = Color(0xFF2563EB), blueSoft = Color(0xFFEFF6FF),
        purple = Color(0xFF7C3AED), purpleSoft = Color(0xFFF5F3FF),
    )

    val Midnight = FocusLabColors(
        id = "midnight", label = "Midnight", isDark = true,
        bgPage = Color(0xFF0A0F1D), bgCard = Color(0xFF121A2F), bgElevated = Color(0xFF17223B),
        bgSubtle = Color(0xFF1D2A47), textMain = Color(0xFFF8FAFC), textSub = Color(0xFF94A3B8),
        textMut = Color(0xFF64748B), accent = Color(0xFFEF4444), accentHover = Color(0xFFDC2626),
        accentSoft = Color(0x24EF4444), borderSoft = Color(0xFF253452),
        borderAccent = Color(0x5CEF4444), shadowCard = Color(0x6B000000),
        tactileLip = Color(0xFF070B14), ctaLip = Color(0xFF7F1D1D),
        emerald = Color(0xFF34D399), emeraldSoft = Color(0x2410B981),
        amber = Color(0xFFFBBF24), amberSoft = Color(0x24F59E0B),
        blue = Color(0xFF60A5FA), blueSoft = Color(0x263B82F6),
        purple = Color(0xFFA78BFA), purpleSoft = Color(0x298B5CF6),
    )

    val White = FocusLabColors(
        id = "white", label = "White", isDark = false,
        bgPage = Color(0xFFFFFFFF), bgCard = Color(0xFFFFFFFF), bgElevated = Color(0xFFFFFFFF),
        bgSubtle = Color(0xFFF4F6F8), textMain = Color(0xFF0F172A), textSub = Color(0xFF475569),
        textMut = Color(0xFF94A3B8), accent = Color(0xFFDC2626), accentHover = Color(0xFFB91C1C),
        accentSoft = Color(0xFFFEF2F2), borderSoft = Color(0xFFE5E7EB),
        borderAccent = Color(0x47DC2626), shadowCard = Color(0x0F0F172A),
        tactileLip = Color(0xFFCBD5E1), ctaLip = Color(0xFF991B1B),
        emerald = Color(0xFF059669), emeraldSoft = Color(0xFFECFDF5),
        amber = Color(0xFFD97706), amberSoft = Color(0xFFFFFBEB),
        blue = Color(0xFF2563EB), blueSoft = Color(0xFFEFF6FF),
        purple = Color(0xFF7C3AED), purpleSoft = Color(0xFFF5F3FF),
    )

    val Ocean = FocusLabColors(
        id = "ocean", label = "Ocean", isDark = false,
        bgPage = Color(0xFFF0F7FF), bgCard = Color(0xFFFFFFFF), bgElevated = Color(0xFFFFFFFF),
        bgSubtle = Color(0xFFE0EEFF), textMain = Color(0xFF0C1E35), textSub = Color(0xFF3B5578),
        textMut = Color(0xFF7C95B6), accent = Color(0xFFDC2626), accentHover = Color(0xFFB91C1C),
        accentSoft = Color(0xFFFEF2F2), borderSoft = Color(0xFFC7DDF7),
        borderAccent = Color(0x47DC2626), shadowCard = Color(0x120C1E35),
        tactileLip = Color(0xFFB6D1F2), ctaLip = Color(0xFF991B1B),
        emerald = Color(0xFF059669), emeraldSoft = Color(0xFFECFDF5),
        amber = Color(0xFFD97706), amberSoft = Color(0xFFFFFBEB),
        blue = Color(0xFF2563EB), blueSoft = Color(0xFFEFF6FF),
        purple = Color(0xFF7C3AED), purpleSoft = Color(0xFFF5F3FF),
    )

    val Sage = FocusLabColors(
        id = "sage", label = "Sage", isDark = false,
        bgPage = Color(0xFFF1F8F4), bgCard = Color(0xFFFFFFFF), bgElevated = Color(0xFFFFFFFF),
        bgSubtle = Color(0xFFE2F1E8), textMain = Color(0xFF0E2419), textSub = Color(0xFF3D5F4D),
        textMut = Color(0xFF7C9C8B), accent = Color(0xFFDC2626), accentHover = Color(0xFFB91C1C),
        accentSoft = Color(0xFFFEF2F2), borderSoft = Color(0xFFCBE3D5),
        borderAccent = Color(0x47DC2626), shadowCard = Color(0x0F0E2419),
        tactileLip = Color(0xFFB9D9C6), ctaLip = Color(0xFF991B1B),
        emerald = Color(0xFF059669), emeraldSoft = Color(0xFFECFDF5),
        amber = Color(0xFFD97706), amberSoft = Color(0xFFFFFBEB),
        blue = Color(0xFF2563EB), blueSoft = Color(0xFFEFF6FF),
        purple = Color(0xFF7C3AED), purpleSoft = Color(0xFFF5F3FF),
    )

    val Obsidian = FocusLabColors(
        id = "obsidian", label = "Obsidian", isDark = true,
        bgPage = Color(0xFF05070C), bgCard = Color(0xFF0E121B), bgElevated = Color(0xFF141A26),
        bgSubtle = Color(0xFF1B2333), textMain = Color(0xFFF8FAFC), textSub = Color(0xFF94A3B8),
        textMut = Color(0xFF64748B), accent = Color(0xFFEF4444), accentHover = Color(0xFFDC2626),
        accentSoft = Color(0x24EF4444), borderSoft = Color(0xFF232D42),
        borderAccent = Color(0x5CEF4444), shadowCard = Color(0xA6000000),
        tactileLip = Color(0xFF020305), ctaLip = Color(0xFF7F1D1D),
        emerald = Color(0xFF34D399), emeraldSoft = Color(0x2410B981),
        amber = Color(0xFFFBBF24), amberSoft = Color(0x24F59E0B),
        blue = Color(0xFF60A5FA), blueSoft = Color(0x263B82F6),
        purple = Color(0xFFA78BFA), purpleSoft = Color(0x298B5CF6),
    )

    val Aurora = FocusLabColors(
        id = "aurora", label = "Aurora", isDark = true, isAurora = true,
        bgPage = Color(0xFF0B0A1F), bgCard = Color(0x94201B4E), bgElevated = Color(0xFF1B1745),
        bgSubtle = Color(0x2E8B5CF6), textMain = Color(0xFFF5F3FF), textSub = Color(0xFFB9B5E0),
        textMut = Color(0xFF7F7BAE), accent = Color(0xFFA78BFA), accentHover = Color(0xFF8B5CF6),
        accentSoft = Color(0x2BA78BFA), borderSoft = Color(0x38A78BFA),
        borderAccent = Color(0x6B2DD4BF), shadowCard = Color(0x80000000),
        tactileLip = Color(0xCC08061E), ctaLip = Color(0xFF4C1D95),
        emerald = Color(0xFF34D399), emeraldSoft = Color(0x2610B981),
        amber = Color(0xFFFBBF24), amberSoft = Color(0x26F59E0B),
        blue = Color(0xFF60A5FA), blueSoft = Color(0x293B82F6),
        purple = Color(0xFFC4B5FD), purpleSoft = Color(0x338B5CF6),
    )

    val All: List<FocusLabColors> = listOf(
        Crimson, Cream, Midnight, White, Ocean, Sage, Obsidian, Aurora
    )

    fun byId(id: String): FocusLabColors =
        All.firstOrNull { it.id == id } ?: Crimson
}

val FocusLabRadiusCard = 22
val FocusLabRadiusButton = 16
val FocusLabRadiusModal = 26
val FocusLabHeaderHeight = 96
val FocusLabFontSizeTitle = 18.sp
