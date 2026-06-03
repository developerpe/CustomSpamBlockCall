# PRP: [Nombre de la funcionalidad]

> **Version:** 1.0
> **Created:** [YYYY-MM-DD]
> **Status:** Draft | Ready | In Progress | Completed
> **Project:** CustomSpamBlockCall (`pe.bloqueallamadas.antispam`)

---

## Goal
[Qué se necesita construir — sé específico sobre el estado final, la pantalla afectada, el flujo del usuario y el comportamiento esperado.]

## Why
- [Valor para el usuario final que bloquea llamadas spam]
- [Cómo se integra con `CallBlockingService` / pantallas existentes / Room]
- [Problema concreto que resuelve, incluyendo restricciones Play Store si aplica]

## What
[Comportamiento visible para el usuario + requisitos técnicos (permisos Android, hilos, persistencia, etc.).]

### Success Criteria
- [ ] [Resultado medible 1 — p. ej. "Las llamadas de la lista negra son rechazadas sin sonar"]
- [ ] [Resultado medible 2 — p. ej. "El historial muestra la razón del bloqueo"]
- [ ] [Resultado medible 3 — p. ej. "Compatible con minSdk=29 y targetSdk=36"]

---

## All Needed Context

### Stack del Proyecto (referencia rápida)
```yaml
Lenguaje: Kotlin 2.0.21 (JVM target 11)
UI: Jetpack Compose (BOM 2024.09.00) + Material3
Arquitectura: MVVM (ViewModel + StateFlow) + Repository
Persistencia: Room 2.7.1 (con Paging 3) + DataStore Preferences
Navegación: androidx.navigation.compose 2.7.7
Build: Gradle KTS + Version Catalog (gradle/libs.versions.toml)
Compile/Target SDK: 36 | Min SDK: 29
Application ID: pe.bloqueallamadas.antispam
Servicio core: CallScreeningService (BIND_SCREENING_SERVICE)
Tests: JUnit 4 (unit) + AndroidJUnitRunner + Compose UI Test (instrumentation)
KSP: 2.0.21-1.0.28 (procesa anotaciones Room)
```

### Documentation & References
```yaml
# OBLIGATORIO — Incluir en la ventana de contexto

# Documentación oficial relevante
- url: https://developer.android.com/reference/android/telecom/CallScreeningService
  why: API base para CallBlockingService — métodos onScreenCall, CallResponse.Builder

- url: https://developer.android.com/jetpack/compose/state
  why: Manejo de estado en Compose (StateFlow + collectAsStateWithLifecycle)

- url: https://developer.android.com/training/data-storage/room
  why: Si se añaden entidades/DAOs/migraciones. Schemas se exportan a app/schemas/

# Archivos del propio proyecto (patrones a imitar)
- file: app/src/main/java/pe/bloqueallamadas/antispam/service/CallBlockingService.kt
  why: Patrón del servicio de bloqueo. Cualquier nueva regla de bloqueo entra aquí.

- file: app/src/main/java/pe/bloqueallamadas/antispam/data/db/AppDatabase.kt
  why: Configuración Room, version, entidades registradas, migraciones.

- file: app/src/main/java/pe/bloqueallamadas/antispam/data/repository/CallRepository.kt
  why: Patrón de Repository (única fuente de verdad sobre DAOs).

- file: app/src/main/java/pe/bloqueallamadas/antispam/data/preferences/SettingsDataStore.kt
  why: Patrón DataStore Preferences para configuración persistente.

- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/<feature>/<Feature>ViewModel.kt
  why: Patrón ViewModel + StateFlow. Imitar para nuevos ViewModels.

- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/navigation/AppNavigation.kt
  why: Registrar nuevas pantallas en el NavHost.

- file: app/src/main/AndroidManifest.xml
  why: Declarar nuevos permisos, servicios o providers. Recordar el bloque AD_ID opt-out.
```

### Current Codebase Structure
```bash
app/src/main/
├── AndroidManifest.xml
├── java/pe/bloqueallamadas/antispam/
│   ├── MainActivity.kt
│   ├── data/
│   │   ├── db/                  # AppDatabase, entidades (CallLog, BlockedNumber, Stats), DAOs
│   │   ├── preferences/         # SettingsDataStore (DataStore Preferences)
│   │   └── repository/          # CallRepository (Single source of truth)
│   ├── service/
│   │   ├── CallBlockingService.kt   # CallScreeningService (núcleo del bloqueo)
│   │   └── NotificationHelper.kt
│   ├── ui/
│   │   ├── navigation/AppNavigation.kt
│   │   ├── theme/               # Color, Theme, Type
│   │   └── screens/             # dashboard, history, blocklist, monitor, stats, settings, onboarding, privacy
│   └── util/                    # BackupManager, CsvExporter
└── res/                         # mipmaps, drawables, values, xml, layout
```

### Desired Structure (archivos a agregar/modificar)
```bash
# Listar nuevos archivos y su responsabilidad
app/src/main/java/pe/bloqueallamadas/antispam/
└── ui/screens/<feature>/
    ├── <Feature>Screen.kt        # Composable raíz, recibe ViewModel
    └── <Feature>ViewModel.kt     # Estado UI + interacción con Repository
```

