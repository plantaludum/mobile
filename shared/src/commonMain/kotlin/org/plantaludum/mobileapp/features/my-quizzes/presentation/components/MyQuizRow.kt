package org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Link
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Users
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.RelativeDay
import org.plantaludum.mobileapp.core.ui.components.PhotoThumbnail
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.QuizVisibility
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.my_quizzes_edited_date
import plantaludum.shared.generated.resources.my_quizzes_edited_today
import plantaludum.shared.generated.resources.my_quizzes_edited_weekday
import plantaludum.shared.generated.resources.my_quizzes_edited_yesterday
import plantaludum.shared.generated.resources.my_quizzes_visibility_friends
import plantaludum.shared.generated.resources.my_quizzes_visibility_private
import plantaludum.shared.generated.resources.my_quizzes_visibility_public
import plantaludum.shared.generated.resources.my_quizzes_visibility_unlisted
import plantaludum.shared.generated.resources.play_summary_plants

internal fun myQuizTag(quizId: String) = "my-quiz-$quizId"

private const val SEPARATOR = " · "

internal val QuizVisibility.label: StringResource
    get() = when (this) {
        QuizVisibility.PUBLIC -> Res.string.my_quizzes_visibility_public
        QuizVisibility.PRIVATE -> Res.string.my_quizzes_visibility_private
        QuizVisibility.UNLISTED -> Res.string.my_quizzes_visibility_unlisted
        QuizVisibility.FRIENDS -> Res.string.my_quizzes_visibility_friends
    }

private val QuizVisibility.icon: ImageVector
    get() = when (this) {
        QuizVisibility.PUBLIC -> Lucide.Globe
        QuizVisibility.PRIVATE -> Lucide.Lock
        QuizVisibility.UNLISTED -> Lucide.Link
        QuizVisibility.FRIENDS -> Lucide.Users
    }

/**
 * The day a quiz was edited, inside the line of its row. [weekdayInLowercase] is true in a
 * language that writes the days of the week without a capital inside a sentence: the formatter
 * gives them with one, as the lists that show a day alone need it.
 */
@Composable
private fun RelativeDay.editedText(weekdayInLowercase: Boolean): String = when (this) {
    RelativeDay.Today -> stringResource(Res.string.my_quizzes_edited_today)
    RelativeDay.Yesterday -> stringResource(Res.string.my_quizzes_edited_yesterday)
    is RelativeDay.Weekday ->
        stringResource(Res.string.my_quizzes_edited_weekday, if (weekdayInLowercase) name.replaceFirstChar { it.lowercase() } else name)
    is RelativeDay.Date -> stringResource(Res.string.my_quizzes_edited_date, text)
}

/**
 * A quiz of the user, as a Material list item. The row is one button that reads the name, the
 * plants, the day of the last edit and the visibility in words, and opens the detail of the quiz.
 * [editedDay] is null when the date of the server could not be read: the row then says nothing of it.
 */
@Composable
internal fun MyQuizRow(
    quiz: MyQuiz,
    editedDay: RelativeDay?,
    weekdayInLowercase: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val details = listOfNotNull(
        pluralStringResource(Res.plurals.play_summary_plants, quiz.plantCount, quiz.plantCount),
        editedDay?.editedText(weekdayInLowercase),
    ).joinToString(SEPARATOR)
    QuizListRow(
        name = quiz.name,
        details = details,
        photoUrl = quiz.photo?.url,
        onClick = onClick,
        modifier = modifier.testTag(myQuizTag(quiz.id)),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(quiz.visibility.icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(stringResource(quiz.visibility.label), style = MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * A quiz in a list, as a Material list item: one button that reads the name, then [details], then
 * [footer] when there is one.
 */
@Composable
internal fun QuizListRow(
    name: String,
    details: String,
    photoUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    footer: (@Composable () -> Unit)? = null,
) {
    ListItem(
        headlineContent = { Text(name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            if (footer == null) {
                Text(details)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(details)
                    footer()
                }
            }
        },
        leadingContent = {
            PhotoThumbnail(
                url = photoUrl?.let { displayImageUrl(it) },
                modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.extraSmall),
            )
        },
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
    )
}
