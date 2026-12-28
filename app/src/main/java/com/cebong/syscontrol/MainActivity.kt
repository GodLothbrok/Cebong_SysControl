package com.cebong.syscontrol

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.cebong.syscontrol.hzanalyzer.HzAnalyzerFragment
import com.cebong.syscontrol.network.NetworkFragment
import com.cebong.syscontrol.pixelguard.PixelGuardFragment
import com.cebong.syscontrol.rammonitor.RamMonitorFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private val tagPixel = "tab_pixel"
    private val tagHz = "tab_hz"
    private val tagNetwork = "tab_network"
    private val tagRam = "tab_ram"

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val rootView = findViewById<View>(R.id.mainRoot)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, 0)
            insets
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)

        if (savedInstanceState == null) {
            switchFragment(tagPixel) { PixelGuardFragment() }
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_pixel_guard -> {
                    switchFragment(tagPixel) { PixelGuardFragment() }
                    true
                }
                R.id.nav_hz_analyzer -> {
                    switchFragment(tagHz) { HzAnalyzerFragment() }
                    true
                }
                R.id.nav_network -> {
                    switchFragment(tagNetwork) { NetworkFragment() }
                    true
                }
                R.id.nav_ram -> {
                    switchFragment(tagRam) { RamMonitorFragment() }
                    true
                }
                else -> false
            }
        }
    }

    private fun switchFragment(tag: String, factory: () -> Fragment) {
        val fm = supportFragmentManager
        val tx = fm.beginTransaction()

        fm.fragments.forEach { existing ->
            if (existing.isAdded && !existing.isHidden) {
                tx.hide(existing)
            }
        }

        val target = fm.findFragmentByTag(tag)
        if (target == null) {
            tx.add(R.id.fragment_container, factory(), tag)
        } else {
            tx.show(target)
        }
        tx.commit()
    }
}
