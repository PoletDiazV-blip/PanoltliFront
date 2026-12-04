package com.polet.panoltli.feature_diccionario.data.repository

import com.polet.panoltli.feature_diccionario.domain.model.SignItem

interface DictionaryRepository {
    suspend fun getDictionarySigns(search: String? = null): Result<List<SignItem>>
}