package org.plantaludum.mobileapp.features.explore.presentation.feed.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleUserRound
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Leaf
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.icons.HeartFilled
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_cd_author
import plantaludum.shared.generated.resources.feed_cd_favorite
import plantaludum.shared.generated.resources.feed_cd_favorite_remove
import plantaludum.shared.generated.resources.feed_cd_open_quiz
import plantaludum.shared.generated.resources.feed_quiz_species_count

/**
 * A quiz entry in the explore feed: name, plant count, then a carousel of its species with
 * name and cover image.
 *
 * A tap on the title block of the header (name, plant count, author) opens the quiz detail
 * ([onQuizClick]). The species carousel does not navigate, so that swiping or tapping an image
 * never opens the detail by accident, and the favorite heart at the end of the title row is a
 * separate control. There is no share/menu or play button on the card. Explore, Search and the favorites screen share this card, so the heart state comes
 * from the caller, which reads it from the favorites store.
 */
@Composable
fun QuizCard(
    quiz: Quiz,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onQuizClick: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuizHeader(
            title = quiz.name,
            speciesCount = quiz.species.size,
            trailing = quiz.toCardTrailing(),
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onQuizClick = onQuizClick,
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 16.dp),
        ) {
            items(quiz.species, key = { it.taxonId }) { species ->
                QuizSpeciesCard(
                    species = species,
                    modifier = Modifier.fillParentMaxWidth(0.9f),
                )
            }
        }
    }
}

@Composable
private fun QuizHeader(
    title: String,
    speciesCount: Int,
    trailing: QuizCardTrailing,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onQuizClick: () -> Unit,
) {
    val openLabel = stringResource(Res.string.feed_cd_open_quiz)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // The 48 dp heart target has 12 dp of inner padding, so the icon still lines up 16 dp
            // from the edge.
            .padding(start = 16.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onQuizClick),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // The plant count has no weight so that it never shrinks; only the author name
            // ellipsizes when the row is too narrow.
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Lucide.Leaf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(Res.string.feed_quiz_species_count, speciesCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when (trailing) {
                    is QuizCardTrailing.Author -> AuthorLine(trailing.name, Modifier.weight(1f, fill = false))
                    QuizCardTrailing.Official -> OfficialBadge()
                    QuizCardTrailing.None -> Unit
                }
            }
        }
        FavoriteButton(isFavorite = isFavorite, onClick = onToggleFavorite)
    }
}

/** Icon and spoken label of the heart for one state. */
data class FavoriteButtonUi(val icon: ImageVector, val label: StringResource, val isFilled: Boolean)

/**
 * The label names the action ("Add to favorites" / "Remove from favorites"), so the state is
 * heard in it. A toggleable button would announce the state a second time.
 */
fun favoriteButtonUi(isFavorite: Boolean): FavoriteButtonUi =
    if (isFavorite) FavoriteButtonUi(HeartFilled, Res.string.feed_cd_favorite_remove, isFilled = true)
    else FavoriteButtonUi(Lucide.Heart, Res.string.feed_cd_favorite, isFilled = false)

@Composable
internal fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    val ui = favoriteButtonUi(isFavorite)
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            imageVector = ui.icon,
            contentDescription = stringResource(ui.label),
            tint = if (ui.isFilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * The whole group is announced once as "Author: X", so that the decorative icon and the visible
 * name are not read twice.
 */
@Composable
private fun AuthorLine(name: String, modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.feed_cd_author, name)
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Lucide.CircleUserRound,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
fun QuizCardPreview() {
    QuizCard(
        quiz = Quiz(
            id = "1",
            name = "Nom du quiz",
            species = listOf(
                QuizSpecies("4QHKG", "Papaver dubium L.", "Petit coquelicot", null, "GBIF", "CC BY 4.0"),
                QuizSpecies("3J3SK", "Bellis perennis L.", "Pâquerette", null, null, null),
            ),
        ),
        isFavorite = false,
        onToggleFavorite = {},
    )
}

private val previewSpecies = listOf(
    QuizSpecies("4QHKG", "Papaver dubium L.", "Petit coquelicot", null, "GBIF", "CC BY 4.0"),
    QuizSpecies("3J3SK", "Bellis perennis L.", "Pâquerette", null, null, null),
)

/** The long name checks the ellipsis. */
@androidx.compose.ui.tooling.preview.Preview
@Composable
fun QuizCardAuthorPreview() {
    QuizCard(
        quiz = Quiz(
            id = "2", name = "Fleurs des prés", species = previewSpecies,
            authorName = "botaniste75-qui-a-un-pseudonyme-vraiment-tres-long",
        ),
        isFavorite = true,
        onToggleFavorite = {},
    )
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
fun QuizCardOfficialPreview() {
    QuizCard(
        quiz = Quiz(id = "3", name = "Les fleurs des prés", species = previewSpecies, isOfficial = true),
        isFavorite = false,
        onToggleFavorite = {},
    )
}

