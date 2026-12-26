package com.example.fileaudit

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.Executors

class WatcherAccessibilityService : AccessibilityService() {

    private val executor = Executors.newSingleThreadExecutor()
    private var inTargetApp = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val prefs = getSharedPreferences("file_audit_prefs", MODE_PRIVATE)
        val enabled = prefs.getBoolean("watcher_enabled", true)
        if (!enabled) return

        val watchedPackages = prefs.getStringSet(
            "watched_packages",
            DEFAULT_WATCHED
        ) ?: DEFAULT_WATCHED

        val nowInTarget = pkg in watchedPackages

        if (nowInTarget && !inTargetApp) {
            inTargetApp = true
        } else if (!nowInTarget && inTargetApp) {
            inTargetApp = false
            runCycleDiff()
        }
    }

    private fun runCycleDiff() {
        executor.execute {
            val prefs = getSharedPreferences("file_audit_prefs", MODE_PRIVATE)
            val enabledTypes = FileCategory.values()
                .filter { prefs.getBoolean("type_${it.name}", true) }
                .toSet()

            val start = System.currentTimeMillis()
            val previous = JsonStore.loadBaseline(this)
            val current = StorageScanner.scanAll(ignoredDir = JsonStore.rootLogDir)
            val changes = DiffEngine.diff(previous, current, enabledTypes)
            val duration = System.currentTimeMillis() - start

            JsonStore.saveBaseline(this, current)
            if (changes.isNotEmpty()) {
                val result = ScanResult(
                    timestamp = System.currentTimeMillis(),
                    durationMs = duration,
                    totalIndexed = current.size,
                    changes = changes
                )
                JsonStore.exportScanResult(result, isManual = false)
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }

    companion object {
        val DEFAULT_WATCHED = setOf(
            "ru.zdevs.zarchiver",
            "com.sec.android.app.myfiles",
            "com.sec.android.gallery3d"
        )
    }
}
