package it.halimeo.app.feature.settings

import it.halimeo.app.data.DiaryEntry

/** Builds a standards-compliant CSV export from active diary entries. */
internal fun buildDiaryBackupCsv(entries: List<DiaryEntry>): String = buildString {
    appendLine("Titolo,Data,Categoria,Ricordo")
    entries.asSequence()
        .filter { it.deletedAt == null }
        .forEach { entry ->
            appendLine(
                listOf(entry.title, entry.memoryDate, entry.category, entry.body)
                    .joinToString(",") { escapeCsvField(it) }
            )
        }
}

private fun escapeCsvField(value: String): String =
    "\"" + value.replace("\"", "\"\"") + "\""
