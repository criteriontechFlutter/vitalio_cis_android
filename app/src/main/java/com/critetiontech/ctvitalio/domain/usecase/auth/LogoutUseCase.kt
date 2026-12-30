package com.critetiontech.ctvitalio.domain.usecase.auth

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.AuthRepository

class LogoutUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(uhid: String, deviceToken: String): DomainResult<Unit> = repository.logout(uhid, deviceToken)
}
