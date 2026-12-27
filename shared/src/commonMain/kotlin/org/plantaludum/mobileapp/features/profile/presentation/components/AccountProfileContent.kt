package org.plantaludum.mobileapp.features.profile.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.ScrollToTopEffect
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsButton
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsSheet
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.profile.presentation.AccountContent
import org.plantaludum.mobileapp.features.profile.presentation.AccountErrorKind
import org.plantaludum.mobileapp.features.profile.presentation.AccountFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.ProfileState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_edit
import plantaludum.shared.generated.resources.profile_error
import plantaludum.shared.generated.resources.profile_error_network
import plantaludum.shared.generated.resources.profile_loading
import plantaludum.shared.generated.resources.profile_member_since_days
import plantaludum.shared.generated.resources.profile_member_since_months
import plantaludum.shared.generated.resources.profile_member_since_today
import plantaludum.shared.generated.resources.profile_member_since_weeks
import plantaludum.shared.generated.resources.profile_member_since_years
import plantaludum.shared.generated.resources.profile_retry
import plantaludum.shared.generated.resources.profile_stale

internal const val PROFILE_EDIT_TAG = "profile-edit"
internal const val PROFILE_LOADING_TAG = "profile-loading"
internal const val PROFILE_RETRY_TAG = "profile-retry"

/**
 * Profile of the signed-in user: who is signed in, the way to the Account screen, and what the
 * server knows of the account: the figures, then the "My quizzes" and "Game history" sections.
 * The hero and the button need no answer of the server, and each of the three other parts has
 * its own states.
 */
@Composable
internal fun AccountProfileContent(
    state: ProfileState.Account,
    onAction: (ProfileAction) -> Unit,
    nowEpochMillis: Long,
    formatter: LocaleFormatter,
    scrollToTopRequests: Flow<Unit>,
    modifier: Modifier = Modifier,
) {
    val content = state.content
    var showCredits by rememberSaveable { mutableStateOf(false) }
    val credits = state.photoCredits
    val scrollState = rememberScrollState()
    ScrollToTopEffect(scrollToTopRequests) { scrollState.animateScrollTo(0) }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(scrollState).padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProfileHero(
            name = state.username,
            caption = (content as? AccountContent.Loaded)?.figures?.memberSince?.let { memberSinceText(it) },
            avatarUrl = state.avatarUrl,
        ) {
            Text(
                text = state.initials,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = { onAction(ProfileAction.OnEditProfileClick) },
            modifier = Modifier.testTag(PROFILE_EDIT_TAG),
        ) {
            Text(stringResource(Res.string.profile_edit))
        }
        when (content) {
            AccountContent.Loading -> {
                val loading = stringResource(Res.string.profile_loading)
                CircularProgressIndicator(
                    modifier = Modifier.padding(top = 24.dp).testTag(PROFILE_LOADING_TAG).semantics { contentDescription = loading },
                )
            }
            is AccountContent.Error -> LoadError(content.kind, onRetry = { onAction(ProfileAction.OnRetryClick) })
            is AccountContent.Loaded -> Figures(content.figures, content.isStale, onRetry = { onAction(ProfileAction.OnRetryClick) })
        }
        MyQuizzesSection(
            section = state.myQuizzes,
            onTitleClick = { onAction(ProfileAction.OnMyQuizzesClick) },
            onQuizClick = { onAction(ProfileAction.OnQuizClick(it)) },
            onCreateClick = { onAction(ProfileAction.OnCreateQuizClick) },
            onRetry = { onAction(ProfileAction.OnRetryMyQuizzesClick) },
        )
        LastGamesSection(
            section = state.lastGames,
            nowEpochMillis = nowEpochMillis,
            formatter = formatter,
            onTitleClick = { onAction(ProfileAction.OnGameHistoryClick) },
            onQuizClick = { onAction(ProfileAction.OnQuizClick(it)) },
            onExploreClick = { onAction(ProfileAction.OnExploreClick) },
            onRetry = { onAction(ProfileAction.OnRetryLastGamesClick) },
        )
        // The photos of the two sections are too small for a credit, so one entry lists them all.
        if (credits.isNotEmpty()) {
            PhotoCreditsButton(onClick = { showCredits = true }, modifier = Modifier.align(Alignment.Start))
        }
    }
    if (showCredits) PhotoCreditsSheet(credits, onDismiss = { showCredits = false })
}

@Composable
internal fun memberSinceText(memberSince: MemberSince): String = when (memberSince) {
    MemberSince.Today -> stringResource(Res.string.profile_member_since_today)
    is MemberSince.Days -> pluralStringResource(Res.plurals.profile_member_since_days, memberSince.count, memberSince.count)
    is MemberSince.Weeks -> pluralStringResource(Res.plurals.profile_member_since_weeks, memberSince.count, memberSince.count)
    is MemberSince.Months -> pluralStringResource(Res.plurals.profile_member_since_months, memberSince.count, memberSince.count)
    is MemberSince.Years -> pluralStringResource(Res.plurals.profile_member_since_years, memberSince.count, memberSince.count)
}

/** The week and the finished games, each alone in its row. [isStale] puts a notice with [onRetry] over them. */
@Composable
internal fun Figures(figures: AccountFigures, isStale: Boolean = false, onRetry: () -> Unit = {}) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isStale) StaleNotice(onRetry)
        figures.week?.let { WeekCard(it) }
        FinishedGamesCard(figures.finishedGames)
    }
}

@Composable
private fun StaleNotice(onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = ProfileCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.profile_stale),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry, modifier = Modifier.testTag(PROFILE_RETRY_TAG)) {
                Text(stringResource(Res.string.profile_retry))
            }
        }
    }
}

@Composable
internal fun LoadError(kind: AccountErrorKind, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                when (kind) {
                    AccountErrorKind.NO_CONNECTION -> Res.string.profile_error_network
                    AccountErrorKind.OTHER -> Res.string.profile_error
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onRetry, modifier = Modifier.testTag(PROFILE_RETRY_TAG)) {
            Text(stringResource(Res.string.profile_retry))
        }
    }
}
