package com.roscoes.voiceuniverse

import android.Manifest
import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.IBinder
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private lateinit var status: TextView
    private lateinit var presetSpinner: Spinner
    private var pitchSemitones = 0
    private lateinit var pitchLabel: TextView
    private val effects = VoiceEffectsEngine()
    private var remote: ICallAudioService? = null
    private var binding = false
    private val requestMic = 4101
    private val requestShizuku = 4102

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == requestShizuku) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) connectCallService()
            else show("SHIZUKU ACCESS DENIED. Authorize Voice Universe in Shizuku and retry.")
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remote = ICallAudioService.Stub.asInterface(service)
            binding = false
            show("SHIZUKU BRIDGE CONNECTED. Probe during a consenting active call.")
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            remote = null
            binding = false
            show("SHIZUKU USER SERVICE DISCONNECTED.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(26, 34, 26, 30)
        }
        fun heading(text: String, size: Float) = TextView(this).apply {
            this.text = text
            textSize = size
            setPadding(0, 0, 0, 12)
        }
        fun button(label: String, action: () -> Unit) {
            page.addView(Button(this).apply {
                text = label
                setOnClickListener { action() }
            }, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        page.addView(heading("VOICE UNIVERSE", 29f))
        page.addView(heading("VOICE STUDIO • LIVE CALL LAB", 14f))
        page.addView(heading("Choose a voice effect", 20f))
        presetSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                VoicePreset.values().map { "${it.title} — ${it.description}" }
            )
        }
        page.addView(presetSpinner)
        pitchLabel = heading("PITCH SHIFT: 0 SEMITONES", 14f)
        page.addView(pitchLabel)
        page.addView(SeekBar(this).apply {
            max = 24
            progress = 12
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    pitchSemitones = progress - 12
                    pitchLabel.text = "PITCH SHIFT: " + (if (pitchSemitones > 0) "+" else "") + pitchSemitones + " SEMITONES"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
        button("START LIVE VOICE PREVIEW") {
            if (!hasMicrophonePermission()) requestMicrophone()
            else {
                val preset = VoicePreset.values()[presetSpinner.selectedItemPosition]
                effects.start(preset, pitchSemitones) { message -> runOnUiThread { show(message) } }
            }
        }
        button("STOP VOICE PREVIEW") {
            effects.stop()
            show("VOICE PREVIEW STOPPED.")
        }
        page.addView(heading(
            "Headphones recommended to prevent speaker feedback. These are original sound designs, not recordings or unauthorized copies of real people's voices.",
            12f
        ))
        page.addView(heading("COVER LAB • ORIGINAL VOCAL STYLES", 19f))
        page.addView(heading("Use your own vocal performance with the original styles and semitone pitch control above. AI celebrity conversion, song-file import, and export are not included yet.", 12f))
        page.addView(heading("VOICE PRESET LIBRARY", 19f))
        VoicePreset.values().forEach { preset ->
            page.addView(heading("• ${preset.title}: ${preset.description}", 13f))
        }

        page.addView(heading("REQUESTED VOICE ROSTER • ${VoiceCatalog.profiles.size} PROFILES", 19f))
        val namedVoiceSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                VoiceCatalog.profiles.map { "${it.name} • ${it.group}" }
            )
        }
        page.addView(namedVoiceSpinner)
        button("TRY SELECTED ROSTER STYLE") {
            val profile = VoiceCatalog.profiles[namedVoiceSpinner.selectedItemPosition]
            val styleIndex = namedVoiceSpinner.selectedItemPosition % VoicePreset.values().size
            presetSpinner.setSelection(styleIndex)
            val selectedStyle = VoicePreset.values()[styleIndex]
            if (!hasMicrophonePermission()) {
                show("Selected ${profile.name} • original style: ${selectedStyle.title}. Grant microphone permission to audition it.")
                requestMicrophone()
            } else {
                effects.start(selectedStyle, pitchSemitones) { message ->
                    runOnUiThread { show("${profile.name} • ORIGINAL STYLE: ${selectedStyle.title}\n$message") }
                }
            }
        }
        button("STOP ROSTER VOICE PREVIEW") {
            effects.stop()
            show("ROSTER VOICE PREVIEW STOPPED.")
        }
        page.addView(heading(
            "Every roster name can now audition one of the built-in original styles, cycling through the style library. These are testable sound effects, not individual celebrity voice models or exact impressions. Real-person models require authorization.",
            12f
        ))

        page.addView(heading("LIVE CALL ROUTING", 21f))
        status = heading("MICROPHONE: checking\nSHIZUKU: not connected\nCALL ROUTE: not verified", 13f)
        page.addView(status)
        button("ENABLE MICROPHONE") { requestMicrophone() }
        button("CONNECT SHIZUKU") { authorizeAndConnect() }
        button("PROBE ACTIVE CALL ROUTE") {
            val service = remote
            if (service == null) authorizeAndConnect()
            else runRemote { service.probeCallRoute() }
        }
        button("START EXPERIMENTAL CALL ROBOT EFFECT") {
            if (!hasMicrophonePermission()) requestMicrophone()
            else {
                val service = remote
                if (service == null) authorizeAndConnect()
                else runRemote { service.startLiveEffect(1) }
            }
        }
        button("STOP CALL EFFECT / NATURAL VOICE") {
            val service = remote
            if (service == null) show("No active Shizuku bridge.")
            else runRemote { service.stopLiveEffect(); "CALL EFFECT STOPPED." }
        }
        page.addView(heading(
            "IMPORTANT: the preview changes audio played by this app. It does not automatically change cellular calls or another app's microphone. The Shizuku call route is experimental and may be blocked by Samsung's audio hardware. A separate Voice Universe internet-calling mode is the dependable software route because the app owns that call's microphone and outgoing audio. Emergency calls are never modified.",
            12f
        ))
        setContentView(ScrollView(this).apply { addView(page) })
        refreshStatus()
    }

    private fun runRemote(action: () -> String) {
        Thread {
            val result = runCatching { action() }
                .getOrElse { "CALL AUDIO ERROR: ${it.javaClass.simpleName}: ${it.message}" }
            runOnUiThread { show(result) }
        }.start()
    }

    private fun authorizeAndConnect() {
        if (!Shizuku.pingBinder()) {
            show("SHIZUKU NOT RUNNING. Start Shizuku with Wireless debugging, then retry.")
            return
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            show("Approve the Shizuku permission prompt, then tap Connect Shizuku again.")
            Shizuku.requestPermission(requestShizuku)
            return
        }
        connectCallService()
    }

    private fun connectCallService() {
        if (remote != null || binding) return
        if (!Shizuku.pingBinder()) {
            show("SHIZUKU SERVICE IS NOT RUNNING.")
            return
        }
        binding = true
        show("STARTING PRIVILEGED CALL AUDIO SERVICE…")
        val args = Shizuku.UserServiceArgs(ComponentName(this, CallAudioUserService::class.java))
            .daemon(false).tag("voice_universe_call_audio").version(2)
            .processNameSuffix("callaudio")
        runCatching { Shizuku.bindUserService(args, connection) }
            .onFailure { binding = false; show("SHIZUKU SERVICE ERROR: ${it.message}") }
    }

    private fun hasMicrophonePermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun requestMicrophone() {
        if (hasMicrophonePermission()) refreshStatus()
        else ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), requestMic)
    }

    private fun refreshStatus() {
        val mic = if (hasMicrophonePermission()) "GRANTED" else "NOT GRANTED"
        show("MICROPHONE: $mic\nSHIZUKU: ${if (Shizuku.pingBinder()) "RUNNING" else "NOT RUNNING"}\nCALL ROUTE: NOT VERIFIED")
    }

    private fun show(message: String) {
        if (::status.isInitialized) status.text = message
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestMic) refreshStatus()
    }

    override fun onDestroy() {
        effects.stop()
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        if (binding) {
            val args = Shizuku.UserServiceArgs(ComponentName(this, CallAudioUserService::class.java))
                .daemon(false).tag("voice_universe_call_audio").version(2).processNameSuffix("callaudio")
            runCatching { Shizuku.unbindUserService(args, connection, true) }
        }
        super.onDestroy()
    }
}
