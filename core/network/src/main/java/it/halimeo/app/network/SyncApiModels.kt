package it.halimeo.app.network

import it.halimeo.core.model.DiaryEntryDto

data class SyncRequest(val changes: List<DiaryEntryDto>, val lastSyncAt: Long? = null)
data class SyncResponse(val changes: List<DiaryEntryDto>, val serverTime: Long)
