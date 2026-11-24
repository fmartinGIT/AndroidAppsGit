# RutasDeViaje · Diari de Viatges / Crònica de Ruta

Aplicació Android en **Kotlin + Jetpack Compose** amb arquitectura **MVVM** per registrar rutes o
escapades, generar una "postal" visual, desar l'històric de forma privada i exportar la crònica a un
fitxer de l'emmagatzematge extern mitjançant el **Storage Access Framework (SAF)**.

## Funcionalitats

- **Formulari de nova ruta** (`FormScreen`): nom, destí, dificultat (`FilterChip`), pressupost,
  data (`DatePicker` de Material 3), viatge en solitari (`Switch`) i notes.
- **Validació en temps real**: cada camp mostra el seu error (`isError` + `supportingText`) i el
  botó "Generar Postal / Crònica" només s'activa quan el formulari és vàlid.
- **Navegació** (`Navigation Compose`): formulari → postal → historial. Les dades es passen a la
  postal mitjançant un argument de navegació (id) i el ViewModel exposa l'objecte complet.
- **Postal / crònica** (`PostalScreen`): targeta amb destí, data, dificultat, pressupost i relat.
- **Emmagatzematge intern**: cada ruta es desa automàticament a `filesDir/diari_viatges.json`.
- **Exportació externa**: `ActivityResultContracts.CreateDocument("text/plain")` per desar la
  crònica `.md` a Documents/Descàrregues sense permisos.
- **Compartir** opcional amb `Intent.ACTION_SEND`.

## Captures

### Formulari

![Formulari](docs/screenshots/formulari.png)

### Postal / crònica

![Postal](docs/screenshots/postal.png)

### Historial

![Historial](docs/screenshots/historial.png)

## Arquitectura MVVM

```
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

## Emmagatzematge intern vs extern

| | Intern (`filesDir`) | Extern (SAF `CreateDocument`) |
|---|---|---|
| Privadesa | 100 % privat de l'app | Compartit; l'usuari decideix la carpeta |
| Ruta | `/data/data/com.example.rutasdeviaje/files/diari_viatges.json` | Documents / Descàrregues |
| Permisos | Cap | Cap (el sistema atorga la `Uri`) |
| Desinstal·lar | Les dades s'esborren | El fitxer exportat es manté |
| Ús | Històric privat de rutes | Exportació/compartició de la crònica |

## Conceptes practicats

`OutlinedTextField` amb validació (`isError`/`supportingText`), `FilterChip`, `Switch`,
`DatePickerDialog` de Material 3, `Navigation Compose` amb arguments, `MutableStateFlow`/`StateFlow`
amb `.copy()`, serialització JSON amb `kotlinx.serialization`, `Dispatchers.IO`,
`ActivityResultContracts.CreateDocument` i `Intent.ACTION_SEND`.

## Compilació i proves

Des de la carpeta `RutasDeViaje/`:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

> El projecte requereix `android.overridePathCheck=true` a `gradle.properties` perquè la ruta del
> repositori conté caràcters no ASCII.

> També cal `-Dfile.encoding=COMPAT` a `org.gradle.jvmargs` (via `gradle.properties`): Gradle escriu
> l'argfile dels workers amb l'encoding del daemon, però la JVM el llegeix amb l'encoding natiu. Si
> no, amb una ruta no ASCII les classes de test no es troben (`ClassNotFoundException`).

## Estructura de l'app dins del monorepo

Aquest projecte és una app del monorepo `AndroidAppsGit`. Obre **aquesta carpeta** a Android Studio
i executa `git` des de l'arrel del monorepo.
