package com.rfksgn.myprayer.core.navigation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** DIP: Allows ViewModels to open system settings screens without holding an Android Context. */
interface SystemSettingsNavigator {
    fun openAppDetailsSettings()
}

class AndroidSystemSettingsNavigator(
    private val context: Context
) : SystemSettingsNavigator {

    override fun openAppDetailsSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
