package it.halimeo.app.network

import it.halimeo.app.data.DiaryEntryDto

data class SyncRequest(val changes: List<DiaryEntryDto>, val lastSyncAt: Long? = null)
data class SyncResponse(val changes: List<DiaryEntryDto>, val serverTime: Long)
