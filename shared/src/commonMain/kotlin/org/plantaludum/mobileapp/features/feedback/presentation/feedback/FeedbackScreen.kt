package org.plantaludum.mobileapp.features.feedback.presentation.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.core.ui.components.TonalTextField
import org.plantaludum.mobileapp.core.ui.icons.HeartFilled
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.feedback.domain.FEEDBACK_MESSAGE_MAX_LENGTH
import org.plantaludum.mobileapp.features.feedback.domain.FEEDBACK_MESSAGE_MIN_LENGTH
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackError
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackType
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feedback_cancel
import plantaludum.shared.generated.resources.feedback_cd_close
import plantaludum.shared.generated.resources.feedback_contact
import plantaludum.shared.generated.resources.feedback_contact_line
import plantaludum.shared.generated.resources.feedback_done
import plantaludum.shared.generated.resources.feedback_error_network
import plantaludum.shared.generated.resources.feedback_error_other
import plantaludum.shared.generated.resources.feedback_error_too_many
import plantaludum.shared.generated.resources.feedback_message_counter
import plantaludum.shared.generated.resources.feedback_message_label
import plantaludum.shared.generated.resources.feedback_message_min
import plantaludum.shared.generated.resources.feedback_note
import plantaludum.shared.generated.resources.feedback_send
import plantaludum.shared.generated.resources.feedback_send_unavailable
import plantaludum.shared.generated.resources.feedback_sending
import plantaludum.shared.generated.resources.feedback_thanks_body
import plantaludum.shared.generated.resources.feedback_thanks_title
import plantaludum.shared.generated.resources.feedback_title
import plantaludum.shared.generated.resources.feedback_type_bug
import plantaludum.shared.generated.resources.feedback_type_bug_line
import plantaludum.shared.generated.resources.feedback_type_idea
import plantaludum.shared.generated.resources.feedback_type_idea_line
import plantaludum.shared.generated.resources.feedback_type_improvement
import plantaludum.shared.generated.resources.feedback_type_improvement_line
import plantaludum.shared.generated.resources.feedback_type_other
import plantaludum.shared.generated.resources.feedback_type_other_line
import plantaludum.shared.generated.resources.feedback_type_title

internal const val FEEDBACK_MESSAGE_TAG = "feedback-message"
internal const val FEEDBACK_CONTACT_TAG = "feedback-contact"
internal const val FEEDBACK_SEND_TAG = "feedback-send"
internal const val FEEDBACK_CANCEL_TAG = "feedback-cancel"
internal const val FEEDBACK_ERROR_TAG = "feedback-error"
internal const val FEEDBACK_DONE_TAG = "feedback-done"
internal const val FEEDBACK_THANKS_TAG = "feedback-thanks"

internal fun feedbackTypeTag(type: FeedbackType) = "feedback-type-${type.name.lowercase()}"

@Composable
fun FeedbackScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onClose: () -> Unit = {},
    viewModel: FeedbackViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FeedbackScreen(
        state = state,
        onAction = { action -> if (action == FeedbackAction.OnClose) onClose() else viewModel.onAction(action) },
        contentPadding = contentPadding,
    )
}

