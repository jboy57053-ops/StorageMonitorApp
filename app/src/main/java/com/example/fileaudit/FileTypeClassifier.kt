package com.example.fileaudit

object FileTypeClassifier {
    private val video = setOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "3gp")
    private val photo = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg")
    private val zip = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz")
    private val app = setOf("apk", "apks", "xapk", "aab", "obb")
    private val audio = setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "opus", "wma")
    private val doc = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "json", "xml", "md")

    fun classify(extension: String): FileCategory {
        return when (extension.lowercase()) {
            in video -> FileCategory.VIDEO
            in photo -> FileCategory.PHOTO
            in zip -> FileCategory.ZIP
            in app -> FileCategory.APP
            in audio -> FileCategory.AUDIO
            in doc -> FileCategory.DOCUMENT
            else -> FileCategory.UNKNOWN
        }
    }
}
