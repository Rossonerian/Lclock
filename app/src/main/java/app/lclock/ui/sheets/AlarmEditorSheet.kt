package app.lclock.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lclock.core.Alarm
import app.lclock.core.AlarmDateIssue
import app.lclock.core.dateIssue
import app.lclock.data.WeekStart
import app.lclock.data.order
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.components.LiquidToggle
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockTypography
import app.lclock.ui.components.GlassTimePicker
import app.lclock.ui.rememberSystem24HourFormat
import com.kyant.backdrop.Backdrop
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        AlarmEditorContent(
            initial = initial,
            weekStart = weekStart,
            backdrop = backdrop,
            onDismiss = {
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    onDismiss()
                }
            },
            onSave = { saved ->
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    onSave(saved)
                }
            },
            onDelete = onDelete?.let { deleteFn ->
                { id ->
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        deleteFn(id)
                    }
                }
            },
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorContent(
    initial: Alarm,
    weekStart: WeekStart,
    backdrop: Backdrop,
    onDismiss: () -> Unit,
    onSave: (Alarm) -> Unit,
    onDelete: ((Long) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = rememberSystem24HourFormat()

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
    var showDatePicker by rememberSaveable(initial.id) { mutableStateOf(false) }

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

    Column(modifier = modifier.fillMaxWidth()) {
    // Only the fields scroll, so Delete and Save stay in reach on every screen height.
    Column(
        modifier = Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (initial.id == 0L) "New alarm" else "Edit alarm",
                style = LClockTypography.SectionTitle.copy(fontSize = 22.sp),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Icon(
                    imageVector = LClockIcons.Close,
                    contentDescription = "Close without saving",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        GlassTimePicker(
            hour24 = hour24,
            minute = minute,
            is24Hour = is24Hour,
            onHour24Change = { hour24 = it },
            onMinuteChange = { minute = it },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Repeat",
                    style = LClockTypography.BodyStrong.copy(fontSize = 15.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 4.dp),
                )
                TextButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = specificDate?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                            ?: "Pick specific date",
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                weekOrder.forEach { day ->
                    val isSelected = day in days
                    val fullName = day.getDisplayName(TextStyle.FULL, locale)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface,
                            )
                            .semantics {
                                role = Role.Checkbox
                                selected = isSelected
                                contentDescription = fullName
                            }
                            .clickable {
                                dayMask = if (dateText != null) (1 shl day.ordinal) else dayMask xor (1 shl day.ordinal)
                                dateText = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = day.getDisplayName(TextStyle.NARROW, locale),
                            style = LClockTypography.BodyStrong.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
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

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Label",
                style = LClockTypography.BodyStrong.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                placeholder = { Text("Wake up, Workout, Standup…") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clickable(onClick = openSoundSelector)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sound", style = LClockTypography.Body, color = MaterialTheme.colorScheme.onSurface)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = soundLabel,
                        style = LClockTypography.Body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = LClockIcons.Forward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Vibrate", style = LClockTypography.Body, color = MaterialTheme.colorScheme.onSurface)
                LiquidToggle(
                    selected = { vibrate },
                    onSelect = { vibrate = it },
                    backdrop = backdrop,
                    label = "Vibrate",
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Get louder gradually",
                        style = LClockTypography.Body,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Ease alarm volume up over 8 seconds",
                        style = LClockTypography.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LiquidToggle(
                    selected = { gradualVolume },
                    onSelect = { gradualVolume = it },
                    backdrop = backdrop,
                    label = "Get louder gradually",
                )
            }
        }
    }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onDelete != null) {
                TextButton(
                    onClick = { onDelete(initial.id) },
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                ) {
                    Text("Delete", style = LClockTypography.BodyStrong)
                }
            }
            LiquidButton(
                onClick = {
                    if (dateError == null) {
                        onSave(candidate)
                    }
                },
                backdrop = backdrop,
                enabled = dateError == null,
                variant = LiquidButtonVariant.PRIMARY_TINTED,
                modifier = Modifier
                    .weight(if (onDelete != null) 2f else 1f)
                    .heightIn(min = 56.dp),
            ) {
                Text("Save", style = LClockTypography.BodyStrong)
            }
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
