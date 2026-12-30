package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.SaveTimerDialog
import com.example.ui.components.StillSidebarDrawer
import com.example.ui.screens.FullScreenTimerView
import com.example.ui.screens.MainTimerScreen
import com.example.ui.theme.StillTheme
import com.example.ui.theme.StillThemeDefaults
import com.example.viewmodel.TimerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            StillApp(
                onUpdateSystemBars = { isDark ->
                    val style = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                },
            )
        }
    }
}

@Composable
fun StillApp(
    onUpdateSystemBars: (Boolean) -> Unit,
    timerViewModel: TimerViewModel = viewModel(),
) {
    val state by timerViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isDarkTheme) {
        onUpdateSystemBars(state.isDarkTheme)
    }

    val zeroDurationMsg = stringResource(R.string.toast_zero_duration)
    val limitReachedMsg = stringResource(R.string.toast_limit_reached)
    val savedMsg = stringResource(R.string.toast_saved)
    val noVibratorMsg = stringResource(R.string.toast_no_vibrator)

    StillTheme(darkTheme = state.isDarkTheme) {
        val palette = StillThemeDefaults.colors

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
        ) {
            AnimatedContent(
                targetState = state.isFullScreen,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(200)) },
                label = "screenTransition",
            ) { fullScreen ->
                if (fullScreen) {
                    FullScreenTimerView(
                        state = state,
                        onToggleStartPause = timerViewModel::toggleStartPause,
                        onExitFullScreen = timerViewModel::exitFullScreen,
                        onToggleControls = timerViewModel::toggleFullScreenControls,
                        onControlInteracted = timerViewModel::onFullScreenControlInteracted,
                        onAdjustBrightness = timerViewModel::adjustBrightnessByFraction,
                        onBrightnessDragEnd = timerViewModel::onBrightnessDragEnd,
                    )
                } else {
                    MainTimerScreen(
                        state = state,
                        onOpenSidebar = { timerViewModel.setSidebarOpen(true) },
                        onStepHours = timerViewModel::stepHours,
                        onStepMinutes = timerViewModel::stepMinutes,
                        onStepSeconds = timerViewModel::stepSeconds,
                        onToggleStartPause = timerViewModel::toggleStartPause,
                        onToggleRepeat = timerViewModel::toggleRepeat,
                        onReset = timerViewModel::resetTimer,
                        onAddQuickTime = timerViewModel::addQuickTime,
                        onSaveClick = {
                            timerViewModel.requestSaveDialog(
                                zeroDurationMessage = zeroDurationMsg,
                                limitReachedMessage = limitReachedMsg,
                            )
                        },
                        onEnterFullScreen = timerViewModel::enterFullScreen,
                        onLoadSavedTimer = timerViewModel::loadSavedTimer,
                        onEnterDeleteMode = timerViewModel::enterDeleteMode,
                        onExitDeleteMode = timerViewModel::exitDeleteMode,
                        onDeleteSavedTimer = timerViewModel::deleteSavedTimer,
                    )
                }
            }

            // Collapsible Flat Sidebar Drawer (main screen only)
            if (!state.isFullScreen) {
                StillSidebarDrawer(
                    isOpen = state.isSidebarOpen,
                    isDarkTheme = state.isDarkTheme,
                    chimeEnabled = state.chimeEnabled,
                    vibrationEnabled = state.vibrationEnabled,
                    vibrationIntensityPercent = state.vibrationIntensityPercent,
                    vibrationPulseCount = state.vibrationPulseCount,
                    autoSilenceEnabled = state.autoSilenceEnabled,
                    autoSilenceSeconds = state.autoSilenceSeconds,
                    onClose = { timerViewModel.setSidebarOpen(false) },
                    onToggleTheme = timerViewModel::toggleTheme,
                    onSetChimeEnabled = timerViewModel::setChimeEnabled,
                    onSetVibrationEnabled = timerViewModel::setVibrationEnabled,
                    onSetVibrationIntensity = timerViewModel::setVibrationIntensityPercent,
                    onStepVibrationPulses = timerViewModel::stepVibrationPulses,
                    onTestVibration = { timerViewModel.previewVibration(noVibratorMsg) },
                    onSetAutoSilenceEnabled = timerViewModel::setAutoSilenceEnabled,
                    onSetAutoSilenceSeconds = timerViewModel::setAutoSilenceSeconds,
                )
            }

            // Minimalist flat Save Timer Dialog (optional label)
            if (state.isSaveDialogVisible) {
                SaveTimerDialog(
                    durationSeconds = state.currentDisplaySeconds,
                    onDismiss = timerViewModel::dismissSaveDialog,
                    onConfirm = { label ->
                        timerViewModel.confirmSaveTimer(
                            rawLabel = label,
                            savedMessage = savedMsg,
                            limitReachedMessage = limitReachedMsg,
                        )
                    },
                )
            }

            // Ultra-minimalist toast notification (zero card shadow, zero border)
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 },
                exit = fadeOut(tween(200)) + slideOutVertically(tween(180)) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 28.dp, vertical = 22.dp),
            ) {
                val msg = state.toastMessage.orEmpty()
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .background(palette.pressWash)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = timerViewModel::dismissToast,
                        )
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .testTag("toast_message"),
                )
            }
        }
    }
}