### Known Gotchas & Library Quirks
```kotlin
// CRÍTICO: targetSdk=36 — declarar TODOS los permisos sensibles en runtime.
// READ_CALL_LOG, READ_CONTACTS, READ_PHONE_STATE, ANSWER_PHONE_CALLS, POST_NOTIFICATIONS
// requieren prompt al usuario. Ver MainActivity para el patrón de solicitud.

// CRÍTICO: AD_ID está OPT-OUT vía tools:node="remove" en AndroidManifest.xml para
// cumplir con la declaración Play Store (Android 13+). NO eliminar ese bloque.

// CRÍTICO: CallBlockingService es un CallScreeningService del sistema. El usuario debe
// elegir la app como "app de bloqueo predeterminada" desde ajustes (RoleManager).

// GOTCHA Room: cualquier cambio de schema requiere subir 'version' en @Database y
// agregar Migration o fallbackToDestructiveMigration. Schemas exportados a app/schemas/.

// GOTCHA Compose: usar collectAsStateWithLifecycle() — NO collectAsState() — para
// respetar el ciclo de vida y evitar fugas en background.

// GOTCHA Paging: usar androidx-room-paging + Pager con PagingSource del DAO; en UI
// collectAsLazyPagingItems() en LazyColumn.

// GOTCHA Release: isMinifyEnabled=true + isShrinkResources=true (R8). Agregar reglas
// en app/proguard-rules.pro si una clase nueva se accede por reflexión (Room ya cubierto).

// GOTCHA Versioning: versionCode + versionName en app/build.gradle.kts deben subir en
// CADA release subido a Play Console (rechaza duplicados — ver memoria obs:397).
```

---

## Implementation Blueprint

### Data Models (si aplica)
```kotlin
// Ej. nueva entidad Room
@Entity(tableName = "feature_xyz")
data class FeatureXyzEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val campo: String,
    val timestamp: Long = System.currentTimeMillis()
)

// Ej. DAO con Flow para reactividad en UI
@Dao
interface FeatureXyzDao {
    @Query("SELECT * FROM feature_xyz ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<FeatureXyzEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FeatureXyzEntity)
}
```

### Tasks (en orden de ejecución)
```yaml
Task 1: Declarar permisos / servicios nuevos (si aplica)
  - MODIFY: app/src/main/AndroidManifest.xml
  - INJECT: <uses-permission> y/o <service>
  - PRESERVE: el bloque AD_ID opt-out con tools:node="remove"

Task 2: Crear/Modificar entidades y DAOs
  - CREATE: app/src/main/java/pe/bloqueallamadas/antispam/data/db/entity/<Name>Entity.kt
  - CREATE: app/src/main/java/pe/bloqueallamadas/antispam/data/db/dao/<Name>Dao.kt
  - MODIFY: data/db/AppDatabase.kt — registrar entidad en @Database(entities=[...]) y SUBIR version

Task 3: Extender repositorio
  - MIRROR pattern from: data/repository/CallRepository.kt
  - ADD: métodos suspend / Flow que exponen el DAO al ViewModel

Task 4: Crear ViewModel
  - CREATE: ui/screens/<feature>/<Feature>ViewModel.kt
  - PATTERN: StateFlow<<Feature>UiState> + funciones suspend para acciones
  - MIRROR pattern from: ui/screens/dashboard/DashboardViewModel.kt

Task 5: Crear Screen (Composable)
  - CREATE: ui/screens/<feature>/<Feature>Screen.kt
  - PATTERN: Scaffold + Material3, collectAsStateWithLifecycle()
  - MIRROR pattern from: ui/screens/blocklist/BlocklistScreen.kt

Task 6: Registrar la pantalla en navegación
  - MODIFY: ui/navigation/AppNavigation.kt
  - INJECT: composable("<route>") { <Feature>Screen(...) }

Task 7: (Si aplica) Integrar la regla de bloqueo
  - MODIFY: service/CallBlockingService.kt
  - INJECT: consulta al repositorio antes de retornar CallResponse

Task 8: Tests
  - CREATE: app/src/test/java/.../<Feature>ViewModelTest.kt  (unit, JUnit4)
  - CREATE: app/src/androidTest/java/.../<Feature>ScreenTest.kt  (Compose UI test, opcional)

Task 9: Bump de versión si va a release
  - MODIFY: app/build.gradle.kts → versionCode++ y versionName
```

### Pseudocode (con detalles CRÍTICOS)
```kotlin
// Task 7 — Regla de bloqueo en CallScreeningService
override fun onScreenCall(callDetails: Call.Details) {
    val number = callDetails.handle?.schemeSpecificPart.orEmpty()

    // PATTERN: NUNCA bloquees en el hilo main. Usa coroutine con SupervisorJob.
    scope.launch {
        // CRITICAL: consultar Room en IO. El servicio tiene tiempo limitado (~5s) antes
        // de que el sistema falle el screening — no hagas trabajo pesado aquí.
        val debeBloquear = withContext(Dispatchers.IO) {
            repository.coincideConReglas(number)
        }

        val response = CallResponse.Builder()
            .setDisallowCall(debeBloquear)
            .setRejectCall(debeBloquear)
            .setSkipNotification(debeBloquear)
            .build()

        respondToCall(callDetails, response)

        if (debeBloquear) {
            // PATTERN: registrar en historial vía repository (no DAO directo)
            repository.registrarLlamadaBloqueada(number, razon = "...")
        }
    }
}
```

