package com.cyber.superwallpaper

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("cyber_prefs", Context.MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0B0C15"))
            setPadding(64, 64, 64, 64)
        }

        val title = TextView(this).apply {
            text = "CYBERPUNK 2099\nSUPER WALLPAPER"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#00F0FF"))
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "• Плавный 3D-зум при разблокировке\n• Параллакс по гироскопу\n• Реакция на свайпы\n• Смена дня и ночи"
            textSize = 15f
            setTextColor(Color.parseColor("#B0B8D1"))
            setPadding(0, 32, 0, 48)
        }

        val modeLabel = TextView(this).apply {
            text = "Режим времени суток:"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 16)
        }

        val radioGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
            setPadding(0, 0, 0, 48)
        }

        val modes = listOf(
            "auto" to "Авто (по времени на часах)",
            "night" to "Кибер-ночь (Неон)",
            "sunset" to "Неоновый закат",
            "day" to "Туманный мегаполис (День)"
        )

        val savedMode = prefs.getString("time_mode", "auto")

        modes.forEach { (key, label) ->
            val rb = RadioButton(this).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 15f
                isChecked = (key == savedMode)
                setOnClickListener {
                    prefs.edit().putString("time_mode", key).apply()
                }
            }
            radioGroup.addView(rb)
        }

        val applyBtn = Button(this).apply {
            text = "УСТАНОВИТЬ СУПЕРОБОИ"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#0B0C15"))
            setBackgroundColor(Color.parseColor("#00F0FF"))
            setPadding(48, 32, 48, 32)
            setOnClickListener {
                try {
                    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                        putExtra(
                            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                            ComponentName(this@MainActivity, CyberWallpaperService::class.java)
                        )
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                }
            }
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(modeLabel)
        root.addView(radioGroup)
        root.addView(applyBtn)
        setContentView(root)
    }
}
