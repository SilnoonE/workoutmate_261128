package com.dietapp_1.dietapp2

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.dietapp_1.dietapp2.databinding.ActivityMainBinding
import com.dietapp_1.dietapp2.fragments.AnalysisFragment
import com.dietapp_1.dietapp2.fragments.RecordsFragment
import com.dietapp_1.dietapp2.fragments.SettingsFragment
import com.dietapp_1.dietapp2.fragments.TodayFragment
import com.google.android.gms.ads.MobileAds
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun attachBaseContext(newBase: Context) {
        val lang = newBase.getSharedPreferences("Settings", Context.MODE_PRIVATE)
            .getString("lang", "ko") ?: "ko"
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = newBase.resources.configuration
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        MobileAds.initialize(this) {}

        setupNavigation()

        if (savedInstanceState == null) {
            replaceFragment(TodayFragment())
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
