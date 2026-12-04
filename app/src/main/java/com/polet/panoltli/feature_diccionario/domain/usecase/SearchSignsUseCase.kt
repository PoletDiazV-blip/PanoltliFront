package com.polet.panoltli.feature_diccionario.domain.usecase

import com.polet.panoltli.feature_diccionario.domain.model.SignItem
import javax.inject.Inject

class SearchSignsUseCase @Inject constructor() {
    operator fun invoke(signs: List<SignItem>, query: String, category: String): List<SignItem> {
        var filtered = signs

        // Filtrar por texto de búsqueda
        if (query.isNotBlank()) {
            filtered = filtered.filter { it.word.contains(query, ignoreCase = true) }
        }

        // Filtrar por categoría
        if (category.isNotBlank() && category != "Todos") {
            filtered = filtered.filter { it.category.equals(category, ignoreCase = true) }
        }

        return filtered
    }
}