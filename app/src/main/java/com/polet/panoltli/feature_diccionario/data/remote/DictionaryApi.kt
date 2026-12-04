package com.polet.panoltli.feature_diccionario.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface DictionaryApi {
    @GET("api/v1/dictionary")
    suspend fun getSigns(
        @Query("search") search: String? = null
    ): Response<List<SignDto>>
}