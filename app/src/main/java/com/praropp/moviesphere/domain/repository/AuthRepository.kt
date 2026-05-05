package com.praropp.moviesphere.domain.repository

import com.praropp.moviesphere.domain.model.User
import com.praropp.moviesphere.domain.util.Result

interface AuthRepository {
    suspend fun login(email: String, password: String): Result<User>
    suspend fun signUp(email: String, password: String): Result<User>
    fun isLoggedIn(): Boolean
    suspend fun logout()
}
