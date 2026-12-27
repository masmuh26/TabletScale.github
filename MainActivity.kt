package com.tabletscale.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.tabletscale.app.core.ControlBackend
import com.tabletscale.app.core.DisplayController
import com.tabletscale.app.core.DisplayMetricsHelper
import com.tabletscale.app.data.PreferenceHelper
import com.tabletscale.app.databinding.ActivityMainBinding
import com.tabletscale.app.model.PresetProfiles
import com.tabletscale.app.model.ScreenProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var controller: DisplayController
    private lateinit var prefs: PreferenceHelper

    private var selectedProfile: ScreenProfile = PresetProfiles.ALL[2] // Tablet 8"
    private var revertTimer: CountDownTimer? = null
    private var safetyDialog: AlertDialog? = null

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == DisplayController.SHIZUKU_REQUEST_CODE) {
                val granted = grantResult == PackageManager.PERMISSION_GRANTED
                Toast.makeText(
                    this,
                    if (granted) "Izin Shizuku diberikan!" else "Izin Shizuku ditolak.",
                    Toast.LENGTH_SHORT
                ).show()
                refreshStatus()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        controller = DisplayController(this)
        prefs = PreferenceHelper(this)

        saveOriginalMetricsIfNeeded()
        setupListeners()
        setupShizukuListener()
        updateSliderPreview(prefs.lastSmallestWidthDp)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onDestroy() {
        super.onDestroy()
        revertTimer?.cancel()
        safetyDialog?.dismiss()
        try {
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {
        }
    }

    private fun setupShizukuListener() {
        try {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {
        }
    }

    private fun saveOriginalMetricsIfNeeded() {
        val info = DisplayMetricsHelper.getCurrentScreenInfo(this)
        if (prefs.originalWidthPx == 0 || prefs.originalDpi == 0) {
            prefs.originalWidthPx = info.widthPx
            prefs.originalHeightPx = info.heightPx
            prefs.originalDpi = info.densityDpi
        }
    }

    private fun setupListeners() {
        binding.btnRequestShizuku.setOnClickListener {
            try {
                if (!controller.isShizukuInstalledAndRunning()) {
                    Toast.makeText(
                        this,
                        "Aplikasi Shizuku belum aktif. Nyalakan Shizuku melalui Wireless Debugging terlebih dahulu.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }
                if (!controller.isShizukuReady()) {
                    Shizuku.requestPermission(DisplayController.SHIZUKU_REQUEST_CODE)
                } else {
                    Toast.makeText(this, "Shizuku sudah aktif & siap digunakan!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Throwable) {
                Toast.makeText(this, "Shizuku error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        binding.btnCopyAdb.setOnClickListener {
            copyToClipboard("ADB Grant", DisplayController.ADB_GRANT_CMD)
            Toast.makeText(this, "Perintah ADB disalin ke clipboard.", Toast.LENGTH_SHORT).show()
        }

        binding.btnCopyEmergencyReset.setOnClickListener {
            copyToClipboard("ADB Reset", DisplayController.ADB_RESET_CMD)
            Toast.makeText(this, "Perintah reset darurat disalin.", Toast.LENGTH_SHORT).show()
        }

        // Preset cards
        binding.cardPresetPhone.setOnClickListener { selectPreset(PresetProfiles.ALL[0]) }
        binding.cardPresetTab7.setOnClickListener { selectPreset(PresetProfiles.ALL[1]) }
        binding.cardPresetTab8.setOnClickListener { selectPreset(PresetProfiles.ALL[2]) }
        binding.cardPresetTab10.setOnClickListener { selectPreset(PresetProfiles.ALL[3]) }
        binding.cardPresetTab12.setOnClickListener { selectPreset(PresetProfiles.ALL[4]) }

        // Slider custom smallest width
        binding.sliderSwDp.addOnChangeListener { _, value, fromUser ->
            val swDp = value.toInt()
            updateSliderPreview(swDp)
            if (fromUser) {
                clearPresetHighlight()
                selectedProfile = ScreenProfile(
                    id = "custom",
                    name = "Kustom",
                    subtitle = "$swDp dp",
                    smallestWidthDp = swDp
                )
            }
        }

        // Terapkan
        binding.btnApply.setOnClickListener {
            if (selectedProfile.isDefault) {
                applyReset(showSafetyPrompt = false)
            } else {
                val targetSw = binding.sliderSwDp.value.toInt()
                val customW = binding.etCustomWidth.text?.toString()?.toIntOrNull()
                val customH = binding.etCustomHeight.text?.toString()?.toIntOrNull()
                applyTabletMode(targetSw, customW, customH, selectedProfile.id)
            }
        }

        // Reset cepat ke HP Asli
        binding.btnReset.setOnClickListener {
            applyReset(showSafetyPrompt = false)
        }
    }

    private fun selectPreset(profile: ScreenProfile) {
        selectedProfile = profile
        highlightPresetCard(profile.id)

        if (!profile.isDefault) {
            binding.sliderSwDp.value = profile.smallestWidthDp.toFloat()
            updateSliderPreview(profile.smallestWidthDp)
        }
    }

    private fun clearPresetHighlight() {
        val strokeDefault = ContextCompat.getColor(this, R.color.card_stroke)
        listOf(
            binding.cardPresetPhone,
            binding.cardPresetTab7,
            binding.cardPresetTab8,
            binding.cardPresetTab10,
            binding.cardPresetTab12
        ).forEach { card ->
            card.strokeColor = strokeDefault
            card.strokeWidth = dpToPx(1)
        }
    }

    private fun highlightPresetCard(profileId: String) {
        clearPresetHighlight()
        val activeColor = ContextCompat.getColor(this, R.color.primary)
        val targetCard: MaterialCardView? = when (profileId) {
            "phone" -> binding.cardPresetPhone
            "tab_7" -> binding.cardPresetTab7
            "tab_8" -> binding.cardPresetTab8
            "tab_10" -> binding.cardPresetTab10
            "tab_12" -> binding.cardPresetTab12
            else -> null
        }
        targetCard?.let {
            it.strokeColor = activeColor
            it.strokeWidth = dpToPx(2)
        }
    }

    private fun updateSliderPreview(targetSwDp: Int) {
        val refW = if (prefs.originalWidthPx > 0) prefs.originalWidthPx else DisplayMetricsHelper.getCurrentScreenInfo(this).widthPx
        val refH = if (prefs.originalHeightPx > 0) prefs.originalHeightPx else DisplayMetricsHelper.getCurrentScreenInfo(this).heightPx
        val targetDpi = DisplayMetricsHelper.calculateTargetDpi(refW, refH, targetSwDp)

        binding.tvSliderValue.text = "$targetSwDp dp"
        binding.tvEstimatedDpi.text = "Estimasi DPI: $targetDpi dpi (dari ${minOf(refW, refH)} px)"
    }

    private fun refreshStatus() {
        val info = DisplayMetricsHelper.getCurrentScreenInfo(this)
        val backend = controller.detectBackend()

        binding.tvCurrentInfo.text =
            "${info.widthPx} × ${info.heightPx} px  •  ${info.densityDpi} dpi  •  sw${info.smallestWidthDp}dp"

        binding.tvBackendStatus.text = backend.label
        val statusColor = when (backend) {
            ControlBackend.SHIZUKU, ControlBackend.ROOT -> R.color.status_ok
            ControlBackend.WRITE_SECURE_SETTINGS -> R.color.status_warn
            ControlBackend.NONE -> R.color.status_error
        }
        binding.tvBackendStatus.setTextColor(ContextCompat.getColor(this, statusColor))

        val canUseResolution = backend.supportsResolution
        binding.etCustomWidth.isEnabled = canUseResolution
        binding.etCustomHeight.isEnabled = canUseResolution
        binding.tvResolutionNote.text = if (canUseResolution) {
            "Opsional: kosongkan untuk memakai resolusi asli HP."
        } else {
            "Ubah resolusi hanya tersedia via Shizuku atau Root."
        }

        highlightPresetCard(prefs.activeProfileId)
    }

    private fun applyTabletMode(
        targetSwDp: Int,
        customW: Int?,
        customH: Int?,
        profileId: String
    ) {
        val refW = customW ?: prefs.originalWidthPx.takeIf { it > 0 }
            ?: DisplayMetricsHelper.getCurrentScreenInfo(this).widthPx
        val refH = customH ?: prefs.originalHeightPx.takeIf { it > 0 }
            ?: DisplayMetricsHelper.getCurrentScreenInfo(this).heightPx
        val targetDpi = DisplayMetricsHelper.calculateTargetDpi(refW, refH, targetSwDp)

        binding.btnApply.isEnabled = false
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                controller.applyTabletScale(
                    targetDpi = targetDpi,
                    customWidthPx = customW,
                    customHeightPx = customH
                )
            }
            binding.btnApply.isEnabled = true

            if (result.success) {
                prefs.activeProfileId = profileId
                prefs.lastSmallestWidthDp = targetSwDp
                refreshStatus()
                showSafetyConfirmationDialog(targetSwDp, targetDpi)
            } else {
                MaterialAlertDialogBuilder(this@MainActivity)
                    .setTitle("Gagal Menerapkan")
                    .setMessage(result.message)
                    .setPositiveButton("Mengerti", null)
                    .show()
            }
        }
    }

    private fun applyReset(showSafetyPrompt: Boolean) {
        binding.btnReset.isEnabled = false
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                controller.resetToDefault()
            }
            binding.btnReset.isEnabled = true

            Toast.makeText(this@MainActivity, result.message, Toast.LENGTH_SHORT).show()
            if (result.success) {
                prefs.activeProfileId = "phone"
                refreshStatus()
            }
        }
    }

    /**
     * Safety Watchdog: otomatis mengembalikan layar ke pengaturan semula dalam 15 detik
     * apabila pengguna tidak menekan "Pertahankan".
     */
    private fun showSafetyConfirmationDialog(targetSwDp: Int, targetDpi: Int) {
        revertTimer?.cancel()
        safetyDialog?.dismiss()

        var secondsLeft = 15
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Pertahankan Ukuran Layar?")
            .setMessage("Mode Tablet (sw${targetSwDp}dp / $targetDpi dpi) aktif.\nOtomatis kembali ke normal dalam $secondsLeft detik.")
            .setCancelable(false)
            .setPositiveButton("Pertahankan") { _, _ ->
                revertTimer?.cancel()
                Toast.makeText(this, "Ukuran layar tablet disimpan.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Kembalikan Sekarang") { _, _ ->
                revertTimer?.cancel()
                applyReset(showSafetyPrompt = false)
            }
            .create()

        dialog.show()
        safetyDialog = dialog

        revertTimer = object : CountDownTimer(15_000L, 1_000L) {
            override fun onTick(millisUntilFinished: Long) {
                secondsLeft = (millisUntilFinished / 1000L).toInt()
                dialog.setMessage(
                    "Mode Tablet (sw${targetSwDp}dp / $targetDpi dpi) aktif.\nOtomatis kembali ke normal dalam $secondsLeft detik."
                )
            }

            override fun onFinish() {
                if (dialog.isShowing) {
                    dialog.dismiss()
                    applyReset(showSafetyPrompt = false)
                    Toast.makeText(
                        this@MainActivity,
                        "Layar dikembalikan otomatis demi keamanan.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }.start()
    }

    private fun copyToClipboard(label: String, text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}
