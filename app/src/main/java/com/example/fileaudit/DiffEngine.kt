package com.example.fileaudit

object DiffEngine {
    fun diff(
        previous: Map<String, FileRecord>,
        currentList: List<FileRecord>,
        enabledTypes: Set<FileCategory>
    ): List<ChangeEvent> {
        val currentByPath = HashMap<String, FileRecord>(currentList.size)
        val currentByNameAndType = HashMap<Pair<String, FileCategory>, MutableList<FileRecord>>()

        for (rec in currentList) {
            currentByPath[rec.path] = rec
            val key = rec.fileName to rec.fileType
            currentByNameAndType.getOrPut(key) { mutableListOf() }.add(rec)
        }

        val events = ArrayList<ChangeEvent>()
        val matchedNewPaths = HashSet<String>()

        // 1. Check previous records for modified, moved, or deleted
        for ((oldPath, oldRec) in previous) {
            if (oldRec.fileType !in enabledTypes) continue

            val samePathNow = currentByPath[oldPath]
            if (samePathNow != null) {
                matchedNewPaths.add(samePathNow.path)
                if (samePathNow.fileSize != oldRec.fileSize || samePathNow.fileDate != oldRec.fileDate) {
                    events.add(
                        ChangeEvent(
                            type = ChangeType.MODIFIED,
                            fileName = samePathNow.fileName,
                            fileType = samePathNow.fileType,
                            fileDate = samePathNow.fileDate,
                            fileSize = samePathNow.fileSize,
                            path = samePathNow.path,
                            oldSize = oldRec.fileSize,
                            oldDate = oldRec.fileDate
                        )
                    )
                }
                continue
            }

            // Missing at oldPath -> search by (fileName, fileType)
            val candidates = currentByNameAndType[oldRec.fileName to oldRec.fileType]
                ?.filter { it.path !in previous && it.path !in matchedNewPaths }

            if (!candidates.isNullOrEmpty()) {
                val movedTo = candidates.first()
                matchedNewPaths.add(movedTo.path)
                events.add(
                    ChangeEvent(
                        type = ChangeType.MOVED,
                        fileName = movedTo.fileName,
                        fileType = movedTo.fileType,
                        fileDate = movedTo.fileDate,
                        fileSize = movedTo.fileSize,
                        path = movedTo.path,
                        oldPath = oldRec.path
                    )
                )
            } else {
                events.add(
                    ChangeEvent(
                        type = ChangeType.DELETED,
                        fileName = oldRec.fileName,
                        fileType = oldRec.fileType,
                        fileDate = oldRec.fileDate,
                        fileSize = oldRec.fileSize,
                        path = oldRec.path
                    )
                )
            }
        }

        // 2. Remaining unmatched current files are newly created
        for (rec in currentList) {
            if (rec.fileType !in enabledTypes) continue
            if (rec.path !in previous && rec.path !in matchedNewPaths) {
                events.add(
                    ChangeEvent(
                        type = ChangeType.CREATED,
                        fileName = rec.fileName,
                        fileType = rec.fileType,
                        fileDate = rec.fileDate,
                        fileSize = rec.fileSize,
                        path = rec.path
                    )
                )
            }
        }

        return events
    }
}
