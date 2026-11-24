package com.example.rutasdeviaje.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.rutasdeviaje.viewmodel.TravelDiaryViewModel

private const val ROUTE_ID_ARG = "routeId"

/** Rutes de navegació de l'aplicació. */
object Routes {
    const val FORM = "form"
    const val HISTORY = "history"
    const val POSTAL = "postal/{$ROUTE_ID_ARG}"

    fun postal(routeId: String): String = "postal/$routeId"
}

/**
 * Graf de navegació de l'app. El formulari passa l'id de la ruta a la postal mitjançant un
 * argument de navegació; la postal recupera l'objecte complet del ViewModel.
 */
@Composable
fun TravelDiaryApp(viewModel: TravelDiaryViewModel) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    NavHost(navController = navController, startDestination = Routes.FORM) {
        composable(Routes.FORM) {
            FormScreen(
                state = state,
                onRouteNameChange = viewModel::onRouteNameChanged,
                onDestinationChange = viewModel::onDestinationChanged,
                onDifficultyChange = viewModel::onDifficultyChanged,
                onBudgetChange = viewModel::onBudgetChanged,
                onDateChange = viewModel::onDateChanged,
                onSoloChange = viewModel::onSoloChanged,
                onNotesChange = viewModel::onNotesChanged,
                onGenerate = {
                    viewModel.generateRoute()?.let { id ->
                        navController.navigate(Routes.postal(id))
                    }
                },
                onOpenHistory = { navController.navigate(Routes.HISTORY) }
            )
        }

        composable(Routes.HISTORY) {
            HistoryScreen(
                routes = state.savedRoutes,
                onOpen = { id -> navController.navigate(Routes.postal(id)) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.POSTAL,
            arguments = listOf(navArgument(ROUTE_ID_ARG) { type = NavType.StringType })
        ) { entry ->
            val routeId = entry.arguments?.getString(ROUTE_ID_ARG)
            val route = routeId?.let(viewModel::routeById)
            if (route == null) {
                MissingRouteScreen(onBack = { navController.popBackStack() })
            } else {
                PostalScreen(
                    route = route,
                    exportMessage = state.exportMessage,
                    onExport = { uri -> viewModel.exportRoute(route, uri) },
                    onConsumeMessage = viewModel::consumeExportMessage,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun MissingRouteScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("No s'ha trobat la ruta.")
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onBack) { Text("Tornar") }
    }
}
