package com.example.rutasdeviaje.model

import kotlinx.serialization.Serializable

/** Nivells de dificultat disponibles per a una ruta. */
@Serializable
enum class Difficulty(val label: String) {
    FACIL("Fàcil"),
    MODERADA("Moderada"),
    EXIGENT("Exigent")
}

/**
 * Model immutable d'una ruta del diari de viatges.
 *
 * És una `data class` perquè Compose la pugui comparar per valor i perquè es pugui serialitzar
 * directament a JSON amb kotlinx.serialization. No conté lògica: la validació i la persistència
 * viuen al ViewModel i al repositori.
 */
@Serializable
data class RouteEntry(
    val id: String,
    val routeName: String,
    val destination: String,
    val difficulty: Difficulty,
    val estimatedBudget: Double,
    val date: String,
    val isSolo: Boolean,
    val notes: String
)
