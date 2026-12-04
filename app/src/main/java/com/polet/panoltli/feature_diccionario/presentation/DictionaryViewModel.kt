package com.polet.panoltli.feature_diccionario.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polet.panoltli.feature_diccionario.domain.model.DictionaryState
import com.polet.panoltli.feature_diccionario.domain.usecase.GetSignDictionaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DictionaryViewModel @Inject constructor(
    private val getSignDictionaryUseCase: GetSignDictionaryUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow(DictionaryState())
    val state: StateFlow<DictionaryState> = _state.asStateFlow()

    init {
        loadSigns()
    }

    fun loadSigns(query: String? = null) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            getSignDictionaryUseCase(query).fold(
                onSuccess = { signs ->
                    _state.update { it.copy(isLoading = false, signs = signs, filteredSigns = signs) }
                },
                onFailure = { error ->
                    _state.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _state.update { it.copy(searchQuery = query) }
        // Aquí podrías implementar un Debounce para no buscar en cada letra, pero por ahora lo haremos simple.
        loadSigns(query.ifBlank { null })
    }

    fun onCategorySelected(category: String) {
        // Si decides buscar por categoría, puedes llamar a loadSigns(category)
        // Como el backend busca por palabra o categoría, lo usamos directo.
        _state.update { it.copy(selectedCategory = category) }
        if (category == "Todos") loadSigns(null) else loadSigns(category)
    }
}