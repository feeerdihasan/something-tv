package com.somethingtv.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.provider.Settings

/**
 * Hand-offs to the TV's own screens. Each tries TCL (BeyondTV2, Android TV 9)
 * first, then Xiaomi (MiTV-MOSR4, Google TV 11); a missing app just falls through.
 */
object TvActions {
    fun liveTv(c: Context) = launchApp(c, "com.tcl.tv") || launchApp(c, "com.mitv.livetv") ||
        launchApp(c, "com.mediatek.wwtv.tvcenter") // MediaTek TV app (e.g. TCL/iFFALCON Google TV 14)
    fun media(c: Context) = launchApp(c, "com.tcl.ui_mediaCenter") || launchApp(c, "com.xiaomi.mitv.mediaexplorer")

    // Both source menus answer the standard Android TV "view inputs" action.
    fun inputs(c: Context) = startSafely(c, Intent("com.android.tv.action.VIEW_INPUTS"))

    fun settings(c: Context) = startSafely(c, Intent(Settings.ACTION_SETTINGS))

    fun network(c: Context) = startSafely(c, Intent(Settings.ACTION_WIFI_SETTINGS)) || settings(c)

    // Picture and sleep timer: TCL's own menu, or the picture page in Xiaomi's settings.
    fun tvMenu(c: Context) =
        startSafely(c, Intent().setComponent(ComponentName("com.tcl.settings", "com.tcl.settings.MainActivity"))) ||
            startSafely(c, Intent(Settings.ACTION_DISPLAY_SETTINGS)) ||
            settings(c)

    fun appInfo(c: Context, pkg: String) =
        startSafely(c, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))

    fun screensaver(c: Context) = startSafely(c, Intent(Settings.ACTION_DREAM_SETTINGS)) || settings(c)

    /** Starts the chosen screensaver now (SystemUI's "Start now" shortcut). */
    fun dreamNow(c: Context) =
        startSafely(c, Intent().setComponent(ComponentName("com.android.systemui", "com.android.systemui.Somnambulator")))

    /** A settings page by its Settings action, falling back to the main settings screen. */
    fun page(c: Context, action: String) = startSafely(c, Intent(action)) || settings(c)
}

fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    @Suppress("DEPRECATION")
    return cm.activeNetworkInfo?.isConnected == true
}
