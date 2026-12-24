package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.network.ConnectionStatus
import org.plantaludum.mobileapp.core.ui.icons.GlobeOff
import org.plantaludum.mobileapp.core.ui.icons.GlobeX
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.connection_cd_offline
import plantaludum.shared.generated.resources.connection_cd_unreachable
import plantaludum.shared.generated.resources.connection_dialog_close
import plantaludum.shared.generated.resources.connection_offline_text
import plantaludum.shared.generated.resources.connection_offline_title
import plantaludum.shared.generated.resources.connection_unreachable_text
import plantaludum.shared.generated.resources.connection_unreachable_title

/**
 * The connection state of the app, provided once at the root. A composition local, and not a
 * field of each screen state, because no screen logic uses the value: only the icon reads it.
 * The default lets a preview or a test of a screen run without the monitor.
 */
val LocalConnectionStatus = compositionLocalOf { ConnectionStatus.Online }

const val CONNECTION_OFFLINE_ICON_TAG = "connection-icon-offline"
const val CONNECTION_UNREACHABLE_ICON_TAG = "connection-icon-unreachable"
const val CONNECTION_DIALOG_TAG = "connection-dialog"
const val CONNECTION_DIALOG_CLOSE_TAG = "connection-dialog-close"

/**
 * Shows nothing while the app is online. Otherwise shows the icon of the state as a button that
 * opens a dialog explaining it. The dialog closes by itself when the app is online again.
 */
@Composable
fun ConnectionStatusIcon(modifier: Modifier = Modifier) {
    val status = LocalConnectionStatus.current
    val look = status.look() ?: return
    var dialogOpen by remember { mutableStateOf(false) }

    // The button of Material 3 is 48 dp wide and high, whatever the size of the icon.
    IconButton(onClick = { dialogOpen = true }, modifier = modifier.testTag(look.tag)) {
        Icon(
            imageVector = look.icon,
            contentDescription = stringResource(look.description),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (dialogOpen) {
        AlertDialog(
            modifier = Modifier.testTag(CONNECTION_DIALOG_TAG),
            onDismissRequest = { dialogOpen = false },
            title = { Text(stringResource(look.title)) },
            text = { Text(stringResource(look.text)) },
            confirmButton = {
                TextButton(onClick = { dialogOpen = false }, modifier = Modifier.testTag(CONNECTION_DIALOG_CLOSE_TAG)) {
                    Text(stringResource(Res.string.connection_dialog_close))
                }
            },
        )
    }
}

private class ConnectionLook(
    val icon: ImageVector,
    val tag: String,
    val description: StringResource,
    val title: StringResource,
    val text: StringResource,
)

private fun ConnectionStatus.look(): ConnectionLook? = when (this) {
    ConnectionStatus.Online -> null
    ConnectionStatus.DeviceOffline -> ConnectionLook(
        icon = GlobeOff,
        tag = CONNECTION_OFFLINE_ICON_TAG,
        description = Res.string.connection_cd_offline,
        title = Res.string.connection_offline_title,
        text = Res.string.connection_offline_text,
    )
    ConnectionStatus.ServiceUnreachable -> ConnectionLook(
        icon = GlobeX,
        tag = CONNECTION_UNREACHABLE_ICON_TAG,
        description = Res.string.connection_cd_unreachable,
        title = Res.string.connection_unreachable_title,
        text = Res.string.connection_unreachable_text,
    )
}

@Composable
private fun ConnectionStatusIconPreview(status: ConnectionStatus) {
    PlantaludumTheme {
        CompositionLocalProvider(LocalConnectionStatus provides status) {
            Surface { Row { ConnectionStatusIcon() } }
        }
    }
}

@Preview
@Composable
private fun DeviceOfflineIconPreview() = ConnectionStatusIconPreview(ConnectionStatus.DeviceOffline)

@Preview
@Composable
private fun ServiceUnreachableIconPreview() = ConnectionStatusIconPreview(ConnectionStatus.ServiceUnreachable)
