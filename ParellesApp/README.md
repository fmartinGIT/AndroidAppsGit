# ParellesApp — Juego de las Parejas

Juego de memoria ("Juego de las Parejas") para Android: 8 cartas (4 parejas) en una
rejilla 2×4 de cartas cuadradas. Toca dos cartas; si coinciden se quedan boca arriba
y el fondo se vuelve amarillo; si no, se vuelven a girar y el fondo se vuelve rojo.
Al encontrar las 4 parejas, el fondo se vuelve verde y aparece el diálogo de victoria.

**Stack:** Kotlin + Jetpack Compose + Material 3, arquitectura MVVM, sin backend,
sin persistencia y sin navegación. Un solo módulo (`:app`).

## Estructura del proyecto

```
app/src/main/java/fmdev/kotlin001/parellesapp/
├── MainActivity.kt   # Modelos, ViewModel, Activity, GameScreen y CardItem
└── ui/theme/         # Theme.kt, Color.kt, Type.kt
app/src/test/java/fmdev/kotlin001/parellesapp/
└── GameViewModelTest.kt   # Tests unitarios del ViewModel
```

Todo el código del juego vive en `MainActivity.kt`, organizado en 5 bloques:
modelos de datos, ViewModel, Activity, `GameScreen` y `CardItem`.

Las caras de las cartas y los fondos son drawables
(`chiquito`, `eugenio`, `rubianes`, `faemino`, `back`,
`fondo_azul/amarillo/rojo/verde`).

## Flujo MVVM

```
GameScreen (Compose)  --onCardClick(index)-->  GameViewModel
        ▲                                            │
        └──── uiState: StateFlow<GameUiState> ───────┘
```

1. `MainActivity` monta `GameScreen` dentro del tema (`ParellesAppTheme`).
2. `GameScreen` observa `uiState` con `collectAsState()`.
3. Cada toque de carta llama a `viewModel.onCardClick(index)`.
4. El ViewModel actualiza el `StateFlow`; Compose se recomposición solo.

## Bloques de código comentados

### 1. Modelo de datos (`MainActivity.kt`)

```kotlin
// Los 3 estados posibles de una carta: tapada, destapada en el turno
// en curso, o emparejada permanentemente (se queda boca arriba).
enum class CardState {
    FACE_DOWN,
    FACE_UP,
    MATCHED
}

// Carta inmutable: id único en la partida, drawable de su cara y estado.
// `isVisible` resume "muestra cara" (FACE_UP o MATCHED), el caso habitual.
data class CardModel(
    val id: Int,
    val faceDrawableRes: Int,
    val state: CardState = CardState.FACE_DOWN
) {
    val isVisible: Boolean get() = state != CardState.FACE_DOWN
}

// Único estado expuesto a la UI. El índice de la 1ª carta girada del turno
// NO forma parte de aquí: es detalle interno del ViewModel.
data class GameUiState(
    val cards: List<CardModel> = emptyList(),
    val backgroundRes: Int = R.drawable.fondo_azul,
    val pairsFound: Int = 0,
    val isProcessing: Boolean = false,
    val isGameOver: Boolean = false
)
```

### 2. Lógica del juego (`MainActivity.kt` — `GameViewModel`)