### Integration Points
```yaml
ROOM_DATABASE:
  - file: data/db/AppDatabase.kt
  - acción: añadir entidad a @Database(entities=[..., NuevaEntidad::class], version=N+1)
  - acción: añadir abstract fun nuevaDao(): NuevaDao
  - migración: agregar Migration(N, N+1) o usar fallbackToDestructiveMigration() en dev

NAVIGATION:
  - file: ui/navigation/AppNavigation.kt
  - patrón: composable(route = "feature") { FeatureScreen(viewModel = viewModel()) }

SETTINGS (DataStore):
  - file: data/preferences/SettingsDataStore.kt
  - patrón: val nuevoFlag: Flow<Boolean> = dataStore.data.map { it[KEY] ?: default }

PERMISOS (runtime):
  - file: MainActivity.kt
  - patrón: ActivityResultContracts.RequestMultiplePermissions

NOTIFICACIONES:
  - file: service/NotificationHelper.kt
  - patrón: crear canal una vez, postear vía NotificationManagerCompat
```

---

## Validation Loop

### Level 1: Compilación + Lint
```bash
# Desde la raíz del proyecto
./gradlew :app:compileDebugKotlin     # Verifica que Kotlin compila
./gradlew :app:lintDebug              # Android Lint (warnings/errores estáticos)
```

### Level 2: Unit Tests (JUnit 4)
```kotlin
// app/src/test/java/.../<Feature>ViewModelTest.kt
class FeatureViewModelTest {
    @Test
    fun `estado inicial es vacio`() {
        val vm = FeatureViewModel(FakeRepository())
        assertEquals(FeatureUiState.Empty, vm.state.value)
    }

    @Test
    fun `al cargar emite items`() = runTest {
        val repo = FakeRepository(items = listOf(item1, item2))
        val vm = FeatureViewModel(repo)
        vm.cargar()
        assertEquals(2, (vm.state.value as FeatureUiState.Ready).items.size)
    }
}
```

```bash
./gradlew :app:testDebugUnitTest
```

### Level 3: Instrumentation / Compose UI Test (si aplica)
```bash
# Requiere emulador o dispositivo conectado
./gradlew :app:connectedDebugAndroidTest
```

### Level 4: Smoke test manual en dispositivo
```bash
./gradlew :app:installDebug
# Lanzar app, conceder permisos, ejecutar el flujo nuevo,
# verificar logs:
adb logcat -s CallBlockingService:* AndroidRuntime:E
```

### Level 5: Build de release (antes de subir a Play Console)
```bash
./gradlew :app:bundleRelease
# Salida: app/build/outputs/bundle/release/app-release.aab
# Recordar: subir versionCode antes de cada upload (rechazo por duplicado, obs:397)
```

---

## Final Checklist

- [ ] Compila debug: `./gradlew :app:compileDebugKotlin`
- [ ] Sin errores Lint nuevos: `./gradlew :app:lintDebug`
- [ ] Unit tests pasan: `./gradlew :app:testDebugUnitTest`
- [ ] (Si aplica) Instrumentation tests pasan: `./gradlew :app:connectedDebugAndroidTest`
- [ ] Bundle release genera: `./gradlew :app:bundleRelease`
- [ ] Permisos nuevos declarados en AndroidManifest y solicitados en runtime
- [ ] `versionCode` / `versionName` incrementados si es release
- [ ] Migración Room registrada (si hubo cambio de schema)
- [ ] Probado en dispositivo: flujo principal + caso de error
- [ ] No se rompió la declaración AD_ID opt-out
- [ ] No se introducen permisos sensibles que requieran nueva declaración en Play Console

---

## Anti-Patterns to Avoid

- ❌ No bloquear el hilo main desde `CallBlockingService` (timeout del sistema ~5s)
- ❌ No usar `collectAsState()` en Compose — usar `collectAsStateWithLifecycle()`
- ❌ No leer/escribir Room desde el hilo main (Room lo prohíbe en runtime)
- ❌ No saltar `Migration` ni dejar `fallbackToDestructiveMigration()` en release
- ❌ No agregar permisos sin justificarlos en la declaración de Play Console
- ❌ No reintroducir el permiso `AD_ID` (compliance Android 13+)
- ❌ No duplicar lógica entre DAO y ViewModel — el Repository es la fuente única
- ❌ No hardcodear strings de UI — usar `res/values/strings.xml`
- ❌ No olvidar subir `versionCode` antes de subir un AAB a Play Console

---

## Notes

[Decisiones tomadas, alternativas descartadas, deuda técnica creada, próximos pasos.]
