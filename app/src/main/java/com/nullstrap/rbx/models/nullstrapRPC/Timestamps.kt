package com.nullstrap.rbx.models.nullstrapRPC

import kotlinx.serialization.Serializable

@Serializable
data class Timestamps(
    val start: Long? = null,
    val end: Long? = null
)