package app.lclock.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import app.lclock.design.theme.LocalIsDarkTheme
import app.lclock.ui.rememberSystem24HourFormat
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clock centrepiece + drag-to-reorder World Clock list.
 * Hero digits/dial stay cleanly above the background (no glass behind clock digits).
 * World city cards scroll underneath the floating LiquidBottomTabs for real glass refraction.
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
    modifier: Modifier = Modifier,
) {
    val system24h = rememberSystem24HourFormat()
    val locale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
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

    // Minute-aligned when digital & seconds off; 1s when seconds on; frame-driven only when analog & visible & resumed.
    LaunchedEffect(isVisible, isResumed, isAnalog, showSeconds, motionLevel) {
        if (!isVisible || !isResumed) return@LaunchedEffect
        if (isAnalog && motionLevel == MotionLevel.STANDARD) {
            while (true) {
                withFrameNanos {
                    nowMillis = System.currentTimeMillis()
                }
            }
        } else {
            val stepMs = if (showSeconds || isAnalog) 1_000L else 60_000L
            while (true) {
                val now = System.currentTimeMillis()
                nowMillis = now
                delay(stepMs - (now % stepMs))
            }
        }
    }

    val homeZone = remember { ZoneId.systemDefault() }
    val localTime = remember(nowMillis, homeZone) {
        ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), homeZone)
    }
    val nextAlarmLabel = remember(alarms, nowMillis / 60_000L) {
        val nowZoned = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), homeZone)
        alarms.mapNotNull { it.nextFire(nowZoned) }
            .minOrNull()
            ?.let { next ->
                val fmt = if (use24h) DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault())
                else DateTimeFormatter.ofPattern("EEE h:mm a", Locale.getDefault())
                "Next alarm · ${next.format(fmt)}"
            }
    }

    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        // Item index 0 is the hero header
        val fromCity = from.index - 1
        val toCity = to.index - 1
        if (fromCity in cities.indices && toCity in cities.indices) {
            onReorderCities(fromCity, toCity)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(
            top = topContentPadding,
            bottom = bottomContentPadding,
            start = LClockSpacing.md,
            end = LClockSpacing.md,
        ),
        verticalArrangement = Arrangement.spacedBy(LClockSpacing.sm),
    ) {
        item(key = "hero_clock") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = LClockSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LClockSpacing.sm),
            ) {
                AnimatedContent(
                    targetState = isAnalog,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "clockMode",
                ) { analog ->
                    if (analog) {
                        AnalogClockFace(
                            time = localTime,
                            showSeconds = showSeconds || motionLevel == MotionLevel.STANDARD,
                            modifier = Modifier
                                .size(220.dp)
                                .clickable(onClick = onToggleClockStyle)
                                .semantics { contentDescription = "Analog clock, tap to switch to digital" },
                        )
                    } else {
                        val pattern = when {
                            use24h && showSeconds -> "HH:mm:ss"
                            use24h -> "HH:mm"
                            showSeconds -> "h:mm:ss"
                            else -> "h:mm"
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .clickable(onClick = onToggleClockStyle)
                                .semantics { contentDescription = "Digital clock, tap to switch to analog" },
                        ) {
                            Text(
                                text = localTime.format(DateTimeFormatter.ofPattern(pattern, locale)),
                                style = LClockTypography.HeroDisplay,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                            )
                            if (!use24h) {
                                Text(
                                    text = localTime.format(DateTimeFormatter.ofPattern(" a", locale)),
                                    style = LClockTypography.SectionTitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 12.dp, start = 4.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = localTime.format(DateTimeFormatter.ofPattern("EEEE, d MMM", locale)),
                    style = LClockTypography.BodyStrong,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = homeZone.id.substringAfter('/').replace('_', ' '),
                    style = LClockTypography.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (nextAlarmLabel != null) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = LClockIcons.AlarmRegular,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = nextAlarmLabel,
                            style = LClockTypography.Caption,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(Modifier.height(LClockSpacing.xs))
            }
        }

        if (cities.isNotEmpty()) {
            item(key = "world_header") {
                Text(
                    text = "World Clock",
                    style = LClockTypography.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }
        }

        items(cities, key = { it.id }) { city ->
            ReorderableItem(reorderState, key = city.id) { isDragging ->
                WorldCityRow(
                    city = city,
                    homeZone = homeZone,
                    nowUtcMillis = nowMillis,
                    use24h = use24h,
                    isDragging = isDragging,
                    dragHandleModifier = Modifier.draggableHandle(),
                    onRemove = { onRemoveCity(city) },
                )
            }
        }
    }
}

@Composable
private fun WorldCityRow(
    city: WorldCity,
    homeZone: ZoneId,
    nowUtcMillis: Long,
    use24h: Boolean,
    isDragging: Boolean,
    dragHandleModifier: Modifier,
    onRemove: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val locale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
    val shape = RoundedRectangle(LClockRadius.lg)
    val cityZoned = remember(city.id, nowUtcMillis / 1000L) { city.timeAt(nowUtcMillis) }
    val homeDate = remember(homeZone, nowUtcMillis / 60_000L) {
        Instant.ofEpochMilli(nowUtcMillis).atZone(homeZone).toLocalDate()
    }
    val dayDelta = when (cityZoned.toLocalDate().compareTo(homeDate)) {
        1 -> " · Tomorrow"
        -1 -> " · Yesterday"
        else -> ""
    }
    val isNight = city.isNight(nowUtcMillis)
    val timePattern = if (use24h) "HH:mm" else "h:mm"
    val borderColor = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val bgColor = if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = LClockSpacing.md, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = LClockIcons.DragHandle,
            contentDescription = "Reorder ${city.city}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = dragHandleModifier
                .size(24.dp)
                .padding(end = 4.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = city.city,
                    style = LClockTypography.BodyStrong,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = if (isNight) LClockIcons.MoonFill else LClockIcons.SunFill,
                    contentDescription = if (isNight) "Night" else "Day",
                    tint = if (isNight) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = "${city.offsetLabel(homeZone, nowUtcMillis)}$dayDelta",
                style = LClockTypography.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = cityZoned.format(DateTimeFormatter.ofPattern(timePattern, locale)),
                style = LClockTypography.SectionTitle.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!use24h) {
                Text(
                    text = cityZoned.format(DateTimeFormatter.ofPattern(" a", locale)),
                    style = LClockTypography.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = LClockIcons.Close,
                contentDescription = "Remove ${city.city}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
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

        val sec = time.second + time.nano / 1_000_000_000f
        val min = time.minute + sec / 60f
        val hr = (time.hour % 12) + min / 60f

        fun drawHand(angleDeg: Float, length: Float, widthPx: Float, color: androidx.compose.ui.graphics.Color) {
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
