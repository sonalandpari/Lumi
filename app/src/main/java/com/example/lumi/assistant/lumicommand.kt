package com.example.lumi.assistant

sealed interface LumiCommand {
    data class AddReminder(
        val title: String,
        val atMillis: Long,
        val note: String? = null
    ) : LumiCommand

    // Lumi understood the request but needs one more detail
    data class NeedsInfo(val message: String) : LumiCommand

    // Lumi did not understand the request
    data class Unknown(val text: String) : LumiCommand
}