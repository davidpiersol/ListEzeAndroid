package com.listeze.listeze.domain

import java.util.UUID

data class Aisle(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val orderIndex: Int
)
