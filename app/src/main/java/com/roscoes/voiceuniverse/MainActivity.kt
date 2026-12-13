package com.roscoes.voiceuniverse

import android.Manifest
import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.IBinder
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private lateinit var status: TextView
    private var remote: ICallAudioService? = null
    private var binding = false
    private val requestMic = 4101
    private val requestShizuku = 4102

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == requestShizuku) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                connectCallService()
            } else {
                show("SHIZUKU ACCESS DENIED. Authorize Voice Universe in Shizuku and retry.")
            }
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remote = ICallAudioService.Stub.asInterface(service)
            binding = false
            show("SHIZUKU USER SERVICE CONNECTED (shell process).\nRun the route probe during an active call.")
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

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 40, 28, 28)
        }
        fun heading(text: String, size: Float) = TextView(this).apply {
            this.text = text
            textSize = size
            setPadding(0, 0, 0, 16)
        }

        root.addView(heading("VOICE UNIVERSE", 28f))
        root.addView(heading("LIVE CALL LAB • SAMSUNG / ANDROID", 13f))
        root.addView(heading("Real-time call uplink experiment", 19f))
        status = heading("MICROPHONE: checking\nSHIZUKU: not connected\nCALL ROUTE: not tested", 14f)
        root.addView(status)

        root.addView(Button(this).apply {
            text = "1 • Enable microphone"
            setOnClickListener { requestMicrophone() }
        })
        root.addView(Button(this).apply {
            text = "2 • Connect Shizuku"
            setOnClickListener { authorizeAndConnect() }
        })
        root.addView(Button(this).apply {
            text = "3 • Probe active call route"
            setOnClickListener {
                val service = remote
                if (service == null) authorizeAndConnect()
                else runRemote { service.probeCallRoute() }
            }
        })
        root.addView(Button(this).apply {
            text = "START ROBOT VOICE ON CALL"
            setOnClickListener {
                if (!hasMicrophonePermission()) {
                    requestMicrophone()
                } else {
                    val service = remote
                    if (service == null) authorizeAndConnect()
                    else runRemote { service.startLiveEffect(1) }
                }
            }
        })
        root.addView(Button(this).apply {
            text = "STOP / NATURAL VOICE BYPASS"
            setOnClickListener {
                val service = remote
                if (service == null) show("No active Shizuku bridge.")
                else runRemote { service.stopLiveEffect(); "STOPPED. Natural microphone path restored." }
            }
        })
        root.addView(heading(
            "TEST INSTRUCTIONS\n" +
            "• Start a normal call with someone who agrees to test.\n" +
            "• Keep this app open during the test.\n" +
            "• Connect Shizuku, probe the route, then start the robot effect.\n" +
            "• Ask the other person whether they hear the changed voice.\n\n" +
            "A successful AudioTrack creation does NOT prove the Samsung modem/HAL sends it to the other caller. Stop immediately if call audio behaves unexpectedly. Emergency calls are never a test target.",
            13f
        ))
        setContentView(root)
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
            show("SHIZUKU NOT RUNNING. Install/open Shizuku, start it using Wireless debugging, then retry.")
            return
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            show("REQUESTING SHIZUKU PERMISSION… approve the prompt, then tap Connect Shizuku again.")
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
        show("STARTING PRIVILEGED AUDIO SERVICE…")
        val args = Shizuku.UserServiceArgs(
            ComponentName(this, CallAudioUserService::class.java)
        ).daemon(false)
            .tag("voice_universe_call_audio")
            .version(2)
            .processNameSuffix("callaudio")
            .debuggable(BuildConfig.DEBUG)
        runCatching { Shizuku.bindUserService(args, connection) }
            .onFailure {
                binding = false
                show("COULD NOT START SHIZUKU SERVICE: ${it.message}")
            }
    }

    private fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun requestMicrophone() {
        if (hasMicrophonePermission()) {
            refreshStatus()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), requestMic)
        }
    }

    private fun refreshStatus() {
        val mic = if (hasMicrophonePermission()) "GRANTED" else "NOT GRANTED"
        show("MICROPHONE: $mic\nSHIZUKU: ${if (Shizuku.pingBinder()) "RUNNING" else "NOT RUNNING"}\nCALL ROUTE: NOT TESTED")
    }

    private fun show(message: String) {
        if (::status.isInitialized) status.text = message
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestMic) refreshStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        if (binding) {
            val args = Shizuku.UserServiceArgs(
                ComponentName(this, CallAudioUserService::class.java)
            ).daemon(false).tag("voice_universe_call_audio").version(2).processNameSuffix("callaudio")
            runCatching { Shizuku.unbindUserService(args, connection, true) }
        }
        super.onDestroy()
    }
}
