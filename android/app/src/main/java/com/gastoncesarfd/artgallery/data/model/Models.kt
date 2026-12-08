package com.gastoncesarfd.artgallery.data.model

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class UserDto(val id: Int, val username: String)

@Serializable
data class LoginResponse(
    val token: String,
    val tokenType: String,
    val expiresIn: Long,
    val user: UserDto,
)

/** Ítem del listado (card de la pantalla principal). */
@Serializable
data class ArtworkSummary(
    val id: Int,
    val title: String,
    val author: String,
    val year: String,
    val technique: String,
    val dimensions: String,
    val imageUrl: String,
)

@Serializable
data class ArtworkPage(
    val page: Int,
    val pageSize: Int,
    val totalItems: Int,
    val totalPages: Int,
    val hasNext: Boolean,
    val items: List<ArtworkSummary>,
)

/** Detalle de la obra (pantalla de detalle). */
@Serializable
data class ArtworkDetail(
    val id: Int,
    val title: String,
    val author: String,
    val year: String,
    val technique: String,
    val dimensions: String,
    val museum: String,
    val description: String,
    val imageUrl: String,
)
