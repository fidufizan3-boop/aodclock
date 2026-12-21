package com.example.aod

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val labels = arrayOf("10 സെക്കൻഡ്", "30 സെക്കൻഡ്", "1 മിനിറ്റ്", "5 മിനിറ്റ്", "തൊടുന്നത് വരെ / പവർ ബട്ടൺ വരെ")
    private val values = intArrayOf(10, 30, 60, 300, 0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("aod", MODE_PRIVATE)
        val pad = (16 * resources.displayMetrics.density).toInt()

        fun label(text: String) = TextView(this).apply {
            this.text = text
            textSize = 16f
            setPadding(0, pad / 2, 0, pad / 2)
        }

        fun button(text: String, action: () -> Unit) = Button(this).apply {
            this.text = text
            setOnClickListener { action() }
        }

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        column.addView(label("AOD Clock\n\nസ്ക്രീൻ ഓഫ് ആകുമ്പോൾ കറുത്ത സ്ക്രീനിൽ സമയം കാണിക്കും. ലോക്ക് തുറന്നാൽ ഒരിക്കലും വരില്ല. പരസ്യങ്ങൾ ഇല്ല."))

        column.addView(label("എത്ര നേരം കാണിക്കണം:"))
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        val saved = prefs.getInt("sec", 30)
        spinner.setSelection(values.indexOf(saved).coerceAtLeast(0))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                prefs.edit().putInt("sec", values[position]).apply()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        column.addView(spinner)

        column.addView(button("START") {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            }
            prefs.edit().putBoolean("enabled", true).apply()
            startForegroundService(Intent(this, AodService::class.java))
            Toast.makeText(this, "AOD ഓൺ ആക്കി", Toast.LENGTH_SHORT).show()
        })
        column.addView(button("STOP") {
            prefs.edit().putBoolean("enabled", false).apply()
            stopService(Intent(this, AodService::class.java))
            Toast.makeText(this, "AOD ഓഫ് ആക്കി", Toast.LENGTH_SHORT).show()
        })
        column.addView(button("പ്രിവ്യൂ (ഇപ്പോൾ കാണിക്കുക)") {
            startActivity(Intent(this, AodActivity::class.java))
        })

        column.addView(label("\nഇത് ഒരു തവണ സെറ്റ് ചെയ്യണം (MIUI ആപ്പുകളെ നിർത്തിക്കളയും):"))
        column.addView(button("1. Overlay / pop-up permission") {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        })
        column.addView(button("2. Battery: No restrictions") {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:$packageName")
                    )
                )
            } catch (_: Exception) {
                openAppInfo()
            }
        })
        column.addView(button("3. App info (Autostart, Lock screen കാണിക്കുക)") { openAppInfo() })

        setContentView(ScrollView(this).apply { addView(column) })
    }

    private fun openAppInfo() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
    }
}
