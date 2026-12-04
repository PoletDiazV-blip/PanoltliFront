package com.polet.panoltli.feature_perfil.data.repository

import com.polet.panoltli.feature_perfil.data.remote.ProfileApi
import com.polet.panoltli.feature_perfil.data.remote.UpdatePasswordRequestDto
import com.polet.panoltli.feature_perfil.domain.model.UserProfile
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val api: ProfileApi
) : ProfileRepository {

    override suspend fun getUserProfile(): Result<UserProfile> {
        return try {
            val response = api.getUserProfile()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Result.success(
                        UserProfile(
                            id = body.id,
                            name = body.name,
                            email = body.email
                        )
                    )
                } else {
                    Result.failure(IllegalStateException("Respuesta vacía del servidor"))
                }
            } else {
                Result.failure(IllegalStateException("Error ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updatePassword(
        currentPassword: String,
        newPassword: String
    ): Result<Unit> {
        return try {
            val request = UpdatePasswordRequestDto(
                currentPassword = currentPassword,
                newPassword = newPassword
            )
            val response: Response<Unit> = api.updatePassword(request)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Error ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}