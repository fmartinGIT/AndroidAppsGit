package com.example.rutasdeviaje.viewmodel

import android.net.Uri
import com.example.rutasdeviaje.data.RouteStorage
import com.example.rutasdeviaje.model.Difficulty
import com.example.rutasdeviaje.model.RouteEntry
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TravelDiaryViewModelTest {

    private class FakeStorage(initial: List<RouteEntry> = emptyList()) : RouteStorage {
        var saved: List<RouteEntry> = initial
        override fun loadRoutes(): List<RouteEntry> = saved
        override fun saveRoutes(routes: List<RouteEntry>) { saved = routes }
        override fun writeToUri(uri: Uri, content: String): Boolean = true
    }

    private fun viewModel(storage: RouteStorage = FakeStorage()): TravelDiaryViewModel =
        TravelDiaryViewModel(storage, Dispatchers.Unconfined)

    @Test
    fun `form starts invalid`() {
        assertFalse(viewModel().uiState.value.isFormValid)
    }

    @Test
    fun `filling every field makes the form valid`() {
        val vm = viewModel()
        vm.onRouteNameChanged("Camí de Ronda")
        vm.onDestinationChanged("Costa Brava")
        vm.onBudgetChanged("150")
        vm.onDateChanged("12/07/2026")
        vm.onDifficultyChanged(Difficulty.EXIGENT)

        assertTrue(vm.uiState.value.isFormValid)
    }

    @Test
    fun `blank name shows validation error`() {
        val vm = viewModel()
        vm.onRouteNameChanged("   ")

        assertNotNull(vm.uiState.value.routeNameError)
        assertFalse(vm.uiState.value.isFormValid)
    }

    @Test
    fun `invalid budget shows error and blocks validity`() {
        val vm = viewModel()
        vm.onRouteNameChanged("Ruta")
        vm.onDestinationChanged("Girona")
        vm.onDateChanged("01/05/2026")
        vm.onBudgetChanged("abc")

        assertNotNull(vm.uiState.value.budgetError)
        assertFalse(vm.uiState.value.isFormValid)
    }

    @Test
    fun `generating a route persists it and resets the form`() {
        val storage = FakeStorage()
        val vm = viewModel(storage)
        vm.onRouteNameChanged("Camí de Ronda")
        vm.onDestinationChanged("Costa Brava")
        vm.onBudgetChanged("150")
        vm.onDateChanged("12/07/2026")

        val id = vm.generateRoute()

        assertNotNull(id)
        assertEquals(1, vm.uiState.value.savedRoutes.size)
        assertEquals(1, storage.saved.size)
        assertEquals("Costa Brava", storage.saved.first().destination)
        assertEquals("", vm.uiState.value.routeName)
        assertFalse(vm.uiState.value.isFormValid)
        assertNotNull(vm.routeById(id!!))
    }

    @Test
    fun `init loads persisted routes`() {
        val existing = RouteEntry(
            id = "x",
            routeName = "Ruta",
            destination = "Lleida",
            difficulty = Difficulty.FACIL,
            estimatedBudget = 50.0,
            date = "01/01/2026",
            isSolo = false,
            notes = ""
        )
        val vm = viewModel(FakeStorage(listOf(existing)))

        assertEquals(listOf(existing), vm.uiState.value.savedRoutes)
    }
}
