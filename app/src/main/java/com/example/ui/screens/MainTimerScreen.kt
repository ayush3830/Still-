package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MAX_HOURS
import com.example.data.SavedTimer
import com.example.data.TimerStatus
import com.example.data.TimerUiState
import com.example.data.formatDurationCompact
import com.example.data.formatTwoDigits
import com.example.ui.components.StillIcons
import com.example.ui.theme.StillThemeDefaults
import com.example.ui.theme.TabularFeature
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainTimerScreen(
    state: TimerUiState,
    onOpenSidebar: () -> Unit,
    onStepHours: (Int) -> Unit,
    onStepMinutes: (Int) -> Unit,
    onStepSeconds: (Int) -> Unit,
    onToggleStartPause: () -> Unit,
    onToggleRepeat: () -> Unit,
    onReset: () -> Unit,
    onAddQuickTime: (Long) -> Unit,
    onSaveClick: () -> Unit,
    onEnterFullScreen: () -> Unit,
    onLoadSavedTimer: (SavedTimer) -> Unit,
    onEnterDeleteMode: () -> Unit,
    onExitDeleteMode: () -> Unit,
    onDeleteSavedTimer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = StillThemeDefaults.colors

    if (state.isDeleteMode) {
        BackHandler(onBack = onExitDeleteMode)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = state.progressFraction,
        animationSpec = tween(durationMillis = 120),
        label = "mainProgress",
    )

    val finishedPulse = if (state.status == TimerStatus.FINISHED) {
        val transition = rememberInfiniteTransition(label = "alarmPulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "alarmAlpha",
        ).value
    } else {
        1f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .clickable(
                enabled = state.isDeleteMode,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onExitDeleteMode,
            ),
    ) {
        // Ultra-thin hairline progress edge line across the top of the safe screen area
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(2.dp),
        ) {
            if (state.status == TimerStatus.RUNNING || state.status == TimerStatus.PAUSED) {
                drawLine(
                    color = palette.hairline,
                    start = Offset(0f, 1.dp.toPx()),
                    end = Offset(size.width, 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = palette.inkPrimary,
                    start = Offset(0f, 1.dp.toPx()),
                    end = Offset(size.width * animatedProgress, 1.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx(),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Minimal top bar with only top-left hamburger icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                IconButton(
                    onClick = onOpenSidebar,
                    modifier = Modifier.testTag("menu_button"),
                ) {
                    Icon(
                        imageVector = StillIcons.Menu,
                        contentDescription = stringResource(R.string.cd_open_menu),
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Generous top breathing room
            Spacer(modifier = Modifier.weight(0.85f))

            // Centered Timer Row + Side Action Icons
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                val digitSp = when {
                    maxWidth < 340.dp -> 44.sp
                    maxWidth < 400.dp -> 52.sp
                    else -> 60.sp
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        // Subtle left spacer balancing side icons so HH:MM:SS stays optically centered
                        Spacer(modifier = Modifier.width(36.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.alpha(finishedPulse),
                        ) {
                            ScrollableDigitColumn(
                                value = state.hours,
                                modulus = MAX_HOURS + 1,
                                unitLabel = stringResource(R.string.label_hours),
                                fontSizeSp = digitSp.value,
                                enabled = state.canEditDigits,
                                contentDesc = stringResource(R.string.cd_hours_column),
                                testTag = "hours_column",
                                onStep = onStepHours,
                            )

                            TimerColon(fontSizeSp = digitSp.value)

                            ScrollableDigitColumn(
                                value = state.minutes,
                                modulus = 60,
                                unitLabel = stringResource(R.string.label_minutes),
                                fontSizeSp = digitSp.value,
                                enabled = state.canEditDigits,
                                contentDesc = stringResource(R.string.cd_minutes_column),
                                testTag = "minutes_column",
                                onStep = onStepMinutes,
                            )

                            TimerColon(fontSizeSp = digitSp.value)

                            ScrollableDigitColumn(
                                value = state.seconds,
                                modulus = 60,
                                unitLabel = stringResource(R.string.label_seconds),
                                fontSizeSp = digitSp.value,
                                enabled = state.canEditDigits,
                                contentDesc = stringResource(R.string.cd_seconds_column),
                                testTag = "seconds_column",
                                onStep = onStepSeconds,
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Side Action Icons aligned vertically beside the timer
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            IconButton(
                                onClick = onSaveClick,
                                modifier = Modifier.testTag("save_timer_button"),
                            ) {
                                Icon(
                                    imageVector = StillIcons.PlusCircle,
                                    contentDescription = stringResource(R.string.cd_save_timer),
                                    tint = if (state.currentDisplaySeconds > 0L) {
                                        palette.inkPrimary
                                    } else {
                                        palette.inkMuted.copy(alpha = 0.6f)
                                    },
                                    modifier = Modifier.size(19.dp),
                                )
                            }

                            IconButton(
                                onClick = onEnterFullScreen,
                                modifier = Modifier.testTag("fullscreen_button"),
                            ) {
                                Icon(
                                    imageVector = StillIcons.Expand,
                                    contentDescription = stringResource(R.string.cd_fullscreen),
                                    tint = palette.inkPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Whisper-thin progress line directly beneath the timer digits
                    Canvas(
                        modifier = Modifier
                            .width(200.dp)
                            .height(2.dp),
                    ) {
                        val active = state.status == TimerStatus.RUNNING || state.status == TimerStatus.PAUSED
                        drawLine(
                            color = palette.hairline,
                            start = Offset(0f, 1.dp.toPx()),
                            end = Offset(size.width, 1.dp.toPx()),
                            strokeWidth = 0.75.dp.toPx(),
                        )
                        if (active) {
                            drawLine(
                                color = palette.inkPrimary,
                                start = Offset(0f, 1.dp.toPx()),
                                end = Offset(size.width * animatedProgress, 1.dp.toPx()),
                                strokeWidth = 1.25.dp.toPx(),
                            )
                        }
                    }

                    // Quiet tabular lap count (×1, ×2, ×3...) when auto-repeat session is active
                    Box(
                        modifier = Modifier
                            .heightIn(min = 24.dp)
                            .padding(top = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = state.repeatCount > 0,
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(180)),
                        ) {
                            Text(
                                text = stringResource(R.string.repeat_count_format, state.repeatCount),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = TabularFeature,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = palette.inkMuted,
                                modifier = Modifier.testTag("repeat_count_label"),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Controls: Start/Pause & Reset (or Dismiss when ringing)
            if (state.status == TimerStatus.FINISHED) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.alarm_complete_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = palette.inkPrimary.copy(alpha = 0.1f)),
                                onClick = onToggleStartPause,
                            )
                            .padding(horizontal = 24.dp)
                            .testTag("dismiss_alarm_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = StillIcons.BellOff,
                            contentDescription = stringResource(R.string.cd_dismiss_alarm),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.action_dismiss),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkPrimary,
                        )
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Subtle thin-line Repeat toggle mirroring Reset on the opposite side
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("repeat_toggle_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        IconButton(
                            onClick = onToggleRepeat,
                            modifier = Modifier.size(56.dp),
                        ) {
                            Icon(
                                imageVector = StillIcons.Repeat,
                                contentDescription = stringResource(
                                    if (state.repeatEnabled) R.string.cd_repeat_on else R.string.cd_repeat_off,
                                ),
                                tint = if (state.repeatEnabled) {
                                    palette.inkPrimary
                                } else {
                                    palette.inkMuted.copy(alpha = 0.55f)
                                },
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        if (state.repeatEnabled) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                                    .size(3.5.dp)
                                    .clip(CircleShape)
                                    .background(palette.inkPrimary),
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleStartPause,
                        enabled = state.currentDisplaySeconds > 0L || state.status == TimerStatus.RUNNING,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("start_pause_button"),
                    ) {
                        val icon = if (state.status == TimerStatus.RUNNING) {
                            StillIcons.Pause
                        } else {
                            StillIcons.Play
                        }
                        val tint = if (state.currentDisplaySeconds > 0L || state.status == TimerStatus.RUNNING) {
                            palette.inkPrimary
                        } else {
                            palette.inkMuted.copy(alpha = 0.45f)
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = stringResource(
                                if (state.status == TimerStatus.RUNNING) R.string.cd_pause_timer else R.string.cd_start_timer,
                            ),
                            tint = tint,
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    IconButton(
                        onClick = onReset,
                        enabled = state.currentDisplaySeconds > 0L || state.status != TimerStatus.IDLE,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("reset_button"),
                    ) {
                        val tint = if (state.currentDisplaySeconds > 0L || state.status != TimerStatus.IDLE) {
                            palette.inkPrimary
                        } else {
                            palette.inkMuted.copy(alpha = 0.45f)
                        }
                        Icon(
                            imageVector = StillIcons.Reset,
                            contentDescription = stringResource(R.string.cd_reset_timer),
                            tint = tint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Quiet quick-adjust +1m / +5m actions while running or paused
            Box(
                modifier = Modifier
                    .height(52.dp)
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.canAdjustTime,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(180)),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        QuickAdjustTextButton(
                            label = stringResource(R.string.action_plus_1m),
                            onClick = { onAddQuickTime(60L) },
                            testTag = "quick_add_1m",
                        )
                        QuickAdjustTextButton(
                            label = stringResource(R.string.action_plus_5m),
                            onClick = { onAddQuickTime(300L) },
                            testTag = "quick_add_5m",
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // Saved Timers Section (flat borderless wrap grid below controls)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.isDeleteMode) {
                    Text(
                        text = stringResource(R.string.delete_mode_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }

                if (state.savedTimers.isEmpty()) {
                    Text(
                        text = stringResource(R.string.saved_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(vertical = 20.dp)
                            .testTag("saved_empty_hint"),
                    )
                } else {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_timers_grid"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.savedTimers.forEach { preset ->
                            SavedTimerItem(
                                preset = preset,
                                isDeleteMode = state.isDeleteMode,
                                onTap = { onLoadSavedTimer(preset) },
                                onLongPress = onEnterDeleteMode,
                                onDelete = { onDeleteSavedTimer(preset.id) },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ScrollableDigitColumn(
    value: Int,
    modulus: Int,
    unitLabel: String,
    fontSizeSp: Float,
    enabled: Boolean,
    contentDesc: String,
    testTag: String,
    onStep: (Int) -> Unit,
) {
    val palette = StillThemeDefaults.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val stepThresholdPx = with(density) { 28.dp.toPx() }
    val currentOnStep by rememberUpdatedState(onStep)
    val currentEnabled by rememberUpdatedState(enabled)

    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val visualOffsetY by animateFloatAsState(
        targetValue = if (isDragging) (accumulatedDrag * 0.35f).coerceIn(-16f, 16f) else 0f,
        animationSpec = spring(stiffness = 650f),
        label = "digitDragOffset",
    )

    val neighborAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.22f else 0f,
        animationSpec = tween(160),
        label = "neighborAlpha",
    )

    val prevVal = (value + modulus - 1) % modulus
    val nextVal = (value + 1) % modulus

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .semantics { contentDescription = contentDesc }
            .pointerInput(modulus) {
                detectVerticalDragGestures(
                    onDragStart = {
                        if (currentEnabled) {
                            accumulatedDrag = 0f
                            isDragging = true
                        }
                    },
                    onDragEnd = {
                        accumulatedDrag = 0f
                        isDragging = false
                    },
                    onDragCancel = {
                        accumulatedDrag = 0f
                        isDragging = false
                    },
                    onVerticalDrag = { change, dragAmount ->
                        if (!currentEnabled) return@detectVerticalDragGestures
                        change.consume()
                        accumulatedDrag += dragAmount
                        val steps = (accumulatedDrag / stepThresholdPx).toInt()
                        if (steps != 0) {
                            // Dragging UP (negative dragAmount) increments value naturally like a wheel picker
                            currentOnStep(-steps)
                            accumulatedDrag -= steps * stepThresholdPx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                )
            }
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag(testTag),
    ) {
        // Subtle neighbor hint visible only while scrolling vertically
        Text(
            text = formatTwoDigits(prevVal),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = (fontSizeSp * 0.34f).sp,
                fontWeight = FontWeight.Light,
                fontFeatureSettings = TabularFeature,
            ),
            color = palette.inkMuted,
            modifier = Modifier.alpha(neighborAlpha),
        )

        Text(
            text = formatTwoDigits(value),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.05f).sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1.5).sp,
                fontFeatureSettings = TabularFeature,
            ),
            color = palette.inkPrimary,
            modifier = Modifier.offset { IntOffset(0, visualOffsetY.roundToInt()) },
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isDragging) {
                Text(
                    text = formatTwoDigits(nextVal),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = (fontSizeSp * 0.34f).sp,
                        fontWeight = FontWeight.Light,
                        fontFeatureSettings = TabularFeature,
                    ),
                    color = palette.inkMuted,
                    modifier = Modifier.alpha(neighborAlpha),
                )
            } else {
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkMuted.copy(alpha = 0.65f),
                )
            }
        }
    }
}

@Composable
private fun TimerColon(fontSizeSp: Float) {
    Text(
        text = ":",
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = (fontSizeSp * 0.8f).sp,
            fontWeight = FontWeight.ExtraLight,
        ),
        color = StillThemeDefaults.colors.inkMuted.copy(alpha = 0.7f),
        modifier = Modifier.padding(horizontal = 2.dp, vertical = 14.dp),
    )
}

@Composable
private fun QuickAdjustTextButton(
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = StillThemeDefaults.colors
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 28.dp),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = TabularFeature,
            ),
            color = palette.inkMuted,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedTimerItem(
    preset: SavedTimer,
    isDeleteMode: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = StillThemeDefaults.colors
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier.padding(top = 6.dp, end = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .widthIn(min = 68.dp, max = 120.dp)
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(if (isDeleteMode) palette.pressWash else androidx.compose.ui.graphics.Color.Transparent)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = palette.inkPrimary.copy(alpha = 0.08f)),
                    onClick = onTap,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPress()
                    },
                )
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("saved_timer_${preset.id}"),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = formatDurationCompact(preset.durationSeconds),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    fontFeatureSettings = TabularFeature,
                ),
                color = palette.inkPrimary,
                maxLines = 1,
            )
            if (preset.label.isNotBlank()) {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.2.sp,
                    ),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Delete cross revealed on every preset during long-press delete mode
        if (isDeleteMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 12.dp, y = (-12).dp)
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 18.dp),
                        onClick = onDelete,
                    )
                    .testTag("delete_saved_timer_${preset.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(palette.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = StillIcons.Close,
                        contentDescription = stringResource(R.string.cd_delete_timer),
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}
