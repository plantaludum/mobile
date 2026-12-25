package org.plantaludum.mobileapp.app.shell.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.History
import com.composables.icons.lucide.List as ListIcon
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquare
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.User
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.ui.components.Avatar
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_menu_quiz
import plantaludum.shared.generated.resources.drawer_favorites
import plantaludum.shared.generated.resources.drawer_feedback
import plantaludum.shared.generated.resources.drawer_username_view_profile
import plantaludum.shared.generated.resources.drawer_view_profile
import plantaludum.shared.generated.resources.games_recent_title
import plantaludum.shared.generated.resources.profile_cd_open
import plantaludum.shared.generated.resources.profile_game_history
import plantaludum.shared.generated.resources.profile_guest_device
import plantaludum.shared.generated.resources.profile_guest_name
import plantaludum.shared.generated.resources.profile_log_in
import plantaludum.shared.generated.resources.profile_my_quizzes
import plantaludum.shared.generated.resources.settings_title

const val DRAWER_SHEET_TAG = "navigation-drawer"
const val DRAWER_HEADER_TAG = "navigation-drawer-header"
const val DRAWER_LOG_IN_TAG = "navigation-drawer-log-in"
const val DRAWER_FAVORITES_TAG = "navigation-drawer-favorites"
const val DRAWER_MY_QUIZZES_TAG = "navigation-drawer-my-quizzes"
const val DRAWER_GAME_HISTORY_TAG = "navigation-drawer-game-history"
const val DRAWER_CREATE_QUIZ_TAG = "navigation-drawer-create-quiz"
const val DRAWER_RECENT_TITLE_TAG = "navigation-drawer-recent-title"
const val DRAWER_FEEDBACK_TAG = "navigation-drawer-feedback"
const val DRAWER_SETTINGS_TAG = "navigation-drawer-settings"

fun drawerRecentQuizTag(quizId: String) = "navigation-drawer-recent-$quizId"

/**
 * Sheet of the navigation drawer. It lists no tab of the bottom bar and marks no entry as selected:
 * every entry opens a screen over the current tab.
 */
@Composable
fun NavigationDrawerContent(
    state: NavigationDrawerState,
    onAction: (NavigationDrawerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalDrawerSheet(modifier = modifier.testTag(DRAWER_SHEET_TAG)) {
        Column(modifier = Modifier.fillMaxHeight().padding(12.dp)) {
            // "Send feedback" and "Settings" stay at the bottom of the sheet: only what is above them
            // scrolls on a short screen.
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                DrawerHeader(state.profile, state.avatarUrl, onClick = { onAction(NavigationDrawerAction.OnHeaderClick) })
                if (state.profile == null) {
                    Button(
                        onClick = { onAction(NavigationDrawerAction.OnLogInClick) },
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp).testTag(DRAWER_LOG_IN_TAG),
                    ) {
                        Text(stringResource(Res.string.profile_log_in))
                    }
                }
                HorizontalDivider()
                DrawerEntry(
                    label = stringResource(Res.string.drawer_favorites),
                    icon = Lucide.Heart,
                    tag = DRAWER_FAVORITES_TAG,
                    onClick = { onAction(NavigationDrawerAction.OnFavoritesClick) },
                )
                if (state.profile != null) {
                    DrawerEntry(
                        label = stringResource(Res.string.profile_my_quizzes),
                        icon = Lucide.ListIcon,
                        tag = DRAWER_MY_QUIZZES_TAG,
                        onClick = { onAction(NavigationDrawerAction.OnMyQuizzesClick) },
                    )
                    DrawerEntry(
                        label = stringResource(Res.string.profile_game_history),
                        icon = Lucide.History,
                        tag = DRAWER_GAME_HISTORY_TAG,
                        onClick = { onAction(NavigationDrawerAction.OnGameHistoryClick) },
                    )
                    DrawerEntry(
                        label = stringResource(Res.string.create_menu_quiz),
                        icon = Lucide.Plus,
                        tag = DRAWER_CREATE_QUIZ_TAG,
                        onClick = { onAction(NavigationDrawerAction.OnCreateQuizClick) },
                    )
                }
                if (state.recentQuizzes.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(Res.string.games_recent_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 18.dp)
                            .testTag(DRAWER_RECENT_TITLE_TAG)
                            .semantics { heading() },
                    )
                    state.recentQuizzes.forEach { quiz ->
                        DrawerEntry(
                            label = quiz.title,
                            icon = null,
                            tag = drawerRecentQuizTag(quiz.quizId),
                            onClick = { onAction(NavigationDrawerAction.OnRecentQuizClick(quiz.quizId)) },
                        )
                    }
                }
            }
            DrawerEntry(
                label = stringResource(Res.string.drawer_feedback),
                icon = Lucide.MessageSquare,
                tag = DRAWER_FEEDBACK_TAG,
                onClick = { onAction(NavigationDrawerAction.OnFeedbackClick) },
            )
            DrawerEntry(
                label = stringResource(Res.string.settings_title),
                icon = Lucide.Settings,
                tag = DRAWER_SETTINGS_TAG,
                onClick = { onAction(NavigationDrawerAction.OnSettingsClick) },
            )
        }
    }
}

