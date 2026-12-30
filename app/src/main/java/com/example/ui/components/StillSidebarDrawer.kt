package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AUTO_SILENCE_OPTIONS_SECONDS
import com.example.data.MAX_VIBRATION_INTENSITY
import com.example.data.MAX_VIBRATION_PULSES
import com.example.data.MIN_VIBRATION_INTENSITY
import com.example.data.MIN_VIBRATION_PULSES
import com.example.ui.theme.StillThemeDefaults
import com.example.ui.theme.TabularFeature
import kotlin.math.roundToInt

@Composable
fun StillSidebarDrawer(
    isOpen: Boolean,
    isDarkTheme: Boolean,
    chimeEnabled: Boolean,
    vibrationEnabled: Boolean,
    vibrationIntensityPercent: Int,
    vibrationPulseCount: Int,
    autoSilenceEnabled: Boolean,
    autoSilenceSeconds: Int,
    onClose: () -> Unit,
    onToggleTheme: () -> Unit,
    onSetChimeEnabled: (Boolean) -> Unit,
    onSetVibrationEnabled: (Boolean) -> Unit,
    onSetVibrationIntensity: (Int) -> Unit,
    onStepVibrationPulses: (Int) -> Unit,
    onTestVibration: () -> Unit,
    onSetAutoSilenceEnabled: (Boolean) -> Unit,
    onSetAutoSilenceSeconds: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = StillThemeDefaults.colors

    if (isOpen) {
        BackHandler(onBack = onClose)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Soft flat scrim
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(200)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose,
                    )
                    .testTag("sidebar_scrim"),
            )
        }

        // Flat, borderless, shadowless sidebar sheet
        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(tween(260)) { -it },
            exit = slideOutHorizontally(tween(220)) { -it },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(304.dp)
                    .background(palette.background)
                    .drawBehind {
                        drawLine(
                            color = palette.hairline,
                            start = Offset(size.width, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1f,
                        )
                    }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("sidebar_drawer"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Light,
                        ),
                        color = palette.inkPrimary,
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("sidebar_close_button"),
                    ) {
                        Icon(
                            imageVector = StillIcons.Close,
                            contentDescription = stringResource(R.string.cd_close_menu),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                SidebarSectionHeader(text = stringResource(R.string.sidebar_appearance))
                Spacer(modifier = Modifier.height(8.dp))

                SidebarToggleRow(
                    icon = if (isDarkTheme) StillIcons.Moon else StillIcons.Sun,
                    label = if (isDarkTheme) {
                        stringResource(R.string.sidebar_dark_mode)
                    } else {
                        stringResource(R.string.sidebar_light_mode)
                    },
                    checked = isDarkTheme,
                    onToggle = onToggleTheme,
                    testTag = "sidebar_theme_toggle",
                )

                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Spacer(modifier = Modifier.height(24.dp))

                SidebarSectionHeader(text = stringResource(R.string.sidebar_alerts))
                Spacer(modifier = Modifier.height(8.dp))

                SidebarToggleRow(
                    icon = if (chimeEnabled) StillIcons.Volume else StillIcons.VolumeOff,
                    label = stringResource(R.string.sidebar_chime),
                    checked = chimeEnabled,
                    onToggle = { onSetChimeEnabled(!chimeEnabled) },
                    testTag = "sidebar_chime_toggle",
                )

                SidebarToggleRow(
                    icon = StillIcons.Vibrate,
                    label = stringResource(R.string.sidebar_vibration),
                    checked = vibrationEnabled,
                    onToggle = { onSetVibrationEnabled(!vibrationEnabled) },
                    testTag = "sidebar_vibration_toggle",
                )

                // Flat vibration intensity, pulse count & instant test controls
                AnimatedVisibility(
                    visible = vibrationEnabled,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 33.dp, end = 4.dp, top = 2.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Intensity row + ultra-thin hairline slider
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.sidebar_vibration_intensity),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkMuted,
                                )
                                Text(
                                    text = "$vibrationIntensityPercent%",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = TabularFeature,
                                    ),
                                    color = palette.inkPrimary,
                                    modifier = Modifier.testTag("vibration_intensity_value"),
                                )
                            }
                            MinimalHairlineSlider(
                                valuePercent = vibrationIntensityPercent,
                                onValuePercentChange = onSetVibrationIntensity,
                                testTag = "vibration_intensity_slider",
                            )
                        }

                        // Pulses stepper (1× to 5×)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.sidebar_vibration_pulses),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                FlatStepperButton(
                                    symbol = "−",
                                    enabled = vibrationPulseCount > MIN_VIBRATION_PULSES,
                                    onClick = { onStepVibrationPulses(-1) },
                                    testTag = "vibration_pulses_dec",
                                )
                                Text(
                                    text = stringResource(R.string.sidebar_pulses_format, vibrationPulseCount),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = TabularFeature,
                                    ),
                                    color = palette.inkPrimary,
                                    modifier = Modifier
                                        .width(28.dp)
                                        .testTag("vibration_pulses_value"),
                                )
                                FlatStepperButton(
                                    symbol = "+",
                                    enabled = vibrationPulseCount < MAX_VIBRATION_PULSES,
                                    onClick = { onStepVibrationPulses(1) },
                                    testTag = "vibration_pulses_inc",
                                )
                            }
                        }

                        // Instant feel test action
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, radius = 36.dp),
                                    onClick = onTestVibration,
                                )
                                .testTag("test_vibration_button"),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = stringResource(R.string.sidebar_test_vibration),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = palette.inkPrimary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Auto turn off chime & vibration toggle + flat duration row
                SidebarToggleRow(
                    icon = StillIcons.BellOff,
                    label = stringResource(R.string.sidebar_auto_silence),
                    checked = autoSilenceEnabled,
                    onToggle = { onSetAutoSilenceEnabled(!autoSilenceEnabled) },
                    testTag = "sidebar_auto_silence_toggle",
                )

                AnimatedVisibility(
                    visible = autoSilenceEnabled,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 33.dp, end = 4.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.sidebar_auto_silence_hint,
                                formatTimeoutOption(autoSilenceSeconds),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AUTO_SILENCE_OPTIONS_SECONDS.forEach { seconds ->
                                val selected = seconds == autoSilenceSeconds
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = false, radius = 24.dp),
                                            onClick = { onSetAutoSilenceSeconds(seconds) },
                                        )
                                        .padding(horizontal = 8.dp)
                                        .testTag("auto_silence_${seconds}s"),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = formatTimeoutOption(seconds),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = TabularFeature,
                                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                        ),
                                        color = if (selected) palette.inkPrimary else palette.inkMuted,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(3.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) palette.inkPrimary
                                                else androidx.compose.ui.graphics.Color.Transparent,
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Spacer(modifier = Modifier.height(22.dp))

                SidebarSectionHeader(text = stringResource(R.string.sidebar_gestures))
                Spacer(modifier = Modifier.height(10.dp))

                GestureHintText(stringResource(R.string.hint_swipe_digits))
                GestureHintText(stringResource(R.string.hint_repeat_mode))
                GestureHintText(stringResource(R.string.hint_long_press))
                GestureHintText(stringResource(R.string.hint_fullscreen_dim))
                GestureHintText(stringResource(R.string.hint_tap_controls))
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private fun formatTimeoutOption(seconds: Int): String =
    if (seconds >= 60 && seconds % 60 == 0) "${seconds / 60}m" else "${seconds}s"

