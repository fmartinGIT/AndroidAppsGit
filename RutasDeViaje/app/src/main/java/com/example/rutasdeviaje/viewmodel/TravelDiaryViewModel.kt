package com.example.rutasdeviaje.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rutasdeviaje.data.RouteStorage
import com.example.rutasdeviaje.model.Difficulty
import com.example.rutasdeviaje.model.RouteEntry
import com.example.rutasdeviaje.model.TravelDiaryUiState
import com.example.rutasdeviaje.model.toChronicleText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * ViewModel del diari de viatges (MVVM).
 *
 * Exposa un únic `StateFlow` immutable. Cada acció del formulari crea un estat nou amb `.copy()`
 * i recalcula la validesa. La persistència i l'exportació es fan fora del fil principal
 * (`ioDispatcher`), tal com recomana el manual d'emmagatzematge.
 */
class TravelDiaryViewModel(
    private val storage: RouteStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(TravelDiaryUiState())
    val uiState: StateFlow<TravelDiaryUiState> = _uiState.asStateFlow()

    init {
        loadRoutes()
    }

    private fun loadRoutes() {
        viewModelScope.launch(ioDispatcher) {
            val routes = storage.loadRoutes()
            _uiState.update { it.copy(savedRoutes = routes) }
        }
    }

    fun onRouteNameChanged(value: String) {
        _uiState.update { current ->
            val updated = current.copy(routeName = value, routeNameError = validateName(value))
            updated.copy(isFormValid = isFormValid(updated))
        }
    }

    fun onDestinationChanged(value: String) {
        _uiState.update { current ->
            val updated = current.copy(
                destination = value,
                destinationError = validateDestination(value)
            )
            updated.copy(isFormValid = isFormValid(updated))
        }
    }

    fun onDifficultyChanged(value: Difficulty) {
        _uiState.update { current ->
            val updated = current.copy(difficulty = value)
            updated.copy(isFormValid = isFormValid(updated))
        }
    }

    fun onBudgetChanged(value: String) {
        _uiState.update { current ->
            val clean = value.filter { it.isDigit() || it == '.' || it == ',' }
            val updated = current.copy(
                estimatedBudget = clean,
                budgetError = validateBudget(clean)
            )
            updated.copy(isFormValid = isFormValid(updated))
        }
    }

    fun onDateChanged(value: String) {
        _uiState.update { current ->
            val updated = current.copy(date = value, dateError = validateDate(value))
            updated.copy(isFormValid = isFormValid(updated))
        }
    }

    fun onSoloChanged(value: Boolean) {
        _uiState.update { current ->
            val updated = current.copy(isSolo = value)
            updated.copy(isFormValid = isFormValid(updated))
        }
    }

    fun onNotesChanged(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    /**
     * Valida, crea la ruta, la desa a l'històric i retorna el seu id per navegar-hi.
     * Retorna `null` si el formulari encara no és vàlid.
     */
    fun generateRoute(): String? {
        val state = _uiState.value
        if (!state.isFormValid) return null

        val route = RouteEntry(
            id = UUID.randomUUID().toString(),
            routeName = state.routeName.trim(),
            destination = state.destination.trim(),
            difficulty = state.difficulty,
            estimatedBudget = normalizeBudget(state.estimatedBudget),
            date = state.date,
            isSolo = state.isSolo,
            notes = state.notes.trim()
        )
        val updatedRoutes = state.savedRoutes + route

        _uiState.update {
            it.copy(
                savedRoutes = updatedRoutes,
                routeName = "",
                destination = "",
                difficulty = Difficulty.FACIL,
                estimatedBudget = "",
                date = "",
                isSolo = false,
                notes = "",
                routeNameError = null,
                destinationError = null,
                budgetError = null,
                dateError = null,
                isFormValid = false
            )
        }
        persist(updatedRoutes)
        return route.id
    }

    fun routeById(id: String): RouteEntry? =
        _uiState.value.savedRoutes.firstOrNull { it.id == id }

    /** Exporta la crònica al fitxer triat per l'usuari amb SAF. */
    fun exportRoute(route: RouteEntry, uri: Uri) {
        viewModelScope.launch(ioDispatcher) {
            val exported = storage.writeToUri(uri, route.toChronicleText())
            _uiState.update { it.copy(exportMessage = if (exported) "Crònica exportada correctament" else "No s'ha pogut desar la crònica") }
        }
    }

    fun consumeExportMessage() {
        _uiState.update { it.copy(exportMessage = null) }
    }

    private fun persist(routes: List<RouteEntry>) {
        viewModelScope.launch(ioDispatcher) { storage.saveRoutes(routes) }
    }

    private fun validateName(value: String): String? =
        if (value.isBlank()) "El nom de la ruta és obligatori" else null

    private fun validateDestination(value: String): String? =
        if (value.isBlank()) "El destí és obligatori" else null

    private fun validateBudget(value: String): String? {
        val amount = normalizeBudgetOrNull(value)
        return when {
            value.isBlank() -> "El pressupost és obligatori"
            amount == null -> "Introdueix un import vàlid"
            amount <= 0 -> "El pressupost ha de ser més gran que zero"
            else -> null
        }
    }

    private fun validateDate(value: String): String? =
        if (value.isBlank()) "Selecciona una data" else null

    private fun isFormValid(state: TravelDiaryUiState): Boolean {
        val budget = normalizeBudgetOrNull(state.estimatedBudget) ?: return false
        return state.routeName.isNotBlank() &&
            state.destination.isNotBlank() &&
            budget > 0 &&
            state.date.isNotBlank()
    }

    private fun normalizeBudgetOrNull(value: String): Double? =
        value.replace(',', '.').toDoubleOrNull()

    private fun normalizeBudget(value: String): Double =
        normalizeBudgetOrNull(value) ?: 0.0

    companion object {
        fun factory(storage: RouteStorage): ViewModelProvider.Factory = viewModelFactory {
            initializer { TravelDiaryViewModel(storage) }
        }
    }
}
