package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.domain.model.LabRange
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser

/**
 * Turns the AI lab-report answer into the InvestigationByPatient/InsertResult payload, and decides
 * whether each value is inside its normal range. Pure Kotlin so it can be unit tested.
 */
object LabResultMapper {

    private val gson = GsonBuilder().disableHtmlEscaping().create()

    /** Same rule the report screen colours results by. */
    fun isWithinRange(result: String?, range: String?): Boolean? = LabRange.isWithinRange(result, range)

    /**
     * The range as InsertResult can store it. Its stored procedure (proc_investigationResultByPatient,
     * opcode 11) splits the range at "-" and fails the WHOLE report ("Invalid length parameter passed
     * to the LEFT or SUBSTRING function") for any range without one: empty, "> 90", "Negative".
     * Until the procedure is fixed, every range sent has a "-":
     *  - blank -> "-"
     *  - "> 90", ">= 90", "above 90" -> "90 - "
     *  - "< 200", "<= 200", "up to 200" -> "0 - 200"
     *  - en/em dashes -> "-"
     *  - any other text -> "<text> -"
     * The isNormal flag is still worked out from the range as the report printed it.
     */
    fun storableRange(range: String?): String {
        val r = range?.trim().orEmpty().replace('–', '-').replace('—', '-').replace('−', '-')
        if (r.isEmpty()) return "-"
        if ('-' in r) return r
        val text = r.lowercase()
        val bound = Regex("""\d+(?:\.\d+)?""").find(r.replace(Regex("""(\d),(\d{3})\b"""), "$1$2"))?.value
        if (bound != null) {
            if (Regex("""^(>=|≥|>|min|more than|greater than|above)""").containsMatchIn(text)) return "$bound - "
            if (Regex("""^(<=|≤|<|up\s*to|upto|max|less than|below)""").containsMatchIn(text)) return "0 - $bound"
        }
        return "$r -"
    }

    /**
     * Payload for InsertResult, or null when the AI found no results (nothing worth saving).
     *
     * @param testName what the user typed as the test (e.g. "KFT"); the iOS app sends this as itemName
     * @param dateTime the report date the user picked, "yyyy-MM-dd HH:mm"
     */
    fun buildInsertPayload(
        aiResponseJson: String,
        uhid: String,
        clientId: Int,
        testName: String,
        dateTime: String,
    ): Map<String, Any>? {
        val first = runCatching {
            JsonParser.parseString(aiResponseJson).asJsonObject.getAsJsonArray("response")
                ?.firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
        }.getOrNull() ?: return null
        fun com.google.gson.JsonObject.str(k: String) =
            get(k)?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()

        val details = first.getAsJsonObject("patient_details")
        val labName = details?.str("lab_name").orEmpty()
        val when_ = dateTime.ifBlank { details?.str("collection_date").orEmpty() }

        val results = first.getAsJsonArray("report")?.mapNotNull { el ->
            val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val name = o.str("test_name")
            val result = o.str("result")
            if (name.isEmpty() || result.isEmpty()) return@mapNotNull null
            val range = o.str("normal_values")
            linkedMapOf(
                "result" to result,
                "resultDateTime" to when_,
                "subTestId" to o.str("id"),
                "unit" to o.str("unit"),
                "range" to storableRange(range),
                // Backend takes "1"/"0"; a value we can't judge is sent as normal, as before.
                "isNormal" to if (isWithinRange(result, range) == false) "0" else "1",
                "subTestName" to name,
            )
        }.orEmpty()
        if (results.isEmpty()) return null

        val itemName = testName.trim().takeIf { it.isNotEmpty() && !it.equals("General", true) }
            ?: labName.takeIf { it.isNotEmpty() }?.let { "$it Report" }
            ?: "Lab Report"

        val investigationDetails = listOf(linkedMapOf(
            "receiptNo" to "",
            "itemName" to itemName,
            "labName" to labName,
            "itemId" to "",
            "resultDateTime" to when_,
        ))

        return linkedMapOf(
            "userId" to 0,
            "uhid" to uhid,
            "investigationDetailsJson" to gson.toJson(investigationDetails),
            "investigationResultJson" to gson.toJson(results),
            "clientId" to clientId,
        )
    }
}