```kotlin
class GameViewModel : ViewModel() {
    // Único origen de verdad: MutableStateFlow privado,
    // expuesto como StateFlow inmutable a la UI.
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var processJob: Job? = null
    // Estado interno del turno (fuera del GameUiState): cartas giradas ahora mismo.
    private val selectedIndices = mutableListOf<Int>()

    // 4 caras → 4 parejas = 8 cartas.
    private val faces = listOf(
        R.drawable.chiquito, R.drawable.eugenio,
        R.drawable.rubianes, R.drawable.faemino
    )

    fun resetGame() {
        // Cancelar el turno pendiente para que un reset no conviva
        // con un delay() en curso, y limpiar la selección.
        processJob?.cancel()
        selectedIndices.clear()

        // Duplicar las 4 imágenes (pares garantizados) y barajar.
        val cardList = (faces + faces).shuffled().mapIndexed { index, drawableRes ->
            CardModel(id = index, faceDrawableRes = drawableRes)
        }
        _uiState.value = GameUiState(cards = cardList)  // fondo azul = reposo
    }

    fun onCardClick(clickedIndex: Int) {
        val currentState = _uiState.value

        // Guardas: turno en resolución, índice fuera de rango,
        // carta ya visible (boca arriba o emparejada) → ignorar el toque.
        if (currentState.isProcessing || clickedIndex !in currentState.cards.indices) return
        val clickedCard = currentState.cards[clickedIndex]
        if (clickedCard.isVisible) return

        // Revelar la carta seleccionada y registrarla en el turno.
        val updatedCards = currentState.cards.toMutableList()
        updatedCards[clickedIndex] = clickedCard.copy(state = CardState.FACE_UP)
        selectedIndices.add(clickedIndex)

        if (selectedIndices.size == 1) {
            // 1ª carta del turno: solo girarla.
            _uiState.value = currentState.copy(cards = updatedCards)
        } else if (selectedIndices.size == 2) {
            // 2ª carta: resolver el turno con isProcessing = true (bloquea clicks)
            // y fondo inmediato: amarillo (acierto) o rojo (fallo).
            val isMatch = /* comparar faceDrawableRes de ambas */
            _uiState.value = currentState.copy(
                cards = updatedCards,
                backgroundRes = if (isMatch) R.drawable.fondo_amarillo else R.drawable.fondo_rojo,
                isProcessing = true
            )

            processJob = viewModelScope.launch {
                delay(1000)  // pausa para ver el resultado del turno
                selectedIndices.clear()

                if (isMatch) {
                    // Marcar ambas como MATCHED; si es la 4ª pareja:
                    // fondo verde + isGameOver (diálogo de victoria).
                } else {
                    // Volver a tapar ambas (FACE_DOWN) y fondo azul.
                }
                // La escritura de estado es ÚNICA al final del turno:
                // no hay estados intermedios que puedan pisarse.
            }
        }
    }
}
```

El color del fondo codifica el estado del juego: **azul** reposo,
**amarillo** acierto, **rojo** fallo, **verde** victoria.

### 3. UI: rejilla cuadrada de cartas (`MainActivity.kt` — `GameScreen`)

```kotlin
@Composable
fun GameScreen(
    modifier: Modifier = Modifier,
    viewModel: GameViewModel = viewModel()  // ViewModel con alcance de Activity
) {
    // Suscripción al StateFlow: cada emisión recomposición y redibujo.
    val uiState by viewModel.uiState.collectAsState()

    Box {
        // Fondo dinámico según el estado (azul/amarillo/rojo/verde).
        Image(painter = painterResource(uiState.backgroundRes), /* ... */)

        // Cabecera: título, marcador "Parejas: X / 4" y botón "Reiniciar".

        // Rejilla 2×4 con cartas 100% cuadradas: BoxWithConstraints mide
        // el espacio disponible y el tamaño de carta es la dimensión
        // más restringida (ancho disponible ÷ 2 o alto disponible ÷ 4).
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val squareSize = minOf((maxWidth - spacing) / 2, (maxHeight - spacing * 3) / 4)
            Column {  // 4 filas
                for (rowIndex in 0 until 4) {
                    Row {   // 2 columnas
                        for (colIndex in 0 until 2) {
                            val cardIndex = rowIndex * 2 + colIndex
                            CardItem(
                                card = uiState.cards[cardIndex],
                                isProcessing = uiState.isProcessing,
                                onCardClick = { viewModel.onCardClick(cardIndex) },
                                modifier = Modifier.size(squareSize)
                            )
                        }
                    }
                }
            }
        }

        // Diálogo de victoria cuando isGameOver = true.
        if (uiState.isGameOver) { AlertDialog(/* ... */) }
    }
}
```

### 4. Carta con giro 3D (`MainActivity.kt` — `CardItem`)

```kotlin
@Composable
fun CardItem(
    card: CardModel,
    isProcessing: Boolean,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Animación de 0° a 180° en el eje Y (efecto de volteo).
    val rotationY by animateFloatAsState(
        targetValue = if (card.isVisible) 180f else 0f,
        animationSpec = tween(durationMillis = 400)
    )

    Card(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotationY
                cameraDistance = 12f * density  // perspectiva del giro
            }
            // Solo se puede tocar una carta tapada
            // y cuando no se está resolviendo un turno.
            .clickable(enabled = !card.isVisible && !isProcessing) { onCardClick() }
    ) {
        // Antes de 90° se ve el reverso; después, la cara girada
        // otros 180° para anular el efecto espejo.
        if (rotationY <= 90f) { Image(R.drawable.back) }
        else { Image(card.faceDrawableRes, Modifier.graphicsLayer { rotationY = 180f }) }
    }
}
```

