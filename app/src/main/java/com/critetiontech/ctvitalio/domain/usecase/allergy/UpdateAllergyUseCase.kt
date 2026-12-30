package com.critetiontech.ctvitalio.domain.usecase.allergy

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.AllergyRepository
import com.critetiontech.ctvitalio.model.AllergyItem

class UpdateAllergyUseCase(private val repository: AllergyRepository) {
    suspend operator fun invoke(item: AllergyItem): DomainResult<Unit> =
        if (item.id <= 0) DomainResult.Error(IllegalArgumentException("The allergy has no record id"))
        else repository.updateAllergy(item)
}
