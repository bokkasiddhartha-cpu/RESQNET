package com.example.resqnet.backend

class ResQnetRepository(
    private val backendClient: BackendClient,
    private val sessionStore: SessionStore
) {
    fun hasSession(): Boolean = !sessionStore.jwt().isNullOrBlank()

    suspend fun signInWithGoogle(idToken: String): Result<UserProfileDto> = runCatching {
        val auth = backendClient.api.authenticateWithGoogle(AuthRequest(googleIdToken = idToken))
        sessionStore.saveSession(auth.jwt, auth.refreshToken)
        backendClient.api.getProfile()
    }

    suspend fun getProfile(): Result<UserProfileDto> = runCatching {
        backendClient.api.getProfile()
    }

    suspend fun setRole(role: String): Result<UserProfileDto> = runCatching {
        backendClient.api.updateRole(RoleUpdateRequest(role))
    }

    suspend fun publishSos(message: String): Result<GenericResponse> = runCatching {
        backendClient.api.publishSos(SoseventRequest(latitude = null, longitude = null, message = message))
    }

    fun signOut() {
        sessionStore.clear()
    }
}

