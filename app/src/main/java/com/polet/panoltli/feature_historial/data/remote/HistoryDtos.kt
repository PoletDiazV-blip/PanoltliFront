package com.polet.panoltli.feature_historial.data.remote

import com.google.gson.annotations.SerializedName

// Lo que el backend devuelve al pedir la lista
data class HistoryItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("inputText") val inputText: String,
    @SerializedName("translatedOutput") val translatedOutput: String?,
    @SerializedName("status") val status: String,
    @SerializedName("createdAt") val createdAt: String
)

// Lo que el backend devuelve paginado (Page<TranslationHistoryResponseDto>)
data class PageHistoryDto(
    @SerializedName("content") val content: List<HistoryItemDto>,
    @SerializedName("totalElements") val totalElements: Int,
    @SerializedName("totalPages") val totalPages: Int,
    @SerializedName("number") val number: Int
)

// Lo que enviamos para guardar una nueva traducción
data class CreateHistoryRequestDto(
    @SerializedName("inputText") val inputText: String,
    @SerializedName("translatedOutput") val translatedOutput: String
)