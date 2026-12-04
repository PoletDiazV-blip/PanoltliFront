package com.polet.panoltli.feature_historial.data.repository

import com.polet.panoltli.feature_historial.data.remote.CreateHistoryRequestDto
import com.polet.panoltli.feature_historial.data.remote.HistoryApi
import com.polet.panoltli.feature_historial.domain.model.HistoryItem
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryRepositoryImpl @Inject constructor(
    private val api: HistoryApi
) : HistoryRepository {

    override suspend fun getHistory(page: Int): Result<List<HistoryItem>> {
        return try {
            val response = api.getHistory(page = page)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.content.map { dto ->
                    HistoryItem(
                        id = dto.id,
                        inputText = dto.inputText,
                        translatedOutput = dto.translatedOutput,
                        status = dto.status,
                        createdAt = dto.createdAt
                    )
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Error al cargar el historial: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteHistoryItem(id: String): Result<Unit> {
        return try {
            val response = api.deleteHistoryItem(id)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("No se pudo eliminar el elemento"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createHistory(inputText: String, translatedOutput: String): Result<HistoryItem> {
        return try {
            val request = CreateHistoryRequestDto(inputText, translatedOutput)
            val response = api.createHistory(request)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!
                Result.success(
                    HistoryItem(
                        id = dto.id,
                        inputText = dto.inputText,
                        translatedOutput = dto.translatedOutput,
                        status = dto.status,
                        createdAt = dto.createdAt
                    )
                )
            } else {
                Result.failure(Exception("Error al crear historial: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}