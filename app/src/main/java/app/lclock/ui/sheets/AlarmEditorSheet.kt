package app.lclock.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.lclock.core.Alarm
import app.lclock.core.AlarmDateIssue
import app.lclock.core.dateIssue
import app.lclock.data.WeekStart
import app.lclock.data.order
import app.lclock.ui.components.GlassTimePicker
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.components.LiquidToggle
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockRadius
import app.lclock.design.theme.LClockSpacing
import app.lclock.design.theme.LClockTypography
import app.lclock.ui.rememberSystem24HourFormat
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorSheet(
    initial: Alarm,
    weekStart: WeekStart,
    backdrop: Backdrop,
    onDismiss: () -> Unit,
    onSave: (Alarm) -> Unit,
    onDelete: ((Long) -> Unit)?,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
    val is24Hour = rememberSystem24HourFormat()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var hour24 by rememberSaveable(initial.id) { mutableIntStateOf(initial.time.hour) }
    var minute by rememberSaveable(initial.id) { mutableIntStateOf(initial.time.minute) }
    var label by rememberSaveable(initial.id) { mutableStateOf(initial.label) }
    var dayMask by rememberSaveable(initial.id) {
        mutableIntStateOf(initial.days.fold(0) { mask, d -> mask or (1 shl d.ordinal) })
    }
    val days = DayOfWeek.entries.filter { dayMask and (1 shl it.ordinal) != 0 }.toSet()
    var dateText by rememberSaveable(initial.id) {
        mutableStateOf(initial.specificDate?.toString() ?: initial.invalidSpecificDate)
    }
    val specificDate = dateText?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    var vibrate by rememberSaveable(initial.id) { mutableStateOf(initial.vibrate) }
    var gradualVolume by rememberSaveable(initial.id) { mutableStateOf(initial.gradualVolume) }
    var soundUri by rememberSaveable(initial.id) { mutableStateOf(initial.soundUri) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val openSoundSelector = rememberAlarmSoundSelector(soundUri) { soundUri = it }
    val soundLabel by produceState(initialValue = "Default", key1 = soundUri, key2 = context) {
        value = withContext(Dispatchers.IO) { alarmSoundTitle(context, soundUri) }
    }

    val weekOrder = weekStart.order(DayOfWeek.MONDAY)
    val candidate = initial.copy(
        time = LocalTime.of(hour24, minute),
        label = label.trim(),
        days = days,
        specificDate = specificDate,
        invalidSpecificDate = dateText?.takeIf { specificDate == null },
        enabled = true,
        vibrate = vibrate,
        gradualVolume = gradualVolume,
        soundUri = soundUri,
    )
    val dateError = candidate.dateIssue(ZonedDateTime.now())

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
            verticalArrangement = Arrangement.spacedBy(LClockSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (initial.id == 0L) "New Alarm" else "Edit Alarm",
                    style = LClockTypography.SectionTitle,
                )
                IconButton(onClick = onDismiss) {
                    Icon(LClockIcons.Close, contentDescription = "Cancel")
                }
            }

            GlassTimePicker(
                hour24 = hour24,
                minute = minute,
                is24Hour = is24Hour,
                onHour24Change = { hour24 = it },
                onMinuteChange = { minute = it },
            )

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label") },
                placeholder = { Text("Wake up, Workout, Standup…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Weekday repeat selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Repeat", style = LClockTypography.BodyStrong)
                    TextButton(onClick = { showDatePicker = true }) {
                        Text(
                            specificDate?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                                ?: "Pick specific date",
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    weekOrder.forEach { day ->
                        val selected = day in days
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                )
                                .clickable {
                                    dayMask = if (dateText != null) (1 shl day.ordinal) else dayMask xor (1 shl day.ordinal)
                                    dateText = null
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = day.getDisplayName(TextStyle.NARROW, locale),
                                style = LClockTypography.Caption,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                if (dateError != null) {
                    val msg = when (dateError) {
                        AlarmDateIssue.INVALID_DATE -> "Choose a valid calendar date"
                        AlarmDateIssue.PAST_DATE -> "Selected date and time is in the past"
                    }
                    Text(msg, style = LClockTypography.Caption, color = MaterialTheme.colorScheme.error)
                }
            }

            // Sound row
            val rowShape = RoundedRectangle(LClockRadius.md)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), rowShape)
                    .clickable(onClick = openSoundSelector)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(LClockIcons.Bell, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Sound", style = LClockTypography.BodyStrong)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(soundLabel, style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Icon(LClockIcons.Forward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            // Vibrate & Gradual volume switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Vibrate", style = LClockTypography.BodyStrong)
                LiquidToggle(
                    selected = { vibrate },
                    onSelect = { vibrate = it },
                    backdrop = backdrop,
                    label = "Vibrate",
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gradual volume", style = LClockTypography.BodyStrong)
                    Text(
                        "Ease alarm volume up over 8 seconds",
                        style = LClockTypography.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LiquidToggle(
                    selected = { gradualVolume },
                    onSelect = { gradualVolume = it },
                    backdrop = backdrop,
                    label = "Gradual volume",
                )
            }

            // Primary CTA + Delete
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (onDelete != null) {
                    LiquidButton(
                        onClick = {
                            scope.launch { sheetState.hide() }.invokeOnCompletion {
                                onDelete(initial.id)
                            }
                        },
                        backdrop = backdrop,
                        variant = LiquidButtonVariant.DESTRUCTIVE,
                    ) {
                        Icon(LClockIcons.Trash, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Delete", style = LClockTypography.BodyStrong)
                    }
                }
                LiquidButton(
                    onClick = {
                        if (dateError == null) {
                            scope.launch { sheetState.hide() }.invokeOnCompletion {
                                onSave(candidate)
                            }
                        }
                    },
                    backdrop = backdrop,
                    enabled = dateError == null,
                    variant = LiquidButtonVariant.PRIMARY_TINTED,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save Alarm", style = LClockTypography.BodyStrong)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showDatePicker) {
        val todayMillis = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val initialMillis = (specificDate ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = pickerState.selectedDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    dateText = picked?.toString()
                    if (picked != null) dayMask = 0
                    showDatePicker = false
                }) { Text("Set Date") }
            },
            dismissButton = {
                TextButton(onClick = {
                    dateText = null
                    showDatePicker = false
                }) { Text("Clear") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
