package com.example.rutasdeviaje.model

import java.util.Locale

/**
 * Converteix una ruta en el text de la "postal / crònica" que es pot exportar o compartir.
 * S'usa tant per a l'exportació externa (SAF) com per al botó de compartir.
 */
fun RouteEntry.toChronicleText(): String = buildString {
    appendLine("# $routeName")
    appendLine()
    appendLine("**Destí:** $destination")
    appendLine("**Data:** $date")
    appendLine("**Dificultat:** ${difficulty.label}")
    appendLine("**Pressupost:** ${String.format(Locale.getDefault(), "%.2f", estimatedBudget)} €")
    appendLine("**En solitari:** ${if (isSolo) "Sí" else "No"}")
    if (notes.isNotBlank()) {
        appendLine()
        appendLine("## Relat de l'experiència")
        appendLine(notes)
    }
}
