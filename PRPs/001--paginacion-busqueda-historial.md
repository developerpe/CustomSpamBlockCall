# PRP: Paginación clásica + búsqueda en el historial de llamadas

> **Version:** 1.0
> **Created:** 2026-06-02
> **Status:** Ready
> **Project:** CustomSpamBlockCall (`pe.bloqueallamadas.antispam`)

---

## Goal
Reemplazar el actual scroll infinito (Paging 3) de la pestaña **Historial** por una **paginación clásica con páginas numeradas** (Anterior / Siguiente + indicador "Página X de Y") y añadir una **barra de búsqueda** que filtre el historial por número telefónico o nombre de contacto. Ambas funcionalidades deben combinarse con los filtros existentes (Todas / Bloqueadas / Recibidas / Perdidas) sin romper la experiencia actual.

## Why
- Con cientos de registros, el scroll infinito se siente interminable y dificulta ubicar una llamada concreta o saber dónde estoy dentro del listado.
- Permite al usuario buscar rápidamente un número específico (uso real: "¿bloqueó el sistema esa llamada que recibí ayer?") sin scrollear.
- Reduce trabajo del adaptador Compose (solo renderiza ~20 items por página, no acumula items en memoria como Paging 3).
- Integra con los filtros y reasignaciones existentes sin tocar el `CallBlockingService`.

## What
- Una `SearchBar` (Material3 outlined / TextField) encima de los tabs de filtro, con icono de lupa y botón para limpiar.
- Bajo la lista, una **barra de paginación** con: botón Anterior, etiqueta "Página X de Y · Z resultados", botón Siguiente. Botones se deshabilitan en límites.
- El query de búsqueda hace `LIKE %term%` contra `phoneNumber` y `contactName`.
- Se respetan los filtros actuales: la búsqueda se combina con el filtro de tipo (`all`/`blocked`/`received`/`missed`).
- Al cambiar el filtro o la búsqueda, se vuelve a la **página 1** automáticamente.
- Estado vacío diferenciado: "Sin resultados para '...'" cuando hay query, "No hay registros" cuando no.

### Success Criteria
- [ ] La pestaña Historial muestra como máximo `PAGE_SIZE = 20` items por página.
- [ ] Los botones Anterior/Siguiente navegan entre páginas y se deshabilitan correctamente en los extremos.
- [ ] El indicador muestra "Página X de Y · Z resultados" actualizado en vivo.
- [ ] La barra de búsqueda filtra por número o nombre y combina con el filtro de tipo.
- [ ] Al cambiar filtro o búsqueda, vuelve a página 1.
- [ ] Sin scroll infinito visible — la `LazyColumn` solo contiene los items de la página actual.
- [ ] Compila debug, lint sin nuevos errores, unit tests del ViewModel pasan.
- [ ] No se rompe la exportación CSV ni los demás consumidores de `CallRepository`.

---

## All Needed Context

### Stack del Proyecto (referencia rápida)
```yaml
Lenguaje: Kotlin 2.0.21 (JVM 11)
UI: Jetpack Compose + Material3 (BOM 2024.09.00)
Arquitectura: MVVM (ViewModel + StateFlow) + Repository
Persistencia: Room 2.7.1 (+ Paging 3 — a removerse del historial) + DataStore
Min SDK 29 · target 36
```

