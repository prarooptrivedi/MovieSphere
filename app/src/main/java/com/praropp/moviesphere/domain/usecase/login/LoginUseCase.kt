package com.praropp.moviesphere.domain.usecase.login

import com.praropp.moviesphere.domain.model.User
import com.praropp.moviesphere.domain.repository.AuthRepository
import com.praropp.moviesphere.domain.util.Result
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(email: String, password: String): Result<User> =
        repository.login(email, password)
}
