package com.omnix.luarc

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Context

class SettingsActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("luarc_settings", Context.MODE_PRIVATE)
    }

    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 30, 24, 24)
            setBackgroundColor(Color.rgb(12, 17, 29))
        }

        val scroll = ScrollView(this)
        scroll.addView(root)

        setContentView(scroll)

        addTitle("LUARC SETTINGS")
        addSubtitle("Customize your analysis experience")

        addSection("ENGINE")

        addSlider(
            "Analysis depth",
            "analysis_depth",
            8, 30, 16
        )

        addSlider(
            "Engine threads",
            "engine_threads",
            1, 8, 2
        )

        addSlider(
            "Engine hash memory (MB)",
            "engine_hash",
            16, 512, 128
        )

        addSection("OVERLAY")

        addSwitch("Show evaluation bar", "show_eval", true)
        addSwitch("Show move arrows", "show_arrows", true)
        addSwitch("Show statistics", "show_stats", true)
        addSwitch("Draggable overlay", "draggable_overlay", true)

        addSlider(
            "Overlay opacity",
            "overlay_opacity",
            30, 100, 95
        )

        addSection("APPEARANCE")

        addSwitch("Dark theme", "dark_theme", true)
        addSwitch("Animations", "animations", true)

        addSection("NOTIFICATIONS")

        addSwitch("Sound effects", "sound_effects", false)
        addSwitch("Analysis notifications", "analysis_notifications", true)

        addSection("DATA")

        addButton("Reset settings") {
            prefs.edit().clear().apply()
            recreate()
        }

        addButton("Back") {
            finish()
        }
    }

    private fun addTitle(text: String) {
        root.addView(TextView(this).apply {
            this.text = text
            textSize = 25f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
    }

    private fun addSubtitle(text: String) {
        root.addView(TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 24)
        })
    }

    private fun addSection(text: String) {
        root.addView(TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(Color.rgb(60, 210, 190))
            setPadding(0, 22, 0, 10)
        })
    }

    private fun addSwitch(
        label: String,
        key: String,
        default: Boolean
    ) {
        val control = Switch(this).apply {
            text = label
            textSize = 15f
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean(key, default)

            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(key, checked).apply()
            }
        }

        root.addView(control)
    }

    private fun addSlider(
        label: String,
        key: String,
        min: Int,
        max: Int,
        default: Int
    ) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 12, 0, 12)
        }

        val currentValue = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
        }

        val slider = SeekBar(this).apply {
            this.max = max - min
            progress = (
                prefs.getInt(key, default) - min
            ).coerceIn(0, max - min)
        }

        fun update(value: Int) {
            currentValue.text = "$label: $value"
            prefs.edit().putInt(key, value).apply()
        }

        update(slider.progress + min)

        slider.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    update(progress + min)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}

                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            }
        )

        container.addView(currentValue)
        container.addView(slider)
        root.addView(container)
    }

    private fun addButton(
        label: String,
        action: () -> Unit
    ) {
        root.addView(Button(this).apply {
            text = label
            setOnClickListener { action() }
        })
    }
}
