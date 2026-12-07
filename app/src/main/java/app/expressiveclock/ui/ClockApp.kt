package app.expressiveclock.ui

import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.distinctUntilChanged


import android.Manifest
import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import app.expressiveclock.BuildConfig
import app.expressiveclock.ui.screens.SelectionToolbar
import app.expressiveclock.ui.screens.GlassPrototypeScreen
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.expressiveclock.alarm.Notifications
import app.expressiveclock.core.Alarm
import app.expressiveclock.core.WorldCity
import app.expressiveclock.data.DefaultStartupPage
import app.expressiveclock.data.order
import app.expressiveclock.ui.screens.AlarmsScreen
import app.expressiveclock.ui.screens.OnboardingScreen
import app.expressiveclock.ui.screens.StopwatchScreen
import app.expressiveclock.ui.screens.SettingsScreen
import app.expressiveclock.ui.screens.TimersScreen
import app.expressiveclock.ui.sheets.AlarmEditSheet
import app.expressiveclock.ui.sheets.NewAlarmPickerSheet
import app.expressiveclock.ui.sheets.AddCitySheet
import app.expressiveclock.ui.theme.ClockTheme
import androidx.compose.runtime.CompositionLocalProvider
import app.expressiveclock.ui.responsive.LocalAppWindowSizeInfo
import app.expressiveclock.ui.responsive.rememberAppWindowSizeInfo
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.expressiveclock.design.motion.LocalMotionLevel
import app.expressiveclock.design.motion.MotionLevel
import app.expressiveclock.design.motion.SystemMotionScale
import app.expressiveclock.design.motion.resolveMotionEnvironment
import app.expressiveclock.design.components.GlassBackgroundField
import app.expressiveclock.design.components.GlassDock
import app.expressiveclock.design.components.GlassDockEntry
import app.expressiveclock.design.components.LocalGlassTier
import app.expressiveclock.design.glass.LocalGlassStyle
import app.expressiveclock.design.glass.rememberGlassTier
import app.expressiveclock.widget.ClockWidgetProvider
import app.expressiveclock.widget.DigitalClockWidgetProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/** Breathing room between the dock and the navigation bar. */
private val DOCK_CLEARANCE = 20.dp

/**
 * How much of the bottom of every screen the floating dock is standing on.
 *
 * Derived from [DOCK_HEIGHT] rather than restated as a number. It was written out as a literal 96
 * once ("64 of pill, 20 under it, 12 above the last row"), and the moment the pill grew to 72 the
 * comment was still true and the constant was silently 8 dp short, which shows up as the last row
 * of every list tucked a little too far under the dock. There is nothing to notice and nothing to
 * fail; it just quietly looks wrong.
 */
private val DOCK_RESERVE = DOCK_HEIGHT + DOCK_CLEARANCE + 12.dp

internal val LocalAlarmCards24Hour = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * Pager order matches the four [GlassDock] slots: Clock, Alarms, Timer, Stopwatch.
 * The clock destination is the existing world-clock page (its local dial/digital readout plus
 * the saved-city section); its persisted key is unchanged, so startup intents and DataStore
 * startup-page values keep working.
 */
enum class Tab(val label: String, val icon: ImageVector, val key: String) {
    WORLD("Clock", Icons.Outlined.Public, "world"),
    ALARMS("Alarms", Icons.Outlined.Alarm, Notifications.TAB_ALARMS),
    TIMERS("Timers", Icons.Outlined.HourglassEmpty, Notifications.TAB_TIMERS),
    STOPWATCH("Stopwatch", Icons.Outlined.Timer, Notifications.TAB_STOPWATCH),
}

/** Dock tab order matches [Tab.entries]: Clock, Alarms, Timers, Stopwatch. */
internal val DockDestinationTabs: List<Tab> = Tab.entries
private val DockDestinationEntries = DockDestinationTabs.map { GlassDockEntry(it.icon, it.label) }

internal fun dockTabForPage(page: Int): Tab =
    Tab.entries[page.coerceIn(0, Tab.entries.lastIndex)]

