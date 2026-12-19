package com.somethingtv.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.util.Log

data class Channel(val id: Long, val number: String, val name: String)

data class Programme(val title: String, val startMs: Long, val endMs: Long)

/** Channels from the TV's channel database (filled by a channel scan). Empty when nothing is scanned. */
fun loadChannels(context: Context): List<Channel> = try {
    context.contentResolver.query(
        TvContract.Channels.CONTENT_URI,
        arrayOf(TvContract.Channels._ID, TvContract.Channels.COLUMN_DISPLAY_NUMBER, TvContract.Channels.COLUMN_DISPLAY_NAME),
        // No selection: Android 14 refuses selections on channels for apps that are not system apps.
        null, null, null,
    )?.use { c ->
        buildList { while (c.moveToNext()) add(Channel(c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: "")) }
    }.orEmpty().sortedWith(compareBy({ it.number.toIntOrNull() ?: Int.MAX_VALUE }, { it.number }))
} catch (e: Exception) {
    Log.w("SomethingTV", "cannot read channels", e)
    emptyList()
}

/** Programmes on [channel] overlapping [startMs, endMs). */
fun loadProgrammes(context: Context, channel: Long, startMs: Long, endMs: Long): List<Programme> = try {
    context.contentResolver.query(
        TvContract.buildProgramsUriForChannel(channel, startMs, endMs),
        arrayOf(TvContract.Programs.COLUMN_TITLE, TvContract.Programs.COLUMN_START_TIME_UTC_MILLIS, TvContract.Programs.COLUMN_END_TIME_UTC_MILLIS),
        null, null, TvContract.Programs.COLUMN_START_TIME_UTC_MILLIS,
    )?.use { c ->
        buildList { while (c.moveToNext()) add(Programme(c.getString(0) ?: "", c.getLong(1), c.getLong(2))) }
    }.orEmpty()
} catch (e: Exception) {
    emptyList()
}

object ChannelActions {
    /** TCL's TV app tunes to a channel URI. */
    fun watch(c: Context, channel: Long) = startSafely(c, Intent(Intent.ACTION_VIEW, TvContract.buildChannelUri(channel)))

    fun scan(c: Context) =
        startSafely(c, Intent("com.tcl.tv.action.TV_AUTO_SCAN").setComponent(ComponentName("com.tcl.tv", "com.tcl.tv.chscan.AutoScanActivity"))) ||
            tunerSetup(c) ||
            TvActions.liveTv(c)

    /** The antenna tuner's own setup screen, where channels are scanned (e.g. MediaTek TVs). */
    private fun tunerSetup(c: Context): Boolean {
        val tuners = c.getSystemService(TvInputManager::class.java)?.tvInputList.orEmpty()
            .filter { it.type == TvInputInfo.TYPE_TUNER }
        for (tuner in tuners) {
            val intent = tuner.createSetupIntent() ?: continue
            if (startSafely(c, intent)) return true
        }
        return false
    }
}
