package com.polet.panoltli.feature_historial.domain.model

data class HistoryItem(
    val id: String,
    val inputText: String,
    val translatedOutput: String?,
    val status: String,
    val createdAt: String
)