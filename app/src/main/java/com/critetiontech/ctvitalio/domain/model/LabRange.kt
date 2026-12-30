package com.critetiontech.ctvitalio.domain.model

/** Decides whether a lab value is inside the normal range printed on the report. */
object LabRange {

    /**
     * true = inside the normal range, false = outside, null = can't tell (no number, no range,
     * or a range with several bands such as "Male: 13-17 Female: 12-15").
     */
    fun isWithinRange(result: String?, range: String?): Boolean? {
        val r = result?.trim().orEmpty()
        val n = range?.trim().orEmpty()
        if (r.isEmpty() || n.isEmpty()) return null

        val value = firstNumber(r)
        val text = n.lowercase()
            .replace('–', '-').replace('—', '-').replace('−', '-')
            .replace(Regex("""(\d),(\d{3})\b"""), "$1$2") // 1,500 -> 1500

        if (value == null) {
            // Word results: "Negative" against "Negative", "Absent" against "Absent".
            val word = r.lowercase()
            return if (text.any(Char::isDigit)) null else word == text
        }

        val bands = Regex("""(\d+(?:\.\d+)?)\s*(?:-|to)\s*(\d+(?:\.\d+)?)""").findAll(text).toList()
        if (bands.size == 1) {
            val (lo, hi) = bands[0].destructured
            return value in lo.toDouble()..hi.toDouble()
        }
        if (bands.size > 1) return null

        val bound = firstNumber(text) ?: return null
        return when {
            Regex("""^(<=|≤|up\s*to|upto|max)""").containsMatchIn(text) -> value <= bound
            Regex("""^(<|less than|below)""").containsMatchIn(text) -> value < bound
            Regex("""^(>=|≥|min)""").containsMatchIn(text) -> value >= bound
            Regex("""^(>|more than|greater than|above)""").containsMatchIn(text) -> value > bound
            else -> null
        }
    }

    /** "4.8 H" -> 4.8, "1,200" -> 1200.0, "<0.5" -> 0.5, "Negative" -> null */
    private fun firstNumber(s: String): Double? =
        Regex("""\d+(?:\.\d+)?""").find(s.replace(Regex("""(\d),(\d{3})\b"""), "$1$2"))?.value?.toDoubleOrNull()
}