internal fun dockIndexForTab(tab: Tab): Int =
    DockDestinationTabs.indexOf(tab).coerceAtLeast(0)

internal fun wideClockWorldSelected(page: Int): Boolean =
    page == Tab.WORLD.ordinal

internal fun wideClockProgressForPage(page: Float): Float =
    (1f - page).coerceIn(0f, 1f)

internal fun wideClockTranslationFraction(page: Float): Float =
    (page - Tab.ALARMS.ordinal.toFloat()).coerceAtLeast(0f)

internal fun wideClockOverlayAlpha(page: Float): Float =
    if (page >= Tab.TIMERS.ordinal.toFloat()) 0f else 1f

/**
 * The motion level provided to every glass subtree at the composition root.
 *
 * [SystemMotionScale.read] is a cheap Settings lookup: it is read once at first composition and
 * again whenever the owner returns to STARTED, so developer options changing the animator scale
 * while the app is backgrounded take effect on resume. It is deliberately NOT read on every
 * recomposition. The pure [resolveMotionEnvironment] seam converts the scale + optional user
 * override from settings to the effective [MotionLevel].
 */
@Composable
private fun rememberEffectiveMotionLevel(userOverride: MotionLevel?): MotionLevel {
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow
        .collectAsStateWithLifecycle()
    var systemScale by remember { mutableFloatStateOf(SystemMotionScale.read(context)) }
    LaunchedEffect(lifecycleState) {
        if (lifecycleState.isAtLeast(Lifecycle.State.STARTED)) {
            systemScale = SystemMotionScale.read(context)
        }
    }
    return resolveMotionEnvironment(systemScale, userOverride).level
}

/**
 * The app shell.
 *
 * Navigation is [ClockDock], a floating pill with a detached add button and no navigation bar, so
 * the alarm grid and the world-clock list run full-bleed to the bottom edge. That component owes
 * the accessibility contract a `ShortNavigationBar` would have supplied for free; see its own
 * documentation for what it pays and why.
 *
 * Settings are always available from the top-right gear, regardless of which page is visible.
 */
