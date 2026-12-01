package fmdev.kotlin001.parellesapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import fmdev.kotlin001.parellesapp.ui.theme.ParellesAppTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ==========================================
// 1. MODELOS DE DATOS Y ESTADO DEL JUEGO
// ==========================================

/**
 * Representa los 3 estados posibles en los que puede estar una carta:
 * - FACE_DOWN: Tapada (reverso visible)
 * - FACE_UP: Destapada temporalmente durante un turno
 * - MATCHED: Emparejada permanentemente
 */
enum class CardState {
    FACE_DOWN,
    FACE_UP,
    MATCHED
}

/**
 * Modelo de datos inmutable para cada carta del juego.
 * Contiene el ID, el recurso de imagen frontal y su estado actual.
 */
data class CardModel(
    val id: Int,
    val faceDrawableRes: Int,
    val state: CardState = CardState.FACE_DOWN
) {
    // Propiedad de conveniencia para verificar si la carta muestra su cara frontal
    val isVisible: Boolean get() = state != CardState.FACE_DOWN
}

/**
 * Estado completo de la interfaz de usuario (UI State) expuesto mediante StateFlow.
 */
data class GameUiState(
    val cards: List<CardModel> = emptyList(),
    val backgroundRes: Int = R.drawable.fondo_azul,
    val pairsFound: Int = 0,
    val isProcessing: Boolean = false,
    val isGameOver: Boolean = false
)

// ==========================================
// 2. VIEWMODEL Y LÓGICA DE NEGOCIO
// ==========================================

/**
 * ViewModel principal del Juego de las Parejas.
 * Se encarga de gestionar la partida, barajar las cartas y procesar los turnos.
 */
class GameViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var processJob: Job? = null
    private val selectedIndices = mutableListOf<Int>()

    // Colección de las 4 caras (4 parejas = 8 cartas en total)
    private val faces = listOf(
        R.drawable.chiquito,
        R.drawable.eugenio,
        R.drawable.rubianes,
        R.drawable.faemino
    )

    init {
        resetGame()
    }

    /**
     * Reinicia la partida cancelando tareas pendientes, limpiando selecciones
     * y generando un nuevo conjunto barajado de 8 cartas.
     */
    fun resetGame() {
        processJob?.cancel()
        processJob = null
        selectedIndices.clear()

        // Duplicar las 4 imágenes para crear las 4 parejas y barajarlas
        val cardList = (faces + faces).shuffled().mapIndexed { index, drawableRes ->
            CardModel(id = index, faceDrawableRes = drawableRes)
        }

        _uiState.value = GameUiState(cards = cardList)
    }

    /**
     * Procesa la pulsación sobre una carta dada su posición (índice en la rejilla).
     */
    fun onCardClick(clickedIndex: Int) {
        val currentState = _uiState.value

        // Ignorar clics si se está procesando un turno o el índice está fuera de rango
        if (currentState.isProcessing || clickedIndex !in currentState.cards.indices) return

        val clickedCard = currentState.cards[clickedIndex]
        if (clickedCard.isVisible) return // Ignorar si la carta ya está visible

        // Revelar la carta seleccionada
        val updatedCards = currentState.cards.toMutableList()
        updatedCards[clickedIndex] = clickedCard.copy(state = CardState.FACE_UP)
        selectedIndices.add(clickedIndex)

        if (selectedIndices.size == 1) {
            // Primera carta seleccionada en el turno
            _uiState.value = currentState.copy(cards = updatedCards)
        } else if (selectedIndices.size == 2) {
            // Segunda carta seleccionada: iniciar resolución del turno
            val firstIndex = selectedIndices[0]
            val secondIndex = selectedIndices[1]

            val firstCard = updatedCards[firstIndex]
            val secondCard = updatedCards[secondIndex]
            val isMatch = firstCard.faceDrawableRes == secondCard.faceDrawableRes

            // Bloquear clics y mostrar color de fondo según acierto (amarillo) o error (rojo)
            val targetBg = if (isMatch) R.drawable.fondo_amarillo else R.drawable.fondo_rojo
            _uiState.value = currentState.copy(
                cards = updatedCards,
                backgroundRes = targetBg,
                isProcessing = true
            )

            // Pausa de 1 segundo para visualización antes de actualizar el estado final
            processJob = viewModelScope.launch {
                delay(1000)
                selectedIndices.clear()

                if (isMatch) {
                    // Acierto: marcar ambas cartas como emparejadas permanentemente
                    val nextPairsFound = currentState.pairsFound + 1
                    val isVictory = nextPairsFound == 4

                    val nextCards = updatedCards.mapIndexed { idx, card ->
                        if (idx == firstIndex || idx == secondIndex) card.copy(state = CardState.MATCHED) else card
                    }

                    _uiState.value = GameUiState(
                        cards = nextCards,
                        backgroundRes = if (isVictory) R.drawable.fondo_verde else R.drawable.fondo_azul,
                        pairsFound = nextPairsFound,
                        isProcessing = false,
                        isGameOver = isVictory
                    )
                } else {
                    // Fallo: volver a tapar ambas cartas
                    val nextCards = updatedCards.mapIndexed { idx, card ->
                        if (idx == firstIndex || idx == secondIndex) card.copy(state = CardState.FACE_DOWN) else card
                    }

                    _uiState.value = GameUiState(
                        cards = nextCards,
                        backgroundRes = R.drawable.fondo_azul,
                        pairsFound = currentState.pairsFound,
                        isProcessing = false,
                        isGameOver = false
                    )
                }
            }
        }
    }
}

