// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.concat.editor.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.concat.editor.R
import app.concat.editor.api.ClipKind

/*
 * ReelCut's tactile light studio theme:
 * Warm off-white clay canvas, soft mint primary actions, and warm stone gray
 * secondary controls with generous rounded radii.
 */

/** Surfaces, text, mint accent, and soft semantic status alerts. */
object ConcatColors {
    val page = Color(0xFFEFECE6)           // Warm off-white canvas
    val launchPanel = Color(0xFFF8F6F2)    // Soft clay sheet/card surface
    val launchRaised = Color(0xFFFFFFFF)   // Level 1 elevated white card
    val launchField = Color(0xFFE6E3DC)    // Recessed input / pill track
    val fieldActive = Color(0xFFDAD6CE)    // Pressed / active stone pill
    val panel = Color(0xFFF3F0EA)          // Bottom sheets & tool panels
    val raised = Color(0xFFE3DFD7)         // Secondary warm stone surface
    val well = Color(0xFFEAE6DE)           // Recessed timeline / input well
    val line = Color(0x1F232320)           // Subtle warm stone divider
    val lineStrong = Color(0x40232320)     // Defined stone rim border

    val fg = Color(0xFF232320)             // Primary deep charcoal ink
    val fgMuted = Color(0xFF5F5C55)        // Muted warm slate text
    val fgDim = Color(0xFF87837A)          // Secondary stone caption ink
    val fgHot = Color(0xFF141412)          // High-contrast ink

    val accent = Color(0xFF9EE5CE)         // Soft mint primary
    val accentHover = Color(0xFFB5EEDB)    // Lighter mint highlight
    val accentSoft = Color(0xFFDDF6ED)     // Soft mint wash / selected tint
    /** Ink on the mint accent: deep forest charcoal for crisp legibility. */
    val onAccent = Color(0xFF103429)

    val green = Color(0xFF4BB892)          // Success mint-emerald
    val warn = Color(0xFFD9B226)           // Soft warm yellow alert
    val danger = Color(0xFFD9645C)         // Soft coral error alert
    val meterLow = Color(0xFF4BB892)
    val meterMid = Color(0xFFE8C84A)
    val meterHigh = Color(0xFFD9645C)
}

/** A clip kind's colour and the softer well its body sits in. */
data class KindColor(val color: Color, val well: Color)

object KindColors {
    val video = KindColor(Color(0xFF5BBFA0), Color(0xFF224D40))
    val audio = KindColor(Color(0xFF8C887E), Color(0xFF3B3935))
    val image = KindColor(Color(0xFF8A72C8), Color(0xFF31264D))
    val text = KindColor(Color(0xFFC9658F), Color(0xFF4D2335))
    val filter = KindColor(Color(0xFF5B7FD1), Color(0xFF203052))
    val effect = KindColor(Color(0xFFD9725B), Color(0xFF4F281F))
    val adjustment = KindColor(Color(0xFFA864B8), Color(0xFF3D2245))
    val transition = KindColor(Color(0xFF6AB88A), Color(0xFF224230))
    val shape = KindColor(Color(0xFFC9A04B), Color(0xFF4A3B1B))

    fun of(kind: ClipKind): KindColor = when (kind) {
        ClipKind.Video -> video
        ClipKind.Audio -> audio
        ClipKind.Image -> image
        ClipKind.Text -> text
        ClipKind.Shape -> shape
        ClipKind.Layer -> adjustment
        ClipKind.SoundLayer -> filter
        ClipKind.Transition -> transition
        ClipKind.Other -> shape
    }
}

/** The bundled UI face: Inter, as the desktop ships it. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_regular, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/** The type scale. Timecode uses tabular figures so it does not jitter. */
object ConcatType {
    val display = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.4).sp)
    val title = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    val heading = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    val body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp)
    val label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp)
    val caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 11.sp)
    val badge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 10.sp)
    val timecode = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        fontFeatureSettings = "tnum",
    )
}

/** Spacing on a 4dp grid. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Generous tactile clay corner radii. */
object Radii {
    val xs = 6.dp
    val sm = 10.dp
    val md = 14.dp
    val lg = 20.dp
    val xl = 28.dp
}

/** The editor's fixed measurements (MOBILE_DESIGN.md). */
object Dimens {
    val topBar = 52.dp
    val transport = 48.dp
    val toolbar = 74.dp
    val mainTrack = 56.dp
    val overlayLane = 32.dp
    val emptyLane = 20.dp
    val ruler = 28.dp
    const val PREVIEW_SHARE = 0.42f
}

/** 200-250ms standard easing; springs for the playhead knob. */
object Motion {
    val standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val SHORT = 200
    const val MEDIUM = 240
    fun <T> tweenShort(): FiniteAnimationSpec<T> = tween(SHORT, easing = standard)
    fun <T> tweenMedium(): FiniteAnimationSpec<T> = tween(MEDIUM, easing = standard)
    fun <T> knob(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
}

private val typography = Typography().let { base ->
    Typography(
        displaySmall = ConcatType.display,
        headlineSmall = ConcatType.title.copy(fontSize = 20.sp),
        titleLarge = ConcatType.title,
        titleMedium = ConcatType.heading,
        titleSmall = ConcatType.label.copy(fontSize = 13.sp),
        bodyLarge = ConcatType.body.copy(fontSize = 15.sp),
        bodyMedium = ConcatType.body,
        bodySmall = ConcatType.label,
        labelLarge = ConcatType.label.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = ConcatType.label,
        labelSmall = ConcatType.caption,
        displayLarge = base.displayLarge.copy(fontFamily = Inter),
        displayMedium = base.displayMedium.copy(fontFamily = Inter),
        headlineLarge = base.headlineLarge.copy(fontFamily = Inter),
        headlineMedium = base.headlineMedium.copy(fontFamily = Inter),
    )
}

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(Radii.xs),
    small = RoundedCornerShape(Radii.sm),
    medium = RoundedCornerShape(Radii.md),
    large = RoundedCornerShape(Radii.lg),
    extraLarge = RoundedCornerShape(Radii.xl),
)

@Composable
fun ConcatTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = ConcatColors.accent,
            onPrimary = ConcatColors.onAccent,
            primaryContainer = ConcatColors.accentSoft,
            onPrimaryContainer = ConcatColors.onAccent,
            secondary = ConcatColors.raised,
            onSecondary = ConcatColors.fg,
            secondaryContainer = ConcatColors.launchField,
            onSecondaryContainer = ConcatColors.fg,
            tertiary = ConcatColors.green,
            background = ConcatColors.page,
            onBackground = ConcatColors.fg,
            surface = ConcatColors.launchPanel,
            onSurface = ConcatColors.fg,
            surfaceVariant = ConcatColors.raised,
            onSurfaceVariant = ConcatColors.fgMuted,
            surfaceContainerLowest = ConcatColors.page,
            surfaceContainerLow = ConcatColors.launchPanel,
            surfaceContainer = ConcatColors.panel,
            surfaceContainerHigh = ConcatColors.launchRaised,
            surfaceContainerHighest = ConcatColors.raised,
            outline = ConcatColors.lineStrong,
            outlineVariant = ConcatColors.line,
            error = ConcatColors.danger,
            onError = Color.White,
        ),
        typography = typography,
        shapes = shapes,
        content = content,
    )
}
