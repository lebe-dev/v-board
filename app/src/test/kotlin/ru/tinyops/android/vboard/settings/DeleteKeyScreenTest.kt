package ru.tinyops.android.vboard.settings

import android.content.Intent
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.descendants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import ru.tinyops.android.vboard.KeyboardPrefs
import ru.tinyops.android.vboard.R
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h1600dp-420dpi")
class DeleteKeyScreenTest {
    @Test
    fun `pause defaults to zero and survives switching modes and reopening settings`() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = KeyboardPrefs(context)
        val intent =
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SCREEN, "DELETE_KEY")
        assertEquals(0, prefs.wordDeletePauseMillis)

        Robolectric.buildActivity(SettingsActivity::class.java, intent).setup().use { controller ->
            val activity = controller.get()
            settle()
            val range = requireNotNull(activity.pauseSlider())[SemanticsProperties.ProgressBarRangeInfo]
            assertEquals(0f, range.current, 0f)
            assertEquals(0f..2000f, range.range)
            assertEquals(19, range.steps)

            activity.setPause(1000f)
            assertEquals(1000, prefs.wordDeletePauseMillis)
            activity.setPause(2000f)
            assertEquals(2000, prefs.wordDeletePauseMillis)

            activity.selectMode(R.string.delete_hold_words)
            assertNull(activity.pauseSlider())
            activity.selectMode(R.string.delete_hold_characters)
            assertEquals(
                activity.getString(R.string.delete_word_pause_duration, 2f),
                requireNotNull(activity.pauseSlider())[SemanticsProperties.StateDescription],
            )
        }

        Robolectric.buildActivity(SettingsActivity::class.java, intent).setup().use { controller ->
            settle()
            val range = requireNotNull(controller.get().pauseSlider())[SemanticsProperties.ProgressBarRangeInfo]
            assertEquals(2000f, range.current, 0f)
        }
    }

    @Test
    fun `pause is clamped to the slider range`() {
        val prefs = KeyboardPrefs(RuntimeEnvironment.getApplication())

        prefs.wordDeletePauseMillis = -100
        assertEquals(0, prefs.wordDeletePauseMillis)
        prefs.wordDeletePauseMillis = 5000
        assertEquals(2000, prefs.wordDeletePauseMillis)
    }

    private fun SettingsActivity.pauseSlider() =
        semantics()
            .firstOrNull {
                val descriptions = it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                getString(R.string.delete_word_pause) in descriptions
            }?.config

    private fun SettingsActivity.setPause(millis: Float) {
        val action = requireNotNull(pauseSlider())[SemanticsActions.SetProgress].action
        assertTrue(action?.invoke(millis) == true)
        settle()
    }

    private fun SettingsActivity.selectMode(
        @StringRes label: Int,
    ) {
        val row =
            semantics().single {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == getString(label) } == true
            }
        assertTrue(row.config[SemanticsActions.OnClick].action?.invoke() == true)
        settle()
    }

    private fun SettingsActivity.semantics() =
        findViewById<ViewGroup>(android.R.id.content)
            .descendants
            .filterIsInstance<ViewRootForTest>()
            .single()
            .semanticsOwner
            .getAllSemanticsNodes(mergingEnabled = true)

    private fun settle() = ShadowLooper.idleMainLooper(150, TimeUnit.MILLISECONDS)
}
