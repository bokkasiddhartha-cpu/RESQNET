package com.example.resqnet.backend

data class AuthRequest(
    val googleIdToken: String
)

data class AuthResponse(
    val jwt: String,
    val refreshToken: String,
    val userId: String,
    val role: String?
)

data class RoleUpdateRequest(
    val role: String
)

data class UserProfileDto(
    val id: String,
    val displayName: String,
    val role: String?,
    val trustScore: Int,
    val relays: Int,
    val hops: Int
)

data class SoseventRequest(
    val latitude: Double?,
    val longitude: Double?,
    val message: String
)

data class GenericResponse(
    val success: Boolean,
    val message: String
)

