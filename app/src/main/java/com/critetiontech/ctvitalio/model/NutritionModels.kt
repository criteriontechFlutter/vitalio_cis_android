package com.critetiontech.ctvitalio.model

import com.google.gson.annotations.SerializedName

data class NutriFood(
    @SerializedName("foodID") val foodId: Int = 0,
    @SerializedName("foodName") val foodName: String? = null,
    @SerializedName("foodNameShort") val foodNameShort: String? = null,
    @SerializedName("foodImagePath") val foodImagePath: String? = null,
    @SerializedName("foodCategoryID") val foodCategoryId: Int = 0,
) {
    val displayName: String get() = (foodName ?: foodNameShort).orEmpty().trim()
}

data class NutriUnit(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("unitName") val unitName: String = "",
    @SerializedName("isDefault") val isDefault: Boolean = false,
)

data class NutriNutrient(
    @SerializedName("nutrientName") val nutrientName: String = "",
    @SerializedName("consumed") val consumed: String? = null,
    @SerializedName("unitName") val unitName: String? = null,
) {
    /** The API sends numbers as strings ("34.70000"), sometimes non-numeric ("VALUE"). */
    val amount: Double? get() = consumed?.trim()?.toDoubleOrNull()
}
