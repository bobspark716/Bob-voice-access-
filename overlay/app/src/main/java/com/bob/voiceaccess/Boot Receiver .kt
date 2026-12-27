package com.bob.voiceaccess

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_USER_UNLOCKED) return

        val on = context.getSharedPreferences("bob", Context.MODE_PRIVATE)
            .getBoolean("voice_on", false)
        if (!on) return

        try {
            VoiceForegroundService.start(context)
        } catch (e: Exception) {
            // Android may block microphone service from boot.
            // BobAccessibilityService will start it after unlock if enabled.
        }
    }
}
