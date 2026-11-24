package com.example.rutasdeviaje.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.rutasdeviaje.model.RouteEntry
import com.example.rutasdeviaje.model.toChronicleText

/**
 * Pantalla 2: postal visual de la ruta amb exportació externa (SAF) i compartir.
 *
 * El llançador de `CreateDocument` viu aquí perquè necessita el cicle de vida de l'Activity; en
 * rebre la `Uri` es delega l'escriptura al ViewModel (fora del fil principal).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostalScreen(
    route: RouteEntry,
    exportMessage: String?,
    onExport: (Uri) -> Unit,
    onConsumeMessage: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val chronicle = remember(route) { route.toChronicleText() }
    val defaultFileName = remember(route) {
        "cronica_${route.routeName.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")}.md"
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let(onExport)
    }

    LaunchedEffect(exportMessage) {
        exportMessage?.let {
            snackbarHostState.showSnackbar(it)
            onConsumeMessage()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Postal de viatge") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Enrere") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = route.destination,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = route.routeName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = route.date,
                        style = MaterialTheme.typography.labelLarge
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = {},
                            label = { Text(route.difficulty.label) }
                        )
                        AssistChip(
                            onClick = {},
                            label = { Text(if (route.isSolo) "En solitari" else "En companyia") }
                        )
                    }

                    Text(
                        text = "Pressupost: ${
                            String.format(locale, "%.2f", route.estimatedBudget)
                        } €",
                        style = MaterialTheme.typography.bodyLarge
                    )

                    if (route.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = route.notes,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Button(
                onClick = { exportLauncher.launch(defaultFileName) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Exportar Crònica (.md / .txt)")
            }

            OutlinedButton(
                onClick = { shareChronicle(context, chronicle) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Compartir")
            }
        }
    }
}

private fun shareChronicle(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir crònica"))
}
