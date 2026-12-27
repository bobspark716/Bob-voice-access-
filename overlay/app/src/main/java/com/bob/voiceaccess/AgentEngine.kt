package com.bob.voiceaccess

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AgentEngine {

    @Volatile private var running = false

    fun run(context: Context, goal: String, speak: (String) -> Unit) {
        if (running) {
            speak("I still dey work on the last one")
            return
        }
        val key = context.getSharedPreferences("bob", Context.MODE_PRIVATE)
            .getString("gemini_key", "")?.trim().orEmpty()
        if (key.isEmpty()) {
            speak("Open BOB and save your AI key first")
            return
        }
        if (!BobAccessibilityService.isReady()) {
            speak("Turn on BOB accessibility first")
            return
        }

        running = true
        Thread {
            try {
                speak("Okay, I dey do am")
                var history = ""
                for (step in 1..15) {
                    val screen = BobAccessibilityService.snapshot()
                    val action = askGemini(key, goal, screen, history)
                    val type = action.optString("action")
                    val text = action.optString("text")
                    val message = action.optString("message")
                    history += "\nStep $step: $action"

                    when (type) {
                        "done", "ask" -> {
                            speak(message.ifEmpty { "Done" })
                            return@Thread
                        }
                        "speak" -> speak(message.ifEmpty { text })
                        "tap_text" -> BobAccessibilityService.tapText(text)
                        "tap_xy" -> BobAccessibilityService.tapXY(
                            action.optInt("x"), action.optInt("y")
                        )
                        "swipe" -> BobAccessibilityService.swipe(
                            action.optString("direction", "up")
                        )
                        "type" -> BobAccessibilityService.typeText(text)
                        "open_app" -> openApp(context, text)
                        "home" -> BobAccessibilityService.goHome()
                        "back" -> BobAccessibilityService.goBack()
                        "notifications" -> BobAccessibilityService.notifications()
                        "quick_settings" -> BobAccessibilityService.quickSettings()
                        "wait" -> Thread.sleep(1500)
                        else -> speak("I no understand that step")
                    }
                    Thread.sleep(1300)
                }
                speak("I don try, but I never finish am. Tell me again make I continue")
            } catch (e: Exception) {
                speak("Problem happen: " + (e.message ?: "unknown error").take(120))
            } finally {
                running = false
            }
        }.start()
    }

    private fun askGemini(
        key: String,
        goal: String,
        screen: String,
        history: String
    ): JSONObject {
        val prompt = """
You control an Android phone for the user through accessibility.
Goal: $goal

Current screen elements with tap centers:
$screen

Previous actions:$history

Choose ONLY the next single action. Reply with JSON only, no markdown.
Allowed actions:
{"action":"tap_text","text":"exact visible label"}
{"action":"tap_xy","x":100,"y":200}
{"action":"swipe","direction":"up|down|left|right"}
{"action":"type","text":"text to type"}
{"action":"open_app","text":"app name"}
{"action":"home"} {"action":"back"}
{"action":"notifications"} {"action":"quick_settings"}
{"action":"wait"}
{"action":"speak","message":"short update"}
{"action":"ask","message":"question for user"}
{"action":"done","message":"short confirmation"}

Rules: Use tap_text when label is visible. For flashlight, bluetooth, wifi, airplane mode and similar, open quick_settings first, then tap the tile. Swipe up means finger moves up and content scrolls down. Never enter passwords, PINs, or confirm payments; use ask instead. If goal is complete, use done. If same action failed twice, try another way.
""".trimIndent()

        val body = JSONObject()
            .put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(
                    JSONObject().put("text", prompt)
                ))
            ))
            .put("generationConfig", JSONObject()
                .put("temperature", 0.2)
                .put("responseMimeType", "application/json"))

        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/" +
                "gemini-flash-latest:generateContent"
        )
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 30000
        conn.readTimeout = 30000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("x-goog-api-key", key)
        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

        val code = conn.responseCode
        val response = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText().orEmpty()
        if (code !in 200..299) {
            throw Exception("AI error $code: " + response.take(160))
        }

        val text = JSONObject(response)
            .getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts")
            .getJSONObject(0).getString("text")
            .replace("```json", "").replace("```", "").trim()
        return JSONObject(text)
    }

    private fun openApp(context: Context, name: String): Boolean {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, 0)
        val match = apps.firstOrNull {
            it.loadLabel(pm).toString().equals(name, true)
        } ?: apps.firstOrNull {
            it.loadLabel(pm).toString().contains(name, true)
        } ?: return false
        val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        return true
    }
}
