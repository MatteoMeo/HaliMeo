package it.halimeo.app.data

import androidx.room.*

@Entity(
    tableName = "diary_entries",
    indices = [
        Index(value = ["deletedAt", "memoryDate", "updatedAt"]),
        Index(value = ["syncState", "updatedAt"]),
        Index(value = ["photoSyncState", "photoUpdatedAt"])
    ]
)
data class DiaryEntry(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val category: String = "Ricordo",
    val memoryDate: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncState: String = "PENDING",
    val photoUri: String? = null,
    @ColumnInfo(defaultValue = "0") val photoUpdatedAt: Long = 0L,
    val photoDeletedAt: Long? = null,
    @ColumnInfo(defaultValue = "'SYNCED'") val photoSyncState: String = "SYNCED",
    @ColumnInfo(defaultValue = "''") val ownerId: String = "",
    // Retained as a legacy Room column so existing databases upgrade without a destructive migration.
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false
)

@Entity(
    tableName = "pending_social_actions",
    indices = [
        Index(value = ["entryId"]),
        Index(value = ["createdAt"]),
        Index(value = ["accountId", "createdAt"]),
        Index(value = ["entryId", "accountId", "type", "createdAt"])
    ]
)
data class PendingSocialAction(
    @PrimaryKey val id: String,
    val entryId: String,
    val type: String,
    @ColumnInfo(defaultValue = "''") val payload: String = "",
    val createdAt: Long,
    @ColumnInfo(defaultValue = "''") val accountId: String = ""
)

