package app.lclock.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import app.lclock.core.Alarm
import app.lclock.core.WorldCity
import app.lclock.data.HourFormat
import app.lclock.data.WorldClockSettings
import app.lclock.data.WorldClockStyle
import app.lclock.design.motion.LocalMotionLevel
import app.lclock.design.motion.MotionLevel
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockRadius
import app.lclock.design.theme.LClockSpacing
import app.lclock.design.theme.LClockTypography
import app.lclock.ui.rememberSystem24HourFormat
import app.lclock.ui.responsive.LocalAppWindowSizeInfo
import app.lclock.ui.responsive.TwoPaneLayout
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clock centrepiece + drag-to-reorder World Clock list.
 * Hero digits/dial stay cleanly above the background (no glass behind clock digits).
 * World city rows live in a single solid grouped card scrolling underneath the floating dock.
 */
@Composable
fun ClockScreen(
    worldSettings: WorldClockSettings,
    cities: List<WorldCity>,
    alarms: List<Alarm>,
    isVisible: Boolean,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onToggleClockStyle: () -> Unit,
    onReorderCities: (Int, Int) -> Unit,
    onRemoveCity: (WorldCity) -> Unit,
    onOpenAlarms: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val system24h = rememberSystem24HourFormat()
    val locale = LocalConfiguration.current.locales[0]
    val use24h = when (worldSettings.hourFormat) {
        HourFormat.SYSTEM -> system24h
        HourFormat.H12 -> false
        HourFormat.H24 -> true
    }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val motionLevel = LocalMotionLevel.current
    val isAnalog = worldSettings.defaultStyle == WorldClockStyle.ANALOGUE
    val showSeconds = worldSettings.showSeconds

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Tick once per second only when seconds show; otherwise once per minute on the minute; none when not visible.
    LaunchedEffect(isVisible, isResumed, showSeconds) {
        if (!isVisible || !isResumed) return@LaunchedEffect
        val stepMs = if (showSeconds) 1_000L else 60_000L
        while (true) {
            val now = System.currentTimeMillis()
            nowMillis = now
            delay(stepMs - (now % stepMs))
        }
    }

    val homeZone = remember { ZoneId.systemDefault() }
    val localTime = remember(nowMillis, homeZone) {
        ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), homeZone)
    }
    val dateTitle = remember(localTime.toLocalDate(), locale) {
        localTime.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
    }
    val nextAlarmText = remember(alarms, nowMillis / 60_000L, use24h, locale) {
        val nowZoned = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), homeZone)
        alarms
            .asSequence()
            .filter { it.enabled }
            .mapNotNull { alarm -> alarm.nextFire(nowZoned)?.let { fire -> alarm to fire } }
            .minByOrNull { (_, fire) -> fire }
            ?.let { (alarm, fire) ->
                val fmt = if (use24h) {
                    DateTimeFormatter.ofPattern("HH:mm", locale)
                } else {
                    DateTimeFormatter.ofPattern("h:mm a", locale)
                }
                val label = alarm.label.trim().ifEmpty { "Alarm" }
                "$label at ${fire.format(fmt)}"
            }
    }

    var isReordering by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(cities.isEmpty()) {
        if (cities.isEmpty()) isReordering = false
    }

    val windowSizeInfo = LocalAppWindowSizeInfo.current
    val listState = rememberLazyListState()
    val headerCount = if (windowSizeInfo.isExpanded) {
        TWO_PANE_CITY_HEADER_COUNT
    } else {
        SINGLE_PANE_CITY_HEADER_COUNT
    }
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        cityMoveBounds(
            fromListIndex = from.index,
            toListIndex = to.index,
            headerCount = headerCount,
            cityCount = cities.size,
        )?.let { (fromCity, toCity) ->
            onReorderCities(fromCity, toCity)
        }
    }

    if (windowSizeInfo.isExpanded) {
        TwoPaneLayout(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            leftPane = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = LClockSpacing.xs, bottom = bottomContentPadding),
                ) {
                    ClockDateTitle(
                        title = dateTitle,
                        leaveSettingsClearance = false,
                    )
                    Spacer(Modifier.weight(1f))
                    ClockHeroAndPill(
                        localTime = localTime,
                        isAnalog = isAnalog,
                        showSeconds = showSeconds,
                        use24h = use24h,
                        locale = locale,
                        motionLevel = motionLevel,
                        nextAlarmText = nextAlarmText,
                        onOpenAlarms = onOpenAlarms,
                    )
                    Spacer(Modifier.weight(1f))
                }
            },
            rightPane = {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = LClockSpacing.xs,
                        bottom = bottomContentPadding,
                    ),
                ) {
                    item(key = "world_header") {
                        WorldClockHeader(
                            hasCities = cities.isNotEmpty(),
                            isReordering = isReordering,
                            onToggleReorder = { isReordering = !isReordering },
                            // Clears the clock style and settings buttons floating above this row.
                            modifier = Modifier.padding(end = 128.dp),
                        )
                    }
                    worldClockCardItems(
                        cities = cities,
                        homeZone = homeZone,
                        nowMillis = nowMillis,
                        use24h = use24h,
                        locale = locale,
                        isReordering = isReordering,
                        reorderState = reorderState,
                        onReorderCities = onReorderCities,
                        onRemoveCity = onRemoveCity,
                    )
                }
            },
        )
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(
                top = LClockSpacing.xs,
                bottom = bottomContentPadding,
                start = LClockSpacing.md,
                end = LClockSpacing.md,
            ),
        ) {
            item(key = "title") {
                ClockDateTitle(
                    title = dateTitle,
                    leaveSettingsClearance = true,
                )
            }
            item(key = "hero_clock") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = LClockSpacing.sm, bottom = LClockSpacing.xxl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ClockHeroAndPill(
                        localTime = localTime,
                        isAnalog = isAnalog,
                        showSeconds = showSeconds,
                        use24h = use24h,
                        locale = locale,
                        motionLevel = motionLevel,
                        nextAlarmText = nextAlarmText,
                        onOpenAlarms = onOpenAlarms,
                    )
                }
            }
            item(key = "world_header") {
                WorldClockHeader(
                    hasCities = cities.isNotEmpty(),
                    isReordering = isReordering,
                    onToggleReorder = { isReordering = !isReordering },
                )
            }
            worldClockCardItems(
                cities = cities,
                homeZone = homeZone,
                nowMillis = nowMillis,
                use24h = use24h,
                locale = locale,
                isReordering = isReordering,
                reorderState = reorderState,
                onReorderCities = onReorderCities,
                onRemoveCity = onRemoveCity,
            )
        }
    }
}

