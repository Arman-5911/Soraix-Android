package com.example.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppIconVariant(
    val id: String,
    val title: String,
    val subtitle: String,
    val aliasClassName: String,
    @DrawableRes val previewRes: Int,
) {
    SHARINGAN(
        id = "sharingan",
        title = "Crimson Sharingan",
        subtitle = "Obsidian steel & crimson seal",
        aliasClassName = "com.example.MainActivitySharingan",
        previewRes = R.drawable.ic_soraix_variant_sharingan,
    ),
    GOLD(
        id = "gold",
        title = "Gold Maki-E",
        subtitle = "Urushi lacquer & gold leaf",
        aliasClassName = "com.example.MainActivityGold",
        previewRes = R.drawable.ic_soraix_variant_gold,
    ),
    CYBER(
        id = "cyber",
        title = "Neo-Tokyo Cyber",
        subtitle = "Carbon armor & neon glow",
        aliasClassName = "com.example.MainActivityCyber",
        previewRes = R.drawable.ic_soraix_variant_cyber,
    ),
    INK(
        id = "ink",
        title = "Sumi-E Ink",
        subtitle = "Brushwork & crow vermilion",
        aliasClassName = "com.example.MainActivityInk",
        previewRes = R.drawable.ic_soraix_variant_ink,
    ),
    RELIC(
        id = "relic",
        title = "Forged Relic",
        subtitle = "Damascus stone & ruby core",
        aliasClassName = "com.example.MainActivityRelic",
        previewRes = R.drawable.ic_soraix_variant_relic,
    ),
    GLASS(
        id = "glass",
        title = "Frosted Prism",
        subtitle = "Monochrome liquid glass",
        aliasClassName = "com.example.MainActivityGlass",
        previewRes = R.drawable.ic_soraix_variant_glass,
    );

    companion object {
        fun fromId(id: String?): AppIconVariant? =
            entries.firstOrNull { it.id == id }
    }
}

/**
 * Manages SoraiX's multi-icon launcher aliases and rotates to the next launcher icon whenever
 * the user closes/backgrounds the app so the updated icon appears before the next reopen.
 */
object AppIconManager {
    private const val PREFS_NAME = "soraix_app_icons"
    private const val KEY_ACTIVE_VARIANT = "active_variant"
    private const val KEY_AUTO_ROTATE_ON_CLOSE = "auto_rotate_on_close"

    private val _activeVariant = MutableStateFlow(AppIconVariant.SHARINGAN)
    val activeVariant: StateFlow<AppIconVariant> = _activeVariant.asStateFlow()

    private val _autoRotateOnClose = MutableStateFlow(true)
    val autoRotateOnClose: StateFlow<Boolean> = _autoRotateOnClose.asStateFlow()

    fun syncFromSystem(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val autoRotate = prefs.getBoolean(KEY_AUTO_ROTATE_ON_CLOSE, true)
        _autoRotateOnClose.value = autoRotate

        val activeFromPm = detectEnabledAlias(context)
        val saved = AppIconVariant.fromId(prefs.getString(KEY_ACTIVE_VARIANT, null))
        val resolved = activeFromPm ?: saved ?: AppIconVariant.SHARINGAN

        if (activeFromPm == null) {
            applyVariant(context, resolved)
        } else {
            prefs.edit().putString(KEY_ACTIVE_VARIANT, resolved.id).apply()
            _activeVariant.value = resolved
        }
    }

    fun isAutoRotateEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_AUTO_ROTATE_ON_CLOSE, true)
        _autoRotateOnClose.value = enabled
        return enabled
    }

    fun setAutoRotateEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_ROTATE_ON_CLOSE, enabled)
            .apply()
        _autoRotateOnClose.value = enabled
    }

    fun getCurrentVariant(context: Context): AppIconVariant {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val resolved = detectEnabledAlias(context)
            ?: AppIconVariant.fromId(prefs.getString(KEY_ACTIVE_VARIANT, null))
            ?: AppIconVariant.SHARINGAN
        _activeVariant.value = resolved
        return resolved
    }

    fun selectVariant(context: Context, variant: AppIconVariant) {
        applyVariant(context, variant)
    }

    /**
     * Advances to the next launcher icon variant when the user closes/backgrounds the app.
     * Enables the target alias BEFORE disabling prior aliases so the launcher never sees zero
     * active launcher components.
     */
    fun rotateToNextOnClose(context: Context): AppIconVariant {
        if (!isAutoRotateEnabled(context)) {
            return getCurrentVariant(context)
        }
        val current = getCurrentVariant(context)
        val entries = AppIconVariant.entries
        val next = entries[(current.ordinal + 1) % entries.size]
        applyVariant(context, next)
        return next
    }

    private fun detectEnabledAlias(context: Context): AppIconVariant? {
        val pm = context.packageManager
        val enabled = AppIconVariant.entries.filter { variant ->
            val state = runCatching {
                pm.getComponentEnabledSetting(ComponentName(context, variant.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            when (state) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> variant == AppIconVariant.SHARINGAN
                else -> false
            }
        }
        return if (enabled.size == 1) enabled.first() else null
    }

    private fun applyVariant(context: Context, target: AppIconVariant) {
        val pm = context.packageManager
        runCatching {
            // Enable target first so launcher shortcut always stays anchored
            pm.setComponentEnabledSetting(
                ComponentName(context, target.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            AppIconVariant.entries.forEach { candidate ->
                if (candidate != target) {
                    pm.setComponentEnabledSetting(
                        ComponentName(context, candidate.aliasClassName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_VARIANT, target.id)
            .apply()
        _activeVariant.value = target
    }
}
