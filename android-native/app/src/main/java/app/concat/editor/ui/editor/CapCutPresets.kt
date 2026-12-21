// SPDX-License-Identifier: AGPL-3.0-or-later

package app.concat.editor.ui.editor

import androidx.compose.ui.graphics.Color

/**
 * CapCut-parity presets tuned for touch-first mobile editing and
 * hardware H.264/HEVC encoding on mid-range arm64-v8a SoCs (Snapdragon 4 Gen 1).
 */
data class CanvasPreset(
    val id: String,
    val label: String,
    val aspectLabel: String,
    val width: Int,
    val height: Int,
    val defaultFps: Int,
    val recommendedBitrateMbps: Int,
)

data class SpeedCurvePoint(
    /** Normalized position across the clip duration in [0f, 1f]. */
    val t: Float,
    /** Playback speed multiplier (e.g. 0.25f slow-mo, 1.0f normal, 4.0f fast ramp). */
    val speed: Float,
)

data class SpeedCurvePreset(
    val id: String,
    val label: String,
    val points: List<SpeedCurvePoint>,
)

data class CaptionStylePreset(
    val id: String,
    val label: String,
    val textColor: Color,
    val highlightColor: Color,
    val strokeColor: Color,
    val strokeWidthSp: Float,
    val plateColor: Color,
    val singleLinePreferred: Boolean,
    val malayalamFriendly: Boolean,
)

data class ColorLookPreset(
    val id: String,
    val label: String,
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val sharpen: Float = 0f,
)

object CapCutPresets {

    val canvasPresets: List<CanvasPreset> = listOf(
        CanvasPreset(
            id = "reels_9_16",
            label = "Reels / Shorts",
            aspectLabel = "9:16",
            width = 1080,
            height = 1920,
            defaultFps = 30,
            recommendedBitrateMbps = 12,
        ),
        CanvasPreset(
            id = "reels_9_16_60",
            label = "Reels Smooth",
            aspectLabel = "9:16",
            width = 1080,
            height = 1920,
            defaultFps = 60,
            recommendedBitrateMbps = 18,
        ),
        CanvasPreset(
            id = "ig_portrait_4_5",
            label = "IG Portrait",
            aspectLabel = "4:5",
            width = 1080,
            height = 1350,
            defaultFps = 30,
            recommendedBitrateMbps = 10,
        ),
        CanvasPreset(
            id = "square_1_1",
            label = "Square",
            aspectLabel = "1:1",
            width = 1080,
            height = 1080,
            defaultFps = 30,
            recommendedBitrateMbps = 10,
        ),
        CanvasPreset(
            id = "youtube_16_9",
            label = "YouTube HD",
            aspectLabel = "16:9",
            width = 1920,
            height = 1080,
            defaultFps = 30,
            recommendedBitrateMbps = 14,
        ),
        CanvasPreset(
            id = "cinema_21_9",
            label = "Cinema Wide",
            aspectLabel = "21:9",
            width = 2520,
            height = 1080,
            defaultFps = 24,
            recommendedBitrateMbps = 16,
        ),
    )

    val speedCurves: List<SpeedCurvePreset> = listOf(
        SpeedCurvePreset(
            id = "hero",
            label = "Hero",
            points = listOf(
                SpeedCurvePoint(0.0f, 1.0f),
                SpeedCurvePoint(0.25f, 3.2f),
                SpeedCurvePoint(0.45f, 0.35f),
                SpeedCurvePoint(0.75f, 0.45f),
                SpeedCurvePoint(1.0f, 1.0f),
            ),
        ),
        SpeedCurvePreset(
            id = "montage",
            label = "Montage",
            points = listOf(
                SpeedCurvePoint(0.0f, 1.0f),
                SpeedCurvePoint(0.2f, 2.5f),
                SpeedCurvePoint(0.5f, 0.4f),
                SpeedCurvePoint(0.8f, 2.8f),
                SpeedCurvePoint(1.0f, 1.0f),
            ),
        ),
        SpeedCurvePreset(
            id = "bullet",
            label = "Bullet",
            points = listOf(
                SpeedCurvePoint(0.0f, 4.0f),
                SpeedCurvePoint(0.35f, 0.4f),
                SpeedCurvePoint(0.75f, 0.4f),
                SpeedCurvePoint(1.0f, 3.5f),
            ),
        ),
        SpeedCurvePreset(
            id = "jump_cut",
            label = "Jump Cut",
            points = listOf(
                SpeedCurvePoint(0.0f, 1.0f),
                SpeedCurvePoint(0.3f, 0.5f),
                SpeedCurvePoint(0.5f, 4.0f),
                SpeedCurvePoint(0.7f, 0.5f),
                SpeedCurvePoint(1.0f, 1.0f),
            ),
        ),
        SpeedCurvePreset(
            id = "flash_in",
            label = "Flash In",
            points = listOf(
                SpeedCurvePoint(0.0f, 4.0f),
                SpeedCurvePoint(0.35f, 1.0f),
                SpeedCurvePoint(1.0f, 1.0f),
            ),
        ),
        SpeedCurvePreset(
            id = "flash_out",
            label = "Flash Out",
            points = listOf(
                SpeedCurvePoint(0.0f, 1.0f),
                SpeedCurvePoint(0.65f, 1.0f),
                SpeedCurvePoint(1.0f, 4.0f),
            ),
        ),
    )

