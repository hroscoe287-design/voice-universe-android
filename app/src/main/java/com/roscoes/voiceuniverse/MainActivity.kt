package com.roscoes.voiceuniverse

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private lateinit var status: TextView
    private val requestMic = 4101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 40, 28, 28)
        }
        fun heading(text: String, size: Float) = TextView(this).apply {
            this.text = text
            textSize = size
            setPadding(0, 0, 0, 18)
        }
        root.addView(heading("VOICE UNIVERSE", 28f))
        root.addView(heading("LIVE VOICE STUDIO • ANDROID", 13f))
        root.addView(heading("Your voice. Your effects. Your control.", 18f))
        status = heading("MICROPHONE: permission not checked\nSHIZUKU: checking is not yet available\nCALL ROUTING: device compatibility test required", 14f)
        root.addView(status)
        root.addView(Button(this).apply {
            text = "Enable microphone"
            setOnClickListener { requestMicrophone() }
        })
        root.addView(Button(this).apply {
            text = "Check Shizuku setup"
            setOnClickListener {
                status.text = "SHIZUKU SUPPORT: service integration scaffolded\nOpen Shizuku and start its service, then return here.\nCALL ROUTING: not yet verified on this phone."
            }
        })
        root.addView(heading("IMPORTANT", 16f))
        root.addView(heading("Live-call voice routing depends on Android version and the phone maker's audio system. This app will not claim a call is modified until the routing test confirms it. Emergency calls are never modified.", 13f))
        setContentView(root)
        refreshStatus()
    }

    private fun requestMicrophone() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            refreshStatus()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), requestMic)
        }
    }

    private fun refreshStatus() {
        val mic = if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) "GRANTED" else "NOT GRANTED"
        status.text = "MICROPHONE: $mic\nSHIZUKU: setup check available\nCALL ROUTING: requires device test"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestMic) refreshStatus()
    }
}
