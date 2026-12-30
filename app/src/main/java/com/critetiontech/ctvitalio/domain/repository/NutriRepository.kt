package com.critetiontech.ctvitalio.domain.repository

import com.critetiontech.ctvitalio.model.NutriFood
import com.critetiontech.ctvitalio.model.NutriNutrient
import com.critetiontech.ctvitalio.model.NutriUnit

/** Food search → units for a food → nutrients for a serving. Failures are thrown with a message to show. */
interface NutriRepository {
    /** False when the build has no API key for the nutrition service. */
    val isConfigured: Boolean
    suspend fun searchFoods(prefix: String): List<NutriFood>
    suspend fun foodUnits(foodId: Int): List<NutriUnit>
    suspend fun nutrients(foodId: Int, quantity: Double, unitId: Int): List<NutriNutrient>
}
