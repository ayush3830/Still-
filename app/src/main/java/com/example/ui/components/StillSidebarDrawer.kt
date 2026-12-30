package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.StillThemeDefaults

@Composable
fun StillSidebarDrawer(
    isOpen: Boolean,
    isDarkTheme: Boolean,
    chimeEnabled: Boolean,
    vibrationEnabled: Boolean,
    onClose: () -> Unit,
    onToggleTheme: () -> Unit,
    onSetChimeEnabled: (Boolean) -> Unit,
    onSetVibrationEnabled: (Boolean) -> Unit,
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
                    .width(296.dp)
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

                Spacer(modifier = Modifier.height(32.dp))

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

                Spacer(modifier = Modifier.height(28.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Spacer(modifier = Modifier.height(28.dp))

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

                Spacer(modifier = Modifier.height(28.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Spacer(modifier = Modifier.height(28.dp))

                SidebarSectionHeader(text = stringResource(R.string.sidebar_gestures))
                Spacer(modifier = Modifier.height(12.dp))

                GestureHintText(stringResource(R.string.hint_swipe_digits))
                GestureHintText(stringResource(R.string.hint_repeat_mode))
                GestureHintText(stringResource(R.string.hint_long_press))
                GestureHintText(stringResource(R.string.hint_fullscreen_dim))
                GestureHintText(stringResource(R.string.hint_tap_controls))
            }
        }
    }
}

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
            .height(52.dp)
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
                // Ultra-thin horizontal rail line — no heavy borders or pills
                drawLine(
                    color = if (checked) palette.inkPrimary else palette.hairline,
                    start = Offset(6.dp.toPx(), size.height / 2f),
                    end = Offset(size.width - 6.dp.toPx(), size.height / 2f),
                    strokeWidth = 1.25.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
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
