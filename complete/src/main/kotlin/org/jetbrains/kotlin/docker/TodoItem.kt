package org.jetbrains.kotlin.docker

import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
data class TodoItem(
    val title: String,
    val description: String,
    val completed: Boolean = false,
    val id: String = UUID.randomUUID().toString(),
)
