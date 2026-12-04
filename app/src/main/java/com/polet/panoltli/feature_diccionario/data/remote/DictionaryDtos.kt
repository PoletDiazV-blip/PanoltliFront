package com.polet.panoltli.feature_diccionario.data.remote

import com.google.gson.annotations.SerializedName

data class SignDto(
    @SerializedName("id") val id: String,
    @SerializedName("word") val word: String,
    @SerializedName("category") val category: String,
    @SerializedName("videoUrl") val videoUrl: String?
)