### Documentation & References
```yaml
# OBLIGATORIO
- url: https://developer.android.com/reference/androidx/compose/material3/package-summary#OutlinedTextField
  why: Patrón Material3 para SearchBar simple (uso TextField con leadingIcon=Search).

- url: https://developer.android.com/training/data-storage/room/accessing-data#query-multiple-tables
  why: Sintaxis Room con LIMIT/OFFSET y parámetros nombrados para búsqueda LIKE.

- url: https://developer.android.com/kotlin/flow/stateflow-and-sharedflow
  why: Patrón combine() para combinar filter + query + page → resultado paginado.

# Archivos del propio proyecto — IMITAR estos patrones
- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/history/HistoryScreen.kt
  why: Pantalla actual (Paging 3). Reemplazar el bloque LazyColumn por la versión paginada manual.

- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/history/HistoryViewModel.kt
  why: Refactor: añadir StateFlow de query y currentPage. Reemplazar flatMapLatest sobre PagingData por combine() que retorne List<CallLogEntity> + totalCount.

- file: app/src/main/java/pe/bloqueallamadas/antispam/data/db/dao/CallLogDao.kt
  why: Añadir queries con LIMIT/OFFSET y LIKE. Mantener las queries existentes intactas.

- file: app/src/main/java/pe/bloqueallamadas/antispam/data/repository/CallRepository.kt
  why: Añadir métodos getCallsPage(...) y getCallsCount(...). NO eliminar getAllCalls()/getCallsByType() (puede haber otros consumidores — verificar con grep).

- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/blocklist/BlocklistScreen.kt
  why: Patrón de pantalla con FAB/diálogos en Material3 (referencia visual).

- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/theme/Color.kt
  why: Paleta del tema (Primary, DarkSurface, TextPrimary, TextSecondary, TextDisabled).
```

### Current Codebase Structure (zona relevante)
```bash
app/src/main/java/pe/bloqueallamadas/antispam/
├── data/
│   ├── db/
│   │   ├── AppDatabase.kt
│   │   ├── dao/CallLogDao.kt              # añadir queries paginadas + búsqueda
│   │   └── entity/CallLogEntity.kt        # SIN cambios
│   └── repository/CallRepository.kt       # añadir métodos paginados
└── ui/screens/history/
    ├── HistoryScreen.kt                   # rediseño UI (search + pager controls)
    └── HistoryViewModel.kt                # refactor a List + paginación manual
```

### Desired Structure (sin nuevos archivos — todo en sitio)
```bash
# Mismos archivos, refactor in-place. NO se crean nuevos archivos productivos.
# Opcional: app/src/test/java/.../history/HistoryViewModelTest.kt (recomendado)
```

### Known Gotchas & Library Quirks
```kotlin
// CRÍTICO: Otros consumidores de getAllCalls()/getCallsByType() pueden romperse si
// cambias su firma. Antes de tocar, ejecutar:
//   grep -rn "getAllCalls\|getCallsByType\|callLogs\b" app/src/main
// Si solo HistoryViewModel los usa → puedes simplificarlos. Si no → AÑADE métodos
// nuevos (getCallsPage/getCallsCount) y deja los existentes.

// CRÍTICO: Room LIKE con parámetros — usar concatenación SQL con '%' || :query || '%'
// NO interpolar en Kotlin (riesgo SQL injection bajo, pero Room valida el parámetro).
// Ej: WHERE phoneNumber LIKE '%' || :query || '%' OR contactName LIKE '%' || :query || '%'

// CRÍTICO: collectAsStateWithLifecycle() — NO collectAsState(). El proyecto actual usa
// collectAsState() en HistoryScreen (línea 32) — migrarlo de paso para alinearse a la
// guía del template (ver PRPs/templates/prp_base.md).

// GOTCHA: Al cambiar filter o query, RESETEAR currentPage a 0. Si no, podrías quedar
// en una página inexistente (ej. página 5 de un set de resultados de búsqueda con 1
// página). El ViewModel debe forzar el reset.

// GOTCHA: totalCount es un Flow<Int> separado del Flow<List<CallLogEntity>>. Combinar
// los dos con combine() para que la UI tenga ambos consistentes en cada emisión.

// GOTCHA: Debounce de la búsqueda — sin él, cada tecla dispara una consulta a Room.
// Aplicar .debounce(250) al StateFlow de query antes de combinar.
// Requiere @OptIn(FlowPreview::class) para debounce en kotlinx.coroutines.flow.

// GOTCHA Room: WHERE callType = :type — cuando filter="all" no debe aplicarse.
// Solución: una sola query con CASE/OR, o dos queries separadas (una "all", una "by type")
// y elegir en el repositorio. Preferir DOS queries separadas — más legible y deja
// que Room optimice cada plan de ejecución.

// GOTCHA: La búsqueda no debe activarse con cadena vacía como filtro (causaría LIKE '%%'
// que coincide con todo pero hace trabajo innecesario). Detectar query.isBlank() en
// el ViewModel y usar la rama sin búsqueda.

// GOTCHA: ScrollableTabRow + SearchBar + LazyColumn + Pager controls: cuidado con
// imePadding/navigationBarsPadding. La lista debe ocupar weight(1f) y los controles
// de página quedar fijos abajo.
```

