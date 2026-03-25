package com.example.resqnet.backend

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface ResQnetApi {
    @POST("auth/google")
    suspend fun authenticateWithGoogle(@Body body: AuthRequest): AuthResponse

    @GET("users/me")
    suspend fun getProfile(): UserProfileDto

    @POST("users/me/role")
    suspend fun updateRole(@Body body: RoleUpdateRequest): UserProfileDto

    @POST("alerts/sos")
    suspend fun publishSos(@Body body: SoseventRequest): GenericResponse
}

