package com.paysaathi.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.paysaathi.app.domain.model.TextScaleMode

fun buildPaySaathiTypography(scaleMode: TextScaleMode): Typography {
    val factor = when (scaleMode) {
        TextScaleMode.NORMAL -> 1.0f
        TextScaleMode.LARGE -> 1.15f
        TextScaleMode.EXTRA_LARGE -> 1.30f
    }

    return Typography(
        headlineMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (26 * factor).sp,
            lineHeight = (33 * factor).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = (21 * factor).sp,
            lineHeight = (28 * factor).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = (18 * factor).sp,
            lineHeight = (24 * factor).sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = (16 * factor).sp,
            lineHeight = (23 * factor).sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = (14 * factor).sp,
            lineHeight = (20 * factor).sp,
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = (15 * factor).sp,
            lineHeight = (20 * factor).sp,
        ),
    )
}
