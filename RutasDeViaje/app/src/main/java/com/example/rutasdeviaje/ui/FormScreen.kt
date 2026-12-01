package com.example.rutasdeviaje.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.rutasdeviaje.model.Difficulty
import com.example.rutasdeviaje.model.TravelDiaryUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pantalla 1: formulari de nova ruta amb validació en temps real.
 *
 * És una funció "stateless": rep l'estat i callbacks del ViewModel. Així la vista només pinta i
 * no guarda lògica de negoci.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(
    state: TravelDiaryUiState,
    onRouteNameChange: (String) -> Unit,
    onDestinationChange: (String) -> Unit,
    onDifficultyChange: (Difficulty) -> Unit,
    onBudgetChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onSoloChange: (Boolean) -> Unit,
    onNotesChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("Diari de viatges") }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Registra una nova ruta",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = state.routeName,
                onValueChange = onRouteNameChange,
                label = { Text("Nom de la ruta") },
                isError = state.routeNameError != null,
                supportingText = { SupportingError(state.routeNameError) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.destination,
                onValueChange = onDestinationChange,
                label = { Text("Destí") },
                isError = state.destinationError != null,
                supportingText = { SupportingError(state.destinationError) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Nivell de dificultat",
                style = MaterialTheme.typography.labelLarge
            )
            // FilterChip: selector d'opció única de Material 3; el seleccionat es marca
            // amb `selected` i tots comparteixen el mateix valor del camp `difficulty`.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Difficulty.entries.forEach { difficulty ->
                    FilterChip(
                        selected = state.difficulty == difficulty,
                        onClick = { onDifficultyChange(difficulty) },
                        label = { Text(difficulty.label) }
                    )
                }
            }

            OutlinedTextField(
                value = state.estimatedBudget,
                onValueChange = onBudgetChange,
                label = { Text("Pressupost estimat (€)") },
                isError = state.budgetError != null,
                supportingText = { SupportingError(state.budgetError) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (state.date.isBlank()) {
                            "Data de la ruta: selecciona una data"
                        } else {
                            "Data de la ruta: ${state.date}"
                        }
                    )
                }
                state.dateError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Ruta feta en solitari",
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(
                    checked = state.isSolo,
                    onCheckedChange = onSoloChange
                )
            }

            OutlinedTextField(
                value = state.notes,
                onValueChange = onNotesChange,
                label = { Text("Notes de l'experiència") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = onGenerate,
                enabled = state.isFormValid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Generar Postal / Crònica")
            }

            TextButton(
                onClick = onOpenHistory,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Consultar historial de rutes")
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onDateChange(formatDate(millis))
                    }
                    showDatePicker = false
                }) {
                    Text("Acceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel·lar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun SupportingError(message: String?) {
    if (message != null) {
        Text(text = message, color = MaterialTheme.colorScheme.error)
    }
}

private fun formatDate(millis: Long): String {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    // El DatePicker retorna el millis a les 00:00 UTC; formategem en UTC per no desplaçar el dia.
    formatter.timeZone = TimeZone.getTimeZone("UTC")
    return formatter.format(Date(millis))
}
