package com.example

import com.example.data.model.UserPreferences
import com.example.ui.theme.JapaneseBg
import com.example.ui.theme.JapaneseHanko
import com.example.ui.theme.JapaneseInk
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun defaultPreferences_useJapaneseDarkTheme() {
        val prefs = UserPreferences()
        assertEquals(ThemeMode.JAPANESE_DARK, prefs.themeMode)
        assertEquals(5, ThemeMode.entries.size)
    }

    @Test
    fun japaneseDarkTokens_matchWebsitePalette() {
        assertEquals(0xFF07070AL, JapaneseBg.value.toLong() ushr 32)
        assertEquals(0xFFD92638L, JapaneseHanko.value.toLong() ushr 32)
        assertEquals(0xFFF4F2EEL, JapaneseInk.value.toLong() ushr 32)
    }
}
