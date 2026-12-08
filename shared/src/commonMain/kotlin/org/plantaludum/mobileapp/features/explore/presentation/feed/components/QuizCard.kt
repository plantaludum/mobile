package org.plantaludum.mobileapp.features.explore.presentation.feed.components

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleUserRound
import com.composables.icons.lucide.Leaf
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_cd_author
import plantaludum.shared.generated.resources.feed_quiz_species_count

/**
 * A quiz entry in the explore feed: name, plant count, then a carousel of its species with
 * name and cover image.
 *
 * EXP-01 deliberately has no card action: no favorite (FR-010), no share/menu, and a tap is
 * a no-op until the detail screen (EXP-04, FR-013).
 */
@Composable
fun QuizCard(
    quiz: Quiz,
    modifier: Modifier = Modifier,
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
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // EXP-02C: metadata row = plant count, then (12 dp apart, Figma 790:6246) the author line
            // or the "Official" badge. The plant count never shrinks; only the name ellipsizes.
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
    }
}

/**
 * Author line of a community quiz (EXP-02C, Q6=A): decorative `circle-user-round` icon (14 dp,
 * aligned with Leaf) + the raw username, no prefix. Announced once as "Author: X" by the whole
 * group; the name ellipsizes on one line.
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
                QuizSpecies(1, "Papaver dubium L.", "Petit coquelicot", null, "GBIF", "CC BY 4.0"),
                QuizSpecies(2, "Bellis perennis L.", "Pâquerette", null, null, null),
            ),
        ),
    )
}

private val previewSpecies = listOf(
    QuizSpecies(1, "Papaver dubium L.", "Petit coquelicot", null, "GBIF", "CC BY 4.0"),
    QuizSpecies(2, "Bellis perennis L.", "Pâquerette", null, null, null),
)

/** EXP-02C: community quiz with a known author (long name to check the ellipsis). */
@androidx.compose.ui.tooling.preview.Preview
@Composable
fun QuizCardAuthorPreview() {
    QuizCard(
        quiz = Quiz(
            id = "2", name = "Fleurs des prés", species = previewSpecies,
            authorName = "botaniste75-qui-a-un-pseudonyme-vraiment-tres-long",
        ),
    )
}

/** EXP-02C: official quiz — BadgeCheck alone, no name. */
@androidx.compose.ui.tooling.preview.Preview
@Composable
fun QuizCardOfficialPreview() {
    QuizCard(
        quiz = Quiz(id = "3", name = "Les fleurs des prés", species = previewSpecies, isOfficial = true),
    )
}

