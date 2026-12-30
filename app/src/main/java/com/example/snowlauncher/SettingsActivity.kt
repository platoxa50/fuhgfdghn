package com.example.snowlauncher

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
        }

        fun addSlider(
            label: String,
            max: Int,
            initial: Int,
            onChange: (Int) -> Unit
        ) {
            val title = TextView(this).apply { text = "$label: $initial" }
            val bar = SeekBar(this).apply {
                this.max = max
                progress = initial
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        title.text = "$label: $progress"
                        onChange(progress)
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                })
            }
            root.addView(title)
            root.addView(bar)
        }

        addSlider("Плотность снега (%)", 300, (SnowPrefs.density(this) * 100).toInt()) {
            SnowPrefs.prefs(this).edit().putFloat(SnowPrefs.KEY_DENSITY, it / 100f).apply()
        }

        addSlider("Ветер (-100..100)", 200, ((SnowPrefs.wind(this) + 1f) * 100).toInt()) {
            SnowPrefs.prefs(this).edit().putFloat(SnowPrefs.KEY_WIND, (it / 100f) - 1f).apply()
        }

        addSlider("Порог снегоуборщика (px)", 600, SnowPrefs.thresholdPx(this).toInt()) {
            SnowPrefs.prefs(this).edit().putFloat(SnowPrefs.KEY_THRESHOLD, it.toFloat().coerceAtLeast(60f)).apply()
        }

        addSlider("Пингвины", 10, SnowPrefs.penguinCount(this)) {
            SnowPrefs.prefs(this).edit().putInt(SnowPrefs.KEY_PENGUINS, it).apply()
        }

        val setWallpaperBtn = Button(this).apply {
            text = "Открыть выбор живых обоев"
            setOnClickListener {
                val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                    putExtra(
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName(this@SettingsActivity, SnowWallpaperService::class.java)
                    )
                }
                startActivity(intent)
            }
        }
        root.addView(setWallpaperBtn)

        val resetBtn = Button(this).apply {
            text = "Очистить сугробы сейчас"
            setOnClickListener {
                SnowPrefs.prefs(this@SettingsActivity)
                    .edit()
                    .putLong(SnowPrefs.KEY_RESET_TOKEN, System.currentTimeMillis())
                    .apply()
            }
        }
        root.addView(resetBtn)

        setContentView(root)
    }
}
