package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.MAX_LABEL_LENGTH
import com.example.data.formatDurationCompact
import com.example.ui.theme.StillThemeDefaults

@Composable
fun SaveTimerDialog(
    durationSeconds: Long,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val palette = StillThemeDefaults.colors
    var label by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
            // Safe ignore if keyboard/focus unavailable
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .widthIn(max = 360.dp)
                .background(palette.background)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .testTag("save_timer_dialog"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.save_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.inkPrimary,
                )
                Text(
                    text = formatDurationCompact(durationSeconds),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Light),
                    color = palette.inkMuted,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (label.isEmpty()) {
                    Text(
                        text = stringResource(R.string.save_dialog_label_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.inkMuted.copy(alpha = 0.7f),
                    )
                }
                BasicTextField(
                    value = label,
                    onValueChange = { if (it.length <= MAX_LABEL_LENGTH) label = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.inkPrimary),
                    cursorBrush = SolidColor(palette.inkPrimary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onConfirm(label) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("save_label_input"),
                )
            }

            HorizontalDivider(thickness = 1.dp, color = palette.hairline)

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DialogTextAction(
                    text = stringResource(R.string.action_cancel),
                    color = palette.inkMuted,
                    onClick = onDismiss,
                    testTag = "save_dialog_cancel",
                )
                Spacer(modifier = Modifier.padding(horizontal = 8.dp))
                DialogTextAction(
                    text = stringResource(R.string.action_save),
                    color = palette.inkPrimary,
                    onClick = { onConfirm(label) },
                    testTag = "save_dialog_confirm",
                )
            }
        }
    }
}

@Composable
private fun DialogTextAction(
    text: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 32.dp),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}
