package com.example

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.AppIconManager
import com.example.ui.navigation.SoraiXApp
import com.example.ui.screens.reader.VolumeKeyDispatcher
import com.example.ui.theme.LocalIsInPipMode

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkMediaKey by mutableStateOf<String?>(null)
    private var isInPipMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_MyApplication)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppIconManager.syncFromSystem(applicationContext)
        pendingDeepLinkMediaKey = parseMediaKey(intent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            isInPipMode = isInPictureInPictureMode
        }

        val appContainer = (application as SoraiXApplication).container
        setContent {
            CompositionLocalProvider(LocalIsInPipMode provides isInPipMode) {
                SoraiXApp(
                    appContainer = appContainer,
                    deepLinkMediaKey = pendingDeepLinkMediaKey,
                    onConsumeDeepLink = { pendingDeepLinkMediaKey = null },
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !isInPipMode) {
            AppIconManager.rotateToNextOnClose(applicationContext)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (VolumeKeyDispatcher.dispatch(event)) return true
        return super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkMediaKey = parseMediaKey(intent)
    }

    private fun parseMediaKey(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        if (uri.scheme == "soraix" && uri.host == "media") {
            return uri.lastPathSegment?.takeIf { it.isNotBlank() }
        }
        return null
    }
}
