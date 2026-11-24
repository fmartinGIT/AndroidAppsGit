package com.example.rutasdeviaje.data

import com.example.rutasdeviaje.model.RouteEntry
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Serialització JSON de les rutes.
 *
 * S'aïlla en un objecte pur (sense `Context`) per poder-la provar en tests unitaris de JVM.
 */
object RouteJson {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val listSerializer = ListSerializer(RouteEntry.serializer())

    fun encodeRoutes(routes: List<RouteEntry>): String =
        json.encodeToString(listSerializer, routes)

    fun decodeRoutes(raw: String): List<RouteEntry> {
        if (raw.isBlank()) return emptyList()
        return json.decodeFromString(listSerializer, raw)
    }
}
