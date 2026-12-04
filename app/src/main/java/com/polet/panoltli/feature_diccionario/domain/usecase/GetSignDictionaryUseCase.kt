package com.polet.panoltli.feature_diccionario.domain.usecase

import com.polet.panoltli.feature_diccionario.data.repository.DictionaryRepository
import com.polet.panoltli.feature_diccionario.domain.model.SignItem
import javax.inject.Inject

class GetSignDictionaryUseCase @Inject constructor(
    private val repository: DictionaryRepository
) {
    suspend operator fun invoke(search: String? = null): Result<List<SignItem>> {
        return repository.getDictionarySigns(search)
    }
}