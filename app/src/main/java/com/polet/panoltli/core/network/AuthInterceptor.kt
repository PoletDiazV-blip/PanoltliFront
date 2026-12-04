package com.polet.panoltli.core.network

import com.polet.panoltli.core.data.TokenManager
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
 private val tokenManager: TokenManager
) : Interceptor {

 override fun intercept(chain: Interceptor.Chain): Response {
  val originalRequest = chain.request()
  val token = tokenManager.getToken()

  if (token.isNullOrBlank()) {
   return chain.proceed(originalRequest)
  }

  val authenticatedRequest = originalRequest.newBuilder()
   .header("Authorization", "Bearer $token")
   .build()

  return chain.proceed(authenticatedRequest)
 }
}

