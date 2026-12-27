package com.bob.voiceaccess

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.widget.Toast

object CommandEngine {
    fun execute(context: Context, raw: String, onStatus: (String) -> Unit): Boolean {
        val ok = execute(context, raw)
        onStatus(if (ok) "Done" else "I no fit do that one")
        return ok
    }
    fun execute(context: Context, raw: String): Boolean {
        var text = raw.lowercase().trim()
            .removePrefix("bob ").removePrefix("hey bob ")
            .removePrefix("please ").removePrefix("can you ")
            .removePrefix("could you ").removePrefix("i want you to ")
            .removePrefix("i want to ").trim()

        // Compound: "open whatsapp and type hello"
        val typeSplit = Regex("^(.*?) and (?:type|write) (.+)$").find(text)
        if (typeSplit != null && !text.startsWith("type") && !text.startsWith("write")) {
            execute(context, typeSplit.groupValues[1])
            val msg = typeSplit.groupValues[2]
            Handler(Looper.getMainLooper()).postDelayed({
                BobAccessibilityService.typeText(msg)
            }, 1800)
            return true
        }

        // Home
        if (text.contains("home screen") || text == "home" ||
            text.contains("go home") || text.contains("take me home") ||
            text.contains("back to home")) {
            return BobAccessibilityService.goHome()
        }

        // Back
        if (text == "back" || text.contains("go back") || text.contains("take me back")) {
            return BobAccessibilityService.goBack()
        }

        // Scroll
        if (text.contains("scroll down") || text.contains("swipe up") || text.contains("move down"))
            return BobAccessibilityService.scrollDown()
        if (text.contains("scroll up") || text.contains("swipe down") || text.contains("move up"))
            return BobAccessibilityService.scrollUp()

        // Send
        if (text == "send" || text.contains("send it") || text.contains("send the message") ||
            text.contains("press send")) {
            return BobAccessibilityService.sendMessage()
        }

        // Type / write a message
        val typeMatch = Regex(
            "^(?:type|write|enter|put)(?: a message| message| text)?(?: saying| that says|:)? (.+)$"
        ).find(text)
        if (typeMatch != null) {
            var msg = typeMatch.groupValues[1].trim()
            val sendAfter = msg.endsWith(" and send")
            if (sendAfter) msg = msg.removeSuffix(" and send").trim()
            if (msg.isBlank() || msg == "a message") {
                toast(context, "Tell me wetin make I type")
                return false
            }
            val ok = BobAccessibilityService.typeText(msg)
            if (ok && sendAfter) {
                Handler(Looper.getMainLooper()).postDelayed({
                    BobAccessibilityService.sendMessage()
                }, 600)
            }
            if (!ok) toast(context, "Tap the message box first")
            return ok
        }

        // Call somebody
        val callMatch = Regex("^(?:call|dial|phone|ring) (.+)$").find(text)
        if (callMatch != null) {
            return makeCall(context, callMatch.groupValues[1].trim())
        }

        // Tap / press / click something on screen
        val tapMatch = Regex("^(?:tap|press|click|select|choose)(?: on| the)? (.+)$").find(text)
        if (tapMatch != null) {
            return BobAccessibilityService.clickText(tapMatch.groupValues[1].trim())
        }

        // Open an app: "open whatsapp", "launch chrome", "go to settings"
        val openMatch = Regex("^(?:open|launch|start|go to) (.+)$").find(text)
        if (openMatch != null) {
            val target = openMatch.groupValues[1].trim()
            if (openApp(context, target)) return true
            return BobAccessibilityService.clickText(target)
        }

        // Last try: maybe they just named something on screen
        if (BobAccessibilityService.clickText(text)) return true

        toast(context, "I no understand: $raw")
        return false
    }

    private fun openApp(context: Context, target: String): Boolean {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        for (info in pm.queryIntentActivities(intent, 0)) {
            val label = info.loadLabel(pm).toString().lowercase()
            if (label == target || label.contains(target) || target.contains(label)) {
                val launch = pm.getLaunchIntentForPackage(info.activityInfo.packageName)
                    ?: continue
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return true
            }
        }
        return false
    }

    private fun makeCall(context: Context, who: String): Boolean {
        val digits = who.filter { it.isDigit() || it == '+' }
        val number = if (digits.count { it.isDigit() } >= 7) digits
                     else findContactNumber(context, who)
        if (number == null) {
            toast(context, "I no find $who for contacts")
            return false
        }
        val uri = Uri.parse("tel:$number")
        return try {
            context.startActivity(Intent(Intent.ACTION_CALL, uri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, uri)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (e2: Exception) { false }
        }
    }

    private fun findContactNumber(context: Context, name: String): String? {
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$name%"), null
            )
            cursor?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (e: Exception) { null }
    }

    private fun toast(context: Context, msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }
}
