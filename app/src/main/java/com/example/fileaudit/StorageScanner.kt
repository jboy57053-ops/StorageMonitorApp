package com.example.fileaudit

import java.io.File

object StorageScanner {
    const val ROOT_PATH = "/storage/emulated/0"

    fun scanAll(
        rootDir: File = File(ROOT_PATH),
        ignoredDir: File
    ): List<FileRecord> {
        val ignoredPrefix = ignoredDir.canonicalPath.trimEnd('/')
        val androidPrefix = File(rootDir, "Android").canonicalPath.trimEnd('/')
        val results = ArrayList<FileRecord>(4096)

        val stack = ArrayDeque<File>()
        stack.addLast(rootDir)

        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val currentPath = current.path.trimEnd('/')

            if (currentPath == androidPrefix || currentPath.startsWith("$androidPrefix/")) continue
            if (currentPath == ignoredPrefix || currentPath.startsWith("$ignoredPrefix/")) continue

            val children = current.listFiles() ?: continue
            for (child in children) {
                val childPath = child.path.trimEnd('/')
                if (child.isDirectory) {
                    if (childPath == androidPrefix || childPath == ignoredPrefix) continue
                    stack.addLast(child)
                } else {
                    val name = child.name
                    val ext = child.extension.lowercase()
                    val type = FileTypeClassifier.classify(ext)
                    val date = child.lastModified()
                    val size = child.length()
                    results.add(
                        FileRecord(
                            fileName = name,
                            fileType = type,
                            fileDate = date,
                            fileSize = size,
                            path = child.absolutePath,
                            extension = ext
                        )
                    )
                }
            }
        }
        return results
    }
}