@Composable
private fun ClockDateTitle(
    title: String,
    leaveSettingsClearance: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(
                start = if (leaveSettingsClearance) 8.dp else 0.dp,
                end = if (leaveSettingsClearance) 72.dp else 0.dp,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = title,
            style = LClockTypography.SectionTitle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun ClockHeroAndPill(
    localTime: ZonedDateTime,
    isAnalog: Boolean,
    showSeconds: Boolean,
    use24h: Boolean,
    locale: Locale,
    motionLevel: MotionLevel,
    nextAlarmText: String?,
    onOpenAlarms: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        AnimatedContent(
            targetState = isAnalog,
            transitionSpec = {
                if (motionLevel == MotionLevel.MINIMAL) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn() togetherWith fadeOut()
                }
            },
            label = "clockMode",
        ) { analog ->
            if (analog) {
                val spokenPattern = if (use24h) "HH:mm" else "h:mm a"
                AnalogClockFace(
                    time = localTime,
                    showSeconds = showSeconds,
                    modifier = Modifier
                        .size(220.dp)
                        .semantics {
                            contentDescription = localTime.format(DateTimeFormatter.ofPattern(spokenPattern, locale))
                        },
                )
            } else {
                val pattern = when {
                    use24h && showSeconds -> "HH:mm:ss"
                    use24h -> "HH:mm"
                    showSeconds -> "h:mm:ss"
                    else -> "h:mm"
                }
                val timeText = localTime.format(DateTimeFormatter.ofPattern(pattern, locale))
                val amPmText = if (use24h) "" else localTime.format(DateTimeFormatter.ofPattern(" a", locale))
                HeroDigitalTime(
                    timeText = timeText,
                    amPmText = amPmText,
                    spokenText = "$timeText$amPmText",
                )
            }
        }

        NextAlarmPill(
            nextAlarmText = nextAlarmText,
            onClick = onOpenAlarms,
        )
    }
}

