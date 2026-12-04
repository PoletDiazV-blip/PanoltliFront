package com.polet.panoltli.feature_historial.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface HistoryApi {
    // 1. Listar (ruta /me y espera un objeto paginado)
    @GET("api/v1/history/me")
    suspend fun getHistory(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<PageHistoryDto>

    // 2. Crear (lo usaremos cuando programemos el traductor)
    @POST("api/v1/history")
    suspend fun createHistory(
        @Body request: CreateHistoryRequestDto
    ): Response<HistoryItemDto>

    // 3. Borrar
    @DELETE("api/v1/history/{id}")
    suspend fun deleteHistoryItem(
        @Path("id") id: String
    ): Response<Unit>
}