/**
 * Feedback form (Figma `1305:7623` for an account, `1305:7879` for a guest) and its thank-you
 * state (`1305:7950`). The note is longer than the one drawn: it also names the version of the
 * system, which the app sends.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackScreen(
    state: FeedbackState,
    onAction: (FeedbackAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Scaffold(
        // contentPadding holds the system bottom inset, because the shell shows no navigation bar here.
        // Consuming it keeps imePadding from adding that height again when the keyboard opens.
        modifier = Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            CenterAlignedTopAppBar(
                title = { if (!state.isSent) Text(stringResource(Res.string.feedback_title)) },
                actions = {
                    IconButton(onClick = { onAction(FeedbackAction.OnClose) }) {
                        Icon(Lucide.X, contentDescription = stringResource(Res.string.feedback_cd_close))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        if (state.isSent) {
            Thanks(onDone = { onAction(FeedbackAction.OnClose) }, modifier = Modifier.padding(innerPadding))
        } else {
            Form(state, onAction, modifier = Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun Form(state: FeedbackState, onAction: (FeedbackAction) -> Unit, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    var actionBarHeight by remember { mutableStateOf(0.dp) }
    val editable = !state.isSending
    // The action bar is drawn over the scrolling content, so the content ends with room for it.
    Box(modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TypeSection(state.type, enabled = editable) { onAction(FeedbackAction.OnTypeSelect(it)) }
            MessageField(state.message, enabled = editable) { onAction(FeedbackAction.OnMessageChange(it)) }
            if (state.isSignedIn) {
                ContactRow(state.contactAllowed, enabled = editable) { onAction(FeedbackAction.OnContactAllowedChange(it)) }
            }
            Text(
                stringResource(Res.string.feedback_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(actionBarHeight))
        }
        ActionBar(
            state = state,
            onAction = onAction,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { actionBarHeight = with(density) { it.height.toDp() } },
        )
    }
}

@Composable
private fun TypeSection(selected: FeedbackType?, enabled: Boolean, onSelect: (FeedbackType) -> Unit) {
    Column {
        SectionTitle(stringResource(Res.string.feedback_type_title))
        Column(
            modifier = Modifier
                .selectableGroup()
                .clip(RoundedCornerShape(16.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            FeedbackType.entries.forEach { type ->
                TypeRow(type, selected = type == selected, enabled = enabled, onClick = { onSelect(type) })
            }
        }
    }
}

@Composable
private fun TypeRow(type: FeedbackType, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    // The whole row is the radio button, so that a screen reader reads the label, the line and
    // the selected state as one control.
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .selectable(selected = selected, enabled = enabled, onClick = onClick, role = Role.RadioButton)
            .testTag(feedbackTypeTag(type)),
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            headlineColor = MaterialTheme.colorScheme.onSurface,
            supportingColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        leadingContent = { RadioButton(selected = selected, onClick = null, enabled = enabled) },
        headlineContent = { Text(stringResource(type.label()), style = MaterialTheme.typography.bodyLarge) },
        supportingContent = { Text(stringResource(type.line()), style = MaterialTheme.typography.bodyMedium) },
    )
}

@Composable
private fun MessageField(message: String, enabled: Boolean, onChange: (String) -> Unit) {
    // The minimum and the counter are the supporting text of the field, so that a screen reader
    // reads them with it.
    TonalTextField(
        value = message,
        onValueChange = onChange,
        enabled = enabled,
        label = { Text(stringResource(Res.string.feedback_message_label)) },
        minLines = 4,
        supportingText = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    stringResource(Res.string.feedback_message_min, FEEDBACK_MESSAGE_MIN_LENGTH),
                    modifier = Modifier.weight(1f),
                )
                Text(stringResource(Res.string.feedback_message_counter, message.length, FEEDBACK_MESSAGE_MAX_LENGTH))
            }
        },
        modifier = Modifier.fillMaxWidth().testTag(FEEDBACK_MESSAGE_TAG),
    )
}

@Composable
private fun ContactRow(checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .testTag(FEEDBACK_CONTACT_TAG)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The row carries the action and the state, so the box itself is only drawn.
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(Res.string.feedback_contact), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                stringResource(Res.string.feedback_contact_line),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Send" and "Cancel" on one row, on a gradient over the end of the form, with the error above them. */
@Composable
private fun ActionBar(state: FeedbackState, onAction: (FeedbackAction) -> Unit, modifier: Modifier = Modifier) {
    // A disabled button gives no reason by itself, so a screen reader also reads what is missing.
    val disabledReason = if (state.canSend || state.isSending) {
        null
    } else {
        stringResource(Res.string.feedback_send_unavailable, FEEDBACK_MESSAGE_MIN_LENGTH)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, MaterialTheme.colorScheme.surface),
                    startY = 1f,
                    endY = 100f,
                ),
            )
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.error?.let { error ->
            Text(
                stringResource(error.message()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag(FEEDBACK_ERROR_TAG),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = { onAction(FeedbackAction.OnSend) },
                enabled = state.canSend,
                modifier = Modifier
                    .weight(1f)
                    .testTag(FEEDBACK_SEND_TAG)
                    .semantics { disabledReason?.let { stateDescription = it } },
            ) {
                if (state.isSending) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.feedback_sending), maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Text(stringResource(Res.string.feedback_send), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            // Stays enabled while sending: nothing of the form is kept, and the user must be able
            // to leave a request that does not end.
            OutlinedButton(
                onClick = { onAction(FeedbackAction.OnClose) },
                modifier = Modifier.weight(1f).testTag(FEEDBACK_CANCEL_TAG),
            ) {
                Text(stringResource(Res.string.feedback_cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun Thanks(onDone: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().testTag(FEEDBACK_THANKS_TAG)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    HeartFilled,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(Res.string.feedback_thanks_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.feedback_thanks_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(FEEDBACK_DONE_TAG),
        ) {
            Text(stringResource(Res.string.feedback_done))
        }
    }
}

private fun FeedbackType.label(): StringResource = when (this) {
    FeedbackType.Improvement -> Res.string.feedback_type_improvement
    FeedbackType.Idea -> Res.string.feedback_type_idea
    FeedbackType.Bug -> Res.string.feedback_type_bug
    FeedbackType.Other -> Res.string.feedback_type_other
}

private fun FeedbackType.line(): StringResource = when (this) {
    FeedbackType.Improvement -> Res.string.feedback_type_improvement_line
    FeedbackType.Idea -> Res.string.feedback_type_idea_line
    FeedbackType.Bug -> Res.string.feedback_type_bug_line
    FeedbackType.Other -> Res.string.feedback_type_other_line
}

private fun FeedbackError.message(): StringResource = when (this) {
    FeedbackError.Network -> Res.string.feedback_error_network
    FeedbackError.TooManyRequests -> Res.string.feedback_error_too_many
    FeedbackError.Other -> Res.string.feedback_error_other
}

@Preview
@Composable
private fun FeedbackSignedInPreview() {
    PlantaludumTheme { FeedbackScreen(FeedbackState(isSignedIn = true), onAction = {}) }
}

@Preview(locale = "fr")
@Composable
private fun FeedbackSignedInFrenchPreview() = FeedbackSignedInPreview()

@Preview
@Composable
private fun FeedbackGuestPreview() {
    PlantaludumTheme { FeedbackScreen(FeedbackState(), onAction = {}) }
}

@Preview(locale = "fr")
@Composable
private fun FeedbackGuestFrenchPreview() = FeedbackGuestPreview()

@Preview
@Composable
private fun FeedbackSendingPreview() {
    PlantaludumTheme {
        FeedbackScreen(
            FeedbackState(FeedbackType.Idea, "A dark theme would help at night.", contactAllowed = true, isSignedIn = true, isSending = true),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun FeedbackErrorPreview() {
    PlantaludumTheme {
        FeedbackScreen(
            FeedbackState(FeedbackType.Bug, "The search field loses its text.", isSignedIn = true, error = FeedbackError.Network),
            onAction = {},
        )
    }
}

@Preview(locale = "fr")
@Composable
private fun FeedbackErrorFrenchPreview() = FeedbackErrorPreview()

@Preview
@Composable
private fun FeedbackThanksPreview() {
    PlantaludumTheme { FeedbackScreen(FeedbackState(isSent = true), onAction = {}) }
}

@Preview(locale = "fr")
@Composable
private fun FeedbackThanksFrenchPreview() = FeedbackThanksPreview()
