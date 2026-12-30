package app.lclock.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import app.lclock.design.theme.LClockIcons
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch


/** Cancels superseded requests, including requests still waiting for the host mutex. */
internal class AlarmConfirmationPresenter(private val scope: CoroutineScope) {
    val hostState = SnackbarHostState()
    private var request: Job? = null
    fun show(
        message: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) {
        request?.cancel()
        request = scope.launch {
            hostState.currentSnackbarData?.dismiss()
            val result = if (actionLabel == null) {
                hostState.showSnackbar(message)
            } else {
                // Long also honors the longer timeouts people set in accessibility settings.
                hostState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    duration = SnackbarDuration.Long,
                )
            }
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }
}

/** Uses SnackbarHost's accessible announcement, timeout and enter/exit motion. */
@Composable
internal fun AlarmConfirmation(data: SnackbarData) {
    // Each overlapping host item has the same anchor and enough room for wrapped text.
    Box(Modifier.fillMaxWidth().heightIn(min = 96.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)),
        contentAlignment = Alignment.BottomCenter) {
    Surface(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).widthIn(max = 480.dp),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(LClockIcons.AlarmRegular, contentDescription = null, modifier = Modifier.size(20.dp))
            // Wrap rather than clip if accessibility text cannot fit on one line.
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f, fill = false),
            )
            data.visuals.actionLabel?.let { label ->
                TextButton(
                    onClick = { data.performAction() },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
    }
}
