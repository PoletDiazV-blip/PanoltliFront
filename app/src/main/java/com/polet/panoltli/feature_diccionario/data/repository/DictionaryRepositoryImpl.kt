package com.polet.panoltli.feature_diccionario.data.repository

import com.polet.panoltli.feature_diccionario.data.remote.DictionaryApi
import com.polet.panoltli.feature_diccionario.domain.model.SignItem
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DictionaryRepositoryImpl @Inject constructor(
    private val api: DictionaryApi,
) : DictionaryRepository {

    override suspend fun getDictionarySigns(search: String?): Result<List<SignItem>> {
        return try {
            val response = api.getSigns(search)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.map { dto ->
                    SignItem(
                        id = dto.id,
                        word = dto.word,
                        category = dto.category,
                        videoUrl = dto.videoUrl
                    )
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Error al obtener el diccionario del servidor"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}