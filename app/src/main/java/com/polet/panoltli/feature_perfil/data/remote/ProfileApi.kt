package com.polet.panoltli.feature_perfil.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface ProfileApi {

    @GET("api/v1/users/me")
    suspend fun getUserProfile(): Response<UserProfileDto>

    @POST("api/v1/users/me/password")
    suspend fun updatePassword(
        @Body body: UpdatePasswordRequestDto,
    ): Response<Unit>
}