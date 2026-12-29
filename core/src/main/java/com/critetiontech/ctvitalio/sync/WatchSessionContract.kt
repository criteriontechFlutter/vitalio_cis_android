package com.critetiontech.ctvitalio.sync

/**
 * Wearable Data Layer contract for syncing the logged-in patient from the phone to the watch.
 * The phone writes a DataItem at [PATH]; the watch listens for it.
 */
object WatchSessionContract {
    const val PATH = "/vitalio/session"

    const val KEY_LOGGED_IN = "loggedIn"
    const val KEY_PID = "pid"
    const val KEY_CLIENT_ID = "clientId"
    const val KEY_UHID = "uhId"
    const val KEY_NAME = "name"

    /**
     * The server the phone is signed in to ("https://cis.vitalio.care"). The patient ids belong to
     * that server, so the watch must save there too; it used to be fixed to staging.
     */
    const val KEY_API_HOST = "apiHost"

    /** False when this patient's client has no voice assistant (Digi Doctor): the watch app is off. */
    const val KEY_VOICE_ALLOWED = "voiceAllowed"

    /** Used when a phone app from before [KEY_API_HOST] sends no host: release builds are production. */
    const val DEFAULT_API_HOST = "https://cis.vitalio.care"
}