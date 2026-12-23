package org.plantaludum.mobileapp.features.profile.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.profile.domain.DayActivity
import org.plantaludum.mobileapp.features.profile.domain.dayActivity
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_day_activity_light
import plantaludum.shared.generated.resources.profile_day_activity_none
import plantaludum.shared.generated.resources.profile_day_activity_strong
import plantaludum.shared.generated.resources.profile_day_friday
import plantaludum.shared.generated.resources.profile_day_friday_short
import plantaludum.shared.generated.resources.profile_day_monday
import plantaludum.shared.generated.resources.profile_day_monday_short
import plantaludum.shared.generated.resources.profile_day_saturday
import plantaludum.shared.generated.resources.profile_day_saturday_short
import plantaludum.shared.generated.resources.profile_day_sunday
import plantaludum.shared.generated.resources.profile_day_sunday_short
import plantaludum.shared.generated.resources.profile_day_thursday
import plantaludum.shared.generated.resources.profile_day_thursday_short
import plantaludum.shared.generated.resources.profile_day_tuesday
import plantaludum.shared.generated.resources.profile_day_tuesday_short
import plantaludum.shared.generated.resources.profile_day_wednesday
import plantaludum.shared.generated.resources.profile_day_wednesday_short
import plantaludum.shared.generated.resources.profile_week_active_days
import plantaludum.shared.generated.resources.profile_week_no_game
import plantaludum.shared.generated.resources.profile_week_title

/** The tag of a day of the week card, from 0 for Monday. */
internal fun profileDayTag(day: Int) = "profile-day-$day"

private class WeekDay(val letter: StringResource, val name: StringResource)

private val WEEK_DAYS = listOf(
    WeekDay(Res.string.profile_day_monday_short, Res.string.profile_day_monday),
    WeekDay(Res.string.profile_day_tuesday_short, Res.string.profile_day_tuesday),
    WeekDay(Res.string.profile_day_wednesday_short, Res.string.profile_day_wednesday),
    WeekDay(Res.string.profile_day_thursday_short, Res.string.profile_day_thursday),
    WeekDay(Res.string.profile_day_friday_short, Res.string.profile_day_friday),
    WeekDay(Res.string.profile_day_saturday_short, Res.string.profile_day_saturday),
    WeekDay(Res.string.profile_day_sunday_short, Res.string.profile_day_sunday),
)

/** The "This week" card of a guest and of an account. [gamesPerDay] holds the finished games of the seven days, from Monday. */
@Composable
internal fun WeekCard(gamesPerDay: List<Int>, modifier: Modifier = Modifier) {
    val activeDays = gamesPerDay.count { it > 0 }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = ProfileCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.profile_week_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Text(
                    text = if (activeDays == 0) {
                        stringResource(Res.string.profile_week_no_game)
                    } else {
                        pluralStringResource(Res.plurals.profile_week_active_days, activeDays, activeDays)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                WEEK_DAYS.forEachIndexed { index, day ->
                    DayCell(day, dayActivity(gamesPerDay.getOrElse(index) { 0 }), Modifier.testTag(profileDayTag(index)))
                }
            }
        }
    }
}

/** A day is announced by its name and its level of activity: its letter and its colour say neither to a screen reader. */
@Composable
private fun DayCell(day: WeekDay, activity: DayActivity, modifier: Modifier = Modifier) {
    val description = stringResource(
        when (activity) {
            DayActivity.EMPTY -> Res.string.profile_day_activity_none
            DayActivity.LIGHT -> Res.string.profile_day_activity_light
            DayActivity.STRONG -> Res.string.profile_day_activity_strong
        },
        stringResource(day.name),
    )
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(
                color = when (activity) {
                    DayActivity.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHighest
                    DayActivity.LIGHT -> MaterialTheme.colorScheme.primaryContainer
                    DayActivity.STRONG -> MaterialTheme.colorScheme.primary
                },
                shape = RoundedCornerShape(12.dp),
            ),
        )
        Text(
            text = stringResource(day.letter),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
