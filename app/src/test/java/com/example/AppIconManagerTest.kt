package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.ui.AppIconManager
import com.example.ui.AppIconVariant
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppIconManagerTest {

    @Test
    fun `rotateToNextOnClose cycles through all icon variants and keeps single alias enabled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppIconManager.setAutoRotateEnabled(context, true)
        AppIconManager.selectVariant(context, AppIconVariant.SHARINGAN)

        val expectedOrder = listOf(
            AppIconVariant.GOLD,
            AppIconVariant.CYBER,
            AppIconVariant.INK,
            AppIconVariant.RELIC,
            AppIconVariant.GLASS,
            AppIconVariant.SHARINGAN,
        )

        expectedOrder.forEach { expected ->
            val rotated = AppIconManager.rotateToNextOnClose(context)
            assertEquals(expected, rotated)
            assertEquals(expected, AppIconManager.getCurrentVariant(context))

            val pm = context.packageManager
            val enabledAliases = AppIconVariant.entries.filter { variant ->
                pm.getComponentEnabledSetting(ComponentName(context, variant.aliasClassName)) ==
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }
            assertEquals(listOf(expected), enabledAliases)
        }
    }
}