---

## Implementation Blueprint

### Data Models
```kotlin
// Sin cambios en CallLogEntity. Nuevo data class de UI:
data class HistoryUiState(
    val items: List<CallLogEntity> = emptyList(),
    val currentPage: Int = 0,        // 0-indexed
    val totalPages: Int = 1,
    val totalResults: Int = 0,
    val isLoading: Boolean = false,
    val query: String = "",
    val filter: String = "all"
)
```

### Tasks (en orden de ejecución)

```yaml
Task 1: Verificar consumidores de las queries actuales
  - RUN: grep -rn "getAllCalls\|getCallsByType\b" app/src/main
  - DECIDIR: si solo HistoryViewModel los usa → se pueden simplificar.
              Si hay más consumidores → AÑADIR nuevos métodos, no tocar los viejos.
  - PRESERVE: getAllCallsList() y getCallsByTypeList() (los usa CsvExporter — verificar).

Task 2: Añadir queries paginadas y de búsqueda en CallLogDao
  - MODIFY: data/db/dao/CallLogDao.kt
  - ADD: getAllCallsPage(limit, offset): List<CallLogEntity>     (suspend)
  - ADD: getCallsByTypePage(type, limit, offset): List<CallLogEntity>  (suspend)
  - ADD: searchAllCallsPage(query, limit, offset): List<CallLogEntity> (suspend)
  - ADD: searchCallsByTypePage(type, query, limit, offset): List<CallLogEntity> (suspend)
  - ADD: getAllCallsCount(): Flow<Int>
  - ADD: getCallsByTypeCount(type): Flow<Int>                    (puede reusar getTotalCountByType)
  - ADD: searchAllCallsCount(query): Flow<Int>
  - ADD: searchCallsByTypeCount(type, query): Flow<Int>
  - PRESERVE: todas las queries existentes intactas (dashboard/stats las usan).

Task 3: Exponer métodos en CallRepository
  - MODIFY: data/repository/CallRepository.kt
  - ADD: suspend fun getCallsPage(filter, query, page, pageSize): List<CallLogEntity>
  - ADD: fun observeCallsCount(filter, query): Flow<Int>
  - INTERNAL: si filter=="all" y query.isBlank() → getAllCallsPage; si solo filter → getCallsByTypePage;
              si solo query → searchAllCallsPage; si ambos → searchCallsByTypePage.

Task 4: Refactor HistoryViewModel a paginación manual + búsqueda
  - MODIFY: ui/screens/history/HistoryViewModel.kt
  - REMOVE: import androidx.paging.* y todo el cachedIn()
  - ADD: _query: MutableStateFlow<String>("")
  - ADD: _currentPage: MutableStateFlow<Int>(0)
  - ADD: uiState: StateFlow<HistoryUiState> construido con combine(filter, query.debounce(250), page)
         → llama a repository.getCallsPage(...) y observa repository.observeCallsCount(...)
  - ADD: setQuery(q), nextPage(), prevPage(), goToPage(n)
  - INVARIANTE: setFilter() y setQuery() RESETEAN currentPage a 0.

Task 5: Rediseño UI de HistoryScreen
  - MODIFY: ui/screens/history/HistoryScreen.kt
  - REPLACE: collectAsLazyPagingItems() por viewModel.uiState.collectAsStateWithLifecycle()
  - ADD: SearchBar arriba de los tabs (OutlinedTextField con leadingIcon=Search,
         trailingIcon=Clear si query no vacío)
  - ADD: barra de paginación abajo de la LazyColumn:
         [<] [Página X de Y · Z resultados] [>]
  - REPLACE: el bloque items(count=callLogs.itemCount, ...) por items(uiState.items, key={it.id})
  - LAYOUT: Column con weight(1f) en la LazyColumn para que los pager controls queden fijos.
  - EMPTY STATES: distinguir "sin resultados para '<query>'" vs "no hay registros".

Task 6: Tests unitarios del ViewModel (recomendado)
  - CREATE: app/src/test/java/pe/bloqueallamadas/antispam/ui/screens/history/HistoryViewModelTest.kt
  - CASOS:
    - estado inicial: page=0, items vacíos, query=""
    - setFilter() resetea page a 0
    - setQuery() resetea page a 0
    - nextPage() avanza si no está en última página
    - prevPage() no baja de 0
  - HERRAMIENTAS: kotlinx-coroutines-test (no está añadido — añadir libs.versions.toml si se quiere)

Task 7: Compilación, lint y prueba manual
  - RUN: ./gradlew :app:compileDebugKotlin
  - RUN: ./gradlew :app:lintDebug
  - RUN: ./gradlew :app:testDebugUnitTest
  - INSTALL: ./gradlew :app:installDebug y verificar manualmente en dispositivo.
```

