package com.example.rutasdeviaje.model

/**
 * Estat únic de la interfície del diari de viatges.
 *
 * Agrupa els camps del formulari, els seus missatges d'error, si el formulari és vàlid i la llista
 * de rutes desades. La vista només observa aquest objecte; qualsevol canvi es fa amb `.copy()`.
 */
data class TravelDiaryUiState(
    val routeName: String = "",
    val destination: String = "",
    val difficulty: Difficulty = Difficulty.FACIL,
    val estimatedBudget: String = "",
    val date: String = "",
    val isSolo: Boolean = false,
    val notes: String = "",
    val routeNameError: String? = null,
    val destinationError: String? = null,
    val budgetError: String? = null,
    val dateError: String? = null,
    val isFormValid: Boolean = false,
    val savedRoutes: List<RouteEntry> = emptyList(),
    val exportMessage: String? = null
)
