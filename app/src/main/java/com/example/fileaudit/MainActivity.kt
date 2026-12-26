package com.example.fileaudit.R

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var tvStatus: TextView
    private lateinit var tvOutput: TextView

    private val prefs by lazy { getSharedPreferences("file_audit_prefs", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        tvOutput = findViewById(R.id.tvOutput)

        findViewById<Button>(R.id.btnScan).setOnClickListener { runManualScan() }
        findViewById<ImageButton>(R.id.btnTypeGear).setOnClickListener { showFileTypeDialog() }
        findViewById<Button>(R.id.btnPickApps).setOnClickListener { showAppPickerDialog() }
        findViewById<Button>(R.id.btnPermissions).setOnClickListener { openPermissions() }
    }

    private fun openPermissions() {
        if (!Environment.isExternalStorageManager()) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        } else {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun showFileTypeDialog() {
        val types = FileCategory.values()
        val labels = types.map { it.name.lowercase() }.toTypedArray()
        val checked = BooleanArray(types.size) { i ->
            prefs.getBoolean("type_${types[i].name}", true)
        }

        AlertDialog.Builder(this)
            .setTitle("File Types")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                prefs.edit().putBoolean("type_${types[which].name}", isChecked).apply()
            }
            .setPositiveButton("Done", null)
            .show()
    }

    private fun showAppPickerDialog() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }

        val currentSet = (prefs.getStringSet("watched_packages", WatcherAccessibilityService.DEFAULT_WATCHED)
            ?: WatcherAccessibilityService.DEFAULT_WATCHED).toMutableSet()

        val labels = apps.map { "${it.second}\n(${it.first})" }.toTypedArray()
        val checked = BooleanArray(apps.size) { i -> apps[i].first in currentSet }

        AlertDialog.Builder(this)
            .setTitle("Apps to Watch")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                val pkg = apps[which].first
                if (isChecked) currentSet.add(pkg) else currentSet.remove(pkg)
            }
            .setPositiveButton("Save") { _, _ ->
                prefs.edit().putStringSet("watched_packages", currentSet).apply()
                tvStatus.text = "Watching ${currentSet.size} apps."
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun runManualScan() {
        if (!Environment.isExternalStorageManager()) {
            tvStatus.text = "Grant All Files Access first."
            openPermissions()
            return
        }

        tvStatus.text = "Scanning /storage/emulated/0..."
        executor.execute {
            val enabledTypes = FileCategory.values()
                .filter { prefs.getBoolean("type_${it.name}", true) }
                .toSet()

            val start = System.currentTimeMillis()
            val previous = JsonStore.loadBaseline(this)
            val current = StorageScanner.scanAll(ignoredDir = JsonStore.rootLogDir)
            val changes = DiffEngine.diff(previous, current, enabledTypes)
            val duration = System.currentTimeMillis() - start

            val result = ScanResult(
                timestamp = System.currentTimeMillis(),
                durationMs = duration,
                totalIndexed = current.size,
                changes = changes
            )

            JsonStore.saveBaseline(this, current)
            val outFile = JsonStore.exportScanResult(result, isManual = true)

            val preview = buildString {
                changes.take(150).forEach { ev ->
                    append("[${ev.type}] ${ev.fileName} (${ev.fileType}, ${ev.fileSize} B)\n")
                    if (ev.oldPath != null) {
                        append("  from: ${ev.oldPath}\n")
                        append("    to: ${ev.path}\n")
                    } else {
                        append("  path: ${ev.path}\n")
                    }
                }
                if (changes.size > 150) {
                    append("\n...and ${changes.size - 150} more (see JSON).")
                }
                if (changes.isEmpty()) {
                    append("No changes detected.")
                }
            }

            runOnUiThread {
                tvStatus.text = "Indexed ${current.size} files in ${duration}ms • ${changes.size} changes\nSaved: ${outFile.name}"
                tvOutput.text = preview
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
