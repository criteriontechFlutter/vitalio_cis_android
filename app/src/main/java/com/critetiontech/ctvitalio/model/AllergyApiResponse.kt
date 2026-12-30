package com.critetiontech.ctvitalio.model

data class AllergyApiResponse(
    val status: Int,
    val message: String,
    val responseValue: List<AllergyItem>
)

data class AllergyItem(
    val detailID: Int = 0,
    val detailsDate: String = "",
    val details: String = "",
    val substanceName: String = "",
    val allergy: String = "",
    val reaction: String = "",
    /** The server's record id, needed to edit or delete; 0 if it wasn't sent. detailID is not it. */
    val id: Int = 0
)