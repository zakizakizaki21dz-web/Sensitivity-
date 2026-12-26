package com.ff.headshot

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ff.headshot.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        wireUI()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun wireUI() {
        b.btnStart.setOnClickListener { startPanel() }
        b.btnStop.setOnClickListener { stopPanel() }
    }

    private fun startPanel() {
        val intent = Intent(this, FloatingMenuService::class.java)
        startService(intent)

        val launch = GameLauncher.launch(this)
        if (!launch) {
            Toast.makeText(
                this,
                "Free Fire or Free Fire MAX not installed!",
                Toast.LENGTH_LONG
            ).show()
        }

        moveTaskToBack(true)
        refreshStatus()
    }

    private fun stopPanel() {
        stopService(Intent(this, FloatingMenuService::class.java))
        HeadshotService.isHeadshotEnabled = false
        refreshStatus()
    }

    private fun refreshStatus() {
        // Game detection
        val pkg = GameLauncher.getInstalledPackage(this)
        if (pkg != null) {
            b.tvGameStatus.text = "✓ ${GameLauncher.getGameName(pkg)}"
            b.tvGameStatus.setTextColor(Color.parseColor("#00FF88"))
        } else {
            b.tvGameStatus.text = "✗ Free Fire not installed"
            b.tvGameStatus.setTextColor(Color.parseColor("#FF4444"))
        }

        // Shizuku
        b.tvShizukuMain.text = if (ShizukuHelper.hasPermission())
            "✓ Shizuku active"
        else
            "✗ Shizuku not active"
        b.tvShizukuMain.setTextColor(
            if (ShizukuHelper.hasPermission()) Color.parseColor("#00FF88")
            else Color.parseColor("#AAAAAA")
        )

        // Panel status (always stopped from activity's perspective)
        b.tvPanelStatus.text = "• Panel: Stopped"
        b.tvPanelStatus.setTextColor(Color.parseColor("#FF4444"))
    }
}