// ==========================================
// 3. ACTIVIDAD PRINCIPAL (ENTRY POINT)
// ==========================================

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // Habilitar diseño de pantalla completa detrás de barras del sistema
        setContent {
            ParellesAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    GameScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

// ==========================================
// 4. INTERFAZ DE USUARIO COMPOSE (GAME SCREEN)
// ==========================================

/**
 * Pantalla principal del juego. Organiza la imagen de fondo, el marcador superior,
 * la rejilla adaptable de cartas y el diálogo de victoria.
 */
@Composable
fun GameScreen(
    modifier: Modifier = Modifier,
    viewModel: GameViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        // 4.1 Imagen de fondo dinámica (cubre toda la pantalla Edge-to-Edge)
        Image(
            painter = painterResource(id = uiState.backgroundRes),
            contentDescription = "Fondo de pantalla",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 4.2 Cabecera con título, contador de parejas y botón de reinicio
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Juego de las Parejas",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Parejas: ${uiState.pairsFound} / 4",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                        Button(
                            onClick = { viewModel.resetGame() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1E88E5),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = "Reiniciar")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4.3 Rejilla 2x4 Adaptable con Cartas 100% Cuadradas
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val spacing = 8.dp
                val maxCardWidth = (maxWidth - spacing) / 2
                val maxCardHeight = (maxHeight - spacing * 3) / 4

                // El tamaño del cuadrado se determina por la dimensión más restringida
                val squareSize = if (maxCardWidth < maxCardHeight) maxCardWidth else maxCardHeight

                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (rowIndex in 0 until 4) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (colIndex in 0 until 2) {
                                val cardIndex = rowIndex * 2 + colIndex
                                if (cardIndex < uiState.cards.size) {
                                    val card = uiState.cards[cardIndex]
                                    CardItem(
                                        card = card,
                                        isProcessing = uiState.isProcessing,
                                        onCardClick = { viewModel.onCardClick(cardIndex) },
                                        modifier = Modifier.size(squareSize)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4.4 Diálogo emergente de victoria
        if (uiState.isGameOver) {
            AlertDialog(
                onDismissRequest = { },
                title = {
                    Text(text = "¡Enhorabuena!", fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(text = "¡Has encontrado las 4 parejas con éxito!")
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.resetGame() }) {
                        Text(text = "Jugar de nuevo")
                    }
                }
            )
        }
    }
}

// ==========================================
// 5. COMPONENTE DE CARTA INDIVIDUAL CON ANIMACIÓN 3D
// ==========================================

/**
 * Componente que dibuja una carta individual con animación de volteo 3D en el eje Y.
 */
@Composable
fun CardItem(
    card: CardModel,
    isProcessing: Boolean,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVisible = card.isVisible

    // Animación de rotación 3D (0° = Reverso tapado, 180° = Cara visible)
    val rotationY by animateFloatAsState(
        targetValue = if (isVisible) 180f else 0f,
        animationSpec = tween(durationMillis = 400),
        label = "cardFlipAnimation"
    )

    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .graphicsLayer {
                this.rotationY = rotationY
                cameraDistance = 12f * density
            }
            .clickable(enabled = !isVisible && !isProcessing) {
                onCardClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (rotationY <= 90f) {
                // Dibujar Reverso de la carta
                Image(
                    painter = painterResource(id = R.drawable.back),
                    contentDescription = "Reverso de la carta",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // Dibujar Cara de la carta (se aplica rotación inversa 180° para evitar efecto espejo)
                Image(
                    painter = painterResource(id = card.faceDrawableRes),
                    contentDescription = "Cara de la carta",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            this.rotationY = 180f
                        },
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}