### Pseudocode (con detalles CRÍTICOS)

```kotlin
// ─── Task 2 ── CallLogDao.kt (snippets nuevos) ───────────────────────────────
@Query("""
    SELECT * FROM call_logs
    ORDER BY timestamp DESC
    LIMIT :limit OFFSET :offset
""")
suspend fun getAllCallsPage(limit: Int, offset: Int): List<CallLogEntity>

@Query("""
    SELECT * FROM call_logs
    WHERE callType = :type
    ORDER BY timestamp DESC
    LIMIT :limit OFFSET :offset
""")
suspend fun getCallsByTypePage(type: String, limit: Int, offset: Int): List<CallLogEntity>

@Query("""
    SELECT * FROM call_logs
    WHERE phoneNumber LIKE '%' || :query || '%'
       OR contactName LIKE '%' || :query || '%'
    ORDER BY timestamp DESC
    LIMIT :limit OFFSET :offset
""")
suspend fun searchAllCallsPage(query: String, limit: Int, offset: Int): List<CallLogEntity>

@Query("""
    SELECT * FROM call_logs
    WHERE callType = :type
      AND (phoneNumber LIKE '%' || :query || '%' OR contactName LIKE '%' || :query || '%')
    ORDER BY timestamp DESC
    LIMIT :limit OFFSET :offset
""")
suspend fun searchCallsByTypePage(type: String, query: String, limit: Int, offset: Int): List<CallLogEntity>

@Query("SELECT COUNT(*) FROM call_logs")
fun getAllCallsCount(): Flow<Int>

@Query("""
    SELECT COUNT(*) FROM call_logs
    WHERE phoneNumber LIKE '%' || :query || '%'
       OR contactName LIKE '%' || :query || '%'
""")
fun searchAllCallsCount(query: String): Flow<Int>

@Query("""
    SELECT COUNT(*) FROM call_logs
    WHERE callType = :type
      AND (phoneNumber LIKE '%' || :query || '%' OR contactName LIKE '%' || :query || '%')
""")
fun searchCallsByTypeCount(type: String, query: String): Flow<Int>
// Reusar getTotalCountByType(type) ya existente para el caso (filter ≠ all, query vacío).


// ─── Task 3 ── CallRepository.kt ─────────────────────────────────────────────
suspend fun getCallsPage(
    filter: String,
    query: String,
    page: Int,
    pageSize: Int = HISTORY_PAGE_SIZE
): List<CallLogEntity> {
    val offset = page * pageSize
    return when {
        filter == "all" && query.isBlank() -> dao.getAllCallsPage(pageSize, offset)
        filter == "all"                    -> dao.searchAllCallsPage(query, pageSize, offset)
        query.isBlank()                    -> dao.getCallsByTypePage(filter, pageSize, offset)
        else                               -> dao.searchCallsByTypePage(filter, query, pageSize, offset)
    }
}

fun observeCallsCount(filter: String, query: String): Flow<Int> = when {
    filter == "all" && query.isBlank() -> dao.getAllCallsCount()
    filter == "all"                    -> dao.searchAllCallsCount(query)
    query.isBlank()                    -> dao.getTotalCountByType(filter)
    else                               -> dao.searchCallsByTypeCount(filter, query)
}

companion object { const val HISTORY_PAGE_SIZE = 20 }


// ─── Task 4 ── HistoryViewModel.kt (esqueleto) ──────────────────────────────
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CallRepository(application)

    private val _filter = MutableStateFlow("all")
    val selectedFilter: StateFlow<String> = _filter

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _currentPage = MutableStateFlow(0)

    // CRITICAL: debounce solo sobre query — no sobre filter/page (esos son acciones del user).
    private val debouncedQuery = _query.debounce(250).distinctUntilChanged()

    val uiState: StateFlow<HistoryUiState> = combine(
        _filter, debouncedQuery, _currentPage
    ) { filter, query, page -> Triple(filter, query, page) }
        .flatMapLatest { (filter, query, page) ->
            // Combina lista (one-shot suspend) + total (Flow continuo)
            repository.observeCallsCount(filter, query).map { total ->
                val totalPages = ((total + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
                val safePage = page.coerceAtMost(totalPages - 1).coerceAtLeast(0)
                val items = repository.getCallsPage(filter, query, safePage, PAGE_SIZE)
                HistoryUiState(
                    items = items,
                    currentPage = safePage,
                    totalPages = totalPages,
                    totalResults = total,
                    query = query,
                    filter = filter
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setFilter(f: String) { _filter.value = f; _currentPage.value = 0 }
    fun setQuery(q: String)  { _query.value = q;  _currentPage.value = 0 }
    fun nextPage() { _currentPage.update { it + 1 } }
    fun prevPage() { _currentPage.update { (it - 1).coerceAtLeast(0) } }

    companion object { private const val PAGE_SIZE = CallRepository.HISTORY_PAGE_SIZE }
}


// ─── Task 5 ── HistoryScreen.kt (estructura) ────────────────────────────────
@Composable
fun HistoryScreen(viewModel: HistoryViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query   by viewModel.query.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {

        // Barra de búsqueda
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::setQuery,
            placeholder = { Text("Buscar número o contacto") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setQuery("") }) {
                        Icon(Icons.Default.Close, "Limpiar")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
        )

        // Tabs de filtro (sin cambios)
        ScrollableTabRow(...) { ... }

        // Lista (ocupa todo el espacio disponible)
        Box(modifier = Modifier.weight(1f)) {
            when {
                uiState.totalResults == 0 && query.isNotBlank() -> EmptyState("Sin resultados para \"$query\"")
                uiState.totalResults == 0                        -> EmptyState("No hay registros")
                else -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.items, key = { it.id }) { CallLogCard(it) }
                }
            }
        }

        // Controles de paginación (fijos abajo)
        if (uiState.totalResults > 0) {
            PagerControls(
                page = uiState.currentPage,
                totalPages = uiState.totalPages,
                totalResults = uiState.totalResults,
                onPrev = viewModel::prevPage,
                onNext = viewModel::nextPage
            )
        }
    }
}

@Composable
private fun PagerControls(page: Int, totalPages: Int, totalResults: Int,
                          onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrev, enabled = page > 0) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Anterior")
        }
        Text(
            "Página ${page + 1} de $totalPages · $totalResults resultados",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )
        IconButton(onClick = onNext, enabled = page < totalPages - 1) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, "Siguiente")
        }
    }
}
```

