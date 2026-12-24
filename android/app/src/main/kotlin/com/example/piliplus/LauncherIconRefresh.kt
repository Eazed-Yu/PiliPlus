package com.example.piliplus

import android.content.BroadcastReceiver
import android.content.ComponentCallbacks
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration

internal object LauncherIconRefresh {
    private var watching = false

    fun onResume(context: Context) {
        watch(context)
        // Cached processes may miss or defer configuration changes.
        refresh(context, context.resources.configuration)
    }

    private fun watch(context: Context) {
        if (watching) return
        watching = true
        context.registerComponentCallbacks(object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                refresh(context, newConfig)
            }

            override fun onLowMemory() = Unit
        })
        // Some devices defer callbacks for stopped activities. This protected
        // system broadcast can also reach a running background process.
        context.registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                refresh(context, context.resources.configuration)
            }
        }, IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED))
    }

    private fun refresh(context: Context, config: Configuration) {
        // Both states keep MainActivity enabled. Changing the explicit state
        // lets PackageManager notify launchers without replacing the shortcut.
        val target = when (config.uiMode and Configuration.UI_MODE_NIGHT_MASK) {
            Configuration.UI_MODE_NIGHT_YES -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            Configuration.UI_MODE_NIGHT_NO -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            else -> return
        }
        val component = ComponentName(context, MainActivity::class.java)
        val pm = context.packageManager
        try {
            val current = pm.getComponentEnabledSetting(component)
            if (current == target) return
            if (current != PackageManager.COMPONENT_ENABLED_STATE_DEFAULT &&
                current != PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            ) return
            pm.setComponentEnabledSetting(component, target, PackageManager.DONT_KILL_APP)
        } catch (_: SecurityException) {
            // Device policy may prevent component changes.
        }
    }
}
