package com.praropp.moviesphere.domain.usecase.login

import com.praropp.moviesphere.domain.model.User
import com.praropp.moviesphere.domain.repository.AuthRepository
import com.praropp.moviesphere.domain.util.Result
import javax.inject.Inject

/**
 * Use-case that wraps the login operation from [AuthRepository].
 *
 * Why a use-case here?
 *  - Keeps the ViewModel thin — it does not know about repository internals
 *  - Makes it easy to add cross-cutting logic later (e.g. analytics, input sanitisation)
 *    without touching the ViewModel or repository
 *
 * Usage: `loginUseCase(email, password)` — the operator fun invoke() allows
 * the use-case to be called like a regular function.
 */
class LoginUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    /**
     * Delegates to [AuthRepository.login].
     * Returns [Result.Success] with the domain [User] on success,
     * or [Result.Error] with a human-readable message on failure.
     */
    suspend operator fun invoke(email: String, password: String): Result<User> =
        repository.login(email, password)
}
