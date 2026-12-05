package com.cashman.core.network

import kotlinx.serialization.json.Json

/**
 * The Cash-man API speaks camelCase and follows the ASP.NET Core defaults: unknown
 * keys are ignored, absent nullable values are omitted on encode, and dates are
 * ISO-8601 strings. One instance is shared by the client, the mock and tests.
 */
val CashmanJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = false
}
