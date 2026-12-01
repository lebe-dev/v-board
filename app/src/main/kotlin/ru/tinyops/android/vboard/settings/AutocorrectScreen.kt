package ru.tinyops.android.vboard.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import ru.tinyops.android.vboard.KeyboardPrefs
import ru.tinyops.android.vboard.R
import ru.tinyops.android.vboard.core.dict.TapSuggestOptions

/** The things the keyboard fixes on its own while the user types. */
@Composable
internal fun AutocorrectScreen(onBack: () -> Unit) {
    val prefs = KeyboardPrefs(LocalContext.current)
    var autoCapitalize by remember { mutableStateOf(prefs.autoCapitalize) }
    var cleanLinks by remember { mutableStateOf(prefs.cleanLinks) }
    var autocorrect by remember { mutableStateOf(prefs.autocorrect) }
    var autocorrectMinLength by remember { mutableIntStateOf(prefs.autocorrectMinLength) }
    var twoEditCorrections by remember { mutableStateOf(prefs.twoEditCorrections) }
    var trimSpaceBeforePunctuation by remember { mutableStateOf(prefs.trimSpaceBeforePunctuation) }
    SettingsPage(title = stringResource(R.string.settings_autocorrect), onBack = onBack) {
        item {
            SettingsSection(null) {
                item {
                    SettingsSwitchRow(
                        title = stringResource(R.string.autocorrect_capitalize),
                        summary = stringResource(R.string.autocorrect_capitalize_summary),
                        checked = autoCapitalize,
                        onCheckedChange = {
                            autoCapitalize = it
                            prefs.autoCapitalize = it
                        },
                    )
                }
                item {
                    SettingsSwitchRow(
                        title = stringResource(R.string.autocorrect_clean_links),
                        summary = stringResource(R.string.autocorrect_clean_links_summary),
                        checked = cleanLinks,
                        onCheckedChange = {
                            cleanLinks = it
                            prefs.cleanLinks = it
                        },
                    )
                }
                item {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_tap_autocorrect),
                        summary = stringResource(R.string.settings_tap_autocorrect_summary),
                        checked = autocorrect,
                        onCheckedChange = {
                            autocorrect = it
                            prefs.autocorrect = it
                        },
                    )
                }
                if (autocorrect) {
                    item {
                        AutocorrectMinLengthRow(autocorrectMinLength) {
                            autocorrectMinLength = it
                            prefs.autocorrectMinLength = it
                        }
                    }
                }
                item {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_two_edit_corrections),
                        summary = stringResource(R.string.settings_two_edit_corrections_summary),
                        checked = twoEditCorrections,
                        onCheckedChange = {
                            twoEditCorrections = it
                            prefs.twoEditCorrections = it
                        },
                    )
                }
                item {
                    SettingsSwitchRow(
                        title = stringResource(R.string.autocorrect_trim_space_before_punctuation),
                        summary = stringResource(R.string.autocorrect_trim_space_before_punctuation_summary),
                        checked = trimSpaceBeforePunctuation,
                        onCheckedChange = {
                            trimSpaceBeforePunctuation = it
                            prefs.trimSpaceBeforePunctuation = it
                        },
                    )
                }
            }
        }
    }
}

/** The shortest word autocorrect may replace on space or punctuation. */
@Composable
private fun AutocorrectMinLengthRow(
    length: Int,
    onSelected: (Int) -> Unit,
) {
    SettingsChoiceRow(
        title = stringResource(R.string.settings_autocorrect_min_length),
        description = stringResource(R.string.settings_autocorrect_min_length_description),
        selected = length,
        choices =
            (TapSuggestOptions.MIN_AUTOCORRECT_LENGTH..TapSuggestOptions.MAX_AUTOCORRECT_LENGTH).map {
                Choice(it, stringResource(autocorrectMinLengthLabel(it)))
            },
        onSelected = onSelected,
    )
}

@StringRes
private fun autocorrectMinLengthLabel(length: Int): Int =
    when (length) {
        TapSuggestOptions.MIN_AUTOCORRECT_LENGTH -> R.string.settings_autocorrect_min_length_2
        TapSuggestOptions.MIN_AUTOCORRECT_LENGTH + 1 -> R.string.settings_autocorrect_min_length_3
        TapSuggestOptions.MIN_AUTOCORRECT_LENGTH + 2 -> R.string.settings_autocorrect_min_length_4
        else -> R.string.settings_autocorrect_min_length_5
    }
