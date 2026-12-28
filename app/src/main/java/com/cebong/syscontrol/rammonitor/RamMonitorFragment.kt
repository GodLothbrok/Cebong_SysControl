package com.cebong.syscontrol.rammonitor

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.cebong.syscontrol.R
import java.util.Locale

class RamMonitorFragment : Fragment(R.layout.fragment_ram_monitor) {

    private lateinit var ramSummaryText: TextView
    private lateinit var ramDetailText: TextView
    private lateinit var ramProgressBar: ProgressBar
    private val handler = Handler(Looper.getMainLooper())

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startRamService()
        } else {
            context?.let {
                Toast.makeText(it, "Izin notifikasi ditolak", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val liveStatsRunnable = object : Runnable {
        override fun run() {
            updateRamStats()
            handler.postDelayed(this, 1500L)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ramSummaryText = view.findViewById(R.id.ramSummaryText)
        ramDetailText = view.findViewById(R.id.ramDetailText)
        ramProgressBar = view.findViewById(R.id.ramProgressBar)

        val startBtn = view.findViewById<Button>(R.id.startRamNotifBtn)
        val cleanBtn = view.findViewById<Button>(R.id.cleanRamNowBtn)
        val stopBtn = view.findViewById<Button>(R.id.stopRamNotifBtn)

        startBtn.setOnClickListener { checkAndStart() }

        cleanBtn.setOnClickListener {
            val ctx = requireContext()
            val intent = Intent(ctx, RamNotificationService::class.java).apply {
                action = RamNotificationService.ACTION_CLEAN_RAM
            }
            ContextCompat.startForegroundService(ctx, intent)
        }

        stopBtn.setOnClickListener {
            val ctx = requireContext()
            val intent = Intent(ctx, RamNotificationService::class.java).apply {
                action = RamNotificationService.ACTION_STOP
            }
            ctx.startService(intent)
            Toast.makeText(ctx, "Notifikasi RAM dimatikan", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(liveStatsRunnable)
    }

    override fun onPause() {
        handler.removeCallbacks(liveStatsRunnable)
        super.onPause()
    }

    private fun updateRamStats() {
        val ctx = context ?: return
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val totalGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        val availGb = memInfo.availMem / (1024.0 * 1024.0 * 1024.0)
        val usedGb = totalGb - availGb
        val usedPercent = ((usedGb / totalGb) * 100).toInt().coerceIn(0, 100)

        ramSummaryText.text = String.format(Locale.US, "Sisa RAM: %.2f GB / %.2f GB", availGb, totalGb)
        ramDetailText.text = String.format(Locale.US, "Terpakai: %.2f GB (%d%%)", usedGb, usedPercent)
        ramProgressBar.progress = usedPercent
    }

    private fun checkAndStart() {
        val ctx = requireContext()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    ctx,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                startRamService()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            startRamService()
        }
    }

    private fun startRamService() {
        val ctx = requireContext()
        val intent = Intent(ctx, RamNotificationService::class.java)
        ContextCompat.startForegroundService(ctx, intent)
        Toast.makeText(ctx, "Monitor RAM aktif di Notification Bar", Toast.LENGTH_SHORT).show()
    }
}
