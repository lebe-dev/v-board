package ru.tinyops.android.vboard.settings

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ru.tinyops.android.vboard.KeyboardPrefs
import ru.tinyops.android.vboard.R
import ru.tinyops.android.vboard.core.input.SpaceDragMode
import kotlin.math.roundToInt

/** How a finger on the space bar moves the cursor and how fast it goes. */
@Composable
internal fun SpaceDragScreen(onBack: () -> Unit) {
    val prefs = KeyboardPrefs(LocalContext.current)
    var mode by remember { mutableStateOf(prefs.spaceDragMode) }
    var speed by remember { mutableIntStateOf(prefs.spaceDragSpeed) }
    SettingsPage(title = stringResource(R.string.settings_space_drag), onBack = onBack) {
        item {
            SettingsSection(stringResource(R.string.settings_space_drag_mode)) {
                listOf(SpaceDragMode.TRACKPAD, SpaceDragMode.LINEAR).forEach { option ->
                    item {
                        SettingsRadioRow(
                            title = stringResource(spaceDragLabel(option)),
                            summary = stringResource(spaceDragSummary(option)),
                            selected = mode == option,
                            onClick = {
                                mode = option
                                prefs.spaceDragMode = option
                            },
                        )
                    }
                }
            }
        }
        item {
            SettingsSection(stringResource(R.string.settings_space_drag_speed)) {
                item {
                    SpaceDragSpeedRow(speed) {
                        speed = it
                        prefs.spaceDragSpeed = it
                    }
                }
            }
        }
    }
}

/** Cursor speed as a percent of the default; the slider's right end is the fastest. */
@Composable
private fun SpaceDragSpeedRow(
    speed: Int,
    onChange: (Int) -> Unit,
) {
    val min = KeyboardPrefs.MIN_SPACE_DRAG_SPEED
    val max = KeyboardPrefs.MAX_SPACE_DRAG_SPEED
    val step = KeyboardPrefs.SPACE_DRAG_SPEED_STEP
    val label = stringResource(R.string.settings_space_drag_speed)
    SettingsTileContent {
        Text(
            stringResource(R.string.settings_space_drag_speed_value, label, speed),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            stringResource(R.string.settings_space_drag_speed_summary),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = speed.toFloat(),
            onValueChange = { onChange((it / step).roundToInt() * step) },
            valueRange = min.toFloat()..max.toFloat(),
            steps = (max - min) / step - 1,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

@StringRes
internal fun spaceDragLabel(mode: SpaceDragMode): Int =
    when (mode) {
        SpaceDragMode.TRACKPAD -> R.string.settings_space_drag_trackpad
        SpaceDragMode.LINEAR -> R.string.settings_space_drag_linear
    }

@StringRes
private fun spaceDragSummary(mode: SpaceDragMode): Int =
    when (mode) {
        SpaceDragMode.TRACKPAD -> R.string.settings_space_drag_trackpad_summary
        SpaceDragMode.LINEAR -> R.string.settings_space_drag_linear_summary
    }
