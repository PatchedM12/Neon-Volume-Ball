package com.volumeball.app

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(0xFF070B1C.toInt())
        }
        val title = TextView(this).apply {
            text = "VOLUME BALL"
            textSize = 28f
            setTextColor(0xFF55D9FF.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "NEON BLUE • PURPLE  |  v1.0.0\nMode: ${BuildConfig.MODE.uppercase()}\nARMv7 32-bit"
            textSize = 14f
            setTextColor(0xFFD8D9FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(24))
        }
        page.addView(title)
        page.addView(subtitle)
        page.addView(actionButton("AKTIFKAN VOLUME BALL") { enableAndStart() })
        page.addView(actionButton("AKTIFKAN DEVICE ADMIN (OPSIONAL)") { requestAdmin() })
        page.addView(actionButton("MATIKAN LAYANAN") {
            stopService(Intent(this, VolumeOverlayService::class.java))
            Toast.makeText(this, "Layanan dihentikan", Toast.LENGTH_SHORT).show()
        })
        val note = TextView(this).apply {
            text = "\nIzin overlay diperlukan agar kontrol tampil di atas aplikasi lain.\n\nDevice Admin hanya menambah langkah sebelum uninstall. Fitur ini TIDAK membuat aplikasi mustahil dihapus."
            textSize = 12f
            setTextColor(0xFFB8BDD9.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, 0)
        }
        page.addView(note)
        setContentView(page)
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
        val p = LinearLayout.LayoutParams(-1, dp(54))
        p.setMargins(0, dp(7), 0, dp(7))
        layoutParams = p
    }

    private fun enableAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
            Toast.makeText(this, "Izinkan tampil di atas aplikasi lain, lalu buka app lagi", Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(this, VolumeOverlayService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        Toast.makeText(this, "Volume Ball aktif", Toast.LENGTH_SHORT).show()
    }

    private fun requestAdmin() {
        val component = ComponentName(this, VolumeAdminReceiver::class.java)
        val policy = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (policy.isAdminActive(component)) {
            Toast.makeText(this, "Device Admin sudah aktif", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Opsional. Admin tidak mencegah uninstall; nonaktifkan admin sebelum menghapus aplikasi.")
        }
        startActivity(intent)
    }
}
