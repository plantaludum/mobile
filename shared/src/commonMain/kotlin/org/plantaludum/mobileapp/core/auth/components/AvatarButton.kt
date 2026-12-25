package org.plantaludum.mobileapp.core.auth.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.User
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.data.AccountAvatarSource
import org.plantaludum.mobileapp.core.ui.components.Avatar
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_cd_open

/**
 * Shortcut to the profile: the avatar at [avatarUrl] over the initials of [profile], or a generic
 * icon for a guest, whose [profile] is null. A guest never loads an image, whatever [avatarUrl].
 * A screen reader announces the same "open profile" button in every case, because neither the
 * avatar, the initials nor the icon say what a tap does.
 */
@Composable
fun AvatarButton(
    profile: UserProfile?,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    avatarUrl: String? = null,
) {
    val description = stringResource(Res.string.profile_cd_open)
    Box(
        modifier = modifier
            .clip(CircleShape)
            .size(32.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (profile != null) {
            Avatar(url = avatarUrl, modifier = Modifier.matchParentSize()) {
                Text(text = profile.initials(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Icon(
                imageVector = Lucide.User,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Preview
@Composable
private fun AvatarButtonPreview() {
    PlantaludumTheme {
        AvatarButton(UserProfile("alex", "Alex Martin", "alex", null, null, "Alex", "Martin"))
    }
}

@Preview
@Composable
private fun AvatarButtonGuestPreview() {
    PlantaludumTheme { AvatarButton(profile = null) }
}

/**
 * The avatar address of the signed-in account, for a screen root that shows an [AvatarButton].
 * Null for a guest and until an address is kept for the account.
 */
@Composable
fun accountAvatarUrl(source: AccountAvatarSource = koinInject()): String? {
    val url by remember(source) { source.observe() }.collectAsStateWithLifecycle(initialValue = null)
    return url
}
