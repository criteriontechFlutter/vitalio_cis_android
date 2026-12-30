package com.critetiontech.ctvitalio.domain.model

/** Thrown when the request never reached the server, so the screen can say "you're offline". */
class HealthShareOfflineException : Exception("No connection")
