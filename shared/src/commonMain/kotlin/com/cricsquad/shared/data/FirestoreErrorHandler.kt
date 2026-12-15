package com.cricsquad.shared.data

import com.cricsquad.shared.platform.PlatformLog

object FirestoreErrorHandler {
    private const val TAG = "CricSquadFirestore"

    fun logAndMessage(operation: String, error: Throwable): String {
        PlatformLog.e(TAG, "Operation '$operation' failed: ${error.message}", error)
        val raw = error.message.orEmpty()
        return when {
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ||
                raw.contains("Missing or insufficient permissions", ignoreCase = true) ->
                "Access denied by CricSquad security rules during $operation. Verify you are signed in with the authorized account."
            raw.contains("UNAVAILABLE", ignoreCase = true) ||
                raw.contains("offline", ignoreCase = true) ||
                raw.contains("network", ignoreCase = true) ->
                "Network temporarily unavailable while $operation. Changes will sync when reconnected."
            raw.contains("ALREADY_EXISTS", ignoreCase = true) ->
                "A record with this unique value already exists."
            raw.contains("NOT_FOUND", ignoreCase = true) ->
                "Requested record was not found."
            raw.contains("FAILED_PRECONDITION", ignoreCase = true) ||
                raw.contains("index", ignoreCase = true) ->
                "Query requires an update ($operation). Please try again shortly."
            else -> raw.ifBlank { "Failed during $operation. Please try again." }
        }
    }
}
