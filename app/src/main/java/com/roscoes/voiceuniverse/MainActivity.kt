package com.roscoes.voiceuniverse

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class MainActivity : ComponentActivity() {
    private lateinit var status: TextView
    private lateinit var dog: TextView
    private lateinit var presetSpinner: Spinner
    private lateinit var pitchLabel: TextView
    private lateinit var sampleDetails: TextView
    private var pitchSemitones = 0
    private val effects = VoiceEffectsEngine()
    private val requestMic = 4101
    private var pendingPreset: VoicePreset? = null
    private var pendingName: String? = null
    private var pendingStatus: TextView? = null
    private val bg = Color.rgb(8, 10, 19)
    private val panel = Color.rgb(20, 25, 41)
    private val pink = Color.rgb(255, 67, 139)
    private val cyan = Color.rgb(75, 225, 225)
    private val muted = Color.rgb(164, 174, 198)
    private val white = Color.rgb(246, 247, 252)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 20, 18, 28)
            setBackgroundColor(bg)
        }
        fun text(value: String, size: Float, color: Int = white, bold: Boolean = false) =
            TextView(this).apply {
                this.text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, Typeface.BOLD)
            }
        fun card(): GradientDrawable = GradientDrawable().apply {
            setColor(panel); cornerRadius = 22f
            setStroke(1, Color.rgb(43, 51, 75))
        }
        fun section(title: String, subtitle: String? = null) {
            page.addView(text(title, 18f, white, true).apply { setPadding(2, 22, 2, 5) })
            if (subtitle != null) page.addView(text(subtitle, 12f, muted).apply { setPadding(2, 0, 2, 10) })
        }
        fun actionButton(label: String, primary: Boolean = false, action: () -> Unit): Button {
            return Button(this).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                setTextColor(if (primary) Color.WHITE else white)
                background = GradientDrawable().apply {
                    setColor(if (primary) pink else Color.rgb(39, 47, 69))
                    cornerRadius = 30f
                }
                setOnClickListener { action() }
            }
        }

        page.addView(text("VOICE UNIVERSE", 28f, white, true))
        page.addView(text("THE VOICE FETCH LAB  •  DANTE-LEVEL SOUND CONTROL", 10f, cyan, true).apply {
            setPadding(1, 3, 1, 16)
        })

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = card()
            setPadding(16, 16, 16, 16)
        }
        hero.addView(text("PICK A FACE. THE DOG FETCHES THE SOUND.", 16f, white, true))
        hero.addView(text("Tap any profile below. Your fetch dog runs out, loads its mapped original voice style, then returns ready to play.", 12f, muted).apply {
            setPadding(0, 7, 0, 12)
        })
        val dogRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        dog = text("🐕", 42f)
        dogRow.addView(dog)
        val dogWords = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(12, 0, 0, 0) }
        dogWords.addView(text("VOICE FETCH DOG", 12f, cyan, true))
        status = text("READY • CHOOSE A PROFILE", 13f, white, true)
        dogWords.addView(status)
        dogRow.addView(dogWords)
        hero.addView(dogRow)
        sampleDetails = text("ONLINE SAMPLE SEARCH • LICENSE CHECK BEFORE USE", 11f, muted).apply { setPadding(0, 12, 0, 0) }
        hero.addView(sampleDetails)
        page.addView(hero)

        section("VOICE STYLE PROFILES", "The dog searches for reusable audio references, checks the file license, then loads an original AI-style preset. No celebrity voice cloning.")
        val search = EditText(this).apply {
            hint = "Search the voice roster"
            setHintTextColor(muted); setTextColor(white); textSize = 14f
            setSingleLine(true)
            background = GradientDrawable().apply {
                setColor(panel); cornerRadius = 16f
                setStroke(1, Color.rgb(55, 65, 90))
            }
            setPadding(16, 12, 16, 12)
        }
        page.addView(search)
        val roster = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val profiles = VoiceCatalog.profiles
        fun mappedPreset(index: Int): VoicePreset {
            val group = profiles[index].group.lowercase()
            return when {
                "fictional" in group -> VoicePreset.JIGSAW
                "comedy" in group -> VoicePreset.CARTOON_SPARK
                "narrator" in group -> VoicePreset.DEEP_NARRATOR
                "podcast" in group -> VoicePreset.HYPE_HOST
                "music" in group -> VoicePreset.GRAVEL_MC
                "public" in group -> VoicePreset.DEEP_NARRATOR
                else -> VoicePreset.SMOOTH_CROONER
            }
        }
        val profileViews = mutableListOf<Pair<String, View>>()
        profiles.forEachIndexed { index, profile ->
            val preset = mappedPreset(index)
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = card()
                setPadding(10, 10, 10, 10)
            }
            val portrait = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(88, 106)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = GradientDrawable().apply {
                    setColor(Color.rgb(37, 45, 68)); cornerRadius = 16f
                }
                setImageResource(android.R.drawable.ic_menu_camera)
            }
            tile.addView(portrait)
            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(12, 0, 5, 0)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            info.addView(text(profile.name, 15f, white, true))
            info.addView(text(profile.group, 10f, muted).apply { setPadding(0, 3, 0, 5) })
            info.addView(text("STYLE  •  ${preset.title.uppercase()}", 10f, cyan, true))
            info.addView(text("TAP TO FETCH  ↗", 10f, pink, true).apply { setPadding(0, 7, 0, 0) })
            tile.addView(info)
            tile.setOnClickListener {
                presetSpinner.setSelection(VoicePreset.values().indexOf(preset))
                status.text = "🐕 SEARCHING ONLINE FOR ${profile.name.uppercase()}…"
                sampleDetails.text = "SEARCHING COMMONS AUDIO • CHECKING REUSE LICENSE"
                dog.animate().translationX(115f).setDuration(300).start()
                Thread {
                    val sample = runCatching { VoiceSampleFetcher.fetchReusableSample(profile.name) }.getOrNull()
                    runOnUiThread {
                        status.text = if (sample == null) {
                            "NO CLEARED SAMPLE • ORIGINAL PRESET READY"
                        } else {
                            "SAMPLE FOUND • ORIGINAL STYLE READY"
                        }
                        sampleDetails.text = if (sample == null) {
                            "No audio with a clearly reusable file license was found. Loaded the original ${preset.title} preset instead."
                        } else {
                            "REFERENCE: ${sample.title}\\nCREATOR: ${sample.creator}\\nLICENSE: ${sample.license}\\nSOURCE: Wikimedia Commons\\nThe recording is a broad acoustic reference only; the loaded voice remains an original preset."
                        }
                        dog.animate().translationX(0f).setDuration(350).start()
                        if (!hasMicrophonePermission()) {
                            pendingPreset = preset; pendingName = profile.name; pendingStatus = status
                            requestMicrophone()
                        } else {
                            status.text = status.text.toString() + " • ${preset.title.uppercase()}"
                        }
                    }
                }.start()
            }
            val outer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 0, 0, 9)
                addView(tile)
            }
            roster.addView(outer)
            profileViews.add(profile.name.lowercase() to outer)
            loadCommonsPortrait(profile.name, portrait)
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s.toString().trim().lowercase()
                profileViews.forEach { (name, view) ->
                    view.visibility = if (q.isEmpty() || name.contains(q)) View.VISIBLE else View.GONE
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        page.addView(roster)

        section("VOICE CONTROL DECK", "Fine-tune your selected original voice effect.")
        presetSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                VoicePreset.values().map { "${it.title} — ${it.description}" })
        }
        page.addView(presetSpinner)
        pitchLabel = text("PITCH SHIFT  •  0 SEMITONES", 12f, cyan, true)
        page.addView(pitchLabel.apply { setPadding(2, 12, 2, 0) })
        page.addView(SeekBar(this).apply {
            max = 24; progress = 12
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    pitchSemitones = progress - 12
                    pitchLabel.text = "PITCH SHIFT  •  " + (if (pitchSemitones > 0) "+" else "") + pitchSemitones + " SEMITONES"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(actionButton("▶  PLAY PREVIEW", true) {
            if (!hasMicrophonePermission()) requestMicrophone()
            else effects.start(VoicePreset.values()[presetSpinner.selectedItemPosition], pitchSemitones) { msg -> runOnUiThread { status.text = msg } }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        controls.addView(actionButton("■  STOP", false) {
            effects.stop(); status.text = "DOG READY • PREVIEW STOPPED"
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        page.addView(controls)

        page.addView(text("AI-generated original presets use broad vocal traits such as depth, rasp, brightness and delivery. A public recording is not permission to clone its speaker. Headphones recommended.", 11f, muted).apply {
            setPadding(4, 16, 4, 8)
        })
        page.addView(text("LIVE CALL LAB", 18f, white, true).apply { setPadding(2, 18, 2, 4) })
        page.addView(text("This build previews processed microphone audio inside the app. It does not replace audio in ordinary cellular calls; that requires a separate in-app internet calling system.", 12f, muted))
        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun loadCommonsPortrait(name: String, target: ImageView) {
        Thread {
            try {
                val query = URLEncoder.encode("filetype:bitmap $name", "UTF-8")
                val api = URL("https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=$query&gsrnamespace=6&gsrlimit=1&prop=imageinfo&iiprop=url&iiurlwidth=360&format=json")
                val conn = api.openConnection() as HttpURLConnection
                conn.connectTimeout = 7000; conn.readTimeout = 7000
                conn.setRequestProperty("User-Agent", "VoiceUniverseAndroid/1.0 (portrait thumbnails)")
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val pages = json.optJSONObject("query")?.optJSONObject("pages")
                val first = pages?.keys()?.asSequence()?.firstOrNull()
                val imageUrl = first?.let { pages.optJSONObject(it)?.optJSONArray("imageinfo")?.optJSONObject(0)?.optString("thumburl") }
                if (!imageUrl.isNullOrBlank()) {
                    val imageConn = URL(imageUrl).openConnection() as HttpURLConnection
                    imageConn.connectTimeout = 7000; imageConn.readTimeout = 7000
                    val bitmap = BitmapFactory.decodeStream(imageConn.inputStream)
                    runOnUiThread { if (bitmap != null) target.setImageBitmap(bitmap) }
                    imageConn.disconnect()
                }
                conn.disconnect()
            } catch (_: Exception) { }
        }.start()
    }

    private fun startRosterPreview(name: String, preset: VoicePreset, label: TextView) {
        effects.start(preset, pitchSemitones) { message ->
            runOnUiThread { label.text = "🐕 $name • ${preset.title}\n$message" }
        }
    }
    private fun hasMicrophonePermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    private fun requestMicrophone() {
        if (!hasMicrophonePermission()) ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), requestMic)
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestMic) {
            val preset = pendingPreset; val name = pendingName; val label = pendingStatus
            pendingPreset = null; pendingName = null; pendingStatus = null
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED && preset != null && name != null && label != null)
                startRosterPreview(name, preset, label)
            else status.text = "MICROPHONE PERMISSION NEEDED • DOG READY"
        }
    }
    override fun onDestroy() { effects.stop(); super.onDestroy() }
}
