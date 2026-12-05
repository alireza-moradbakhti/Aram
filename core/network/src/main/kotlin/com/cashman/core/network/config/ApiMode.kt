package com.cashman.core.network.config

/** `mock` keeps alpha off the network; `remote` talks to the selected environment. */
enum class ApiMode {
    MOCK,
    REMOTE,
}
