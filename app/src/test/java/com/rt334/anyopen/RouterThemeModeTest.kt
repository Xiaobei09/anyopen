package com.rt334.anyopen

import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.core.view.WindowCompat
import androidx.test.core.app.ApplicationProvider
import com.rt334.anyopen.ui.theme.ThemeMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The chooser is a separate Activity, so it has to read the persisted
 * appearance mode itself instead of following the system setting.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RouterThemeModeTest {

    private fun launch(mode: ThemeMode): OpenRouterActivity {
        val app = ApplicationProvider.getApplicationContext<AnyOpenApplication>()
        app.themeModeStore.save(mode)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("content://docs/notes.md")).apply {
            type = "text/markdown"
            setClass(app, OpenRouterActivity::class.java)
        }
        return Robolectric.buildActivity(OpenRouterActivity::class.java, intent).setup().get()
    }

    private fun lightStatusBars(activity: OpenRouterActivity): Boolean {
        shadowOf(Looper.getMainLooper()).idle()
        return WindowCompat.getInsetsController(
            activity.window,
            activity.window.decorView
        ).isAppearanceLightStatusBars
    }

    @Test
    fun `chooser honors an explicit dark appearance`() {
        val activity = launch(ThemeMode.DARK)

        assertFalse(lightStatusBars(activity))
    }

    @Test
    fun `chooser keeps light bars when light appearance is forced`() {
        val activity = launch(ThemeMode.LIGHT)

        assertTrue(lightStatusBars(activity))
    }
}
