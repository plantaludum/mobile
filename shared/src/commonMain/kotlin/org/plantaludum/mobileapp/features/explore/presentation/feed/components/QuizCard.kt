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
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.VerticalAlignmentLine
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleUserRound
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Leaf
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.components.opensSpeciesPage
import org.plantaludum.mobileapp.core.ui.icons.HeartFilled
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_cd_author
import plantaludum.shared.generated.resources.feed_cd_favorite
import plantaludum.shared.generated.resources.feed_cd_favorite_remove
import plantaludum.shared.generated.resources.feed_cd_open_author_profile
import plantaludum.shared.generated.resources.feed_cd_open_quiz
import plantaludum.shared.generated.resources.feed_quiz_species_count

/**
 * A quiz entry in the explore feed: name, plant count, then a carousel of its species with
 * name and cover image.
 *
 * A tap on the title block of the header (name, plant count) opens the quiz detail
 * ([onQuizClick]). The author name is a control of its own that opens the profile of the author
 * ([onAuthorClick]); it is plain text when [onAuthorClick] is null, which is the case of a card
 * whose author id is not known. Each species of the carousel is one button that opens the page of
 * the species ([onSpeciesClick], with its taxon id), never the quiz detail; a swipe only moves the
 * carousel. The favorite heart at the end of the title row is a separate control. There is no share/menu or play button on the card. Explore, Search and the favorites screen share this card, so the heart state comes
 * from the caller, which reads it from the favorites store.
 */
@Composable
fun QuizCard(
    quiz: Quiz,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onQuizClick: () -> Unit = {},
    onAuthorClick: (() -> Unit)? = null,
    onSpeciesClick: (taxonId: String) -> Unit = {},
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
            onAuthorClick = onAuthorClick,
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 16.dp),
        ) {
            items(quiz.species, key = { it.taxonId }) { species ->
                QuizSpeciesCard(
                    species = species,
                    modifier = Modifier.fillParentMaxWidth(0.9f).opensSpeciesPage { onSpeciesClick(species.taxonId) },
                )
            }
        }
    }
}

/**
 * The author click of this card: [open] with the id and the name of the author, or null when the
 * card shows no author or when the id of the author is not known on the device.
 */
fun Quiz.authorClick(open: (authorId: String, authorName: String) -> Unit): (() -> Unit)? {
    val id = authorId ?: return null
    val author = toCardTrailing() as? QuizCardTrailing.Author ?: return null
    return { open(id, author.name) }
}

const val QUIZ_CARD_TITLE_TAG = "quiz_card_title"
const val QUIZ_CARD_PLANT_COUNT_TAG = "quiz_card_plant_count"
const val QUIZ_CARD_AUTHOR_TAG = "quiz_card_author"

/** Where the plant count ends in the title block: the author line starts after it. */
private val PlantCountEnd = VerticalAlignmentLine(::maxOf)

private val AuthorGap = 12.dp

@Composable
private fun QuizHeader(
    title: String,
    speciesCount: Int,
    trailing: QuizCardTrailing,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onQuizClick: () -> Unit,
    onAuthorClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // The 48 dp heart target has 12 dp of inner padding, so the icon still lines up 16 dp
            // from the edge.
            .padding(start = 16.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The author line is drawn on the row of the plant count without being inside the title
        // block: the two are separate controls, and a control nested in another one is skipped by
        // some screen readers. The plant count is measured first and whole, so only the author
        // name ellipsizes when the row is too narrow.
        Layout(
            modifier = Modifier.weight(1f),
            content = {
                TitleBlock(title, speciesCount, isOfficial = trailing == QuizCardTrailing.Official, onClick = onQuizClick)
                if (trailing is QuizCardTrailing.Author) AuthorLine(trailing.name, onAuthorClick)
            },
        ) { measurables, constraints ->
            val block = measurables[0].measure(constraints)
            val countEnd = block[PlantCountEnd].takeIf { it != AlignmentLine.Unspecified } ?: 0
            val authorStart = countEnd + AuthorGap.roundToPx()
            val author = measurables.getOrNull(1)
                ?.measure(Constraints(maxWidth = (block.width - authorStart).coerceAtLeast(0)))
            layout(block.width, block.height) {
                block.placeRelative(0, 0)
                author?.placeRelative(authorStart, block.height - author.height)
            }
        }
        FavoriteButton(isFavorite = isFavorite, onClick = onToggleFavorite)
    }
}

@Composable
private fun TitleBlock(title: String, speciesCount: Int, isOfficial: Boolean, onClick: () -> Unit) {
    val openLabel = stringResource(Res.string.feed_cd_open_quiz)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(QUIZ_CARD_TITLE_TAG)
            .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .testTag(QUIZ_CARD_PLANT_COUNT_TAG)
                    .layout { measurable, constraints ->
                        val count = measurable.measure(constraints)
                        layout(count.width, count.height, mapOf(PlantCountEnd to count.width)) { count.place(0, 0) }
                    },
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
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (isOfficial) OfficialBadge()
        }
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
 * The whole group is announced once, so that the decorative icon and the visible name are not
 * read twice: "Open the profile of X" as a button with [onClick], "Author: X" without.
 *
 * The line is lower than the minimum touch target and is not made taller, which would push the
 * carousel down: `clickable` extends the touch area around it, and gives way to the title block
 * where the two meet.
 */
@Composable
private fun AuthorLine(name: String, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val description = stringResource(if (onClick != null) Res.string.feed_cd_open_author_profile else Res.string.feed_cd_author, name)
    Row(
        modifier = modifier
            .testTag(QUIZ_CARD_AUTHOR_TAG)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .clearAndSetSemantics { contentDescription = description },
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
            modifier = Modifier.weight(1f, fill = false),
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

/** The author as plain text, on a card whose author id is not known. The long name checks the ellipsis. */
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

/** The author as a control. The one-letter name checks the touch target. */
@androidx.compose.ui.tooling.preview.Preview
@Composable
fun QuizCardAuthorControlPreview() {
    QuizCard(
        quiz = Quiz(id = "4", name = "Fleurs des prés", species = previewSpecies, authorName = "a", authorId = "author-1"),
        isFavorite = false,
        onToggleFavorite = {},
        onAuthorClick = {},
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