/** The whole row is one button that opens the profile: the avatar and the chevron are decorative. */
@Composable
private fun DrawerHeader(profile: UserProfile?, avatarUrl: String?, onClick: () -> Unit) {
    val title: String
    val line: String
    if (profile == null) {
        title = stringResource(Res.string.profile_guest_name)
        line = stringResource(Res.string.profile_guest_device)
    } else {
        val username = profile.preferredUsername.orEmpty()
        title = profile.name?.takeIf { it.isNotBlank() } ?: username
        // The username is not repeated under itself when the account has no other name.
        line = if (username.isNotBlank() && username != title) {
            stringResource(Res.string.drawer_username_view_profile, username)
        } else {
            stringResource(Res.string.drawer_view_profile)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = stringResource(Res.string.profile_cd_open), role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(DRAWER_HEADER_TAG),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                // Decorative: the avatar says nothing, and the initials would be read before the name that they abbreviate.
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            if (profile != null) {
                Avatar(url = avatarUrl, modifier = Modifier.matchParentSize()) {
                    Text(
                        text = profile.initials(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            } else {
                Icon(
                    imageVector = Lucide.User,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (profile != null) {
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * One entry of the drawer, announced once as a button named by its [label]. It is not the
 * Material `NavigationDrawerItem`, which is announced as a tab and has a selected state.
 */
@Composable
private fun DrawerEntry(label: String, icon: ImageVector?, tag: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = if (icon != null) 16.dp else 24.dp, end = 24.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private val previewQuizzes = listOf(
    DrawerQuiz("q1", "Arbres des parcs"),
    DrawerQuiz("q2", "Flore alpine"),
    DrawerQuiz("q3", "Orchidées sauvages et autres plantes des prairies humides de montagne"),
)

private val previewProfile = UserProfile("alex", "Alex Martin", "alex", null, null, "Alex", "Martin")

@Preview
@Composable
private fun NavigationDrawerAccountPreview() {
    PlantaludumTheme {
        NavigationDrawerContent(NavigationDrawerState(profile = previewProfile, recentQuizzes = previewQuizzes), onAction = {})
    }
}

@Preview
@Composable
private fun NavigationDrawerGuestPreview() {
    PlantaludumTheme {
        NavigationDrawerContent(NavigationDrawerState(recentQuizzes = previewQuizzes), onAction = {})
    }
}

@Preview
@Composable
private fun NavigationDrawerWithoutFinishedGamePreview() {
    PlantaludumTheme {
        NavigationDrawerContent(NavigationDrawerState(profile = previewProfile), onAction = {})
    }
}
