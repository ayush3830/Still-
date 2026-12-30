package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.TimerStatus
import com.example.data.TimerUiState
import com.example.data.formatTwoDigits
import com.example.ui.components.StillIcons
import com.example.ui.theme.StillThemeDefaults
import com.example.ui.theme.TabularFeature
import kotlin.math.abs

@Composable
fun FullScreenTimerView(
    state: TimerUiState,
    onToggleStartPause: () -> Unit,
    onExitFullScreen: () -> Unit,
    onToggleControls: () -> Unit,
    onControlInteracted: () -> Unit,
    onAdjustBrightness: (Float) -> Unit,
    onBrightnessDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = StillThemeDefaults.colors
    val context = LocalContext.current
    val view = LocalView.current
    val viewConfig = LocalViewConfiguration.current

    BackHandler(onBack = onExitFullScreen)

    // Keep screen awake + hide system bars for true distraction-free immersive mode
    DisposableEffect(view, context) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        controller?.let {
            it.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val currentOnToggleControls by rememberUpdatedState(onToggleControls)
    val currentOnAdjustBrightness by rememberUpdatedState(onAdjustBrightness)
    val currentOnBrightnessDragEnd by rememberUpdatedState(onBrightnessDragEnd)

    val animatedProgress by animateFloatAsState(
        targetValue = state.progressFraction,
        animationSpec = tween(durationMillis = 120),
        label = "fsProgress",
    )

    val finishedPulse = if (state.status == TimerStatus.FINISHED) {
        val transition = rememberInfiniteTransition(label = "fsAlarmPulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "fsAlarmAlpha",
        ).value
    } else {
        1f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            // Single unified gesture detector cleanly separating tap vs vertical brightness drag anywhere on screen
            .pointerInput(viewConfig.touchSlop) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val dragSlop = viewConfig.touchSlop
                    val screenHeight = size.height.toFloat().coerceAtLeast(1f)
                    var totalDy = 0f
                    var totalDx = 0f
                    var isBrightnessDragging = false
                    var cancelledOrConsumed = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!pointer.pressed) {
                            break
                        }
                        if (pointer.isConsumed) {
                            cancelledOrConsumed = true
                            break
                        }
                        val delta = pointer.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y

                        if (!isBrightnessDragging) {
                            if (abs(totalDy) > dragSlop && abs(totalDy) >= abs(totalDx)) {
                                isBrightnessDragging = true
                                pointer.consume()
                                val fractionUp = -totalDy / (screenHeight * 0.75f)
                                currentOnAdjustBrightness(fractionUp)
                            } else if (abs(totalDx) > dragSlop) {
                                cancelledOrConsumed = true
                            }
                        } else {
                            pointer.consume()
                            val fractionUp = -delta.y / (screenHeight * 0.75f)
                            if (fractionUp != 0f) {
                                currentOnAdjustBrightness(fractionUp)
                            }
                        }
                    }

                    if (isBrightnessDragging) {
                        currentOnBrightnessDragEnd()
                    } else if (!cancelledOrConsumed) {
                        currentOnToggleControls()
                    }
                }
            }
            .testTag("fullscreen_timer_view"),
    ) {
        val isLandscape = maxWidth > maxHeight
        val hasHours = state.hours > 0

        // Ultra-thin hairline progress edge line across the top screen edge
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.TopCenter),
        ) {
            if (state.status == TimerStatus.RUNNING || state.status == TimerStatus.PAUSED) {
                drawLine(
                    color = palette.inkPrimary.copy(alpha = 0.85f),
                    start = Offset(0f, 1.dp.toPx()),
                    end = Offset(size.width * animatedProgress, 1.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx(),
                )
            }
        }

        // Quiet lap count (×1, ×2, ×3...) when auto-repeat session is active
        if (state.repeatCount > 0) {
            Text(
                text = stringResource(R.string.repeat_count_format, state.repeatCount),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = TabularFeature,
                    letterSpacing = 0.8.sp,
                ),
                color = palette.inkMuted.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(if (isLandscape) Alignment.TopStart else Alignment.TopEnd)
                    .padding(horizontal = 26.dp, vertical = 22.dp)
                    .testTag("fs_repeat_count_label"),
            )
        }

        if (isLandscape) {
            // ---- LANDSCAPE LAYOUT: giant side-by-side numbers + right-edge stacked controls ----
            val rightRailPadding = 84.dp
            val availableWidthDp = (maxWidth.value - rightRailPadding.value - 48f).coerceAtLeast(180f)
            val availableHeightDp = (maxHeight.value - 32f).coerceAtLeast(120f)
            val charCount = if (hasHours) 8f else 5f // "00:00:00" vs "00:00"
            val widthBasedSp = (availableWidthDp / (charCount * 0.60f))
            val heightBasedSp = availableHeightDp * 0.68f
            val digitSp = minOf(widthBasedSp, heightBasedSp).coerceIn(48f, 220f).sp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 24.dp, end = rightRailPadding),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.alpha(finishedPulse),
                ) {
                    if (hasHours) {
                        GiantDigitText(formatTwoDigits(state.hours), digitSp.value, palette.inkPrimary)
                        GiantColonText(digitSp.value, palette.inkMuted)
                    }
                    GiantDigitText(formatTwoDigits(state.minutes), digitSp.value, palette.inkPrimary)
                    GiantColonText(digitSp.value, palette.inkMuted)
                    GiantDigitText(formatTwoDigits(state.seconds), digitSp.value, palette.inkPrimary)
                }
            }

            // Minimal Pause/Play & Exit icons stacked vertically along far right edge
            AnimatedVisibility(
                visible = state.isControlsVisible || state.status == TimerStatus.FINISHED,
                enter = fadeIn(tween(240)),
                exit = fadeOut(tween(320)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IconButton(
                        onClick = {
                            onControlInteracted()
                            onToggleStartPause()
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("fs_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = when (state.status) {
                                TimerStatus.RUNNING -> StillIcons.Pause
                                TimerStatus.FINISHED -> StillIcons.BellOff
                                else -> StillIcons.Play
                            },
                            contentDescription = stringResource(
                                when (state.status) {
                                    TimerStatus.RUNNING -> R.string.cd_pause_timer
                                    TimerStatus.FINISHED -> R.string.cd_dismiss_alarm
                                    else -> R.string.cd_start_timer
                                },
                            ),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    IconButton(
                        onClick = onExitFullScreen,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("fs_exit_button"),
                    ) {
                        Icon(
                            imageVector = StillIcons.Shrink,
                            contentDescription = stringResource(R.string.cd_exit_fullscreen),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        } else {
            // ---- PORTRAIT LAYOUT: giant vertically stacked numbers ----
            val availableWidthDp = (maxWidth.value - 32f).coerceAtLeast(180f)
            val availableHeightDp = (maxHeight.value - 96f).coerceAtLeast(240f)
            val digitSp = minOf(availableWidthDp * 0.54f, availableHeightDp * 0.36f)
                .coerceIn(72f, 240f)
                .sp

            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 28.dp)
                        .alpha(finishedPulse),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (hasHours) {
                        GiantDigitText(formatTwoDigits(state.hours), digitSp.value, palette.inkPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        GiantDigitText(formatTwoDigits(state.minutes), digitSp.value, palette.inkPrimary)
                    } else {
                        GiantDigitText(formatTwoDigits(state.minutes), digitSp.value, palette.inkPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        GiantDigitText(formatTwoDigits(state.seconds), digitSp.value, palette.inkPrimary)
                    }
                }

                // When Hours > 0, position Seconds neatly smaller in the bottom-right corner
                if (hasHours) {
                    Text(
                        text = formatTwoDigits(state.seconds),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = (digitSp.value * 0.30f).coerceIn(32f, 64f).sp,
                            fontWeight = FontWeight.Light,
                            fontFeatureSettings = TabularFeature,
                        ),
                        color = palette.inkMuted,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 28.dp, bottom = 36.dp)
                            .alpha(finishedPulse),
                    )
                }

                // Auto-hiding minimal Pause/Play & Exit controls
                AnimatedVisibility(
                    visible = state.isControlsVisible || state.status == TimerStatus.FINISHED,
                    enter = fadeIn(tween(240)),
                    exit = fadeOut(tween(320)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp),
                ) {
                    if (state.status == TimerStatus.FINISHED) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = palette.inkPrimary.copy(alpha = 0.1f)),
                                    onClick = onToggleStartPause,
                                )
                                .padding(horizontal = 24.dp)
                                .testTag("fs_dismiss_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = StillIcons.BellOff,
                                contentDescription = stringResource(R.string.cd_dismiss_alarm),
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = stringResource(R.string.action_dismiss),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.inkPrimary,
                            )
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    onControlInteracted()
                                    onToggleStartPause()
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("fs_play_pause_button"),
                            ) {
                                Icon(
                                    imageVector = if (state.status == TimerStatus.RUNNING) {
                                        StillIcons.Pause
                                    } else {
                                        StillIcons.Play
                                    },
                                    contentDescription = stringResource(
                                        if (state.status == TimerStatus.RUNNING) R.string.cd_pause_timer else R.string.cd_start_timer,
                                    ),
                                    tint = palette.inkPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                            IconButton(
                                onClick = onExitFullScreen,
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("fs_exit_button"),
                            ) {
                                Icon(
                                    imageVector = StillIcons.Shrink,
                                    contentDescription = stringResource(R.string.cd_exit_fullscreen),
                                    tint = palette.inkPrimary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pure #000000 OLED dimmer overlay (opacity 0.0 at 100% brightness up to 0.90 at minimum brightness)
        if (state.dimmerOverlayAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = state.dimmerOverlayAlpha)),
            )
        }

        // Ultra-thin vertical brightness indicator line + percentage (fades out 1s after lifting finger)
        AnimatedVisibility(
            visible = state.isBrightnessIndicatorVisible,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(380)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 26.dp),
        ) {
            BrightnessIndicatorColumn(
                brightnessLevel = state.brightnessLevel,
                brightnessPercent = state.brightnessPercent,
            )
        }
    }
}

