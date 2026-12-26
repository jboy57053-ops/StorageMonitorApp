package com.example.fileaudit

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object JsonStore {
    val rootLogDir = File(StorageScanner.ROOT_PATH, "FileAuditLogs")
    private val cycleDir = File(rootLogDir, "cycles")
    private val manualDir = File(rootLogDir, "manual")

    private fun baselineFile(context: Context): File = File(context.filesDir, "baseline_snapshot.json")

    fun loadBaseline(context: Context): Map<String, FileRecord> {
        val file = baselineFile(context)
        if (!file.exists()) return emptyMap()
        return runCatching {
            val arr = JSONArray(file.readText())
            val map = HashMap<String, FileRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val rec = FileRecord.fromJson(arr.getJSONObject(i))
                map[rec.path] = rec
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveBaseline(context: Context, records: List<FileRecord>) {
        val arr = JSONArray()
        records.forEach { arr.put(it.toJson()) }
        baselineFile(context).writeText(arr.toString())
    }

    fun exportScanResult(result: ScanResult, isManual: Boolean): File {
        val targetDir = if (isManual) manualDir else cycleDir
        if (!targetDir.exists()) targetDir.mkdirs()

        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date(result.timestamp))
        val prefix = if (isManual) "manual_scan_" else "cycle_diff_"
        val outFile = File(targetDir, "$prefix$stamp.json")
        outFile.writeText(result.toJson().toString(2))
        return outFile
    }
}
