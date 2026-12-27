package com.bob.voiceaccess

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CommandEngine {

    fun run(context: Context, phrase: String, reply: (String) -> Unit) {
        val c = phrase.lowercase().trim()

        when {
            c.contains("what") && c.contains("time") -> {
                val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                reply("The time is $time")
            }

            c.contains("flashlight on") || c.contains("torch on") || c == "flashlight" -> {
                setTorch(context, true)
                reply("Flashlight on")
            }

            c.contains("flashlight off") || c.contains("torch off") -> {
                setTorch(context, false)
                reply("Flashlight off")
            }

            c.contains("volume up") || c.contains("increase volume") -> {
                adjustVolume(context, AudioManager.ADJUST_RAISE)
                reply("Volume up")
            }

            c.contains("volume down") || c.contains("decrease volume") -> {
                adjustVolume(context, AudioManager.ADJUST_LOWER)
                reply("Volume down")
            }

            c.contains("mute") -> {
                adjustVolume(context, AudioManager.ADJUST_MUTE)
                reply("Muted")
            }

            c.startsWith("open ") -> {
                val appName = c.removePrefix("open ").trim()
                if (openApp(context, appName)) reply("Opening $appName")
                else reply("I could not find $appName")
            }

            c.contains("go home") || c == "home" -> {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                reply("Home")
            }

            c.contains("scroll down") -> {
                if (BobAccessibilityService.scrollDown()) reply("Scrolling down")
                else reply("Accessibility is not on")
            }

            c.contains("scroll up") -> {
                if (BobAccessibilityService.scrollUp()) reply("Scrolling up")
                else reply("Accessibility is not on")
            }

            c == "back" || c.contains("go back") -> {
                if (BobAccessibilityService.goBack()) reply("Back")
                else reply("Accessibility is not on")
            }

            c.startsWith("click ") || c.startsWith("tap ") -> {
                val target = c.removePrefix("click ").removePrefix("tap ").trim()
                if (BobAccessibilityService.clickText(target)) reply("Clicked $target")
                else reply("I could not find $target on screen")
            }

            else -> reply("I heard $phrase")
        }
    }

    private fun openApp(context: Context, appName: String): Boolean {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)

        val match = apps.firstOrNull {
            it.loadLabel(pm).toString().lowercase() == appName
        } ?: apps.firstOrNull {
            it.loadLabel(pm).toString().lowercase().contains(appName)
        } ?: return false

        val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            ?: return false
        launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(launch)
        return true
    }

    private fun setTorch(context: Context, on: Boolean) {
        try {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull() ?: return
            manager.setTorchMode(cameraId, on)
        } catch (e: Exception) {
        }
    }

    private fun adjustVolume(context: Context, direction: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            direction,
            AudioManager.FLAG_SHOW_UI
        )
    }
}