## Tests unitarios

`GameViewModelTest` (JUnit 4, sin dependencias extra) cubre el ViewModel:

| Test | Qué verifica |
|---|---|
| `initialState_has8CardsAndCorrectDefaults` | 8 cartas, 0 parejas, fondo azul, sin proceso ni victoria |
| `onCardClick_flipsFirstCardFaceUp` | el 1er toque pone la carta en `CardState.FACE_UP` |
| `resetGame_resetsCardsAndCounters` | tras jugar y reiniciar vuelve al estado inicial |

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

> **Limitación conocida (Windows):** el worker de tests de Gradle no puede cargar
> clases cuando la ruta del proyecto contiene caracteres no ASCII
> (`Programació multimèdia` falla) y lanza `ClassNotFoundException`. La compilación
> (`assembleDebug`) sí funciona en sitio gracias a `android.overridePathCheck=true`.
> Para ejecutar los tests, copia el proyecto a una ruta sin acentos
> (p. ej. `C:\Temp\ParellesApp`) y ejecuta `gradlew.bat` allí.

## Compilación y ejecución

```powershell
# APK de debug → app/build/outputs/apk/debug/app-debug.apk
.\gradlew.bat :app:assembleDebug

# Tests unitarios (ver limitación de ruta arriba)
.\gradlew.bat :app:testDebugUnitTest

# Tests de instrumentación (requiere emulador o dispositivo)
.\gradlew.bat :app:connectedDebugAndroidTest

# Lint
.\gradlew.bat :app:lintDebug
```

La primera build descarga dependencias (lenta). `local.properties` apunta al SDK
de Windows; si se construye desde WSL hay que ajustar `sdk.dir`.

## Toolchain

| Componente | Versión |
|---|---|
| Gradle | 9.6.0 |
| AGP | 9.5.3 |
| Kotlin | 2.2.10 |
| Compose BOM | 2026.02.01 |
| compileSdk / targetSdk | 37 |
| minSdk | 24 |
| Java | 11 |

Las dependencias se gestionan en `gradle/libs.versions.toml` (catálogo de versiones).

## Análisis: sobreingeniería

Revisión del código buscando piezas más complejas de lo que el problema exige
(8 cartas, 4 parejas, sin persistencia). Estado actual tras refactor:

- ✅ **Resuelto — estado interno expuesto:** `selectedIndices` ya no forma parte
  de `GameUiState`; es una variable privada del ViewModel.
- ✅ **Resuelto — flags `isFaceUp`/`isMatched` redundantes:** sustituidos por un
  solo `enum CardState { FACE_DOWN, FACE_UP, MATCHED }`, que impide
  combinaciones imposibles.
- ✅ **Resuelto — búsqueda por id:** `onCardClick` recibe el índice de rejilla
  directamente; no hay `indexOfFirst` ni riesgo de desincronización id↔índice.
- ✅ **Resuelto — copias encadenadas de estado:** la resolución del turno hace
  una única escritura de estado al final del `delay`, así que un `resetGame()`
  a mitad de turno no puede pisar estados intermedios.
- ⚠️ **Aceptado — `BoxWithConstraints`:** hace un pase de medida extra, pero es
  la forma estándar de lograr cartas cuadradas que caben siempre; con 8 cartas
  el coste es despreciable.
- ⚠️ **Aceptado — fichero único de 436 líneas:** intencional; el proyecto sigue
  la convención de tener toda la lógica y UI en `MainActivity.kt` (ver AGENTS.md).

### Lo que NO es sobreingeniería (y conviene no "simplificar")

- **`StateFlow` + MVVM en un juego de 8 cartas**: es el patrón pedagógico del
  ejercicio y la única fuente de estado; no hay capas extra, DI, ni repositorios.
- **Rejilla fija `Column`/`Row`**: mejor que `LazyVerticalGrid` aquí (8 cartas
  siempre visibles, sin scroll); no reintroducir la grid perezosa.
- **Animación con `graphicsLayer` + `animateFloatAsState`**: forma estándar y
  barata de hacer el volteo; el `if (rotationY <= 90f)` evita el efecto espejo.
- **Bloqueo de clicks con `isProcessing`**: imprescindible para que el jugador
  no rompa el turno de dos cartas.
