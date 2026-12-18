package com.yogic.assistant
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 80, 40, 40) }
        fun btn(t: String, f: () -> Unit) { l.addView(Button(this).apply { text = t; textSize = 22f; setOnClickListener { f() } }) }
        l.addView(TextView(this).apply { text = "Saathi"; textSize = 32f; gravity = Gravity.CENTER })
        btn("1. Ijazat (Permissions)") { ask() }
        btn("2. Shuru karo (24x7)") { start() }
        btn("3. Battery band na ho") { startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))) }
        btn("Band karo") {
            getSharedPreferences("p", 0).edit().putBoolean("auto", false).apply()
            stopService(Intent(this, AssistantService::class.java))
        }
        l.addView(TextView(this).apply {
            text = "Bolo: \"saathi call ammi\", \"saathi torch on\", \"saathi volume up\", \"saathi open whatsapp\", \"saathi time\""
            textSize = 16f; setPadding(0, 30, 0, 30)
        })
        l.addView(TextView(this).apply { text = "yogic_uduami"; textSize = 14f; alpha = 0.5f; gravity = Gravity.CENTER })
        setContentView(ScrollView(this).apply { addView(l) })
    }
    private fun ask() {
        val p = mutableListOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS)
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS)
        requestPermissions(p.toTypedArray(), 1)
    }
    private fun start() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Is app ko 'Display over other apps' ki ijazat dein", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        getSharedPreferences("p", 0).edit().putBoolean("auto", true).apply()
        startForegroundService(Intent(this, AssistantService::class.java))
        Toast.makeText(this, "Chalu ho gaya", Toast.LENGTH_SHORT).show()
    }
}
