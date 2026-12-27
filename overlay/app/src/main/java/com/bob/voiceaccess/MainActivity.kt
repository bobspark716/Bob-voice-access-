package com.bob.voiceaccess

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "BOB Voice Access"
            textSize = 28f
            gravity = Gravity.CENTER
        }

        val status = TextView(this).apply {
            text = "Tap Start, allow microphone, then speak a command.\nExamples: Open WhatsApp, Scroll down, Go back, Flashlight on"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 32)
        }

        val startButton = Button(this).apply {
            text = "Start BOB"
            setOnClickListener { requestPermissionsAndStart() }
        }

        val stopButton = Button(this).apply {
            text = "Stop BOB"
            setOnClickListener {
                VoiceForegroundService.stop(this@MainActivity)
                Toast.makeText(this@MainActivity, "BOB stopped", Toast.LENGTH_SHORT).show()
            }
        }

        val accessibilityButton = Button(this).apply {
            text = "Open Accessibility Settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val prefs = getSharedPreferences("bob", MODE_PRIVATE)
        val keyInput = EditText(this).apply {
            hint = "Paste Gemini API key"
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs.getString("gemini_key", ""))
        }
        val saveKeyButton = Button(this).apply {
            text = "Save AI Key"
            setOnClickListener {
                prefs.edit()
                    .putString("gemini_key", keyInput.text.toString().trim())
                    .apply()
                Toast.makeText(
                    this@MainActivity,
                    "AI key saved for this phone",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        
        layout.addView(title)
        layout.addView(status)
        layout.addView(startButton)
        layout.addView(stopButton)
        layout.addView(accessibilityButton);layout.addView(keyInput)
layout.addView(saveKeyButton)
        setContentView(layout)
    }

    private fun requestPermissionsAndStart() {
        val permissions = mutableListOf<String>()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (permissions.isEmpty()) {
            startBob()
        } else {
            requestPermissions(permissions.toTypedArray(), 100)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            startBob()
        } else {
            Toast.makeText(this, "Microphone permission is needed", Toast.LENGTH_LONG).show()
        }
    }

    private fun startBob() {
        VoiceForegroundService.start(this)
        Toast.makeText(this, "BOB is listening", Toast.LENGTH_SHORT).show()
    }
}
