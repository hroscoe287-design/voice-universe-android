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
import android.widget.GridLayout
import android.view.Gravity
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
    private var pendingRosterPreset: VoicePreset? = null
    private var pendingRosterName: String? = null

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

        page.addView(heading("VOICE ROSTER • TAP A PICTURE TO FETCH", 19f))
        val fetchStatus = heading("🐕 VOICE FETCH DOG: READY — TAP ANY PROFILE", 14f)
        page.addView(fetchStatus)
        val fetchDog = heading("🐕", 32f)
        page.addView(fetchDog)
        val rosterGrid = GridLayout(this).apply {
            columnCount = 2
            useDefaultMargins = true
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }
        VoiceCatalog.profiles.forEachIndexed { index, profile ->
            val styleIndex = index % VoicePreset.values().size
            val selectedStyle = VoicePreset.values()[styleIndex]
            val initials = profile.name.split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.take(1).uppercase() }
            val tile = TextView(this).apply {
                text = "🐕 🎙️\n$initials\n${profile.name}\nTAP TO FETCH"
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(10, 16, 10, 16)
                minHeight = 116
                isClickable = true
                isFocusable = true
                setBackgroundResource(android.R.drawable.btn_default)
                contentDescription = "Fetch original voice style for ${profile.name}"
                setOnClickListener {
                    fetchStatus.text = "🐕 FETCHING ${profile.name.uppercase()}’S VOICE STYLE…"
                    fetchDog.translationX = -80f
                    fetchDog.animate().translationX(80f).setDuration(450).withEndAction {
                        fetchDog.animate().translationX(0f).setDuration(450).start()
                    }.start()
                    presetSpinner.setSelection(styleIndex)
                    window.decorView.post {
                        fetchStatus.text = "🐕 FETCHED! ${profile.name} → ${selectedStyle.title}. STARTING PREVIEW…"
                        if (!hasMicrophonePermission()) {
                            pendingRosterPreset = selectedStyle
                            pendingRosterName = profile.name
                            requestMicrophone()
                        } else {
                            startRosterPreview(profile.name, selectedStyle, fetchStatus)
                        }
                    }
                }
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = ViewGroup.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(5, 5, 5, 5)
            }
            rosterGrid.addView(tile, params)
        }
        page.addView(rosterGrid)
        button("STOP FETCHED VOICE PREVIEW") {
            effects.stop()
            pendingRosterPreset = null
            pendingRosterName = null
            fetchStatus.text = "🐕 VOICE PREVIEW STOPPED — DOG IS READY TO FETCH AGAIN"
            show("ROSTER VOICE PREVIEW STOPPED.")
        }
        page.addView(heading(
            "Tap a profile tile and the dog fetches its mapped original sound style, selects it, and starts the microphone preview. These are original effects, not celebrity voice replicas. A near-identical real-person voice can only be enabled with that person's authorization or a properly licensed model.",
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

    private fun findFetchStatusView(): TextView {
        val root = window.decorView.findViewById<android.view.ViewGroup>(android.R.id.content)
        fun search(view: android.view.View): TextView? {
            if (view is TextView && view.text.toString().startsWith("🐕")) return view
            if (view is android.view.ViewGroup) {
                for (i in 0 until view.childCount) search(view.getChildAt(i))?.let { return it }
            }
            return null
        }
        return search(root) ?: TextView(this)
    }

    private fun startRosterPreview(profileName: String, preset: VoicePreset, fetchStatus: TextView) {
        fetchStatus.text = "🐕 FETCH COMPLETE — PREVIEWING ${profileName.uppercase()}’S MAPPED STYLE: ${preset.title}"
        effects.start(preset, pitchSemitones) { message ->
            runOnUiThread {
                fetchStatus.text = "🐕 ${profileName.uppercase()} • ${preset.title}\n$message"
                show(message)
            }
        }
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
        if (requestCode == requestMic) {
            refreshStatus()
            val preset = pendingRosterPreset
            val profileName = pendingRosterName
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED && preset != null && profileName != null) {
                val fetchStatus = findFetchStatusView()
                startRosterPreview(profileName, preset, fetchStatus)
                pendingRosterPreset = null
                pendingRosterName = null
            }
        }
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
