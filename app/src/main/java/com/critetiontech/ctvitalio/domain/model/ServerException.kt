package com.critetiontech.ctvitalio.domain.model

/**
 * A call the server refused. [message] is always fit to show the patient; [reason] is set only when
 * it is the server's own words, for screens that have a better line of their own otherwise.
 */
class ServerException(message: String, val reason: String?) : Exception(message)
