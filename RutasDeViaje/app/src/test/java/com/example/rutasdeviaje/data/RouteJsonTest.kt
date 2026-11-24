package com.example.rutasdeviaje.data

import com.example.rutasdeviaje.model.Difficulty
import com.example.rutasdeviaje.model.RouteEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteJsonTest {

    private val sample = RouteEntry(
        id = "route-1",
        routeName = "Camí de Ronda",
        destination = "Costa Brava",
        difficulty = Difficulty.MODERADA,
        estimatedBudget = 150.5,
        date = "12/07/2026",
        isSolo = true,
        notes = "Vistes espectaculars."
    )

    @Test
    fun `encode and decode preserve every field`() {
        val encoded = RouteJson.encodeRoutes(listOf(sample))
        val decoded = RouteJson.decodeRoutes(encoded)
        assertEquals(listOf(sample), decoded)
    }

    @Test
    fun `encode produces readable json`() {
        val encoded = RouteJson.encodeRoutes(listOf(sample))
        assertTrue(encoded.contains("\"routeName\""))
        assertTrue(encoded.contains("Camí de Ronda"))
    }

    @Test
    fun `blank content decodes to empty list`() {
        assertEquals(emptyList<RouteEntry>(), RouteJson.decodeRoutes(""))
    }
}
