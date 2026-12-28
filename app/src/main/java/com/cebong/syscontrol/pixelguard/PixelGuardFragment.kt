package com.cebong.syscontrol.pixelguard

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.cebong.syscontrol.R
import kotlin.math.roundToInt

class PixelGuardFragment : Fragment(R.layout.fragment_pixel_guard) {

    private lateinit var accessibilityBtn: Button

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val ctx = requireContext()
        val areaSpinner = view.findViewById<Spinner>(R.id.areaSpinner)
        val intervalInput = view.findViewById<EditText>(R.id.intervalInput)
        val blockSizeSpinner = view.findViewById<Spinner>(R.id.blockSizeSpinner)
        val alphaSeekBar = view.findViewById<SeekBar>(R.id.alphaSeekBar)
        val alphaLabel = view.findViewById<TextView>(R.id.alphaLabel)
        val startBtn = view.findViewById<Button>(R.id.startBtn)
        val stopBtn = view.findViewById<Button>(R.id.stopBtn)
        accessibilityBtn = view.findViewById(R.id.accessibilityBtn)

        val areaOptions = arrayOf(
            "Seluruh Layar (Full Screen)",
            "Hanya Status Bar & Navigation Bar"
        )
        areaSpinner.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, areaOptions)
        areaSpinner.setSelection(if (PixelAccessibilityService.barsOnlyMode) 1 else 0)

        val blockOptions = arrayOf(
            "1x1 Piksel (Ultra Halus)",
            "2x2 Piksel (Optimal PenTile Note20U)",
            "4x4 Piksel (Terlihat)"
        )
        blockSizeSpinner.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, blockOptions)
        blockSizeSpinner.setSelection(
            when (PixelAccessibilityService.blockSize) {
                1 -> 0
                4 -> 2
                else -> 1
            }
        )

        intervalInput.setText(PixelAccessibilityService.intervalMs.toString())
        alphaSeekBar.progress = PixelAccessibilityService.alphaLevel
        val initPct = ((PixelAccessibilityService.alphaLevel / 255f) * 100).roundToInt()
        alphaLabel.text = "Intensitas Pemadaman Piksel: $initPct% (${PixelAccessibilityService.alphaLevel}/255)"

        alphaSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val pct = ((progress / 255f) * 100).roundToInt()
                alphaLabel.text = "Intensitas Pemadaman Piksel: $pct% ($progress/255)"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        startBtn.setOnClickListener {
            PixelAccessibilityService.barsOnlyMode = (areaSpinner.selectedItemPosition == 1)
            PixelAccessibilityService.intervalMs =
                (intervalInput.text.toString().toLongOrNull() ?: 2000L).coerceAtLeast(250L)
            PixelAccessibilityService.blockSize = when (blockSizeSpinner.selectedItemPosition) {
                0 -> 1
                1 -> 2
                else -> 4
            }
            PixelAccessibilityService.alphaLevel = alphaSeekBar.progress.coerceIn(50, 255)
            PixelAccessibilityService.isRunning = true

            if (!isAccessibilityServiceEnabled(ctx, PixelAccessibilityService::class.java)) {
                Toast.makeText(
                    ctx,
                    "Aktifkan 'Cebong Syscontrol' di menu Aplikasi Terinstal",
                    Toast.LENGTH_LONG
                ).show()
                openAccessibilitySettings()
                return@setOnClickListener
            }

            PixelAccessibilityService.instance?.applyOverlayConfig()
            val labelMode = if (PixelAccessibilityService.barsOnlyMode) "Status Bar & Nav Bar" else "Seluruh Layar"
            Toast.makeText(ctx, "Pixel Guard aktif permanen ($labelMode)", Toast.LENGTH_SHORT).show()
        }

        stopBtn.setOnClickListener {
            PixelAccessibilityService.isRunning = false
            PixelAccessibilityService.instance?.applyOverlayConfig()
            Toast.makeText(ctx, "Pixel Guard dihentikan", Toast.LENGTH_SHORT).show()
        }

        accessibilityBtn.setOnClickListener {
            openAccessibilitySettings()
        }
    }

    override fun onResume() {
        super.onResume()
        val enabled = isAccessibilityServiceEnabled(requireContext(), PixelAccessibilityService::class.java)
        accessibilityBtn.text = if (enabled) {
            "Izin Aksesibilitas: AKTIF (Buka Menu)"
        } else {
            "Izin Aksesibilitas: BELUM AKTIF (Buka Menu)"
        }
    }

    private fun openAccessibilitySettings() {
        val componentName = ComponentName(requireContext(), PixelAccessibilityService::class.java).flattenToString()
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            val bundle = Bundle().apply {
                putString(":settings:fragment_args_key", componentName)
            }
            putExtra(":settings:fragment_args_key", componentName)
            putExtra(":settings:show_fragment_args", bundle)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun isAccessibilityServiceEnabled(context: Context, service: Class<*>): Boolean {
        val expectedComponent = ComponentName(context, service)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentName = ComponentName.unflattenFromString(splitter.next())
            if (componentName != null && componentName == expectedComponent) {
                return true
            }
        }
        return false
    }
}