    /**
     * Clean single-line subtitle styles designed to keep Malayalam conjuncts
     * and English captions legible with zero decorative clutter.
     */
    val captionStyles: List<CaptionStylePreset> = listOf(
        CaptionStylePreset(
            id = "clean_white",
            label = "Clean White",
            textColor = Color(0xFFFFFFFF),
            highlightColor = Color(0xFF9EE5CE),
            strokeColor = Color(0xCC000000),
            strokeWidthSp = 2.0f,
            plateColor = Color(0x00000000),
            singleLinePreferred = true,
            malayalamFriendly = true,
        ),
        CaptionStylePreset(
            id = "soft_plate",
            label = "Soft Plate",
            textColor = Color(0xFFF5F5F2),
            highlightColor = Color(0xFF73A2FA),
            strokeColor = Color(0x00000000),
            strokeWidthSp = 0f,
            plateColor = Color(0xB3121417),
            singleLinePreferred = true,
            malayalamFriendly = true,
        ),
        CaptionStylePreset(
            id = "kerala_gold",
            label = "Warm Editorial",
            textColor = Color(0xFFFFF8E8),
            highlightColor = Color(0xFFE9C46A),
            strokeColor = Color(0xCC1A1510),
            strokeWidthSp = 1.8f,
            plateColor = Color(0x00000000),
            singleLinePreferred = true,
            malayalamFriendly = true,
        ),
        CaptionStylePreset(
            id = "high_contrast",
            label = "Bold Pop",
            textColor = Color(0xFFFFFFFF),
            highlightColor = Color(0xFFFFD60A),
            strokeColor = Color(0xFF000000),
            strokeWidthSp = 3.0f,
            plateColor = Color(0x00000000),
            singleLinePreferred = true,
            malayalamFriendly = true,
        ),
    )

    val colorLooks: List<ColorLookPreset> = listOf(
        ColorLookPreset(
            id = "natural_clean",
            label = "Natural Clean",
            contrast = 0.06f,
            saturation = 0.05f,
            sharpen = 0.12f,
        ),
        ColorLookPreset(
            id = "warm_kerala",
            label = "Warm Monsoon",
            exposure = 0.04f,
            contrast = 0.10f,
            saturation = 0.12f,
            temperature = 0.14f,
            shadows = 0.08f,
            highlights = -0.06f,
        ),
        ColorLookPreset(
            id = "cinema_teal",
            label = "Cinema Teal",
            contrast = 0.18f,
            saturation = -0.05f,
            temperature = -0.10f,
            tint = 0.06f,
            shadows = -0.08f,
            highlights = -0.10f,
            sharpen = 0.10f,
        ),
        ColorLookPreset(
            id = "matte_film",
            label = "Matte Film",
            exposure = 0.05f,
            contrast = -0.08f,
            saturation = -0.14f,
            shadows = 0.16f,
            highlights = -0.12f,
        ),
        ColorLookPreset(
            id = "bw_crisp",
            label = "B&W Crisp",
            contrast = 0.24f,
            saturation = -1.0f,
            shadows = -0.06f,
            highlights = 0.06f,
            sharpen = 0.20f,
        ),
        ColorLookPreset(
            id = "night_neon",
            label = "Night Crisp",
            exposure = 0.10f,
            contrast = 0.16f,
            saturation = 0.18f,
            temperature = -0.08f,
            shadows = 0.14f,
            sharpen = 0.18f,
        ),
    )
}
