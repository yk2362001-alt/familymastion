package com.yogic.assistant
import android.content.*
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (c.getSharedPreferences("p", 0).getBoolean("auto", false))
            try { c.startForegroundService(Intent(c, AssistantService::class.java)) } catch (e: Exception) {}
    }
}
