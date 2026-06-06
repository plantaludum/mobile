package org.plantaludum.mobileapp.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.Key.Companion.R
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.Font
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.*

val bodyFontFamily @Composable get() = FontFamily(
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

val displayFontFamily @Composable get() = FontFamily(
    Font(Res.font.PlusJakartaSans_ExtraBold, FontWeight.ExtraBold),
    Font(Res.font.PlusJakartaSans_Bold, FontWeight.Bold),
    Font(Res.font.PlusJakartaSans_SemiBold, FontWeight.SemiBold),
    Font(Res.font.PlusJakartaSans_Medium, FontWeight.Medium),
    Font(Res.font.PlusJakartaSans_Regular, FontWeight.Normal),
    Font(Res.font.PlusJakartaSans_Light, FontWeight.Light),
    Font(Res.font.PlusJakartaSans_ExtraLight, FontWeight.ExtraLight),

    Font(Res.font.PlusJakartaSans_ExtraBoldItalic, FontWeight.ExtraBold, FontStyle.Italic),
    Font(Res.font.PlusJakartaSans_BoldItalic, FontWeight.Bold, FontStyle.Italic),
    Font(Res.font.PlusJakartaSans_SemiBoldItalic, FontWeight.SemiBold, FontStyle.Italic),
    Font(Res.font.PlusJakartaSans_MediumItalic, FontWeight.Medium, FontStyle.Italic),
    Font(Res.font.PlusJakartaSans_Italic, FontWeight.Normal, FontStyle.Italic),
    Font(Res.font.PlusJakartaSans_LightItalic, FontWeight.Light, FontStyle.Italic),
    Font(Res.font.PlusJakartaSans_ExtraLightItalic, FontWeight.ExtraLight, FontStyle.Italic),
)

// Default Material 3 typography values
val baseline = Typography()

val AppTypography @Composable get() = Typography(
    displayLarge = baseline.displayLarge.copy(fontFamily = displayFontFamily),
    displayMedium = baseline.displayMedium.copy(fontFamily = displayFontFamily),
    displaySmall = baseline.displaySmall.copy(fontFamily = displayFontFamily),
    headlineLarge = baseline.headlineLarge.copy(fontFamily = displayFontFamily),
    headlineMedium = baseline.headlineMedium.copy(fontFamily = displayFontFamily),
    headlineSmall = baseline.headlineSmall.copy(fontFamily = displayFontFamily),
    titleLarge = baseline.titleLarge.copy(fontFamily = displayFontFamily),
    titleMedium = baseline.titleMedium.copy(fontFamily = displayFontFamily),
    titleSmall = baseline.titleSmall.copy(fontFamily = displayFontFamily),
    bodyLarge = baseline.bodyLarge.copy(fontFamily = bodyFontFamily),
    bodyMedium = baseline.bodyMedium.copy(fontFamily = bodyFontFamily),
    bodySmall = baseline.bodySmall.copy(fontFamily = bodyFontFamily),
    labelLarge = baseline.labelLarge.copy(fontFamily = bodyFontFamily),
    labelMedium = baseline.labelMedium.copy(fontFamily = bodyFontFamily),
    labelSmall = baseline.labelSmall.copy(fontFamily = bodyFontFamily),
)

