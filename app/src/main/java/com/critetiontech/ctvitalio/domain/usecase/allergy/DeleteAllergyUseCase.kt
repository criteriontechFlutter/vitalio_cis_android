package com.critetiontech.ctvitalio.domain.usecase.allergy

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.AllergyRepository

class DeleteAllergyUseCase(private val repository: AllergyRepository) {
    suspend operator fun invoke(id: Int): DomainResult<Unit> =
        if (id <= 0) DomainResult.Error(IllegalArgumentException("The allergy has no record id"))
        else repository.deleteAllergy(id)
}
