package com.dietapp_1.dietapp2.fragments

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.dietapp_1.dietapp2.BuildConfig
import com.dietapp_1.dietapp2.MainActivity
import com.dietapp_1.dietapp2.R
import com.dietapp_1.dietapp2.ThemeManager
import com.dietapp_1.dietapp2.UserGoals
import com.dietapp_1.dietapp2.WorkoutViewModel
import com.dietapp_1.dietapp2.databinding.FragmentSettingsBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: WorkoutViewModel by activityViewModels()

    private val languageOptions = listOf(
        "ko" to "한국어 (Korean)",
        "en" to "English",
        "ja" to "日本語 (Japanese)",
        "zh" to "中文 (Chinese)",
        "vi" to "Tiếng Việt (Vietnamese)"
    )

    private val exportDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val json = viewModel.exportBackupJson()
            requireContext().contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }
            Snackbar.make(binding.root, getString(R.string.msg_export_success), Snackbar.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(requireContext(), getString(R.string.msg_import_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private val importDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val json = requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (json != null) {
                applyImportedJson(json)
            }
        }.onFailure {
            Toast.makeText(requireContext(), getString(R.string.msg_import_failed), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupThemeSelector()
        setupGoalsSection()
        setupLanguageSelector()
        setupBackupSection()

        binding.tvAppVersion.text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    }

    private fun setupThemeSelector() {
        val currentMode = ThemeManager.getSavedMode(requireContext())
        styleThemeButtons(currentMode)

        binding.btnThemeLight.setOnClickListener {
            ThemeManager.saveAndApply(requireContext(), ThemeManager.MODE_LIGHT)
            styleThemeButtons(ThemeManager.MODE_LIGHT)
        }
        binding.btnThemeDark.setOnClickListener {
            ThemeManager.saveAndApply(requireContext(), ThemeManager.MODE_DARK)
            styleThemeButtons(ThemeManager.MODE_DARK)
        }
        binding.btnThemeSystem.setOnClickListener {
            ThemeManager.saveAndApply(requireContext(), ThemeManager.MODE_SYSTEM)
            styleThemeButtons(ThemeManager.MODE_SYSTEM)
        }
    }

    private fun styleThemeButtons(selectedMode: String) {
        val ctx = requireContext()
        val primary = ContextCompat.getColor(ctx, R.color.primary_blue)
        val surfaceTint = ContextCompat.getColor(ctx, R.color.primary_light)
        val transparent = ContextCompat.getColor(ctx, android.R.color.transparent)
        val textPrimary = ContextCompat.getColor(ctx, R.color.text_primary)
        val border = ContextCompat.getColor(ctx, R.color.border_light)

        fun applyStyle(btn: MaterialButton, active: Boolean) {
            btn.backgroundTintList = ColorStateList.valueOf(if (active) surfaceTint else transparent)
            btn.strokeColor = ColorStateList.valueOf(if (active) primary else border)
            btn.setTextColor(if (active) primary else textPrimary)
        }

        applyStyle(binding.btnThemeLight, selectedMode == ThemeManager.MODE_LIGHT)
        applyStyle(binding.btnThemeDark, selectedMode == ThemeManager.MODE_DARK)
        applyStyle(binding.btnThemeSystem, selectedMode == ThemeManager.MODE_SYSTEM)
    }

    private fun setupGoalsSection() {
        viewModel.userGoals.observe(viewLifecycleOwner) { goals ->
            if (goals.targetWeightKg > 0.0) {
                binding.etGoalTargetWeight.setText(goals.targetWeightKg.toString())
            }
            binding.etGoalWeeklyDays.setText(goals.weeklyWorkoutGoal.toString())
            binding.etGoalRestSec.setText(goals.defaultRestSeconds.toString())
        }

        binding.btnSaveGoals.setOnClickListener {
            val targetWeight = binding.etGoalTargetWeight.text.toString().toDoubleOrNull() ?: 0.0
            val weeklyDays = (binding.etGoalWeeklyDays.text.toString().toIntOrNull() ?: 4).coerceIn(1, 7)
            val restSec = (binding.etGoalRestSec.text.toString().toIntOrNull() ?: 90).coerceIn(15, 600)

            viewModel.updateGoals(
                UserGoals(
                    targetWeightKg = targetWeight,
                    weeklyWorkoutGoal = weeklyDays,
                    defaultRestSeconds = restSec
                )
            )
            Snackbar.make(binding.root, getString(R.string.msg_goals_saved), Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun setupLanguageSelector() {
        val currentLang = requireContext().getSharedPreferences("Settings", Context.MODE_PRIVATE)
            .getString("lang", "ko") ?: "ko"
        val currentLabel = languageOptions.firstOrNull { it.first == currentLang }?.second ?: languageOptions.first().second
        binding.tvCurrentLanguage.text = currentLabel

        binding.cardLanguage.setOnClickListener {
            val labels = languageOptions.map { it.second }.toTypedArray()
            val selectedIndex = languageOptions.indexOfFirst { it.first == currentLang }.coerceAtLeast(0)
            AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.language_setting))
                .setSingleChoiceItems(labels, selectedIndex) { dialog, which ->
                    val chosenCode = languageOptions[which].first
                    dialog.dismiss()
                    if (chosenCode != currentLang) {
                        applyLanguage(chosenCode)
                    }
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        }
    }

    private fun applyLanguage(langCode: String) {
        requireContext().getSharedPreferences("Settings", Context.MODE_PRIVATE)
            .edit()
            .putString("lang", langCode)
            .apply()

        val intent = Intent(requireContext(), MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
    }

    private fun setupBackupSection() {
        binding.btnExport.setOnClickListener {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            exportDocumentLauncher.launch("workoutmate_backup_$stamp.json")
        }

        binding.btnImport.setOnClickListener {
            importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        }

        binding.btnCopyClipboard.setOnClickListener {
            val json = viewModel.exportBackupJson()
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("WorkoutMate Backup", json))
            Snackbar.make(binding.root, getString(R.string.msg_copied_clipboard), Snackbar.LENGTH_SHORT).show()
        }

        binding.btnPasteClipboard.setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(requireContext())?.toString()
            if (text.isNullOrBlank()) {
                Toast.makeText(requireContext(), getString(R.string.msg_import_failed), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            applyImportedJson(text)
        }
    }

    private fun applyImportedJson(json: String) {
        val result = viewModel.importBackupJson(json)
        if (result != null) {
            Snackbar.make(
                binding.root,
                getString(R.string.msg_import_success, result.first, result.second),
                Snackbar.LENGTH_LONG
            ).show()
        } else {
            Toast.makeText(requireContext(), getString(R.string.msg_import_failed), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