### Integration Points
```yaml
ROOM_DATABASE:
  - sin cambios de schema → NO subir version de @Database
  - solo se añaden @Query nuevas en CallLogDao

NAVIGATION:
  - sin cambios — la ruta del historial sigue igual

DATASTORE:
  - sin cambios

PERMISOS:
  - sin cambios — no se piden permisos nuevos

OTROS CONSUMIDORES (verificar):
  - util/CsvExporter.kt usa getAllCallsList()/getCallsByTypeList() → NO tocar esos métodos
  - ui/screens/dashboard / stats / monitor → no usan getAllCalls()/getCallsByType() (verificar con grep)
```

---

## Validation Loop

### Level 1: Compilación + Lint
```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:lintDebug
```

### Level 2: Unit Tests del ViewModel
```bash
./gradlew :app:testDebugUnitTest
```

Casos mínimos a cubrir:
```kotlin
@Test fun `estado inicial pagina 0 sin items`() { ... }
@Test fun `setFilter resetea pagina a 0`() { ... }
@Test fun `setQuery resetea pagina a 0`() { ... }
@Test fun `nextPage avanza hasta totalPages-1`() { ... }
@Test fun `prevPage no baja de 0`() { ... }
@Test fun `query vacio no aplica LIKE`() { ... }   // mock de repository verifica que se llama a getAllCallsPage, no a searchAllCallsPage
```

