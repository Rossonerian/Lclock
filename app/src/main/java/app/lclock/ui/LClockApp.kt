package app.lclock.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.lclock.alarm.Notifications
import app.lclock.core.Alarm
import app.lclock.core.WorldCity
import app.lclock.core.alarmConfirmationUntil
import app.lclock.data.DefaultStartupPage
import app.lclock.data.WorldClockStyle
import app.lclock.design.components.LiquidBottomTab
import app.lclock.design.components.LiquidBottomTabs
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.components.LiquidCard
import app.lclock.design.components.LiquidIconButton
import app.lclock.design.glass.GlassAmbientBackground
import app.lclock.design.glass.GlassDebugOverlay
import app.lclock.design.glass.GlassShaderWarmUp
import app.lclock.design.glass.LocalGlassStyle
import app.lclock.design.glass.LocalGlassTier
import app.lclock.design.glass.resolveGlassTier
import app.lclock.design.motion.LocalMotionLevel
import app.lclock.design.motion.MotionLevel
import app.lclock.design.motion.SystemMotionScale
import app.lclock.design.motion.resolveMotionEnvironment
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockSpacing
import app.lclock.design.theme.LClockTheme
import app.lclock.design.theme.LClockTypography
import app.lclock.ui.responsive.LocalAppWindowSizeInfo
import app.lclock.ui.responsive.rememberAppWindowSizeInfo
import app.lclock.ui.screens.AlarmsScreen
import app.lclock.ui.screens.ClockScreen
import app.lclock.ui.screens.SettingsScreen
import app.lclock.ui.screens.StopwatchScreen
import app.lclock.ui.screens.TimersScreen
import app.lclock.ui.sheets.AddCitySheet
import app.lclock.ui.sheets.AlarmEditorSheet
import app.lclock.ui.sheets.NewTimerSheet
import app.lclock.widget.ClockWidgetProvider
import app.lclock.widget.DigitalClockWidgetProvider
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Four primary destinations in the symmetrical LiquidBottomTabs dock.
 * `WORLD` keeps the persisted `"world"` key for startup-page & intent compatibility.
 */
enum class Tab(val label: String, val key: String) {
    WORLD("Clock", "world"),
    ALARMS("Alarms", Notifications.TAB_ALARMS),
    TIMERS("Timers", Notifications.TAB_TIMERS),
    STOPWATCH("Stopwatch", Notifications.TAB_STOPWATCH),
}

internal val DockDestinationTabs: List<Tab> = Tab.entries

internal fun dockIndexForTab(tab: Tab): Int = DockDestinationTabs.indexOf(tab).coerceAtLeast(0)

internal fun dockTabForPage(page: Int): Tab =
    DockDestinationTabs[page.coerceIn(0, DockDestinationTabs.lastIndex)]

