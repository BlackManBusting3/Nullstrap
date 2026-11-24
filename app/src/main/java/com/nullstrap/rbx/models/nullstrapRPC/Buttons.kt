package com.nullstrap.rbx.models.nullstrapRPC

import kotlinx.serialization.Serializable

@Serializable
data class Buttons(
    val items: List<String> = emptyList()
)