### Level 3: Prueba manual en dispositivo
```bash
./gradlew :app:installDebug
# Flujo a verificar manualmente:
# 1. Abrir Historial → debe mostrar máx 20 items, paginación visible si hay >20
# 2. Tap "Siguiente" → carga siguiente página, indicador actualiza
# 3. Tap "Anterior" en página 1 → botón debe estar disabled
# 4. Cambiar filtro "Bloqueadas" → vuelve a página 1
# 5. Escribir "999" en búsqueda → debounce ~250ms, filtra; indicador "Página 1 de N · M resultados"
# 6. Búsqueda sin resultados → mensaje "Sin resultados para '...'"
# 7. Limpiar búsqueda (X) → vuelve al listado completo, página 1
# 8. Rotar pantalla → estado se preserva (ViewModel sobrevive)
adb logcat -s "AndroidRuntime:E"
```

### Level 4: Build release (opcional, no obligatorio si no se va a publicar)
```bash
./gradlew :app:bundleRelease
```

---

## Final Checklist

- [ ] `./gradlew :app:compileDebugKotlin` sin errores
- [ ] `./gradlew :app:lintDebug` sin errores nuevos
- [ ] `./gradlew :app:testDebugUnitTest` pasa
- [ ] CsvExporter sigue funcionando (no se rompió `getAllCallsList`/`getCallsByTypeList`)
- [ ] Paginación visible y funcional con >20 items (cargar datos de prueba si no hay)
- [ ] Búsqueda combina con filtro de tipo
- [ ] Cambio de filtro/búsqueda resetea a página 1
- [ ] Botones Prev/Next deshabilitados correctamente en extremos
- [ ] Estado vacío diferenciado (sin registros vs sin resultados)
- [ ] Sin uso de `collectAsState()` — todo migrado a `collectAsStateWithLifecycle()`
- [ ] Sin trabajo pesado en main thread (Room queries siguen siendo `suspend`)
- [ ] `versionCode` / `versionName` incrementados SOLO si se va a release

---

## Anti-Patterns to Avoid

- ❌ No mezclar Paging 3 con paginación manual — eliminar `cachedIn` y `collectAsLazyPagingItems` del historial.
- ❌ No olvidar el `debounce` en la búsqueda — saturaría Room con queries por cada tecla.
- ❌ No eliminar `getAllCallsList()`/`getCallsByTypeList()` — los usa el CSV exporter.
- ❌ No interpolar el `query` directamente en SQL — usar parámetros Room (`:query`).
- ❌ No dejar `currentPage` apuntando a una página inexistente tras cambiar query → siempre `coerceAtMost(totalPages-1)`.
- ❌ No bloquear la barra de búsqueda mientras se carga — la query es suspend rápida, basta debounce.
- ❌ No reusar `collectAsState()` — el proyecto debe migrarse a `collectAsStateWithLifecycle()`.

---

## Notes

- **Decisión de diseño**: paginación clásica (Prev/Next + páginas numeradas) en lugar de mantener Paging 3 con scroll infinito. Es lo que pidió el usuario textualmente y es más navegable con cientos de registros. Si en el futuro se quiere mantener UX moderna mobile, considerar híbrido: Paging 3 + jump-to-top + contador.
- **PAGE_SIZE = 20**: mismo valor que ya tenía Paging 3 (`PagingConfig(pageSize = 20)`).
- **Futuras mejoras** (no en este PRP): orden alternativo (por nombre, por número), filtros por fecha (hoy / semana / mes), exportar página actual a CSV.
- **Confidence**: 8/10 — el patrón es estándar; principal riesgo: comportamiento de `combine` + `flatMapLatest` con la query suspend (mitigado con `stateIn` y `WhileSubscribed`).