@Composable
private fun SidebarSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = StillThemeDefaults.colors.inkMuted,
    )
}

@Composable
private fun SidebarToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    val palette = StillThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.inkPrimary.copy(alpha = 0.08f)),
                onClick = onToggle,
            )
            .padding(horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.inkPrimary,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.inkPrimary,
            )
        }
        MinimalFlatSwitch(checked = checked)
    }
}

@Composable
private fun MinimalHairlineSlider(
    valuePercent: Int,
    onValuePercentChange: (Int) -> Unit,
    testTag: String,
) {
    val palette = StillThemeDefaults.colors
    val currentOnChange by rememberUpdatedState(onValuePercentChange)
    val fraction = ((valuePercent - MIN_VIBRATION_INTENSITY).toFloat() /
        (MAX_VIBRATION_INTENSITY - MIN_VIBRATION_INTENSITY).toFloat()).coerceIn(0f, 1f)

    fun mapXToPercent(x: Float, width: Float): Int {
        val ratio = (x / width.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val raw = MIN_VIBRATION_INTENSITY + ratio * (MAX_VIBRATION_INTENSITY - MIN_VIBRATION_INTENSITY)
        // Snap cleanly to 5% increments for tactile precision
        return ((raw / 5f).roundToInt() * 5).coerceIn(MIN_VIBRATION_INTENSITY, MAX_VIBRATION_INTENSITY)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnChange(mapXToPercent(offset.x, size.width.toFloat()))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    currentOnChange(mapXToPercent(change.position.x, size.width.toFloat()))
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            val centerY = size.height / 2f
            val pad = 5.dp.toPx()
            val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
            val thumbX = pad + trackW * fraction

            drawLine(
                color = palette.hairline,
                start = Offset(pad, centerY),
                end = Offset(size.width - pad, centerY),
                strokeWidth = 1.25.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = palette.inkPrimary,
                start = Offset(pad, centerY),
                end = Offset(thumbX, centerY),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = palette.inkPrimary,
                radius = 5.dp.toPx(),
                center = Offset(thumbX, centerY),
            )
        }
    }
}

@Composable
private fun FlatStepperButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = StillThemeDefaults.colors
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 20.dp),
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Light),
            color = if (enabled) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.4f),
        )
    }
}

@Composable
private fun MinimalFlatSwitch(checked: Boolean) {
    val palette = StillThemeDefaults.colors
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 0.dp,
        animationSpec = tween(durationMillis = 180),
        label = "thumbOffset",
    )

    Box(
        modifier = Modifier
            .width(38.dp)
            .height(20.dp)
            .drawBehind {
                drawLine(
                    color = if (checked) palette.inkPrimary else palette.hairline,
                    start = Offset(6.dp.toPx(), size.height / 2f),
                    end = Offset(size.width - 6.dp.toPx(), size.height / 2f),
                    strokeWidth = 1.25.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(14.dp)
                .padding(2.dp)
                .clip(CircleShape)
                .background(if (checked) palette.inkPrimary else palette.inkMuted),
        )
    }
}

@Composable
private fun GestureHintText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = StillThemeDefaults.colors.inkMuted,
        modifier = Modifier.padding(vertical = 5.dp),
    )
}
