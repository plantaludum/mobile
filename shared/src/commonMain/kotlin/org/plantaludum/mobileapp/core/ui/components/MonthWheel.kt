package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.i18n.formatMonthPeriod
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.month_period_list
import plantaludum.shared.generated.resources.month_period_range
import plantaludum.shared.generated.resources.month_wheel_flowers
import plantaludum.shared.generated.resources.month_wheel_fruits
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

const val MONTH_WHEEL_TAG = "month-wheel"

/** A ring of [MonthWheel]: the flowers on the outer one, the fruits on the inner one. */
enum class MonthWheelRing { FLOWERS, FRUITS }

/**
 * A period of the year in words, in the language of the device: "May to August", "March to
 * April, September", "November to February". Empty when [months], numbered from 1 to 12, holds
 * no month. The legend of a [MonthWheel] and its description for a screen reader both use it.
 */
@Composable
fun monthPeriodText(months: Collection<Int>, formatter: LocaleFormatter = PlatformLocaleFormatter): String {
    val range = stringResource(Res.string.month_period_range)
    val list = stringResource(Res.string.month_period_list)
    return remember(months, formatter, range, list) {
        formatMonthPeriod(months, formatter::monthName, { first, last -> range.withTwo(first, last) }, { before, after -> list.withTwo(before, after) })
    }
}

/** The pattern is read unformatted, so that it can be filled outside a composition. */
private fun String.withTwo(first: String, second: String): String = replace("%1\$s", first).replace("%2\$s", second)

/**
 * Wheel of the twelve months, January at the top and clockwise (Figma `1472:8479`): the months of
 * [flowerMonths] are filled on the outer ring and those of [fruitMonths] on the inner ring. Months
 * are numbered from 1 to 12. A ring without any month is not drawn. The initial of
 * [currentMonth] is drawn in the stronger colour and in bold.
 *
 * A screen reader gets one description, the two periods in words ("Flowers: May to August"), one
 * line per ring that has months, in place of the twelve months.
 */
@Composable
fun MonthWheel(
    flowerMonths: Set<Int>,
    fruitMonths: Set<Int>,
    currentMonth: Int?,
    modifier: Modifier = Modifier,
    formatter: LocaleFormatter = PlatformLocaleFormatter,
) {
    val flowers = monthPeriodText(flowerMonths, formatter)
    val fruits = monthPeriodText(fruitMonths, formatter)
    val description = listOfNotNull(
        flowers.takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.month_wheel_flowers, it) },
        fruits.takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.month_wheel_fruits, it) },
    ).joinToString("\n")

    val flowerColor = MaterialTheme.colorScheme.primary
    val fruitColor = MaterialTheme.colorScheme.tertiary
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val currentLabelColor = MaterialTheme.colorScheme.onSurface
    val labelStyle = MaterialTheme.typography.labelSmall
    val measurer = rememberTextMeasurer()
    val labels = remember(formatter, labelStyle, labelColor, currentLabelColor, currentMonth, measurer) {
        (1..12).map { month ->
            val style = if (month == currentMonth) {
                labelStyle.copy(color = currentLabelColor, fontWeight = FontWeight.Bold)
            } else {
                labelStyle.copy(color = labelColor)
            }
            measurer.measure(formatter.monthName(month).take(1).uppercase(), style)
        }
    }

    Canvas(
        modifier = modifier
            .size(MonthWheelDefaults.Size)
            .testTag(MONTH_WHEEL_TAG)
            .clearAndSetSemantics {
                if (description.isNotEmpty()) contentDescription = description
                role = Role.Image
            },
    ) {
        val labelBand = labels.maxOf { max(it.size.width, it.size.height) }.toFloat()
        val labelGap = LABEL_GAP.toPx()
        val outerRadius = min(size.width, size.height) / 2 - labelBand - labelGap
        if (outerRadius <= 0f) return@Canvas
        val halfGap = SEGMENT_GAP.toPx() / 2

        fun ring(months: Set<Int>, color: Color, outerFraction: Float, innerFraction: Float) {
            if (months.none { it in 1..12 }) return
            for (month in 1..12) {
                drawPath(
                    path = ringSegment(center, outerRadius * outerFraction, outerRadius * innerFraction, segmentStart(month), halfGap),
                    color = if (month in months) color else emptyColor,
                )
            }
        }
        ring(flowerMonths, flowerColor, outerFraction = 1f, innerFraction = FLOWER_RING_INNER)
        ring(fruitMonths, fruitColor, outerFraction = FRUIT_RING_OUTER, innerFraction = FRUIT_RING_INNER)

        val labelRadius = outerRadius + labelGap + labelBand / 2
        labels.forEachIndexed { index, label ->
            val angle = (segmentStart(index + 1) + SEGMENT_SWEEP / 2) * PI / 180
            drawText(
                textLayoutResult = label,
                topLeft = Offset(
                    x = center.x + labelRadius * cos(angle).toFloat() - label.size.width / 2f,
                    y = center.y + labelRadius * sin(angle).toFloat() - label.size.height / 2f,
                ),
            )
        }
    }
}

