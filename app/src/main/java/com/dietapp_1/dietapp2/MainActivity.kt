package com.dietapp_1.dietapp2

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.dietapp_1.dietapp2.databinding.ActivityMainBinding
import com.dietapp_1.dietapp2.fragments.AnalysisFragment
import com.dietapp_1.dietapp2.fragments.RecordsFragment
import com.dietapp_1.dietapp2.fragments.SettingsFragment
import com.dietapp_1.dietapp2.fragments.TodayFragment
import com.google.android.gms.ads.MobileAds

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        LanguageManager.syncSavedLocaleOnStartup(this)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyEdgeToEdgeInsets()
        MobileAds.initialize(this) {}

        setupNavigation()

        if (savedInstanceState == null) {
            replaceFragment(TodayFragment())
        }
    }

    /**
     * Prevents UI from overlapping the status bar / camera cutout or gesture bar
     * when edge-to-edge is enforced on Android 15+ (targetSdk 36).
     */
    private fun applyEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot) { _, windowInsets ->
            val bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.fragmentContainer.updatePadding(top = bars.top)
            binding.navigation.updatePadding(bottom = bars.bottom)
            windowInsets
        }
    }

    private fun setupNavigation() {
        binding.navigation.setOnItemSelectedListener { item ->
            val fragment = fragmentForTab(item.itemId)
            replaceFragment(fragment)
            true
        }
    }

    private fun fragmentForTab(itemId: Int): Fragment = when (itemId) {
        R.id.nav_home -> TodayFragment()
        R.id.nav_records -> RecordsFragment()
        R.id.nav_analysis -> AnalysisFragment()
        R.id.nav_settings -> SettingsFragment()
        else -> TodayFragment()
    }

    fun navigateToTab(itemId: Int) {
        if (binding.navigation.selectedItemId != itemId) {
            binding.navigation.selectedItemId = itemId
        } else {
            replaceFragment(fragmentForTab(itemId))
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}
