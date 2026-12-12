package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AtelierCatalog
import com.example.ui.components.formatDurationSeconds
import com.example.ui.components.formatScaledQuantity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Atelier Cuisine", appName)
    }

    @Test
    fun `portion scaling formats integers and french decimals cleanly`() {
        assertEquals("800", formatScaledQuantity(1200.0, defaultServings = 6, targetServings = 4))
        assertEquals("1,5", formatScaledQuantity(1.0, defaultServings = 2, targetServings = 3))
    }

    @Test
    fun `duration formatting renders mm ss`() {
        assertEquals("08:00", formatDurationSeconds(480))
        assertEquals("00:05", formatDurationSeconds(5))
    }

    @Test
    fun `catalog contains workshops and techniques`() {
        assertTrue(AtelierCatalog.workshops.size >= 6)
        assertTrue(AtelierCatalog.techniques.size >= 6)
    }
}
