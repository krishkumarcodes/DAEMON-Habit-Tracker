package com.showden.daemon.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.showden.daemon.R

// Bundled JetBrains Mono only, weights 400 / 500 / 700
val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold)
)

enum class FontSizeStep(val step: Int, val label: String, val multiplier: Float) {
    COMPACT(0, "compact", 0.92f),
    STANDARD(1, "standard", 1.0f),
    LARGE(2, "large", 1.12f);

    companion object {
        fun fromStep(step: Int): FontSizeStep = entries.firstOrNull { it.step == step } ?: STANDARD
    }
}

fun buildDaemonTypography(step: FontSizeStep): Typography {
    val s = step.multiplier
    val tnum = "tnum"
    return Typography(
        displayLarge = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * s).sp,
            lineHeight = (34f * s).sp,
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = tnum
        ),
        displayMedium = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (22f * s).sp,
            lineHeight = (28f * s).sp,
            fontFeatureSettings = tnum
        ),
        headlineMedium = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (17f * s).sp,
            lineHeight = (23f * s).sp,
            fontFeatureSettings = tnum
        ),
        titleLarge = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (17f * s).sp,
            lineHeight = (23f * s).sp,
            fontFeatureSettings = tnum
        ),
        titleMedium = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (17f * s).sp,
            lineHeight = (22f * s).sp,
            fontFeatureSettings = tnum
        ),
        titleSmall = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp,
            fontFeatureSettings = tnum
        ),
        bodyLarge = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (17f * s).sp,
            lineHeight = (23f * s).sp,
            fontFeatureSettings = tnum
        ),
        bodyMedium = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp,
            fontFeatureSettings = tnum
        ),
        bodySmall = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            fontFeatureSettings = tnum
        ),
        labelLarge = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (14f * s).sp,
            lineHeight = (18f * s).sp,
            fontFeatureSettings = tnum
        ),
        labelMedium = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            fontFeatureSettings = tnum
        ),
        labelSmall = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            fontFeatureSettings = tnum
        )
    )
}
