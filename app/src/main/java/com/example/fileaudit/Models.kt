package com.example.fileaudit

import org.json.JSONArray
import org.json.JSONObject

enum class FileCategory {
    VIDEO, PHOTO, ZIP, APP, AUDIO, DOCUMENT, UNKNOWN
}

enum class ChangeType {
    CREATED, MODIFIED, MOVED, DELETED
}

data class FileRecord(
    val fileName: String,
    val fileType: FileCategory,
    val fileDate: Long,
    val fileSize: Long,
    val path: String,
    val extension: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("fileName", fileName)
        put("fileType", fileType.name)
        put("fileDate", fileDate)
        put("fileSize", fileSize)
        put("path", path)
        put("extension", extension)
    }

    companion object {
        fun fromJson(obj: JSONObject): FileRecord = FileRecord(
            fileName = obj.getString("fileName"),
            fileType = FileCategory.valueOf(obj.getString("fileType")),
            fileDate = obj.getLong("fileDate"),
            fileSize = obj.getLong("fileSize"),
            path = obj.getString("path"),
            extension = obj.optString("extension", "")
        )
    }
}

data class ChangeEvent(
    val type: ChangeType,
    val fileName: String,
    val fileType: FileCategory,
    val fileDate: Long,
    val fileSize: Long,
    val path: String,
    val oldPath: String? = null,
    val oldSize: Long? = null,
    val oldDate: Long? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("type", type.name)
        put("fileName", fileName)
        put("fileType", fileType.name)
        put("fileDate", fileDate)
        put("fileSize", fileSize)
        put("path", path)
        if (oldPath != null) put("oldPath", oldPath)
        if (oldSize != null) put("oldSize", oldSize)
        if (oldDate != null) put("oldDate", oldDate)
    }
}

data class ScanResult(
    val timestamp: Long,
    val durationMs: Long,
    val totalIndexed: Int,
    val changes: List<ChangeEvent>
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("timestamp", timestamp)
        put("durationMs", durationMs)
        put("totalIndexed", totalIndexed)
        put("changeCount", changes.size)
        put("changes", JSONArray().apply {
            changes.forEach { put(it.toJson()) }
        })
    }
}
