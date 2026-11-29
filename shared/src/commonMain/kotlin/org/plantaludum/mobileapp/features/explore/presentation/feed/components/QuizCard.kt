package org.plantaludum.mobileapp.features.explore.presentation.feed.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Share2
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_action_play
import plantaludum.shared.generated.resources.feed_cd_favorite
import plantaludum.shared.generated.resources.feed_cd_more
import plantaludum.shared.generated.resources.feed_cd_share
import plantaludum.shared.generated.resources.feed_quiz_species_count

/** A quiz entry in the feed: header, a carousel of species and the play/favorite/share actions. */
@Composable
fun QuizCard(
    quiz: Quiz,
    onPlay: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onShare: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        QuizHeader(
            title = quiz.name,
            speciesCount = quiz.species.size,
            onMenu = onMenu,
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

        QuizActions(
            isFavorite = quiz.isFavorite,
            onFavoriteToggle = onFavoriteToggle,
            onPlay = onPlay,
            onShare = onShare,
        )
    }
}

@Composable
private fun QuizHeader(
    title: String,
    speciesCount: Int,
    onMenu: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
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
            Text(
                text = stringResource(Res.string.feed_quiz_species_count, speciesCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onMenu) {
            Icon(
                imageVector = Lucide.EllipsisVertical,
                contentDescription = stringResource(Res.string.feed_cd_more),
            )
        }
    }
}

@Composable
private fun QuizActions(
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onPlay: () -> Unit,
    onShare: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            IconButton(onClick = onFavoriteToggle) {
                Icon(
                    imageVector = Lucide.Heart,
                    contentDescription = stringResource(Res.string.feed_cd_favorite),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                )
            }
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Button(onClick = onPlay) {
                Text(text = stringResource(Res.string.feed_action_play))
            }
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Lucide.Share2,
                    contentDescription = stringResource(Res.string.feed_cd_share),
                )
            }
        }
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
                QuizSpecies(1, "Papaver dubium. L", "Petit coquelicot", null),
                QuizSpecies(2, "Bellis perennis", "Pâquerette", null),
            ),
        ),
        onPlay = {},
        onFavoriteToggle = {},
        onShare = {},
        onMenu = {},
    )
}