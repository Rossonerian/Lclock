package app.lclock.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.lclock.data.formatPresetLabel
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockTypography
import app.lclock.ui.screens.TimerKeypad
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch
import java.time.Duration

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewTimerSheet(
    presets: List<Int>,
    backdrop: Backdrop,
    onStart: (Duration, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var digits by rememberSaveable { mutableStateOf("") }
    var label by rememberSaveable { mutableStateOf("") }

    val padded = digits.padStart(6, '0')
    val duration = Duration.ofHours(padded.substring(0, 2).toLong())
        .plusMinutes(padded.substring(2, 4).toLong())
        .plusSeconds(padded.substring(4, 6).toLong())

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("New Timer", style = LClockTypography.SectionTitle)
                IconButton(onClick = onDismiss) {
                    Icon(LClockIcons.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label (optional)") },
                placeholder = { Text("Pasta, Tea, Laundry…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "%02d:%02d:%02d".format(
                    duration.toHours(),
                    duration.toMinutes() % 60,
                    duration.seconds % 60,
                ),
                style = LClockTypography.DisplayLarge,
                color = if (duration.isZero) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { seconds ->
                    LiquidButton(
                        onClick = {
                            scope.launch { sheetState.hide() }.invokeOnCompletion {
                                onStart(Duration.ofSeconds(seconds.toLong()), label.ifBlank { "Timer" })
                            }
                        },
                        backdrop = backdrop,
                        variant = LiquidButtonVariant.CLEAR_GLASS,
                    ) {
                        Text(formatPresetLabel(seconds), style = LClockTypography.Caption)
                    }
                }
            }

            TimerKeypad(
                onDigit = { ch ->
                    if (digits.length < 6 && !(digits.isEmpty() && ch == '0')) digits += ch
                },
                onBackspace = { digits = digits.dropLast(1) },
                onClear = { digits = "" },
            )

            LiquidButton(
                onClick = {
                    if (!duration.isZero) {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            onStart(duration, label.ifBlank { "Timer" })
                        }
                    }
                },
                backdrop = backdrop,
                enabled = !duration.isZero,
                variant = LiquidButtonVariant.PRIMARY_TINTED,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Icon(LClockIcons.PlayFill, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Start Timer", style = LClockTypography.BodyStrong)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
