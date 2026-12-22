package org.plantaludum.mobileapp.features.profile.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Gamepad2
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sprout
import com.composables.icons.lucide.User
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.features.profile.domain.DayActivity
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.ProfileState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_create_account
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
import plantaludum.shared.generated.resources.profile_finished_games
import plantaludum.shared.generated.resources.profile_guest_device
import plantaludum.shared.generated.resources.profile_guest_name
import plantaludum.shared.generated.resources.profile_invitation_text
import plantaludum.shared.generated.resources.profile_invitation_title
import plantaludum.shared.generated.resources.profile_log_in
import plantaludum.shared.generated.resources.profile_my_quizzes
import plantaludum.shared.generated.resources.profile_quizzes_reserved_text
import plantaludum.shared.generated.resources.profile_quizzes_reserved_title
import plantaludum.shared.generated.resources.profile_species_encountered
import plantaludum.shared.generated.resources.profile_week_active_days
import plantaludum.shared.generated.resources.profile_week_title

internal const val PROFILE_CREATE_ACCOUNT_TAG = "profile-create-account"
internal const val PROFILE_LOG_IN_TAG = "profile-log-in"
internal const val PROFILE_FINISHED_GAMES_TAG = "profile-finished-games"
internal const val PROFILE_SPECIES_TAG = "profile-species"

/** The tag of a day of the week card, from 0 for Monday. */
internal fun profileDayTag(day: Int) = "profile-day-$day"

private val CardShape = RoundedCornerShape(20.dp)

/** Profile of a guest: who they are, why an account, and what they did on this device. */
@Composable
internal fun GuestProfileContent(
    state: ProfileState.Guest,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ProfileHero(
            name = stringResource(Res.string.profile_guest_name),
            caption = stringResource(Res.string.profile_guest_device),
        ) {
            Icon(
                imageVector = Lucide.User,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(48.dp),
            )
        }
        InvitationCard(
            isAuthenticating = state.isAuthenticating,
            onAction = onAction,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        state.figures?.let { figures ->
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WeekCard(figures)
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FigureCard(
                        icon = Lucide.Gamepad2,
                        value = figures.finishedGames,
                        label = stringResource(Res.string.profile_finished_games),
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag(PROFILE_FINISHED_GAMES_TAG),
                    )
                    FigureCard(
                        icon = Lucide.Sprout,
                        value = figures.speciesEncountered,
                        label = stringResource(Res.string.profile_species_encountered),
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag(PROFILE_SPECIES_TAG),
                    )
                }
            }
        }
        MyQuizzesSection()
    }
}

@Composable
private fun InvitationCard(isAuthenticating: Boolean, onAction: (ProfileAction) -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(Res.string.profile_invitation_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = stringResource(Res.string.profile_invitation_text), style = MaterialTheme.typography.bodyMedium)
            // The two actions wrap on a narrow screen or with a large font, instead of being cut.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onAction(ProfileAction.OnCreateAccountClick) },
                    enabled = !isAuthenticating,
                    modifier = Modifier.testTag(PROFILE_CREATE_ACCOUNT_TAG),
                ) {
                    Text(stringResource(Res.string.profile_create_account))
                }
                OutlinedButton(
                    onClick = { onAction(ProfileAction.OnLogInClick) },
                    enabled = !isAuthenticating,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                    modifier = Modifier.testTag(PROFILE_LOG_IN_TAG),
                ) {
                    Text(stringResource(Res.string.profile_log_in))
                }
            }
        }
    }
}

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

@Composable
private fun WeekCard(figures: GuestFigures, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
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
                    text = pluralStringResource(Res.plurals.profile_week_active_days, figures.activeDays, figures.activeDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                figures.week.forEachIndexed { index, activity ->
                    DayCell(WEEK_DAYS[index], activity, Modifier.testTag(profileDayTag(index)))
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

/** The figure and its label are one element for a screen reader, so that the number is never read alone. */
@Composable
private fun FigureCard(icon: ImageVector, value: Int, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.semantics(mergeDescendants = true) { },
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MyQuizzesSection(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        SectionTitle(
            title = stringResource(Res.string.profile_my_quizzes),
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = CardShape) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Lucide.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = stringResource(Res.string.profile_quizzes_reserved_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(Res.string.profile_quizzes_reserved_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
