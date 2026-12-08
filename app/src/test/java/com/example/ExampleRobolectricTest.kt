package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BengaluruDirectory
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
        assertEquals("GeoShift BLR", appName)
    }

    @Test
    fun `offline bengaluru directory matches pin codes and quick presets`() {
        assertEquals(6, BengaluruDirectory.quickPresets.size)
        val indiranagarMatches = BengaluruDirectory.searchOffline("560038")
        assertTrue(indiranagarMatches.any { it.title == "Indiranagar" })
        val airportMatches = BengaluruDirectory.searchOffline("Kempegowda")
        assertTrue(airportMatches.any { it.pinCode == "560300" })
    }
}
