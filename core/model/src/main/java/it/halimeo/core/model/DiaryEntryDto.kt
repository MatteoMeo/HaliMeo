package it.halimeo.core.model

/** Transport representation shared by the persistence and network layers. */
data class DiaryEntryDto(
    val id: String,
    val title: String,
    val body: String,
    val category: String,
    val memoryDate: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val photoUpdatedAt: Long = 0L,
    val photoDeletedAt: Long? = null,
    val ownerId: String = ""
)
