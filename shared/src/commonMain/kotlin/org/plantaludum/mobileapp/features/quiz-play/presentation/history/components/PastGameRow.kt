package org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.RelativeDay
import org.plantaludum.mobileapp.core.ui.components.PhotoCredit
import org.plantaludum.mobileapp.core.ui.components.PhotoThumbnail
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.photoCredit
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.SEPARATOR
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.levelName
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.text
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.history_cd_score
import plantaludum.shared.generated.resources.history_quiz_unavailable
import plantaludum.shared.generated.resources.history_score
import plantaludum.shared.generated.resources.play_summary_plants

fun pastGameTag(gameId: String) = "past-game-$gameId"

/** The credit of the photo of each of [games] that shows one, under the name of its quiz. */
fun pastGameCredits(games: List<PastGame>): List<PhotoCredit> = games.mapNotNull { game ->
    val name = game.quizName ?: return@mapNotNull null
    game.photo?.let { PhotoCredit(name, photoCredit(it)) }
}

/**
 * A finished game, as a Material list item read in one go: the quiz, the day, the level and the
 * right answers in words. It is a button that opens the detail of the quiz, except when the quiz
 * is unavailable: the row then opens nothing and is not announced as a button.
 * [showsPlantCount] adds the number of plants played.
 */
@Composable
fun PastGameRow(
    game: PastGame,
    day: RelativeDay,
    showsPlantCount: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scoreInWords = pluralStringResource(Res.plurals.history_cd_score, game.rightCount, game.rightCount, game.questionCount)
    val details = buildList {
        add(day.text())
        add(game.settings.levelName())
        if (showsPlantCount) add(pluralStringResource(Res.plurals.play_summary_plants, game.plantCount, game.plantCount))
    }.joinToString(SEPARATOR)
    ListItem(
        headlineContent = {
            Text(game.quizName ?: stringResource(Res.string.history_quiz_unavailable), maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = { Text(details) },
        leadingContent = {
            PhotoThumbnail(
                url = game.photo?.let { displayImageUrl(it.url) },
                modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.extraSmall),
            )
        },
        trailingContent = {
            Text(
                text = stringResource(Res.string.history_score, game.rightCount, game.questionCount),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                // As a text, not a description: a description would replace the other texts of the row for a screen reader.
                modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(scoreInWords) },
            )
        },
        modifier = modifier.testTag(pastGameTag(game.gameId)).then(
            if (game.isQuizAvailable) Modifier.clickable(role = Role.Button, onClick = onClick)
            else Modifier.semantics(mergeDescendants = true) { },
        ),
    )
}
