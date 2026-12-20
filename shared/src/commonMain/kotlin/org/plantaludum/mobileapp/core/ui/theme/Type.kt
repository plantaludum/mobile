package org.plantaludum.mobileapp.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.Font
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.*

val appFontFamily @Composable get() = FontFamily(
    Font(Res.font.OpenSans_ExtraBold, FontWeight.ExtraBold),
    Font(Res.font.OpenSans_Bold, FontWeight.Bold),
    Font(Res.font.OpenSans_SemiBold, FontWeight.SemiBold),
    Font(Res.font.OpenSans_Medium, FontWeight.Medium),
    Font(Res.font.OpenSans_Regular, FontWeight.Normal),
    Font(Res.font.OpenSans_Light, FontWeight.Light),

    Font(Res.font.OpenSans_ExtraBoldItalic, FontWeight.ExtraBold, FontStyle.Italic),
    Font(Res.font.OpenSans_BoldItalic, FontWeight.Bold, FontStyle.Italic),
    Font(Res.font.OpenSans_SemiBoldItalic, FontWeight.SemiBold, FontStyle.Italic),
    Font(Res.font.OpenSans_MediumItalic, FontWeight.Medium, FontStyle.Italic),
    Font(Res.font.OpenSans_Italic, FontWeight.Normal, FontStyle.Italic),
    Font(Res.font.OpenSans_LightItalic, FontWeight.Light, FontStyle.Italic),
)

// Default Material 3 typography values
val baseline = Typography()

val AppTypography @Composable get() = Typography(
    displayLarge = baseline.displayLarge.copy(fontFamily = appFontFamily),
    displayMedium = baseline.displayMedium.copy(fontFamily = appFontFamily),
    displaySmall = baseline.displaySmall.copy(fontFamily = appFontFamily),
    headlineLarge = baseline.headlineLarge.copy(fontFamily = appFontFamily),
    headlineMedium = baseline.headlineMedium.copy(fontFamily = appFontFamily),
    headlineSmall = baseline.headlineSmall.copy(fontFamily = appFontFamily),
    titleLarge = baseline.titleLarge.copy(fontFamily = appFontFamily),
    titleMedium = baseline.titleMedium.copy(fontFamily = appFontFamily),
    titleSmall = baseline.titleSmall.copy(fontFamily = appFontFamily),
    bodyLarge = baseline.bodyLarge.copy(fontFamily = appFontFamily),
    bodyMedium = baseline.bodyMedium.copy(fontFamily = appFontFamily),
    bodySmall = baseline.bodySmall.copy(fontFamily = appFontFamily),
    labelLarge = baseline.labelLarge.copy(fontFamily = appFontFamily),
    labelMedium = baseline.labelMedium.copy(fontFamily = appFontFamily),
    labelSmall = baseline.labelSmall.copy(fontFamily = appFontFamily),
)

