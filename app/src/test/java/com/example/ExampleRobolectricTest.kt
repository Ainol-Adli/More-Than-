package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultRosterData
import com.example.domain.ExportCardModel
import com.example.domain.ExportDayState
import com.example.domain.ExportPayload
import com.example.domain.RosterImageRenderer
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
    fun readAppNameFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AgroRoster", appName)
    }

    @Test
    fun imageRendererGeneratesValidBitmap() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snap = DefaultRosterData.defaultSnapshot()
        val firstStaff = snap.allStaff.first()
        val payload = ExportPayload(
            title = "TEST EXPORT",
            subtitle = "1 staff",
            cards = listOf(ExportCardModel(firstStaff, List(31) { ExportDayState() }))
        )
        val bitmap = RosterImageRenderer.renderBitmap(
            context = context,
            snapshot = snap,
            payload = payload,
            columnPreference = 1,
            includeLegend = true
        )
        assertTrue(bitmap.width > 0)
        assertTrue(bitmap.height > 0)
    }
}
