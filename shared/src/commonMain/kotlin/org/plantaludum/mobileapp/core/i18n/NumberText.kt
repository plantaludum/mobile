package org.plantaludum.mobileapp.core.i18n

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * [value] in digits, with at most two decimals and no trailing zero: "1,700", "0.5". [thousands]
 * joins the digits before and after a thousands separator, and [decimals] the whole part and the
 * decimals, each in the way of the language. Empty for a value that is not a number.
 */
fun formatNumber(
    value: Double,
    thousands: (before: String, after: String) -> String,
    decimals: (whole: String, fraction: String) -> String,
): String {
    if (!value.isFinite()) return ""
    val hundredths = (abs(value) * 100).roundToLong()
    val whole = (hundredths / 100).toString().reversed().chunked(3).map { it.reversed() }.reversed().reduce(thousands)
    val fraction = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
    val unsigned = if (fraction.isEmpty()) whole else decimals(whole, fraction)
    return if (value < 0 && hundredths != 0L) "-$unsigned" else unsigned
}

/** The texts a range is written with. */
class RangeTexts(
    val number: (Double) -> String,
    /** A number followed by its unit: "80 cm". */
    val withUnit: (number: String, unit: String) -> String,
    /** "Up to 80 cm". */
    val upTo: (max: String) -> String,
    /** "From 0 to 1,700 m". */
    val between: (min: String, max: String) -> String,
)

/**
 * A range in words, its unit written once: "80 cm" for a single number, "From 10 to 60 cm", and
 * "Up to 80 cm" for a range that starts at 0 unless [upToFromZero] is false, for a range whose 0
 * is a value like the others, such as an altitude.
 */
fun formatRange(min: Double, max: Double, unit: String?, texts: RangeTexts, upToFromZero: Boolean = true): String {
    fun withUnit(number: String) = if (unit.isNullOrBlank()) number else texts.withUnit(number, unit)
    val maxText = withUnit(texts.number(max))
    return when {
        min == max -> maxText
        min == 0.0 && upToFromZero -> texts.upTo(maxText)
        else -> texts.between(texts.number(min), maxText)
    }
}