@Composable
fun ClockApp(
    startTab: String? = null,
    startRequestId: Long = 0L,
    vm: ClockViewModel = viewModel(),
    showGlassPrototype: Boolean = false,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val motionLevel = rememberEffectiveMotionLevel(settings.theme.motionLevelOverride.toMotionLevelOrNull())
    val glassStyle = settings.theme.glassPreset.toGlassStyle()
    val glassTier = rememberGlassTier(settings.theme.glassTierOverride.toGlassTierOrNull())

    // Debug-only glass prototype entry. The extra can be supplied without touching MainActivity:
    // adb shell am start -n app.expressiveclock.debug/.MainActivity --ez showGlassPrototype true
    // Release builds never evaluate this branch, and default callers keep the original UI.
    val activity = androidx.activity.compose.LocalActivity.current
    var glassPrototypeOpen by rememberSaveable {
        mutableStateOf(
            showGlassPrototype ||
                (BuildConfig.DEBUG &&
                    activity?.intent?.getBooleanExtra("showGlassPrototype", false) == true)
        )
    }
    if (BuildConfig.DEBUG && glassPrototypeOpen) {
        ClockTheme(settings.theme) {
            // The prototype path must receive the same resolved level/style as the main UI.
            CompositionLocalProvider(
                LocalMotionLevel provides motionLevel,
                LocalGlassStyle provides glassStyle,
                LocalGlassTier provides glassTier,
            ) {
                GlassPrototypeScreen(onExit = { glassPrototypeOpen = false })
            }
        }
        return
    }

    val appContext = LocalContext.current.applicationContext
    val isSettingsLoaded by vm.isSettingsLoaded.collectAsStateWithLifecycle()
    var previousTheme by remember { mutableStateOf<app.expressiveclock.data.ThemeSettings?>(null) }
    LaunchedEffect(isSettingsLoaded, settings.theme) {
        if (!isSettingsLoaded) return@LaunchedEffect
        val prev = previousTheme
        previousTheme = settings.theme
        if (prev != null && (
                prev.darkMode != settings.theme.darkMode ||
                    prev.amoledBlack != settings.theme.amoledBlack ||
                    prev.dynamicColor != settings.theme.dynamicColor ||
                    prev.palette != settings.theme.palette
                )
        ) {
            ClockWidgetProvider.refreshAll(appContext)
            DigitalClockWidgetProvider.refreshAll(appContext)
        }
    }
    val cities by vm.cities.collectAsStateWithLifecycle()
    val windowSizeInfo = rememberAppWindowSizeInfo()

    val worldGrid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val worldCollapse = rememberSaveable { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var worldStyleInitialized by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isSettingsLoaded) {
        if (isSettingsLoaded && !worldStyleInitialized) {
            worldCollapse.floatValue = if (settings.world.defaultStyle == app.expressiveclock.data.WorldClockStyle.DIGITAL) 1f else 0f
            worldStyleInitialized = true
        }
    }
    val worldPresentation = remember(worldGrid) { app.expressiveclock.ui.screens.WorldClockPresentation(worldGrid, worldCollapse) }
    val analogueMotion = rememberSaveable(stateSaver = app.expressiveclock.ui.screens.ClockHandMotionSaver) {
        mutableStateOf(app.expressiveclock.ui.screens.ClockHandMotion(java.time.ZoneId.systemDefault()))
    }
    ClockTheme(settings.theme) {
        CompositionLocalProvider(
            LocalMotionLevel provides motionLevel,
            LocalGlassStyle provides glassStyle,
            LocalGlassTier provides glassTier,
            LocalAppWindowSizeInfo provides windowSizeInfo,
            app.expressiveclock.ui.screens.LocalWorldClockPresentation provides worldPresentation,
            app.expressiveclock.ui.screens.LocalClockHandMotion provides analogueMotion,
        ) {
            val defaultTab = when (settings.defaultStartupPage) {
                DefaultStartupPage.ALARMS -> Tab.ALARMS
                DefaultStartupPage.WORLD -> Tab.WORLD
                DefaultStartupPage.TIMER -> Tab.TIMERS
                DefaultStartupPage.STOPWATCH -> Tab.STOPWATCH
            }

        var tab by rememberSaveable { mutableStateOf<Tab?>(null) }
        var handledStartRequest by rememberSaveable { mutableStateOf<Long?>(null) }

        // Hydrate startup tab once settings load from DataStore on cold start
        LaunchedEffect(isSettingsLoaded, startTab, startRequestId) {
            val navigation = resolveStartupNavigation(tab, startTab, startRequestId, handledStartRequest,
                isSettingsLoaded, defaultTab)
            tab = navigation.tab
            handledStartRequest = navigation.handledRequestId
        }

        val activeTab = tab ?: startTab?.let { k -> Tab.entries.firstOrNull { it.key == k } } ?: defaultTab
        LaunchedEffect(activeTab) {
            if (activeTab != Tab.WORLD) {
                worldPresentation.deletionSelection.value = emptySet()
                worldPresentation.deletionConfirmation.value = false
            }
        }

        var editing by remember { mutableStateOf<Alarm?>(null) }
        var alarmEditorCancelling by remember { mutableStateOf(false) }
        var alarmEditorRequest by remember { mutableIntStateOf(0) }
        var showNewAlarmPicker by remember { mutableStateOf(false) }
        var showAddCitySheet by rememberSaveable { mutableStateOf(false) }
        var selectedWorldCityId by rememberSaveable { mutableStateOf<String?>(null) }
        var alarmSelectionCount by remember { mutableIntStateOf(0) }
        var clearSelectionSignal by remember { mutableIntStateOf(0) }
        var deleteClickSignal by remember { mutableIntStateOf(0) }
        var showSettings by rememberSaveable { mutableStateOf(false) }
        val settingsProgress = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val wideClockPages = app.expressiveclock.ui.screens.useWideClockPages(
            windowSizeInfo.screenWidthDp.value, windowSizeInfo.screenHeightDp.value,
            androidx.compose.ui.platform.LocalDensity.current.fontScale)

        fun openSettings() {
            showSettings = true
            scope.launch {
                settingsProgress.snapTo(0f)
                settingsProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                )
            }
        }

        fun closeSettings() {
            scope.launch {
                settingsProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                )
                showSettings = false
            }
        }

        PredictiveBackHandler(enabled = showSettings) { backEvents ->
            try {
                backEvents.collect { event ->
                    settingsProgress.snapTo(1f - event.progress)
                }
                settingsProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                )
                showSettings = false
            } catch (_: CancellationException) {
                settingsProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                )
            }
        }
        val alarmConfirmations = remember(scope) { AlarmConfirmationPresenter(scope) }
        val snackbar = alarmConfirmations.hostState
        fun confirmAlarm(saved: Alarm) {
            if (!saved.enabled) return
            val now = java.time.ZonedDateTime.now()
            saved.nextFire(now)?.let { next ->
                alarmConfirmations.show("Alarm in ${app.expressiveclock.core.alarmConfirmationUntil(now, next)}")
            }
        }
        fun saveWithConfirmation(draft: Alarm, onAccepted: () -> Unit) {
            vm.saveAlarm(draft, onSaved = { saved -> confirmAlarm(saved); onAccepted() },
                onInvalid = { editing = it; showNewAlarmPicker = false; alarmEditorRequest++ })
        }

        // Asked once, on first composition. Denying it costs the notifications and nothing else.
        // The alarm still rings, because the ringer is a foreground service and audio, not a post.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
            LaunchedEffect(Unit) { ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }

        val showOnboarding = !settings.hasCompletedInitialSetup
        var isPostOnboardingStaggerToken by rememberSaveable { mutableIntStateOf(0) }

        val onboardingTransition = updateTransition(targetState = showOnboarding, label = "onboardingTransition")

        onboardingTransition.AnimatedContent(
            transitionSpec = {
                if (!targetState) {
                    slideInHorizontally(
                        animationSpec = spring(stiffness = 380f, dampingRatio = 0.82f),
                        initialOffsetX = { width -> width },
                    ) + fadeIn(tween(220)) togetherWith
                        slideOutHorizontally(
                            animationSpec = spring(stiffness = 380f, dampingRatio = 0.82f),
                            targetOffsetX = { width -> -width },
                        ) + fadeOut(tween(200))
                } else {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { isSetup ->
            if (isSetup) {
                OnboardingScreen(
                    onComplete = {
                        isPostOnboardingStaggerToken = 1
                        vm.updateSettings { it.copy(hasCompletedInitialSetup = true) }
                    },
                )
            } else {
                // One backdrop for the whole shell. The layerBackdrop is applied ONLY to a
                // background-only sibling (D18): every glass surface — including GlassDock —
                // samples it from outside, so nothing captures itself and no glass is placed
                // behind the clock digits in the pager content.
                val backdrop = rememberLayerBackdrop()
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(backdrop),
                    ) {
                        GlassBackgroundField(
                            modifier = Modifier.fillMaxSize(),
                            animate = !showSettings,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = settingsProgress.value
                                translationX = -size.width * 0.12f * p
                                alpha = 1f - 0.06f * p
                            },
                    ) {
                Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = DOCK_RESERVE)) { AlarmConfirmation(it) } },
            topBar = {
                if ((activeTab == Tab.ALARMS && alarmSelectionCount > 0) ||
                    (activeTab == Tab.WORLD && worldPresentation.deletionSelection.value.isNotEmpty())) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .height(52.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        SelectionToolbar(
                            selectedCount = if (activeTab == Tab.WORLD) worldPresentation.deletionSelection.value.size else alarmSelectionCount,
                            onClearSelection = {
                                if (activeTab == Tab.WORLD) worldPresentation.deletionSelection.value = emptySet()
                                else clearSelectionSignal++
                            },
                            onDeleteClick = {
                                if (activeTab == Tab.WORLD) worldPresentation.deletionConfirmation.value = true
                                else deleteClickSignal++
                            },
                            deleteDescription = if (activeTab == Tab.WORLD) "Delete selected locations" else "Delete selected alarms",
                        )
                    }
                } else {
                    TopAppBar(
                        title = {},
                        actions = {
                            IconButton(onClick = ::openSettings) {
                                Icon(
                                    Icons.Outlined.Settings,
                                    contentDescription = "Settings",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                        ),
                    )
                }
            },
        ) { padding ->
            // Keep the bars' insets but let each screen own its horizontal margin, so a grid
            // and a full-bleed dial can differ without fighting the Scaffold.
            //
            // The dock floats over the content rather than displacing it, so the space it occupies
            // has to be reserved here by hand; otherwise the last alarm tile sits under the pill.
            val ld = LocalLayoutDirection.current
            val underDock = padding.calculateBottomPadding() + DOCK_RESERVE
            val body = PaddingValues(
                start = padding.calculateStartPadding(ld) + 16.dp,
                end = padding.calculateEndPadding(ld) + 16.dp,
                top = padding.calculateTopPadding(),
                bottom = underDock,
            )
            val edgeToEdge = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = underDock,
            )

          Box(Modifier.fillMaxSize()) {
            val pagerState = rememberPagerState(initialPage = activeTab.ordinal, pageCount = { Tab.entries.size })
            var pagerNavigationTarget by remember { mutableStateOf<Int?>(null) }
            var pagerNavigationRequest by remember { mutableIntStateOf(0) }
            LaunchedEffect(activeTab, pagerNavigationRequest) {
                val destination = activeTab.ordinal
                pagerNavigationTarget = destination
                // A return tap can target settledPage while the pager is still between pages.
                // Cancel/retarget immediately instead of leaving that interrupted scroll unfinished.
                val request = pagerNavigationRequest
                try {
                    if (pagerState.currentPage != destination || pagerState.currentPageOffsetFraction != 0f) {
                        pagerState.animateScrollToPage(destination,
                            animationSpec = spring(stiffness = 380f, dampingRatio = .86f))
                    }
                } finally {
                    // A user drag can cancel the animation. Release that request,
                    // without clearing a newer bottom-bar tap that replaced it.
                    if (request == pagerNavigationRequest) pagerNavigationTarget = null
                }
            }

            LaunchedEffect(pagerState) {
                snapshotFlow { Triple(pagerState.settledPage, pagerNavigationTarget, pagerState.isScrollInProgress) }
                    .distinctUntilChanged().drop(1).collect { (page, requested, scrolling) ->
                        // Intermediate programmatic settlements must not overwrite a newer tap.
                        if (requested == null && !scrolling) tab = Tab.entries[page]
                    }
            }
            // The same retained pager serves compact and wide layouts. Each wide clock
            // destination keeps its two-pane composition instead of showing the phone screen.
            val pageContent: @Composable (Tab) -> Unit = { current ->
                when (if (current == Tab.WORLD) Tab.ALARMS else current) {
                    Tab.ALARMS -> {
                        val alarms by vm.alarms.collectAsStateWithLifecycle()
                        val alarmCards: @Composable (Modifier, Boolean, PaddingValues) -> Unit = { layout, single, insets ->
                            CompositionLocalProvider(LocalAlarmCards24Hour provides settings.alarms.cards24Hour) {
                                AlarmsScreen(alarms = alarms, weekStart = settings.alarms.weekStart,
                                    staggerEntranceToken = isPostOnboardingStaggerToken,
                                    onStaggerConsumed = { isPostOnboardingStaggerToken = 0 },
                                    onToggle = { vm.toggleAlarm(it, ::confirmAlarm, onInvalid = { rejected -> editing = rejected; alarmEditorRequest++ }) },
                                    onEdit = { alarmEditorCancelling = false; editing = it },
                                    onAddAlarm = { showNewAlarmPicker = true },
                                    onDeleteAlarms = { vm.deleteAlarms(it) },
                                    onSelectionCountChange = { alarmSelectionCount = it },
                                    clearSelectionSignal = clearSelectionSignal, deleteClickSignal = deleteClickSignal,
                                    editingAlarm = editing.takeUnless { alarmEditorCancelling }, widePane = single,
                                    contentPadding = insets, modifier = layout)
                            }
                        }
                        if (wideClockPages) {
                            app.expressiveclock.ui.screens.WideClockPages(
                                worldSelected = current == Tab.WORLD,
                                panesOnly = true,
                                cities = cities, selectedCityId = selectedWorldCityId,
                                onSelectCity = { selectedWorldCityId = it.id },
                                onShowLocalTime = { selectedWorldCityId = null },
                                // Give the existing progressive edge blur room to taper the scrolling
                                // cards before the pane boundary; keep the editor outside that layer.
                                alarmContent = { alarmCards(it, true, PaddingValues(top = 8.dp, bottom = 64.dp)) },
                                showAlarmEditor = false,
                                alarmEditor = {},
                                modifier = Modifier.padding(body))
                        } else {
                            val phoneTab = current
                            androidx.compose.runtime.key(phoneTab) {
                                if (phoneTab == Tab.WORLD) app.expressiveclock.ui.screens.WorldClockPanel(
                                    flatPortrait = true, cities = cities, selectedCityId = selectedWorldCityId,
                                    onSelectCity = { selectedWorldCityId = it.id },
                                    onShowLocalTime = { selectedWorldCityId = null }, modifier = Modifier.padding(body))
                                else alarmCards(Modifier, false, PaddingValues(start = 16.dp, end = 16.dp,
                                    top = padding.calculateTopPadding(), bottom = underDock))
                            }
                        }
                    }
                    Tab.WORLD -> Unit // Routed to the clock content branch above.

                    Tab.TIMERS -> {
                        val timer by vm.timer.collectAsStateWithLifecycle()
                        // Only tick while a timer exists; the setting screen has nothing moving.
                        val now by rememberElapsedTicker(active = timer != null)
                        TimersScreen(
                            timer = timer,
                            draft = vm.draftDuration,
                            nowElapsedMillis = now,
                            presets = settings.timers.presets,
                            onDigit = vm::pressDigit,
                            onBackspace = vm::backspace,
                            onResetDraft = vm::resetTimerDraft,
                            onPreset = vm::setTimerPreset,
                            onEditPreset = { index, seconds ->
                                vm.updateSettings { current ->
                                    current.copy(timers = current.timers.copy(
                                        presets = current.timers.presets.mapIndexed { presetIndex, value ->
                                            if (presetIndex == index) seconds else value
                                        },
                                    ))
                                }
                            },
                            onStart = { vm.startTimer() },
                            onPauseResume = { vm.pauseOrResumeTimer() },
                            onAddTen = { vm.addTenSeconds() },
                            onCancel = { vm.cancelTimer() },
                            contentPadding = edgeToEdge,
                        )
                    }

                    Tab.STOPWATCH -> {
                        val sw by vm.stopwatch.collectAsStateWithLifecycle()
                        val now by rememberElapsedTicker(active = sw.running)
                        StopwatchScreen(
                            stopwatch = sw,
                            nowElapsedMillis = now,
                            onToggle = { vm.toggleStopwatch() },
                            onLap = { vm.lap() },
                            onReset = { vm.resetStopwatch() },
                            contentPadding = edgeToEdge,
                        )
                    }
                }
            }

            val pageGesturesEnabled = !showSettings && !showAddCitySheet && !showNewAlarmPicker && editing == null &&
                alarmSelectionCount == 0 && worldPresentation.deletionSelection.value.isEmpty()
            // The shared clock is a sibling of the pager. Route unconsumed horizontal
            // drags through the same state so its new tap target cannot block page swipes.
            Box(Modifier.fillMaxSize().scrollable(pagerState, Orientation.Horizontal,
                enabled = pageGesturesEnabled, reverseDirection = ld == androidx.compose.ui.unit.LayoutDirection.Ltr,
                flingBehavior = PagerDefaults.flingBehavior(pagerState,
                    snapAnimationSpec = spring(stiffness = 380f, dampingRatio = .86f)))) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = Tab.entries.size - 1,
                key = { Tab.entries[it].key },
                userScrollEnabled = pageGesturesEnabled,
                flingBehavior = PagerDefaults.flingBehavior(pagerState,
                    snapAnimationSpec = spring(stiffness = 380f, dampingRatio = .86f)),
                modifier = Modifier.fillMaxSize(),
            ) { pageContent(Tab.entries[it]) }

            if (wideClockPages) {
                // A single clock stays mounted across Clock (page 0) and Alarms (page 1). Its host
                // slides off left with Alarms only when navigating onwards to Timer (page 2).
                app.expressiveclock.ui.screens.WideClockPages(
                    worldSelected = wideClockWorldSelected(pagerState.currentPage),
                    clockOnly = true,
                    clockProgress = {
                        wideClockProgressForPage(pagerState.currentPage + pagerState.currentPageOffsetFraction)
                    },
                    cities = cities, selectedCityId = selectedWorldCityId,
                    onSelectCity = { selectedWorldCityId = it.id },
                    onShowLocalTime = { selectedWorldCityId = null },
                    alarmContent = {}, showAlarmEditor = false, alarmEditor = {},
                    modifier = Modifier.graphicsLayer {
                        val page = pagerState.currentPage + pagerState.currentPageOffsetFraction
                        translationX = -wideClockTranslationFraction(page) * size.width
                        alpha = wideClockOverlayAlpha(page)
                    }.then(if (pagerState.currentPage >= Tab.TIMERS.ordinal) Modifier.clearAndSetSemantics {} else Modifier).padding(body),
                )
            }

            }

            val dockTab = if (pagerNavigationTarget == null)
                dockTabForPage(pagerState.currentPage) else activeTab
            GlassDock(
                backdrop = backdrop,
                destinations = DockDestinationEntries,
                selectedIndex = dockIndexForTab(dockTab),
                pagePosition = {
                    pagerState.currentPage + pagerState.currentPageOffsetFraction
                },
                onSelect = { index ->
                    val destination = DockDestinationTabs[index]
                    pagerNavigationTarget = destination.ordinal
                    pagerNavigationRequest++
                    tab = destination
                },
                // Timer and Stopwatch retain their existing in-content actions.
                showAdd = dockTab == Tab.ALARMS || dockTab == Tab.WORLD,
                addLabel = if (dockTab == Tab.WORLD) "Add Location" else "Add alarm",
                onAdd = { if (dockTab == Tab.WORLD) showAddCitySheet = true else showNewAlarmPicker = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = DOCK_CLEARANCE),
            )
          }
            }
            }

            if (showSettings) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = settingsProgress.value
                            translationX = size.width * (1f - p)
                            alpha = 0.92f + 0.08f * p
                        },
                ) {
                    SettingsScreen(
                        settings = settings,
                        onChange = vm::updateSettings,
                        onBack = ::closeSettings,
                        onReopenOnboarding = {
                            closeSettings()
                            vm.updateSettings { it.copy(hasCompletedInitialSetup = false) }
                        },
                    )
                }
            }
        }
    }
}

        // New and existing alarms share the same modal editor on every layout.
        editing?.let { draft ->
            androidx.compose.runtime.key(draft.id, alarmEditorRequest) {
                AlarmEditSheet(
                    initial = draft,
                    weekStart = settings.alarms.weekStart,
                    onCancelStarted = { alarmEditorCancelling = true },
                    onDismiss = { editing = null; alarmEditorCancelling = false },
                    onSave = { saveWithConfirmation(it) { editing = null } },
                    onDelete = if (draft.id == 0L) null else ({ id -> vm.deleteAlarm(id) }),
                )
            }
        }

        if (showNewAlarmPicker) {
            NewAlarmPickerSheet(
                initial = vm.blankAlarm(),
                weekStart = settings.alarms.weekStart,
                onDismiss = { showNewAlarmPicker = false },
                onSave = { alarm -> saveWithConfirmation(alarm) { showNewAlarmPicker = false } },
            )
        }

        if (showAddCitySheet) {
            AddCitySheet(
                existing = cities,
                nowUtcMillis = System.currentTimeMillis(),
                onAdd = { city: WorldCity ->
                    vm.addCity(city)
                    selectedWorldCityId = city.id
                },
                onDismiss = { showAddCitySheet = false },
            )
        }
        }
    }
}
