# RutasDeViaje · Diari de Viatges / Crònica de Ruta

Aplicació Android en **Kotlin + Jetpack Compose** amb arquitectura **MVVM** per registrar rutes o
escapades, generar una postal visual, desar l'històric de forma privada i exportar la crònica a un
fitxer de l'emmagatzematge extern mitjançant el **Storage Access Framework (SAF)**.

## Funcionalitats

- **Formulari de nova ruta** (`FormScreen`): nom, destí, dificultat (`FilterChip`), pressupost,
  data (`DatePicker` de Material 3), viatge en solitari (`Switch`) i notes.
- **Validació en temps real**: cada camp mostra el seu error (`isError` + `supportingText`) i el
  botó "Generar Postal / Crònica" només s'activa quan el formulari és vàlid.
- **Navegació** (`Navigation Compose`): formulari → postal → historial. La postal rep l'id de la
  ruta per argument de navegació i recupera l'objecte complet del ViewModel.
- **Postal / crònica** (`PostalScreen`): targeta amb destí, nom, data, dificultat, pressupost i relat.
- **Emmagatzematge intern**: cada ruta es desa automàticament a `filesDir/diari_viatges.json`.
- **Exportació externa**: `ActivityResultContracts.CreateDocument("text/plain")` per desar la
  crònica `.md` a Documents/Descàrregues sense permisos d'emmagatzematge.
- **Compartir** opcional amb `Intent.ACTION_SEND`.

## Stack

- Kotlin, Jetpack Compose, Material 3
- Navigation Compose
- AndroidX Lifecycle ViewModel
- kotlinx.serialization
- AGP 9.5.1, Gradle 9.6.0
- `minSdk = 24`, `targetSdk = 37`, compatibilitat Java 11

## Arquitectura MVVM

```text
app/src/main/java/com/example/rutasdeviaje/
├── MainActivity.kt              # crea el ViewModel i arrenca TravelDiaryApp
├── data/
│   ├── RouteJson.kt             # (de)serialització JSON pura i testable
│   └── StorageRepository.kt     # RouteStorage: filesDir + contentResolver (SAF)
├── model/
│   ├── RouteEntry.kt            # model immutable (@Serializable) + Difficulty
│   ├── TravelDiaryUiState.kt    # estat únic de la UI (formulari + errors + històric)
│   └── RouteFormatting.kt       # RouteEntry.toChronicleText()
├── viewmodel/
│   └── TravelDiaryViewModel.kt  # StateFlow, validació i operacions d'E/S
└── ui/
    ├── FormScreen.kt            # pantalla 1 (stateless)
    ├── PostalScreen.kt          # pantalla 2 + exportació SAF
    ├── HistoryScreen.kt         # historial de rutes
    └── TravelDiaryApp.kt        # NavHost
```

- **Model**: `RouteEntry` és immutable i separat de la lògica de presentació.
- **View**: els composables són *stateless*; reben `TravelDiaryUiState` i callbacks.
- **ViewModel**: `MutableStateFlow` privat + `StateFlow` públic amb `.asStateFlow()`; cada canvi
  crea un estat nou amb `.copy()`. La persistència s'executa amb `Dispatchers.IO`.
- **Persistència**: `RouteStorage` és una interfície per poder injectar un doble de prova als tests.

## Navegació i pas de dades

```text
FormScreen --id--> PostalScreen
     |                 |
     +---- Historial --+
```

1. `FormScreen` valida el formulari i crida `TravelDiaryViewModel.generateRoute()`.
2. El ViewModel desa la ruta a l'emmagatzematge intern i retorna el seu `id`.
3. `TravelDiaryApp` navega a `postal/{id}`.
4. `PostalScreen` obté la ruta completa amb `viewModel.routeById(id)`.

## Emmagatzematge intern vs extern

| | Intern (`filesDir`) | Extern (SAF `CreateDocument`) |
|---|---|---|
| Privadesa | 100 % privat de l'app | Compartit; l'usuari decideix la carpeta |
| Ruta | `/data/data/com.example.rutasdeviaje/files/diari_viatges.json` | Documents / Descàrregues |
| Permisos | Cap | Cap (el sistema atorga la `Uri`) |
| Desinstal·lar | Les dades s'esborren | El fitxer exportat es manté |
| Ús | Històric privat de rutes | Exportació/compartició de la crònica |

## Validacions del formulari

- `routeName` i `destination` no poden estar buits.
- `estimatedBudget` ha de ser un número decimal vàlid i positiu.
- `date` no pot estar buida.
- El botó "Generar Postal / Crònica" només s'activa quan tots els camps són vàlids.

## Conceptes practicats

`OutlinedTextField` amb validació (`isError`/`supportingText`), `FilterChip`, `Switch`,
`DatePickerDialog` de Material 3, `Navigation Compose` amb arguments, `MutableStateFlow`/`StateFlow`
amb `.copy()`, serialització JSON amb `kotlinx.serialization`, `Dispatchers.IO`,
`ActivityResultContracts.CreateDocument` i `Intent.ACTION_SEND`.

## Proves

Proves unitàries incloses:

- `RouteJsonTest`: 3 proves de serialització/deserialització.
- `TravelDiaryViewModelTest`: 6 proves de validació i operacions del ViewModel.
- `ExampleUnitTest`: 1 prova base.
- Total: 10 proves unitàries.

Comandes des de la carpeta `RutasDeViaje/`:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

Verificació final executada correctament: `assembleDebug`, `testDebugUnitTest` i `lintDebug` amb
`BUILD SUCCESSFUL`.

## Captures

### Formulari

![Formulari](docs/screenshots/formulari.png)

### Postal / crònica

![Postal](docs/screenshots/postal.png)

### Historial

![Historial](docs/screenshots/historial.png)

## Notes de desenvolupament

El projecte es compila des d'una ruta amb caràcters no ASCII. Per això cal mantenir a
`gradle.properties`:

```properties
android.overridePathCheck=true
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=COMPAT
```

`-Dfile.encoding=COMPAT` evita que les classes de test no es trobin (`ClassNotFoundException`) a causa
de la codificació de l'argfile dels workers de Gradle.

## Estructura dins del monorepo

Aquest projecte és una app del monorepo `AndroidAppsGit`. Obre **aquesta carpeta** a Android Studio
i executa `git` des de l'arrel del monorepo.

Historial local preparat amb commits descriptius per dependències, models, persistència, ViewModel,
interfície, proves i documentació. No s'ha fet push; la publicació queda pendent d'executar
`git push origin main` des de l'arrel del monorepo quan es vulgui lliurar.
filePath">
C:\Users\fmdev\Desktop\GSDAM\GSDAM II\Programació multimèdia Apps Mòbils\AndroidAppsGit\RutasDeViaje\README.md