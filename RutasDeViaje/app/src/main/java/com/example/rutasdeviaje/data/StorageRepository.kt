package com.example.rutasdeviaje.data

import android.content.Context
import android.net.Uri
import com.example.rutasdeviaje.model.RouteEntry
import java.io.File

/**
 * Contracte d'emmagatzematge que consumeix el ViewModel.
 *
 * Es defineix com a interfície per poder injectar un doble de prova als tests unitaris sense
 * dependre d'Android.
 */
interface RouteStorage {
    fun loadRoutes(): List<RouteEntry>
    fun saveRoutes(routes: List<RouteEntry>)
    fun writeToUri(uri: Uri, content: String): Boolean
}

/**
 * Implementació real:
 * - Històric privat a l'emmagatzematge intern (`filesDir/diari_viatges.json`).
 * - Exportació al fitxer que triï l'usuari via SAF (`contentResolver.openOutputStream`).
 */
class StorageRepository(private val context: Context) : RouteStorage {

    private val fileName = "diari_viatges.json"

    override fun loadRoutes(): List<RouteEntry> {
        val file = File(context.filesDir, fileName)
        if (!file.exists()) return emptyList()
        return runCatching { RouteJson.decodeRoutes(file.readText()) }.getOrDefault(emptyList())
    }

    override fun saveRoutes(routes: List<RouteEntry>) {
        File(context.filesDir, fileName).writeText(RouteJson.encodeRoutes(routes))
    }

    override fun writeToUri(uri: Uri, content: String): Boolean {
        return context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
            true
        } ?: false
    }
}
