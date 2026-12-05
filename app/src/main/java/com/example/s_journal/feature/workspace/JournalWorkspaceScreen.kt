package com.example.s_journal.feature.workspace

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.example.s_journal.R
import com.example.s_journal.core.designsystem.component.OneUiBottomDialog
import com.example.s_journal.core.designsystem.component.OneUiSettingsActionRow
import com.example.s_journal.core.designsystem.component.OneUiSettingsDivider
import com.example.s_journal.core.designsystem.icon.OneUiIcon
import com.example.s_journal.core.designsystem.icon.OneUiIcons
import com.example.s_journal.core.designsystem.theme.AnimationTokens
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import com.example.s_journal.core.ink.view.SpenCanvasComposable
import com.example.s_journal.core.ink.view.SpenCanvasView
import com.example.s_journal.feature.workspace.components.FloatingSpenPill
import com.example.s_journal.feature.workspace.components.OneUiExpandedSidebarCapsule
import com.example.s_journal.feature.workspace.components.OneUiSlimRailCapsule
import com.example.s_journal.feature.workspace.components.PenStudioPopover
import com.example.s_journal.feature.workspace.components.TopRightCanvasCapsule
import com.example.s_journal.system.biometric.BiometricAuthHelper
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun JournalWorkspaceScreen(
    modifier: Modifier = Modifier,
    viewModel: WorkspaceViewModel = hiltViewModel(),
    trashContent: @Composable (isExpandedLandscape: Boolean, onToggleSidebar: () -> Unit, hazeState: HazeState) -> Unit = { _, _, _ -> },
    settingsOverlay: @Composable (isTablet: Boolean, onDismiss: () -> Unit, hazeState: HazeState) -> Unit = { _, _, _ -> },
    manageJournalsDialog: @Composable (onDismiss: () -> Unit) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultJournalName = stringResource(R.string.default_journal_name)

    LaunchedEffect(defaultJournalName) {
        viewModel.initializeDefaultJournal(defaultJournalName)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.flushPendingSave()
        viewModel.relockProtectedEntries()
    }

    val windowAdaptiveInfo = currentWindowAdaptiveInfo()
    val isExpandedLandscape = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND
    )
    val isTabletWidth = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND
    )

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography
    val hazeState = rememberHazeState()

    val lockPromptTitle = stringResource(R.string.biometric_lock_title)
    val unlockPromptTitle = stringResource(R.string.biometric_unlock_title)
    val removeLockPromptTitle = stringResource(R.string.biometric_remove_lock_title)
    val promptSubtitle = stringResource(R.string.biometric_prompt_subtitle)
    val biometricUnavailableMsg = stringResource(R.string.biometric_unavailable_message)

    var showPenStudio by remember { mutableStateOf(false) }
    var isActivelyDrawing by remember { mutableStateOf(false) }
    var showSettingsOverlay by remember { mutableStateOf(false) }
    var showManageJournals by remember { mutableStateOf(false) }
    var showLockOptionsDialog by remember { mutableStateOf(false) }
    var portraitDrawerOpen by remember { mutableStateOf(false) }
    var canvasViewInstance by remember { mutableStateOf<SpenCanvasView?>(null) }

    val locale = Locale.getDefault()
    val watermarkFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", locale)
    }

    val promptUnlock = {
        if (!BiometricAuthHelper.canAuthenticate(context)) {
            Toast.makeText(context, biometricUnavailableMsg, Toast.LENGTH_SHORT).show()
        } else {
            BiometricAuthHelper.authenticate(
                context = context,
                title = unlockPromptTitle,
                subtitle = promptSubtitle,
                onSuccess = viewModel::unlockCurrentEntry,
                onError = { err ->
                    if (err != null) Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    BackHandler(
        enabled = uiState.isFullscreen ||
            portraitDrawerOpen ||
            showSettingsOverlay ||
            showPenStudio ||
            showLockOptionsDialog
    ) {
        when {
            showLockOptionsDialog -> showLockOptionsDialog = false
            showSettingsOverlay -> showSettingsOverlay = false
            showPenStudio -> showPenStudio = false
            portraitDrawerOpen -> portraitDrawerOpen = false
            uiState.isFullscreen -> viewModel.setFullscreen(false)
        }
    }

    val chromeAlpha by animateFloatAsState(
        targetValue = if (isActivelyDrawing && !showPenStudio) 0.20f else 1f,
        animationSpec = AnimationTokens.VisibilitySpring,
        label = "CanvasChromeFade"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.windowBackground)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Adaptive Navigation (Hidden completely in immersive Fullscreen)
            if (!uiState.isFullscreen) {
                if (isExpandedLandscape) {
                    AnimatedContent(
                        targetState = uiState.preferences.isSidebarExpanded,
                        transitionSpec = {
                            fadeIn(AnimationTokens.visibilitySpring()) togetherWith
                                fadeOut(AnimationTokens.visibilitySpring())
                        },
                        label = "LandscapeSidebarCollapse"
                    ) { expanded ->
                        if (expanded) {
                            OneUiExpandedSidebarCapsule(
                                today = uiState.today,
                                currentMonth = uiState.currentMonth,
                                selectedDate = uiState.selectedDate,
                                selectedDateHasEntry = uiState.datesWithEntries.contains(uiState.selectedDate),
                                datesWithEntries = uiState.datesWithEntries,
                                firstDayOfWeekPref = uiState.preferences.firstDayOfWeek,
                                journals = uiState.journals,
                                activeJournalId = uiState.activeJournalId,
                                isTrashSelected = uiState.isTrashSelected,
                                trashCount = uiState.trashCount,
                                onToggleDrawer = viewModel::toggleSidebarExpanded,
                                onOpenSettings = { showSettingsOverlay = true },
                                onDateSelected = viewModel::selectDate,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onSelectTrash = viewModel::selectTrash,
                                onSelectJournal = viewModel::selectJournal,
                                onManageJournalsClick = { showManageJournals = true },
                                hazeState = null
                            )
                        } else {
                            OneUiSlimRailCapsule(
                                today = uiState.today,
                                selectedDate = uiState.selectedDate,
                                datesWithEntries = uiState.datesWithEntries,
                                journals = uiState.journals,
                                activeJournalId = uiState.activeJournalId,
                                isTrashSelected = uiState.isTrashSelected,
                                onToggleDrawer = viewModel::toggleSidebarExpanded,
                                onDateSelected = viewModel::selectDate,
                                onSelectTrash = viewModel::selectTrash,
                                onSelectJournal = viewModel::selectJournal,
                                hazeState = null
                            )
                        }
                    }
                } else {
                    // Portrait / Split-Screen: Compact Slim Rail fixed on the left
                    OneUiSlimRailCapsule(
                        today = uiState.today,
                        selectedDate = uiState.selectedDate,
                        datesWithEntries = uiState.datesWithEntries,
                        journals = uiState.journals,
                        activeJournalId = uiState.activeJournalId,
                        isTrashSelected = uiState.isTrashSelected,
                        onToggleDrawer = { portraitDrawerOpen = true },
                        onDateSelected = viewModel::selectDate,
                        onSelectTrash = viewModel::selectTrash,
                        onSelectJournal = viewModel::selectJournal,
                        hazeState = null
                    )
                }
            }

            // Right Content Surface (Either Trash Grid or 90Hz S Pen Paper Canvas)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                if (uiState.isTrashSelected) {
                    trashContent(
                        isExpandedLandscape,
                        {
                            if (isExpandedLandscape) viewModel.toggleSidebarExpanded()
                            else portraitDrawerOpen = true
                        },
                        hazeState
                    )
                } else {
                    // 1. Haze backdrop source enclosing paper + strokes (or biometric lock curtain)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState)
                            .background(colors.canvasPaper)
                    ) {
                        if (uiState.isContentHiddenByLock) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(colors.settingsCardGroupBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OneUiIcon(
                                            iconRes = OneUiIcons.Lock,
                                            contentDescription = null,
                                            tint = colors.accentSummaryText,
                                            size = 30.dp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = stringResource(R.string.locked_entry_title),
                                        style = typography.collapsedBarTitle,
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.locked_entry_subtitle),
                                        style = typography.listItemSummary,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(22.dp))
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 44.dp)
                                            .clip(CircleShape)
                                            .background(colors.accentPrimary)
                                            .clickable(
                                                role = Role.Button,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    promptUnlock()
                                                }
                                            )
                                            .padding(horizontal = 24.dp, vertical = 11.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.locked_entry_unlock_button),
                                            style = typography.pillButtonLabel,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        } else {
                            SpenCanvasComposable(
                                strokes = uiState.strokes,
                                externalLoadVersion = uiState.externalLoadVersion,
                                currentTool = uiState.currentTool,
                                currentColor = uiState.currentColor,
                                currentStrokeWidth = uiState.currentStrokeWidth,
                                isDarkCanvas = colors.isDark,
                                pageTemplate = uiState.pageTemplate,
                                strictPalmRejection = uiState.preferences.spenOnlyMode,
                                adaptDarkInk = uiState.preferences.adaptDarkInk,
                                isReadOnly = uiState.isReadOnly,
                                onStrokesChanged = viewModel::onStrokesChanged,
                                onActiveDrawingChanged = { drawing ->
                                    isActivelyDrawing = drawing
                                    if (drawing && showPenStudio) showPenStudio = false
                                },
                                canvasViewRef = { canvasViewInstance = it },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Whisper-subtle empty page date header
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !uiState.hasStrokes && !isActivelyDrawing,
                                enter = fadeIn(AnimationTokens.visibilitySpring()),
                                exit = fadeOut(AnimationTokens.visibilitySpring()),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .padding(top = 24.dp, start = 116.dp, end = 116.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = uiState.selectedDate.format(watermarkFormatter).replaceFirstChar {
                                            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
                                        },
                                        style = typography.calendarMonthTitle,
                                        color = colors.textSecondary.copy(alpha = 0.65f),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.canvas_watermark_hint),
                                        style = typography.listItemSummary,
                                        color = colors.textDisabled,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // 2. Top-Right Floating Glass Action Capsule (Biometric Lock + Reading Mode + Fullscreen)
                    TopRightCanvasCapsule(
                        isLocked = uiState.isCurrentEntryLocked,
                        isReadOnly = uiState.isReadOnly,
                        isFullscreen = uiState.isFullscreen,
                        onToggleLock = {
                            showPenStudio = false
                            when {
                                uiState.isContentHiddenByLock -> promptUnlock()
                                uiState.isCurrentEntryLocked -> showLockOptionsDialog = true
                                !BiometricAuthHelper.canAuthenticate(context) -> {
                                    Toast.makeText(context, biometricUnavailableMsg, Toast.LENGTH_SHORT).show()
                                }
                                else -> {
                                    BiometricAuthHelper.authenticate(
                                        context = context,
                                        title = lockPromptTitle,
                                        subtitle = promptSubtitle,
                                        onSuccess = { viewModel.setCurrentEntryLocked(true) },
                                        onError = { err ->
                                            if (err != null) Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                        },
                        onToggleReadOnly = {
                            if (!uiState.isReadOnly) showPenStudio = false
                            viewModel.toggleReadOnly()
                        },
                        onToggleFullscreen = viewModel::toggleFullscreen,
                        hazeState = hazeState,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 10.dp, end = 12.dp)
                            .alpha(chromeAlpha)
                    )

                    // 3. Pen Studio Floating Popover above Toolbar Pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showPenStudio && !uiState.isReadOnly && !uiState.isContentHiddenByLock,
                        enter = fadeIn(AnimationTokens.visibilitySpring()) +
                            slideInVertically(AnimationTokens.snappySpring()) { it / 4 } +
                            scaleIn(AnimationTokens.snappySpring(), initialScale = 0.94f),
                        exit = fadeOut(AnimationTokens.visibilitySpring()) +
                            slideOutVertically(AnimationTokens.snappySpring()) { it / 4 } +
                            scaleOut(AnimationTokens.snappySpring(), targetScale = 0.94f)
                    ) {
                        PenStudioPopover(
                            selectedColor = uiState.currentColor,
                            selectedWidth = uiState.currentStrokeWidth,
                            selectedTool = uiState.currentTool,
                            isDarkCanvas = colors.isDark,
                            adaptDarkInk = uiState.preferences.adaptDarkInk,
                            onColorSelected = viewModel::selectColor,
                            onWidthSelected = viewModel::selectStrokeWidth,
                            onDismissRequest = { showPenStudio = false },
                            hazeState = hazeState
                        )
                    }

                    // 4. Bottom Floating Glass S Pen Toolbar Pill (Hidden in Reading Mode or when locked)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !uiState.isReadOnly && !uiState.isContentHiddenByLock,
                        enter = fadeIn(AnimationTokens.visibilitySpring()) +
                            slideInVertically(AnimationTokens.snappySpring()) { it / 2 },
                        exit = fadeOut(AnimationTokens.visibilitySpring()) +
                            slideOutVertically(AnimationTokens.snappySpring()) { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 10.dp, start = 12.dp, end = 12.dp)
                    ) {
                        FloatingSpenPill(
                            selectedTool = uiState.currentTool,
                            currentColor = uiState.currentColor,
                            currentStrokeWidth = uiState.currentStrokeWidth,
                            isDarkCanvas = colors.isDark,
                            adaptDarkInk = uiState.preferences.adaptDarkInk,
                            canUndo = uiState.canUndo,
                            canRedo = uiState.canRedo,
                            hasEntryToTrash = uiState.hasStrokes || uiState.currentEntryId != null,
                            onToolSelected = viewModel::selectTool,
                            onQuickColorSelected = viewModel::selectColor,
                            onOpenPenStudio = { showPenStudio = !showPenStudio },
                            onUndo = { canvasViewInstance?.undo() },
                            onRedo = { canvasViewInstance?.redo() },
                            onCycleTemplate = viewModel::cycleTemplate,
                            onTrashPageClick = viewModel::moveCurrentPageToTrash,
                            hazeState = hazeState,
                            modifier = Modifier.alpha(chromeAlpha)
                        )
                    }
                }
            }
        }

        // Portrait Frosted Overlay Drawer (`173914_Samsung Notes.jpg` behavior)
        if (!isExpandedLandscape) {
            AnimatedVisibility(
                visible = portraitDrawerOpen,
                enter = fadeIn(AnimationTokens.visibilitySpring()),
                exit = fadeOut(AnimationTokens.visibilitySpring())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.scrim)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { portraitDrawerOpen = false }
                        )
                )
            }

            AnimatedVisibility(
                visible = portraitDrawerOpen,
                enter = slideInHorizontally(AnimationTokens.panelSpring()) { -it } +
                    fadeIn(AnimationTokens.visibilitySpring()),
                exit = slideOutHorizontally(AnimationTokens.panelSpring()) { -it } +
                    fadeOut(AnimationTokens.visibilitySpring()),
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                OneUiExpandedSidebarCapsule(
                    today = uiState.today,
                    currentMonth = uiState.currentMonth,
                    selectedDate = uiState.selectedDate,
                    selectedDateHasEntry = uiState.datesWithEntries.contains(uiState.selectedDate),
                    datesWithEntries = uiState.datesWithEntries,
                    firstDayOfWeekPref = uiState.preferences.firstDayOfWeek,
                    journals = uiState.journals,
                    activeJournalId = uiState.activeJournalId,
                    isTrashSelected = uiState.isTrashSelected,
                    trashCount = uiState.trashCount,
                    onToggleDrawer = { portraitDrawerOpen = false },
                    onOpenSettings = {
                        portraitDrawerOpen = false
                        showSettingsOverlay = true
                    },
                    onDateSelected = { date ->
                        viewModel.selectDate(date)
                        portraitDrawerOpen = false
                    },
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onSelectTrash = {
                        viewModel.selectTrash()
                        portraitDrawerOpen = false
                    },
                    onSelectJournal = { journalId ->
                        viewModel.selectJournal(journalId)
                    },
                    onManageJournalsClick = { showManageJournals = true },
                    hazeState = hazeState
                )
            }
        }

        // Settings Popover / Fullscreen Sheet Slot
        AnimatedVisibility(
            visible = showSettingsOverlay,
            enter = fadeIn(AnimationTokens.visibilitySpring()) +
                scaleIn(AnimationTokens.snappySpring(), initialScale = 0.94f),
            exit = fadeOut(AnimationTokens.visibilitySpring()) +
                scaleOut(AnimationTokens.snappySpring(), targetScale = 0.94f)
        ) {
            settingsOverlay(isTabletWidth, { showSettingsOverlay = false }, hazeState)
        }

        // Manage Journals Bottom Dialog Slot
        if (showManageJournals) {
            manageJournalsDialog { showManageJournals = false }
        }

        // Biometric Lock Options Dialog (when entry is currently protected & unlocked)
        if (showLockOptionsDialog) {
            OneUiBottomDialog(onDismissRequest = { showLockOptionsDialog = false }) {
                Text(
                    text = stringResource(R.string.lock_options_title),
                    style = typography.collapsedBarTitle,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OneUiSettingsActionRow(
                    title = stringResource(R.string.lock_options_lock_now),
                    onClick = {
                        showLockOptionsDialog = false
                        viewModel.lockCurrentEntryNow()
                    }
                )
                OneUiSettingsDivider()
                OneUiSettingsActionRow(
                    title = stringResource(R.string.lock_options_remove_lock),
                    onClick = {
                        showLockOptionsDialog = false
                        if (!BiometricAuthHelper.canAuthenticate(context)) {
                            Toast.makeText(context, biometricUnavailableMsg, Toast.LENGTH_SHORT).show()
                        } else {
                            BiometricAuthHelper.authenticate(
                                context = context,
                                title = removeLockPromptTitle,
                                subtitle = promptSubtitle,
                                onSuccess = { viewModel.setCurrentEntryLocked(false) },
                                onError = { err ->
                                    if (err != null) Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                )
            }
        }
    }
}
