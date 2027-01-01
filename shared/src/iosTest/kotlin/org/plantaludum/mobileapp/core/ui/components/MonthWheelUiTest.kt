package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.month_period_list
import plantaludum.shared.generated.resources.month_period_range
import plantaludum.shared.generated.resources.month_wheel_flowers
import plantaludum.shared.generated.resources.month_wheel_fruits
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val ENGLISH_MONTHS = listOf(
    "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December",
)

private object EnglishMonths : LocaleFormatter by PlatformLocaleFormatter {
    override fun monthName(month: Int): String = ENGLISH_MONTHS.getOrNull(month - 1).orEmpty()
}

/** The texts of the wheel, read from the resources so that the test holds in every language of the simulator. */
private class MonthWheelTexts {
    var mayToAugust = ""
    var julyToOctober = ""
    var marchToAprilThenSeptember = ""
    var novemberToFebruary = ""
    var flowersFromMayToAugust = ""
    var fruitsFromJulyToOctober = ""

    @Composable
    fun Read() {
        mayToAugust = stringResource(Res.string.month_period_range, "May", "August")
        julyToOctober = stringResource(Res.string.month_period_range, "July", "October")
        marchToAprilThenSeptember =
            stringResource(Res.string.month_period_list, stringResource(Res.string.month_period_range, "March", "April"), "September")
        novemberToFebruary = stringResource(Res.string.month_period_range, "November", "February")
        flowersFromMayToAugust = stringResource(Res.string.month_wheel_flowers, mayToAugust)
        fruitsFromJulyToOctober = stringResource(Res.string.month_wheel_fruits, julyToOctober)
    }
}

@OptIn(ExperimentalTestApi::class)
class MonthWheelUiTest {

    private fun wheelTest(
        flowerMonths: Set<Int>,
        fruitMonths: Set<Int>,
        currentMonth: Int? = 6,
        check: ComposeUiTest.(texts: MonthWheelTexts) -> Unit,
    ) = runComposeUiTest {
        val texts = MonthWheelTexts()
        setContent {
            texts.Read()
            PlantaludumTheme { MonthWheel(flowerMonths, fruitMonths, currentMonth, formatter = EnglishMonths) }
        }
        check(texts)
    }

    private fun ComposeUiTest.descriptions(): List<String> =
        onNodeWithTag(MONTH_WHEEL_TAG).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    @Test
    fun aScreenReaderGetsTheTwoPeriodsInWordsAndNotTheMonthsOneByOne() = wheelTest(setOf(5, 6, 7, 8), setOf(7, 8, 9, 10)) { texts ->
        onNodeWithTag(MONTH_WHEEL_TAG).assertIsDisplayed()

        assertEquals(listOf("${texts.flowersFromMayToAugust}\n${texts.fruitsFromJulyToOctober}"), descriptions())
        assertTrue("May" in texts.flowersFromMayToAugust && "August" in texts.flowersFromMayToAugust, texts.flowersFromMayToAugust)
        listOf("June", "September").forEach { assertFalse(it in descriptions().single(), it) }
    }

    @Test
    fun theWheelIsOneElementWithoutAnyTextOfItsOwn() = wheelTest(setOf(5, 6, 7, 8), setOf(7, 8, 9, 10)) {
        val wheel = onNodeWithTag(MONTH_WHEEL_TAG, useUnmergedTree = true).fetchSemanticsNode()

        assertEquals(1, onAllNodesWithTag(MONTH_WHEEL_TAG, useUnmergedTree = true).fetchSemanticsNodes().size)
        assertTrue(wheel.children.isEmpty())
        assertTrue(wheel.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty())
        assertEquals(listOf(wheel.id), onRoot(useUnmergedTree = true).fetchSemanticsNode().children.map { it.id })
    }

    @Test
    fun aSpeciesWithoutFruitingMonthsHasNoLineForTheFruits() = wheelTest(setOf(5, 6, 7, 8), emptySet()) { texts ->
        assertEquals(listOf(texts.flowersFromMayToAugust), descriptions())
        assertFalse("\n" in descriptions().single())
    }

    @Test
    fun aSpeciesWithoutFloweringMonthsHasNoLineForTheFlowers() = wheelTest(emptySet(), setOf(7, 8, 9, 10)) { texts ->
        assertEquals(listOf(texts.fruitsFromJulyToOctober), descriptions())
    }

    @Test
    fun aWheelWithoutAnyMonthIsDrawnWithoutADescription() = wheelTest(emptySet(), emptySet(), currentMonth = null) {
        onNodeWithTag(MONTH_WHEEL_TAG).assertIsDisplayed()
        assertEquals(emptyList(), descriptions())
    }

    @Test
    fun theWheelTakesItsDefaultSize() = wheelTest(setOf(5), setOf(7)) {
        val size = onNodeWithTag(MONTH_WHEEL_TAG).fetchSemanticsNode().size
        val expected = with(density) { MonthWheelDefaults.Size.roundToPx() }

        assertEquals(expected, size.width)
        assertEquals(expected, size.height)
    }

    @Test
    fun aPeriodIsWrittenWithTheTextsOfTheApp() = runComposeUiTest {
        val texts = MonthWheelTexts()
        val periods = mutableListOf<String>()
        setContent {
            texts.Read()
            periods.clear()
            periods += listOf(setOf(5, 6, 7, 8), setOf(3, 4, 9), setOf(11, 12, 1, 2), emptySet()).map { monthPeriodText(it, EnglishMonths) }
        }
        waitForIdle()

        assertEquals(listOf(texts.mayToAugust, texts.marchToAprilThenSeptember, texts.novemberToFebruary, ""), periods)
    }
}
