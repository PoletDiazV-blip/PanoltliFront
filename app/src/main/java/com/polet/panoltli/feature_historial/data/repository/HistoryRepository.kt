package com.polet.panoltli.feature_historial.data.repository

import com.polet.panoltli.feature_historial.domain.model.HistoryItem

interface HistoryRepository {
    suspend fun getHistory(page: Int = 0): Result<List<HistoryItem>>
    suspend fun deleteHistoryItem(id: String): Result<Unit>
    suspend fun createHistory(inputText: String, translatedOutput: String): Result<HistoryItem>
}