@Composable
fun LClockApp(
    startTab: String? = null,
    startRequestId: Long = 0L,
    vm: ClockViewModel = viewModel(),
) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isSettingsLoaded by vm.isSettingsLoaded.collectAsStateWithLifecycle()
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    val cities by vm.cities.collectAsStateWithLifecycle()
    val timers by vm.timers.collectAsStateWithLifecycle()
    val stopwatch by vm.stopwatch.collectAsStateWithLifecycle()

    val motionLevel = SystemMotionScale.resolve(context, settings.theme.motionLevelOverride.toMotionLevelOrNull())
    val glassTier = settings.theme.glassTierOverride.toGlassTierOrNull() ?: resolveGlassTier(context)
    val glassStyle = settings.theme.glassPreset.toGlassStyle()
    val windowSizeInfo = rememberAppWindowSizeInfo()

    // Refresh widgets when app theme changes
    LaunchedEffect(settings.theme.darkMode, settings.theme.amoledBlack, settings.theme.dynamicColor, settings.theme.palette) {
        if (isSettingsLoaded) {
            ClockWidgetProvider.refreshAll(context)
            DigitalClockWidgetProvider.refreshAll(context)
        }
    }

    var showDebugOverlay by rememberSaveable { mutableStateOf(false) }

    LClockTheme(settings.theme) {
        CompositionLocalProvider(
            LocalMotionLevel provides motionLevel,
            LocalGlassStyle provides glassStyle,
            LocalGlassTier provides glassTier,
            LocalAppWindowSizeInfo provides windowSizeInfo,
        ) {
            if (!settings.hasCompletedInitialSetup) {
                LClockOnboarding(
                    onComplete = { vm.updateSettings { it.copy(hasCompletedInitialSetup = true) } },
                )
                return@CompositionLocalProvider
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
                LaunchedEffect(Unit) { askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }

            val defaultTab = when (settings.defaultStartupPage) {
                DefaultStartupPage.ALARMS -> Tab.ALARMS
                DefaultStartupPage.WORLD -> Tab.WORLD
                DefaultStartupPage.TIMER -> Tab.TIMERS
                DefaultStartupPage.STOPWATCH -> Tab.STOPWATCH
            }

            var tab by rememberSaveable { mutableStateOf<Tab?>(null) }
            var handledStartRequest by rememberSaveable { mutableStateOf<Long?>(null) }

            LaunchedEffect(isSettingsLoaded, startTab, startRequestId) {
                val nav = resolveStartupNavigation(
                    current = tab,
                    requestedKey = startTab,
                    requestId = startRequestId,
                    handledRequestId = handledStartRequest,
                    settingsLoaded = isSettingsLoaded,
                    defaultTab = defaultTab,
                )
                tab = nav.tab
                handledStartRequest = nav.handledRequestId
            }

            val activeTab = tab ?: startTab?.let { k -> Tab.entries.firstOrNull { it.key == k } } ?: defaultTab
            val pagerState = rememberPagerState(initialPage = dockIndexForTab(activeTab), pageCount = { Tab.entries.size })
            var pagerNavigationTarget by remember { mutableStateOf<Int?>(null) }
            var pagerNavigationRequest by remember { mutableIntStateOf(0) }

            LaunchedEffect(activeTab, pagerNavigationRequest) {
                val target = dockIndexForTab(activeTab)
                pagerNavigationTarget = target
                val request = pagerNavigationRequest
                try {
                    if (pagerState.currentPage != target || pagerState.currentPageOffsetFraction != 0f) {
                        if (motionLevel == MotionLevel.MINIMAL) pagerState.scrollToPage(target)
                        else pagerState.animateScrollToPage(target, animationSpec = spring(stiffness = 380f, dampingRatio = 0.86f))
                    }
                } finally {
                    if (request == pagerNavigationRequest) pagerNavigationTarget = null
                }
            }

            LaunchedEffect(pagerState) {
                snapshotFlow { Triple(pagerState.settledPage, pagerNavigationTarget, pagerState.isScrollInProgress) }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { (page, requested, scrolling) ->
                        if (requested == null && !scrolling) tab = dockTabForPage(page)
                    }
            }

            var editingAlarm by remember { mutableStateOf<Alarm?>(null) }
            var showAddCity by rememberSaveable { mutableStateOf(false) }
            var showNewTimer by rememberSaveable { mutableStateOf(false) }
            var showSettings by rememberSaveable { mutableStateOf(false) }
            val settingsProgress = remember { Animatable(0f) }
            val scope = rememberCoroutineScope()
            val confirmations = remember(scope) { AlarmConfirmationPresenter(scope) }

            fun confirmAlarm(saved: Alarm) {
                if (!saved.enabled) return
                val now = java.time.ZonedDateTime.now()
                saved.nextFire(now)?.let { next ->
                    confirmations.show("Alarm in ${alarmConfirmationUntil(now, next)}")
                }
            }

            fun openSettings() {
                showSettings = true
                scope.launch {
                    settingsProgress.snapTo(0f)
                    settingsProgress.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
                }
            }

            fun closeSettings() {
                scope.launch {
                    settingsProgress.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
                    showSettings = false
                }
            }

            PredictiveBackHandler(enabled = showSettings) { backEvents ->
                try {
                    backEvents.collect { settingsProgress.snapTo(1f - it.progress) }
                    settingsProgress.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
                    showSettings = false
                } catch (_: CancellationException) {
                    settingsProgress.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
                }
            }

            // Strict D18 architecture: the captured layer contains ONLY the ambient
            // background. Screens sampling `contentBackdrop` live OUTSIDE that layer,
            // so they cannot trigger a circular backdrop capture (native SIGSEGV).
            val contentBackdrop = rememberLayerBackdrop()
            val pageGesturesEnabled = !showSettings && !showAddCity && !showNewTimer && editingAlarm == null

            Box(modifier = Modifier.fillMaxSize()) {
                // Sibling 1: background-only captured layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(contentBackdrop),
                ) {
                    GlassAmbientBackground(animate = !showSettings)
                }

                // Sibling 2: scrolling screens (sample backdrop but are not captured)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = settingsProgress.value
                            translationX = -size.width * 0.10f * p
                            alpha = 1f - 0.06f * p
                        },
                ) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        key = { Tab.entries[it].key },
                        userScrollEnabled = pageGesturesEnabled,
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = pagerState,
                            snapAnimationSpec = spring(stiffness = 380f, dampingRatio = 0.86f),
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val topReserve = 72.dp
                        val bottomReserve = LClockSpacing.dockBottomClearance
                        when (dockTabForPage(page)) {
                            Tab.WORLD -> ClockScreen(
                                worldSettings = settings.world,
                                cities = cities,
                                alarms = alarms,
                                isVisible = !showSettings && pagerState.currentPage == 0,
                                topContentPadding = topReserve,
                                bottomContentPadding = bottomReserve,
                                onToggleClockStyle = {
                                    val nextStyle = if (settings.world.defaultStyle == WorldClockStyle.DIGITAL) {
                                        WorldClockStyle.ANALOGUE
                                    } else {
                                        WorldClockStyle.DIGITAL
                                    }
                                    vm.updateSettings { it.copy(world = it.world.copy(defaultStyle = nextStyle)) }
                                },
                                onReorderCities = vm::reorderCities,
                                onRemoveCity = { city -> vm.removeCities(setOf(city.id)) },
                            )
                            Tab.ALARMS -> AlarmsScreen(
                                alarms = alarms,
                                weekStart = settings.alarms.weekStart,
                                backdrop = contentBackdrop,
                                topContentPadding = topReserve,
                                bottomContentPadding = bottomReserve,
                                onToggle = { id ->
                                    vm.toggleAlarm(id, onEnabled = ::confirmAlarm, onInvalid = { editingAlarm = it })
                                },
                                onEdit = { editingAlarm = it },
                                onDelete = { alarm ->
                                    vm.deleteAlarm(alarm.id)
                                    confirmations.show("Alarm deleted")
                                },
                                onAddAlarm = { editingAlarm = vm.blankAlarm() },
                            )
                            Tab.TIMERS -> TimersScreen(
                                timers = timers,
                                draftDuration = vm.draftDuration,
                                presets = settings.timers.presets,
                                backdrop = contentBackdrop,
                                topContentPadding = topReserve,
                                bottomContentPadding = bottomReserve,
                                onDigit = vm::pressDigit,
                                onBackspace = vm::backspace,
                                onResetDraft = vm::resetTimerDraft,
                                onStartDraft = { vm.startTimer() },
                                onPreset = { sec -> vm.setTimerPreset(sec) },
                                onPauseResume = vm::pauseOrResumeTimer,
                                onAddMinute = { id -> vm.addSecondsToTimer(60L, id) },
                                onReset = vm::resetTimer,
                                onCancel = vm::cancelTimer,
                            )
                            Tab.STOPWATCH -> StopwatchScreen(
                                stopwatch = stopwatch,
                                isVisible = !showSettings && pagerState.currentPage == 3,
                                backdrop = contentBackdrop,
                                topContentPadding = topReserve,
                                bottomContentPadding = bottomReserve,
                                onToggle = vm::toggleStopwatch,
                                onLap = vm::lap,
                                onReset = vm::resetStopwatch,
                            )
                        }
                    }
                }

                // Sibling 3: Floating Liquid Glass Chrome Layer
                GlassShaderWarmUp(backdrop = contentBackdrop, tier = glassTier)

                val dockTab = if (pagerNavigationTarget == null) dockTabForPage(pagerState.currentPage) else activeTab

                // Floating Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = LClockSpacing.md, vertical = LClockSpacing.xs)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = dockTab.label,
                        style = LClockTypography.SectionTitle,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (dockTab == Tab.WORLD) {
                            val isDigital = settings.world.defaultStyle == WorldClockStyle.DIGITAL
                            LiquidIconButton(
                                onClick = {
                                    val nextStyle = if (isDigital) WorldClockStyle.ANALOGUE else WorldClockStyle.DIGITAL
                                    vm.updateSettings { it.copy(world = it.world.copy(defaultStyle = nextStyle)) }
                                },
                                contentDescription = if (isDigital) "Switch to analog clock" else "Switch to digital clock",
                                backdrop = contentBackdrop,
                            ) {
                                Icon(
                                    imageVector = if (isDigital) LClockIcons.ClockRegular else LClockIcons.Keyboard,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        LiquidIconButton(
                            onClick = ::openSettings,
                            contentDescription = "Settings",
                            backdrop = contentBackdrop,
                        ) {
                            Icon(LClockIcons.Settings, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Snackbar host above floating dock
                SnackbarHost(
                    hostState = confirmations.hostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 96.dp, start = 16.dp, end = 16.dp),
                ) { data ->
                    AlarmConfirmation(data)
                }

                // Bottom Floating Symmetrical LiquidBottomTabs + Detached Morphing '+' Orb
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .widthIn(max = 480.dp)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiquidBottomTabs(
                        selectedTabIndex = { dockIndexForTab(dockTab) },
                        onTabSelected = { index ->
                            val destination = dockTabForPage(index)
                            pagerNavigationTarget = index
                            pagerNavigationRequest++
                            tab = destination
                        },
                        backdrop = contentBackdrop,
                        tabsCount = DockDestinationTabs.size,
                        modifier = Modifier.weight(1f),
                    ) {
                        DockDestinationTabs.forEach { entry ->
                            val isSelected = entry == dockTab
                            val icon = when (entry) {
                                Tab.WORLD -> if (isSelected) LClockIcons.ClockFill else LClockIcons.ClockRegular
                                Tab.ALARMS -> if (isSelected) LClockIcons.AlarmFill else LClockIcons.AlarmRegular
                                Tab.TIMERS -> if (isSelected) LClockIcons.TimerFill else LClockIcons.TimerRegular
                                Tab.STOPWATCH -> if (isSelected) LClockIcons.StopwatchFill else LClockIcons.StopwatchRegular
                            }
                            val tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            LiquidBottomTab(
                                label = entry.label,
                                isSelected = isSelected,
                                onClick = {
                                    val idx = dockIndexForTab(entry)
                                    pagerNavigationTarget = idx
                                    pagerNavigationRequest++
                                    tab = entry
                                },
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    val showAddOrb = dockTab != Tab.STOPWATCH
                    AnimatedVisibility(
                        visible = showAddOrb,
                        enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.75f),
                        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.75f),
                    ) {
                        val addDesc = when (dockTab) {
                            Tab.WORLD -> "Add city"
                            Tab.ALARMS -> "Add alarm"
                            Tab.TIMERS -> "New timer"
                            Tab.STOPWATCH -> ""
                        }
                        LiquidIconButton(
                            onClick = {
                                when (dockTab) {
                                    Tab.WORLD -> showAddCity = true
                                    Tab.ALARMS -> editingAlarm = vm.blankAlarm()
                                    Tab.TIMERS -> showNewTimer = true
                                    Tab.STOPWATCH -> Unit
                                }
                            },
                            contentDescription = addDesc,
                            backdrop = contentBackdrop,
                            size = 56.dp,
                            variant = LiquidButtonVariant.PRIMARY_TINTED,
                        ) {
                            Icon(LClockIcons.Plus, contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                    }
                }

                if (showDebugOverlay) {
                    GlassDebugOverlay(
                        tier = glassTier,
                        presetName = settings.theme.glassPreset.label,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 56.dp, start = 16.dp),
                    )
                }

                if (showSettings) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = settingsProgress.value
                                translationX = size.width * (1f - p)
                                alpha = 0.94f + 0.06f * p
                            },
                    ) {
                        SettingsScreen(
                            settings = settings,
                            debugOverlay = showDebugOverlay,
                            onToggleDebugOverlay = { showDebugOverlay = it },
                            onChange = vm::updateSettings,
                            onBack = ::closeSettings,
                        )
                    }
                }
            }

            editingAlarm?.let { draft ->
                AlarmEditorSheet(
                    initial = draft,
                    weekStart = settings.alarms.weekStart,
                    backdrop = contentBackdrop,
                    onDismiss = { editingAlarm = null },
                    onSave = { saved ->
                        vm.saveAlarm(saved, onSaved = {
                            confirmAlarm(it)
                            editingAlarm = null
                        }, onInvalid = { editingAlarm = it })
                    },
                    onDelete = if (draft.id == 0L) null else ({ id ->
                        vm.deleteAlarm(id)
                        editingAlarm = null
                    }),
                )
            }

            if (showAddCity) {
                AddCitySheet(
                    existing = cities,
                    nowUtcMillis = System.currentTimeMillis(),
                    onAdd = { city: WorldCity -> vm.addCity(city) },
                    onDismiss = { showAddCity = false },
                )
            }

            if (showNewTimer) {
                NewTimerSheet(
                    presets = settings.timers.presets,
                    backdrop = contentBackdrop,
                    onStart = { duration, label ->
                        vm.startTimerWithDuration(duration, label)
                        showNewTimer = false
                    },
                    onDismiss = { showNewTimer = false },
                )
            }
        }
    }
}

@Composable
private fun LClockOnboarding(onComplete: () -> Unit) {
    val backdrop = rememberLayerBackdrop()
    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            GlassAmbientBackground(animate = true)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = LClockSpacing.xl, vertical = LClockSpacing.xxl),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LiquidCard(backdrop = backdrop, modifier = Modifier.size(84.dp)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = LClockIcons.ClockFill,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Text("Liquid Glass Clock", style = LClockTypography.DisplayLarge, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "Reliable alarms with Direct Boot recovery, concurrent timers, and tactile Liquid Glass.",
                    style = LClockTypography.Body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LiquidButton(
                    onClick = onComplete,
                    backdrop = backdrop,
                    variant = LiquidButtonVariant.PRIMARY_TINTED,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Get started", style = LClockTypography.BodyStrong)
                }
                TextButton(onClick = onComplete) {
                    Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