@Composable
private fun HeroDigitalTime(
    timeText: String,
    amPmText: String,
    spokenText: String,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = spokenText },
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val baseStyle = LClockTypography.HeroDisplay
        val amPmReservePx = if (amPmText.isNotEmpty()) {
            textMeasurer.measure(
                text = amPmText,
                style = LClockTypography.SectionTitle,
                maxLines = 1,
                softWrap = false,
            ).size.width.toFloat() + with(density) { 8.dp.toPx() }
        } else {
            0f
        }
        val availableDigitsPx = (maxWidthPx - amPmReservePx).coerceAtLeast(1f)
        val measuredDigits = textMeasurer.measure(
            text = timeText,
            style = baseStyle,
            maxLines = 1,
            softWrap = false,
        )
        val scale = if (measuredDigits.size.width > availableDigitsPx) {
            (availableDigitsPx / measuredDigits.size.width) * 0.98f
        } else {
            1f
        }
        val fittedSize = (baseStyle.fontSize.value * scale).coerceAtLeast(24f).sp
        val fittedLetterSpacing = (baseStyle.letterSpacing.value * scale).sp
        val fittedStyle = baseStyle.copy(
            fontSize = fittedSize,
            lineHeight = (fittedSize.value * 1.03f).sp,
            letterSpacing = fittedLetterSpacing,
        )

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = timeText,
                style = fittedStyle,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
            )
            if (amPmText.isNotEmpty()) {
                Text(
                    text = amPmText,
                    style = LClockTypography.SectionTitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(bottom = 12.dp, start = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun NextAlarmPill(
    nextAlarmText: String?,
    onClick: () -> Unit,
) {
    val hasAlarm = nextAlarmText != null
    val bgColor = if (hasAlarm) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val fgColor = if (hasAlarm) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Row(
        modifier = Modifier
            .heightIn(min = 52.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = LClockIcons.AlarmRegular,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = nextAlarmText ?: "No alarm set",
            style = LClockTypography.BodyStrong,
            color = fgColor,
        )
        Icon(
            imageVector = LClockIcons.Forward,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun WorldClockHeader(
    hasCities: Boolean,
    isReordering: Boolean,
    onToggleReorder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "World clock",
            style = LClockTypography.SectionTitle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        if (hasCities) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(LClockRadius.sm))
                    .clickable(role = Role.Button, onClick = onToggleReorder)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isReordering) "Done" else "Reorder",
                    style = LClockTypography.BodyStrong,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun LazyListScope.worldClockCardItems(
    cities: List<WorldCity>,
    homeZone: ZoneId,
    nowMillis: Long,
    use24h: Boolean,
    locale: Locale,
    isReordering: Boolean,
    reorderState: ReorderableLazyListState,
    onReorderCities: (Int, Int) -> Unit,
    onRemoveCity: (WorldCity) -> Unit,
) {
    if (cities.isEmpty()) {
        item(key = "world_empty") {
            WorldClockEmptyCard()
        }
        return
    }

    itemsIndexed(cities, key = { _, city -> city.id }) { index, city ->
        val isFirst = index == 0
        val isLast = index == cities.lastIndex
        ReorderableItem(reorderState, key = city.id) { isDragging ->
            val actions = buildList {
                if (index > 0) {
                    add(
                        CustomAccessibilityAction("Move up") {
                            onReorderCities(index, index - 1)
                            true
                        },
                    )
                }
                if (index < cities.lastIndex) {
                    add(
                        CustomAccessibilityAction("Move down") {
                            onReorderCities(index, index + 1)
                            true
                        },
                    )
                }
                add(
                    CustomAccessibilityAction("Remove") {
                        onRemoveCity(city)
                        true
                    },
                )
            }
            WorldCityRow(
                city = city,
                homeZone = homeZone,
                nowUtcMillis = nowMillis,
                use24h = use24h,
                locale = locale,
                isFirst = isFirst,
                isLast = isLast,
                isReordering = isReordering,
                isDragging = isDragging,
                dragHandleModifier = Modifier.draggableHandle(),
                onRemove = { onRemoveCity(city) },
                modifier = Modifier.semantics(mergeDescendants = true) {
                    customActions = actions
                },
            )
        }
    }
}

@Composable
private fun WorldClockEmptyCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LClockRadius.xl))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "No cities yet",
            style = LClockTypography.BodyStrong,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Use the add button to compare time zones.",
            style = LClockTypography.Body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WorldCityRow(
    city: WorldCity,
    homeZone: ZoneId,
    nowUtcMillis: Long,
    use24h: Boolean,
    locale: Locale,
    isFirst: Boolean,
    isLast: Boolean,
    isReordering: Boolean,
    isDragging: Boolean,
    dragHandleModifier: Modifier,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cityZoned = remember(city.id, nowUtcMillis / 60_000L) { city.timeAt(nowUtcMillis) }
    val subtitle = remember(city.id, homeZone, nowUtcMillis / 60_000L) {
        formatCityOffsetSubtitle(city, homeZone, nowUtcMillis)
    }
    val timePattern = if (use24h) "HH:mm" else "h:mm"
    val rowShape = if (isDragging) {
        RoundedCornerShape(LClockRadius.xl)
    } else {
        RoundedCornerShape(
            topStart = if (isFirst) LClockRadius.xl else 0.dp,
            topEnd = if (isFirst) LClockRadius.xl else 0.dp,
            bottomStart = if (isLast) LClockRadius.xl else 0.dp,
            bottomEnd = if (isLast) LClockRadius.xl else 0.dp,
        )
    }
    val bgColor = if (isDragging) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surface
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(bgColor),
    ) {
        if (!isFirst && !isDragging) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 80.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isReordering) {
                Box(
                    modifier = dragHandleModifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = "Reorder ${city.city}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = LClockIcons.DragHandle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = city.city,
                    style = LClockTypography.BodyStrong.copy(fontSize = 18.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = LClockTypography.Body.copy(fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = cityZoned.format(DateTimeFormatter.ofPattern(timePattern, locale)),
                    style = LClockTypography.AlarmTime.copy(
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (!use24h) {
                    Text(
                        text = cityZoned.format(DateTimeFormatter.ofPattern(" a", locale)),
                        style = LClockTypography.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }
            if (isReordering) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = LClockIcons.Close,
                        contentDescription = "Remove ${city.city}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun formatCityOffsetSubtitle(
    city: WorldCity,
    homeZone: ZoneId,
    nowUtcMillis: Long,
): String {
    val instant = Instant.ofEpochMilli(nowUtcMillis)
    val cityZoned = instant.atZone(city.zone)
    val homeZoned = instant.atZone(homeZone)
    val diffSeconds = cityZoned.offset.totalSeconds - homeZoned.offset.totalSeconds
    val dayDelta = cityZoned.toLocalDate().compareTo(homeZoned.toLocalDate())
    val daySuffix = when {
        dayDelta > 0 -> ", tomorrow"
        dayDelta < 0 -> ", yesterday"
        else -> ""
    }
    if (diffSeconds == 0) {
        return "Same time$daySuffix"
    }
    val direction = if (diffSeconds > 0) "ahead" else "behind"
    val totalMinutes = abs(diffSeconds) / 60
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    val amount = when {
        hours > 0 && minutes > 0 -> "$hours h $minutes min"
        hours > 0 -> "$hours h"
        else -> "$minutes min"
    }
    return "$amount $direction$daySuffix"
}

@Composable
private fun AnalogClockFace(
    time: ZonedDateTime,
    showSeconds: Boolean,
    modifier: Modifier = Modifier,
) {
    val dialColor = MaterialTheme.colorScheme.surface
    val borderColor = MaterialTheme.colorScheme.outline
    val majorTickColor = MaterialTheme.colorScheme.onSurface
    val minorTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    val handColor = MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)

        drawCircle(color = dialColor, radius = r, center = c)
        drawCircle(color = borderColor, radius = r - 1.dp.toPx(), center = c, style = Stroke(1.5.dp.toPx()))

        for (i in 0 until 60) {
            val angle = (i * 6.0 - 90.0) * PI / 180.0
            val isMajor = i % 5 == 0
            val inner = if (isMajor) r * 0.84f else r * 0.90f
            val outer = r * 0.94f
            drawLine(
                color = if (isMajor) majorTickColor else minorTickColor,
                start = Offset(c.x + (inner * cos(angle)).toFloat(), c.y + (inner * sin(angle)).toFloat()),
                end = Offset(c.x + (outer * cos(angle)).toFloat(), c.y + (outer * sin(angle)).toFloat()),
                strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        val sec = if (showSeconds) time.second.toFloat() else 0f
        val min = time.minute + sec / 60f
        val hr = (time.hour % 12) + min / 60f

        fun drawHand(angleDeg: Float, length: Float, widthPx: Float, color: Color) {
            val rad = (angleDeg - 90.0) * PI / 180.0
            drawLine(
                color = color,
                start = c,
                end = Offset(c.x + (length * cos(rad)).toFloat(), c.y + (length * sin(rad)).toFloat()),
                strokeWidth = widthPx,
                cap = StrokeCap.Round,
            )
        }

        drawHand(hr * 30f, r * 0.52f, 5.dp.toPx(), handColor)
        drawHand(min * 6f, r * 0.74f, 3.5.dp.toPx(), handColor)
        if (showSeconds) {
            drawHand(sec * 6f, r * 0.82f, 1.8.dp.toPx(), accentColor)
        }
        drawCircle(color = accentColor, radius = 4.dp.toPx(), center = c)
    }
}