@Composable
private fun GiantDigitText(text: String, fontSizeSp: Float, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 0.94f).sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-3).sp,
            fontFeatureSettings = TabularFeature,
        ),
        color = color,
        maxLines = 1,
    )
}

@Composable
private fun GiantColonText(fontSizeSp: Float, color: Color) {
    Text(
        text = ":",
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = (fontSizeSp * 0.72f).sp,
            lineHeight = (fontSizeSp * 0.9f).sp,
            fontWeight = FontWeight.Light,
        ),
        color = color.copy(alpha = 0.65f),
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun BrightnessIndicatorColumn(
    brightnessLevel: Float,
    brightnessPercent: Int,
) {
    val indicatorColor = Color.White.copy(alpha = 0.82f)
    val trackColor = Color.White.copy(alpha = 0.22f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "$brightnessPercent%",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = TabularFeature,
                fontWeight = FontWeight.Medium,
            ),
            color = indicatorColor,
        )

        Canvas(
            modifier = Modifier
                .width(12.dp)
                .fillMaxHeight(0.32f),
        ) {
            val centerX = size.width / 2f
            drawLine(
                color = trackColor,
                start = Offset(centerX, 0f),
                end = Offset(centerX, size.height),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val normalizedFill = ((brightnessLevel - 0.10f) / 0.90f).coerceIn(0f, 1f)
            val fillTop = size.height * (1f - normalizedFill)
            drawLine(
                color = indicatorColor,
                start = Offset(centerX, fillTop),
                end = Offset(centerX, size.height),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        Icon(
            imageVector = StillIcons.Brightness,
            contentDescription = null,
            tint = indicatorColor,
            modifier = Modifier.size(16.dp),
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