/**
 * The mark of a ring for a legend. It differs by its shape as well as by its colour: a hollow
 * circle for the outer ring, a smaller filled one for the inner ring.
 */
@Composable
fun MonthWheelRingMark(ring: MonthWheelRing, modifier: Modifier = Modifier) {
    val color = when (ring) {
        MonthWheelRing.FLOWERS -> MaterialTheme.colorScheme.primary
        MonthWheelRing.FRUITS -> MaterialTheme.colorScheme.tertiary
    }
    Canvas(modifier = modifier.size(MonthWheelDefaults.MarkSize)) {
        val radius = min(size.width, size.height) / 2
        when (ring) {
            MonthWheelRing.FLOWERS -> {
                val stroke = radius * FLOWER_MARK_STROKE
                drawCircle(color = color, radius = radius - stroke / 2, style = Stroke(width = stroke))
            }
            MonthWheelRing.FRUITS -> drawCircle(color = color, radius = radius * FRUIT_MARK_RADIUS)
        }
    }
}

object MonthWheelDefaults {
    val Size = 176.dp
    val MarkSize = 12.dp
}

private const val SEGMENT_SWEEP = 30f

/** Radii of the rings, as fractions of the outer radius of the wheel. */
private const val FLOWER_RING_INNER = 44f / 68f
private const val FRUIT_RING_OUTER = 40f / 68f
private const val FRUIT_RING_INNER = 22f / 68f

private const val FLOWER_MARK_STROKE = 0.45f
private const val FRUIT_MARK_RADIUS = 0.6f

private val SEGMENT_GAP = 2.dp
private val LABEL_GAP = 4.dp

/** Angle in degrees where the segment of [month] starts: January starts at the top, and the wheel turns clockwise. */
private fun segmentStart(month: Int): Float = -90f + (month - 1) * SEGMENT_SWEEP

/**
 * One segment of a ring. Each side is moved in by [halfGap], measured along the arc at both
 * radii, so that the gap between two segments keeps the same width from the centre outwards.
 */
private fun ringSegment(center: Offset, outerRadius: Float, innerRadius: Float, startDegrees: Float, halfGap: Float): Path {
    fun inset(radius: Float) = (asin((halfGap / radius).coerceIn(0f, 1f)) * 180 / PI).toFloat().coerceAtMost(SEGMENT_SWEEP / 2)
    val outerInset = inset(outerRadius)
    val innerInset = inset(innerRadius)
    return Path().apply {
        arcTo(Rect(center, outerRadius), startDegrees + outerInset, SEGMENT_SWEEP - 2 * outerInset, forceMoveTo = true)
        arcTo(Rect(center, innerRadius), startDegrees + SEGMENT_SWEEP - innerInset, -(SEGMENT_SWEEP - 2 * innerInset), forceMoveTo = false)
        close()
    }
}

private val previewFlowerMonths = setOf(5, 6, 7, 8)
private val previewFruitMonths = setOf(7, 8, 9, 10)

@Composable
private fun MonthWheelPreviewContent() {
    Surface {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonthWheel(flowerMonths = previewFlowerMonths, fruitMonths = previewFruitMonths, currentMonth = 6)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(MonthWheelRing.FLOWERS to previewFlowerMonths, MonthWheelRing.FRUITS to previewFruitMonths).forEach { (ring, months) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        MonthWheelRingMark(ring)
                        Text(text = monthPeriodText(months), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun MonthWheelLightPreview() {
    PlantaludumTheme(darkTheme = false) { MonthWheelPreviewContent() }
}

@Preview
@Composable
private fun MonthWheelDarkPreview() {
    PlantaludumTheme(darkTheme = true) { MonthWheelPreviewContent() }
}

@Preview
@Composable
private fun MonthWheelFlowersOnlyPreview() {
    PlantaludumTheme(darkTheme = false) {
        Surface { MonthWheel(flowerMonths = setOf(3, 4, 9), fruitMonths = emptySet(), currentMonth = 12, modifier = Modifier.padding(16.dp)) }
    }
}
