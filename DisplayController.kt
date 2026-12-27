package com.tabletscale.app.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.InputStreamReader

enum class ControlBackend(val label: String, val supportsResolution: Boolean) {
    SHIZUKU("Shizuku (Tanpa Root)", true),
    ROOT("Root (su)", true),
    WRITE_SECURE_SETTINGS("ADB Write Secure Settings (DPI Saja)", false),
    NONE("Belum Terhubung", false)
}

data class CommandResult(
    val success: Boolean,
    val message: String,
    val backendUsed: ControlBackend
)

class DisplayController(private val context: Context) {

    fun detectBackend(): ControlBackend {
        if (isShizukuReady()) return ControlBackend.SHIZUKU
        if (hasRootAccess()) return ControlBackend.ROOT
        if (hasWriteSecureSettings()) return ControlBackend.WRITE_SECURE_SETTINGS
        return ControlBackend.NONE
    }

    fun isShizukuInstalledAndRunning(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
    }

    fun isShizukuReady(): Boolean {
        return try {
            Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    fun hasWriteSecureSettings(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasRootAccess(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (_: Throwable) {
            false
        }
    }

    fun applyTabletScale(
        targetDpi: Int,
        customWidthPx: Int? = null,
        customHeightPx: Int? = null
    ): CommandResult {
        val backend = detectBackend()
        val commands = mutableListOf<String>()

        if (customWidthPx != null && customHeightPx != null && customWidthPx > 0 && customHeightPx > 0) {
            commands.add("wm size ${customWidthPx}x${customHeightPx}")
        } else {
            commands.add("wm size reset")
        }
        commands.add("wm density $targetDpi")

        return when (backend) {
            ControlBackend.SHIZUKU -> executeViaShizuku(commands)
            ControlBackend.ROOT -> executeViaRoot(commands)
            ControlBackend.WRITE_SECURE_SETTINGS -> applyDpiViaSecureSettings(targetDpi)
            ControlBackend.NONE -> CommandResult(
                success = false,
                message = "Akses belum aktif. Aktifkan Shizuku, Root, atau jalankan perintah ADB terlebih dahulu.",
                backendUsed = backend
            )
        }
    }

    fun resetToDefault(): CommandResult {
        val backend = detectBackend()
        val commands = listOf("wm size reset", "wm density reset")

        return when (backend) {
            ControlBackend.SHIZUKU -> executeViaShizuku(commands)
            ControlBackend.ROOT -> executeViaRoot(commands)
            ControlBackend.WRITE_SECURE_SETTINGS -> resetDpiViaSecureSettings()
            ControlBackend.NONE -> CommandResult(
                success = false,
                message = "Akses belum aktif untuk mereset ukuran layar.",
                backendUsed = backend
            )
        }
    }

    private fun applyDpiViaSecureSettings(targetDpi: Int): CommandResult {
        return try {
            Settings.Secure.putString(
                context.contentResolver,
                "display_density_forced",
                targetDpi.toString()
            )
            CommandResult(
                success = true,
                message = "DPI diubah ke $targetDpi melalui Secure Settings. Beberapa HP mungkin memerlukan kunci/buka layar atau reboot.",
                backendUsed = ControlBackend.WRITE_SECURE_SETTINGS
            )
        } catch (e: Exception) {
            CommandResult(
                success = false,
                message = "Gagal mengubah DPI via Secure Settings: ${e.message}",
                backendUsed = ControlBackend.WRITE_SECURE_SETTINGS
            )
        }
    }

    private fun resetDpiViaSecureSettings(): CommandResult {
        return try {
            Settings.Secure.putString(
                context.contentResolver,
                "display_density_forced",
                null
            )
            CommandResult(
                success = true,
                message = "DPI dikembalikan ke bawaan perangkat.",
                backendUsed = ControlBackend.WRITE_SECURE_SETTINGS
            )
        } catch (e: Exception) {
            CommandResult(
                success = false,
                message = "Gagal mereset DPI: ${e.message}",
                backendUsed = ControlBackend.WRITE_SECURE_SETTINGS
            )
        }
    }

    private fun executeViaShizuku(commands: List<String>): CommandResult {
        return try {
            val joined = commands.joinToString(" && ")
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            val process = method.invoke(
                null,
                arrayOf("sh", "-c", joined),
                null,
                null
            ) as Process

            val errorOutput = BufferedReader(InputStreamReader(process.errorStream)).readText()
            val exitCode = process.waitFor()

            if (exitCode == 0) {
                CommandResult(
                    success = true,
                    message = "Ukuran layar berhasil diterapkan via Shizuku.",
                    backendUsed = ControlBackend.SHIZUKU
                )
            } else {
                CommandResult(
                    success = false,
                    message = "Perintah Shizuku gagal (kode $exitCode): $errorOutput",
                    backendUsed = ControlBackend.SHIZUKU
                )
            }
        } catch (e: Exception) {
            CommandResult(
                success = false,
                message = "Gagal menjalankan Shizuku: ${e.message}",
                backendUsed = ControlBackend.SHIZUKU
            )
        }
    }

    private fun executeViaRoot(commands: List<String>): CommandResult {
        return try {
            val process = Runtime.getRuntime().exec("su")
            DataOutputStream(process.outputStream).use { os ->
                for (cmd in commands) {
                    os.writeBytes("$cmd\n")
                }
                os.writeBytes("exit\n")
                os.flush()
            }
            val errorOutput = BufferedReader(InputStreamReader(process.errorStream)).readText()
            val exitCode = process.waitFor()

            if (exitCode == 0) {
                CommandResult(
                    success = true,
                    message = "Ukuran layar berhasil diterapkan via Root.",
                    backendUsed = ControlBackend.ROOT
                )
            } else {
                CommandResult(
                    success = false,
                    message = "Perintah Root gagal (kode $exitCode): $errorOutput",
                    backendUsed = ControlBackend.ROOT
                )
            }
        } catch (e: Exception) {
            CommandResult(
                success = false,
                message = "Gagal menjalankan Root: ${e.message}",
                backendUsed = ControlBackend.ROOT
            )
        }
    }

    companion object {
        const val SHIZUKU_REQUEST_CODE = 1001
        const val ADB_GRANT_CMD =
            "adb shell pm grant com.tabletscale.app android.permission.WRITE_SECURE_SETTINGS"
        const val ADB_RESET_CMD =
            "adb shell wm size reset && adb shell wm density reset"
    }
}
