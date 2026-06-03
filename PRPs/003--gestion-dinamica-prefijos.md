# PRP: Gestión dinámica de prefijos bloqueados (input + chips)

> **Version:** 1.0
> **Created:** 2026-06-02
> **Status:** Ready
> **Project:** CustomSpamBlockCall (`pe.bloqueallamadas.antispam`)

---

## Goal
Reemplazar el actual editor crudo de prefijos (un único `OutlinedTextField` con string CSV + botón "Guardar prefijos") en `SettingsScreen` por una **interfaz dinámica**:
- Un input dedicado a **un solo prefijo** + botón "+" (o tecla Enter) que lo añade inmediatamente.
- Una **lista visual de chips** con cada prefijo activo; cada chip tiene una "x" que lo elimina al instante.
- **Validación en vivo** (solo dígitos y `+` opcional al inicio) con feedback al usuario (Toast).
- **Persistencia inmediata** sin botón "Guardar" — cada acción se aplica al toque.
- Mantener intacto el storage (CSV en DataStore) para no romper `CallBlockingService` ni `BackupManager`.

## Why
- El UX actual hace que el usuario edite un string crudo (`"+51, 0800, 900"`); cualquier coma o espacio mal puesto rompe la regla silenciosamente — no hay validación.
- Para borrar un solo prefijo hay que editar el string entero a mano.
- El botón "Guardar prefijos" obliga a un paso extra; es fácil olvidarlo y perder cambios.
- No hay forma visual de saber qué prefijos están realmente activos (sobre todo si hay varios).
- Una experiencia con chips es el patrón Material3 estándar para tags/listas editables — alineado con la estética del resto de la app.

## What
- En la card "Prefijos bloqueados" de Settings:
  - Un único campo "Nuevo prefijo" (placeholder: `"Ej: +51, 0800, 900"`) con tecla Enter / botón "+" → añade.
  - Debajo, un `FlowRow` de `InputChip` (uno por prefijo) con icono "x" → elimina al toque.
  - Empty state: "Aún no hay prefijos bloqueados" cuando la lista está vacía y `blockByPrefix` está activo.
- Validación al añadir:
  - Solo `+?\d{1,8}` (opcionalmente un `+` inicial, 1–8 dígitos).
  - No permitir duplicados.
  - En caso de error → Toast: "Prefijo inválido" / "Ese prefijo ya existe".
- Persistencia inmediata: cada `add` / `remove` actualiza DataStore sin botón intermedio.
- Eliminado el botón "Guardar prefijos" y el `var prefixInput by remember` actual.
- Formato de almacenamiento intacto: CSV `"+51,0800,900"` (sin espacios, normalizado al guardar).

### Success Criteria
- [ ] El usuario puede agregar un prefijo válido tecleando + Enter (o tap al botón "+").
- [ ] Cada prefijo aparece como chip con "x" funcional.
- [ ] Eliminar un chip persiste de inmediato (relanzar app → chip ya no está).
- [ ] Añadir un prefijo inválido (`abc`, `+`, `12345678901`) muestra Toast y NO se guarda.
- [ ] Añadir un duplicado muestra Toast y NO duplica.
- [ ] El formato persistido en DataStore sigue siendo CSV sin espacios (`+51,0800,900`).
- [ ] `CallBlockingService` sigue bloqueando correctamente (el split CSV no se rompe).
- [ ] BackupManager exporta/restaura sin cambios.
- [ ] `./gradlew :app:compileDebugKotlin` y `:app:lintDebug` pasan.

---

## All Needed Context

### Documentation & References
```yaml
- url: https://developer.android.com/reference/kotlin/androidx/compose/material3/package-summary#InputChip
  why: Componente Material3 estándar para tags eliminables. Usamos InputChip con trailingIcon=Close.

- url: https://developer.android.com/jetpack/compose/layouts/flow
  why: FlowRow (androidx.compose.foundation.layout.FlowRow, stable) para wrap automático de chips.

- url: https://developer.android.com/reference/kotlin/androidx/compose/foundation/text/KeyboardOptions
  why: ImeAction.Done + KeyboardActions para capturar Enter en el TextField y disparar add.

# Archivos del proyecto a MODIFICAR
- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/settings/SettingsScreen.kt
  why: Rediseñar la sección "Prefijos bloqueados" (líneas ~99-145). Eliminar var prefixInput
       remember + botón Guardar. Añadir input + FlowRow de InputChips.

- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/settings/SettingsViewModel.kt
  why: Añadir blockedPrefixesList: StateFlow<List<String>> derivado del CSV.
       Añadir addPrefix(raw: String): AddResult y removePrefix(prefix: String).
       MANTENER setBlockedPrefixes(String) — lo usa BackupManager al restaurar.

# Archivos a NO TOCAR
- file: app/src/main/java/pe/bloqueallamadas/antispam/data/preferences/SettingsDataStore.kt
  why: Schema y formato (CSV String) se conservan. No requiere migración.

- file: app/src/main/java/pe/bloqueallamadas/antispam/service/CallBlockingService.kt
  why: Sigue parseando blocked_prefixes con .split(",").trim().filter (líneas ~102-115). Funciona.

- file: app/src/main/java/pe/bloqueallamadas/antispam/util/BackupManager.kt
  why: Sigue serializando/restaurando como String CSV.

- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/dashboard/DashboardScreen.kt
  why: Toggle blockByPrefix sigue funcionando — solo cambia la UI de edición, no la activación.
```

### Current Codebase Structure (zona afectada)
```bash
app/src/main/java/pe/bloqueallamadas/antispam/
├── data/preferences/SettingsDataStore.kt    # SIN CAMBIOS
├── service/CallBlockingService.kt           # SIN CAMBIOS (sigue parseando CSV)
├── util/BackupManager.kt                    # SIN CAMBIOS
└── ui/screens/settings/
    ├── SettingsScreen.kt                    # rediseño sección Prefijos
    └── SettingsViewModel.kt                 # añadir add/remove + StateFlow<List<String>>
```

### Desired Structure (sin nuevos archivos)
```bash
# Mismos archivos. Sin nuevos composables públicos. Helpers privados dentro de SettingsScreen.kt:
#   - PrefixesSection(...)  (refactor de la card actual)
#   - PrefixChip(...)       (uno por prefijo)
```

### Known Gotchas & Library Quirks
```kotlin
// CRÍTICO: Formato CSV almacenado. CallBlockingService espera comas separando los
// prefijos. Si guardas con separador distinto (";", "\n") rompe el bloqueo silenciosamente.
// Mantener: prefixes.joinToString(",") al persistir. NO añadir espacios.

// CRÍTICO: Normalizar al añadir — trim(), eliminar caracteres no válidos. La validación
// usa regex ^\+?\d{1,8}$. NO permitir entradas vacías. NO permitir solo "+".

// GOTCHA Duplicados: comparar con la lista actual ANTES de añadir. La lectura del Flow
// es asíncrona — usar repository.settings.blockedPrefixes.first() dentro de addPrefix(),
// o leer el StateFlow ya derivado (blockedPrefixesList.value). Esto último es más simple.

// GOTCHA Compose remember(blockedPrefixes): el código actual usa
//   var prefixInput by remember(blockedPrefixes) { mutableStateOf(blockedPrefixes) }
// para "resincronizar" el input cada vez que cambia el storage. Al pasar a chips,
// el input solo guarda el TEXTO EN CAPTURA (no la lista) → usar
//   var draft by remember { mutableStateOf("") }
// y reset draft="" al añadir con éxito.

// GOTCHA InputChip vs AssistChip: InputChip está pensado para tags que el usuario
// añade/quita; tiene trailingIcon nativo. AssistChip es para acciones contextuales.
// Usar InputChip(selected = false, ...) con onClick = { onRemove(prefix) } y
// trailingIcon = { Icon(Icons.Default.Close, ...) }.

// GOTCHA FlowRow: importar desde androidx.compose.foundation.layout.FlowRow (no usar
// ExperimentalLayoutApi si ya es estable — en Compose BOM 2024.09 FlowRow está estable).
// Si requiere opt-in: @OptIn(ExperimentalLayoutApi::class) o suprimir.

// GOTCHA ImeAction.Done: el KeyboardActions onDone es síncrono. La función addPrefix
// del ViewModel es síncrona en su firma pública (valida y lanza viewModelScope.launch
// internamente). NO marcar addPrefix como suspend — la UI no quiere esperar.

// GOTCHA Toast desde Compose: usar LocalContext.current.applicationContext si la
// llamada se haría desde un callback que sobrevive a la composición; en este caso
// LocalContext.current es suficiente (el callback se dispara en UI thread vivo).
```

---

## Implementation Blueprint

### Data Models
```kotlin
// En el ViewModel, una sealed class pequeña para reportar el resultado:
sealed interface AddPrefixResult {
    data object Success : AddPrefixResult
    data object Invalid : AddPrefixResult     // no cumple regex
    data object Duplicate : AddPrefixResult   // ya existe
}
```

### Tasks (en orden de ejecución)

```yaml
Task 1: Extender SettingsViewModel
  - MODIFY: ui/screens/settings/SettingsViewModel.kt
  - ADD: const PREFIX_REGEX = Regex("^\\+?\\d{1,8}$")
  - ADD: val blockedPrefixesList: StateFlow<List<String>> derivado de blockedPrefixes
         con .map { it.split(",").map(String::trim).filter(String::isNotEmpty) }
         .stateIn(viewModelScope, WhileSubscribed(5_000), emptyList())
  - ADD: fun addPrefix(raw: String): AddPrefixResult
         · normaliza (trim)
         · valida regex
         · checa duplicado contra blockedPrefixesList.value
         · si OK: viewModelScope.launch { setear nueva lista joineada con "," }
         · retorna Success/Invalid/Duplicate
  - ADD: fun removePrefix(prefix: String)
         · viewModelScope.launch { setear nueva lista sin ese prefix }
  - PRESERVE: setBlockedPrefixes(value: String) — lo necesita BackupManager.restore.

Task 2: Refactor de la sección "Prefijos bloqueados" en SettingsScreen
  - MODIFY: ui/screens/settings/SettingsScreen.kt
  - REMOVE: var prefixInput by remember(blockedPrefixes) { mutableStateOf(blockedPrefixes) }
  - REMOVE: el botón "Guardar prefijos" y su Button con Icon Save.
  - REMOVE: el OutlinedTextField que muestra el CSV crudo.
  - ADD: val blockedPrefixesList by viewModel.blockedPrefixesList.collectAsStateWithLifecycle()
  - ADD: var draft by remember { mutableStateOf("") }
  - ADD: nuevo OutlinedTextField para "Nuevo prefijo" con:
         · placeholder "Ej: +51, 0800, 900"
         · keyboardOptions = KeyboardOptions(keyboardType = Phone, imeAction = Done)
         · keyboardActions = KeyboardActions(onDone = { tryAdd() })
         · trailingIcon = IconButton(onClick = tryAdd) { Icon(Add, "Añadir") }
  - ADD: helper tryAdd() = local lambda que llama viewModel.addPrefix(draft),
         muestra Toast según resultado, y limpia draft solo en Success.
  - ADD: FlowRow con InputChip por cada prefix → trailingIcon Close → onClick=remove.
  - ADD: empty state ("Aún no hay prefijos bloqueados") cuando la lista esté vacía.
  - LIMPIAR imports huérfanos (Icon Save ya no se usa aquí, pero verificar antes — puede
    estar usado en otra sección).

Task 3: (opcional, micro-mejora) Migrar collectAsState → collectAsStateWithLifecycle
  - MODIFY: SettingsScreen.kt
  - REPLACE: cualquier collectAsState() del archivo por collectAsStateWithLifecycle()
  - WHY: el proyecto ya tiene lifecycle-runtime-compose declarado (PRP 001).
  - ALCANCE: solo si encaja en el cambio; no es obligatorio para este PRP.

Task 4: Validación
  - RUN: ./gradlew :app:compileDebugKotlin
  - RUN: ./gradlew :app:lintDebug
  - INSTALL: ./gradlew :app:installDebug
  - SMOKE:
    · Settings → añadir "+51" → chip aparece, draft se limpia.
    · Reinstalar / matar app → el chip sigue.
    · Añadir "abc" → Toast "Prefijo inválido", chip no aparece.
    · Añadir "+51" otra vez → Toast "Ese prefijo ya existe".
    · Tap "x" en un chip → desaparece, persiste tras relaunch.
    · Activar blockByPrefix en Dashboard → simular llamada (o esperar) → bloquea
      números que empiezan con un prefijo de la lista.
    · Exportar backup → JSON contiene "blocked_prefixes": "+51,0800,..." (CSV).
    · Restaurar ese backup → los chips reaparecen iguales.
```

### Pseudocode (con detalles CRÍTICOS)

```kotlin
// ─── Task 1 ── SettingsViewModel.kt (additions) ─────────────────────────────
sealed interface AddPrefixResult {
    data object Success : AddPrefixResult
    data object Invalid : AddPrefixResult
    data object Duplicate : AddPrefixResult
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    // ... existing code ...

    val blockedPrefixesList: StateFlow<List<String>> = repository.settings.blockedPrefixes
        .map { csv -> csv.split(",").map(String::trim).filter(String::isNotEmpty) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addPrefix(raw: String): AddPrefixResult {
        val normalized = raw.trim()
        if (!PREFIX_REGEX.matches(normalized)) return AddPrefixResult.Invalid
        val current = blockedPrefixesList.value
        if (current.contains(normalized)) return AddPrefixResult.Duplicate

        val updated = (current + normalized).joinToString(",")
        viewModelScope.launch { repository.settings.setBlockedPrefixes(updated) }
        return AddPrefixResult.Success
    }

    fun removePrefix(prefix: String) {
        val updated = blockedPrefixesList.value
            .filterNot { it == prefix }
            .joinToString(",")
        viewModelScope.launch { repository.settings.setBlockedPrefixes(updated) }
    }

    companion object {
        private val PREFIX_REGEX = Regex("^\\+?\\d{1,8}$")
    }
}

// ─── Task 2 ── SettingsScreen.kt — nueva sección Prefijos ───────────────────
// Reemplaza la card actual de "Prefijos bloqueados".
@OptIn(ExperimentalLayoutApi::class)  // FlowRow puede requerirlo según versión Compose BOM
@Composable
private fun PrefixesSection(
    prefixes: List<String>,
    onAdd: (String) -> AddPrefixResult,
    onRemove: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }

    fun tryAdd() {
        val value = draft
        if (value.isBlank()) return
        when (onAdd(value)) {
            AddPrefixResult.Success   -> { draft = "" }
            AddPrefixResult.Invalid   -> Toast.makeText(context, "Prefijo inválido", Toast.LENGTH_SHORT).show()
            AddPrefixResult.Duplicate -> Toast.makeText(context, "Ese prefijo ya existe", Toast.LENGTH_SHORT).show()
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Añade prefijos a bloquear. Cualquier llamada cuyo número comience con uno de ellos será rechazada.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ej: +51, 0800, 900", color = TextDisabled) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { tryAdd() }),
                trailingIcon = {
                    IconButton(onClick = { tryAdd() }) {
                        Icon(Icons.Default.Add, contentDescription = "Añadir prefijo")
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = DarkSurfaceElevated,
                    cursorColor = Primary,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (prefixes.isEmpty()) {
                Text(
                    text = "Aún no hay prefijos bloqueados",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDisabled
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    prefixes.forEach { prefix ->
                        InputChip(
                            selected = false,
                            onClick = { onRemove(prefix) },
                            label = { Text(prefix) },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Eliminar $prefix",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

// Y en el cuerpo de SettingsScreen, reemplazar la card antigua por:
val blockedPrefixesList by viewModel.blockedPrefixesList.collectAsStateWithLifecycle()

Text(text = "Prefijos bloqueados", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
PrefixesSection(
    prefixes = blockedPrefixesList,
    onAdd = viewModel::addPrefix,
    onRemove = viewModel::removePrefix
)
```

### Integration Points
```yaml
DATASTORE:
  - sin cambios — mismo key BLOCKED_PREFIXES y mismo formato CSV.

CALL_BLOCKING_SERVICE:
  - sin cambios — sigue haciendo .split(",").map(String::trim).filter(String::isNotEmpty)

BACKUP_MANAGER:
  - sin cambios — exporta/restaura el string tal cual.
  - PRESERVAR setBlockedPrefixes(String) público en el ViewModel para restauración.

DASHBOARD:
  - sin cambios — toggle blockByPrefix sigue intacto.
```

---

## Validation Loop

### Level 1: Compilación + Lint
```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:lintDebug
```

### Level 2: Verificación estática rápida
```bash
# Confirmar que no queda residuo del botón antiguo
grep -n "Guardar prefijos\|prefixInput\b" app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/settings/SettingsScreen.kt
# Esperado: SIN salida.

# Confirmar que el storage CSV no se rompió
grep -n "blocked_prefixes\|setBlockedPrefixes" app/src/main/java/pe/bloqueallamadas/antispam/util/BackupManager.kt
# Esperado: matches en líneas existentes, sin cambios.
```

### Level 3: Smoke test manual
```bash
./gradlew :app:installDebug
# Flujo:
# 1. Settings → escribir "+51" en input → tap "+" o Enter → chip aparece, input se limpia.
# 2. Matar la app y reabrir → chip persiste.
# 3. Escribir "abc" → Toast "Prefijo inválido".
# 4. Escribir "+51" otra vez → Toast "Ese prefijo ya existe".
# 5. Tap "x" en el chip "+51" → desaparece.
# 6. Añadir "+51" y "0800" → ambos chips visibles, ordenados FlowRow.
# 7. Dashboard → activar "Por prefijo numérico". Simular llamada que empieza con "+51"
#    (puede usarse adb shell am start-activity con CallScreening si está disponible,
#    o esperar a recibir una real).
# 8. Settings → Crear backup → abrir el JSON exportado → confirmar
#    "blocked_prefixes": "+51,0800" (sin espacios, CSV).
# 9. Borrar todos los chips → Settings → Restaurar backup → chips reaparecen.
```

---

## Final Checklist

- [ ] `./gradlew :app:compileDebugKotlin` sin errores
- [ ] `./gradlew :app:lintDebug` sin errores nuevos
- [ ] La card "Prefijos bloqueados" ya no tiene el botón "Guardar"
- [ ] Input + chips funcionando con add/remove inmediato
- [ ] Toast en validación inválida y duplicado
- [ ] Formato persistido sigue siendo CSV sin espacios (`+51,0800`)
- [ ] `CallBlockingService` sigue bloqueando correctamente (smoke test con llamada real o simulada)
- [ ] BackupManager.export/restore intacto
- [ ] `setBlockedPrefixes(String)` se conserva en el ViewModel (lo usa BackupManager)
- [ ] Sin cambios de schema DataStore
- [ ] `versionCode` / `versionName` sin tocar (no es release)

---

## Anti-Patterns to Avoid

- ❌ No cambiar el formato de almacenamiento (CSV) — rompería `CallBlockingService` y backups antiguos.
- ❌ No marcar `addPrefix` como `suspend` — la UI debe llamarlo sincrónicamente desde un callback.
- ❌ No añadir un botón "Guardar" en la card nueva — la idea es persistencia inmediata.
- ❌ No eliminar `setBlockedPrefixes(String)` del ViewModel — `BackupManager.restore` la necesita.
- ❌ No olvidar `singleLine = true` en el input — un Enter en multilínea no dispara `onDone`.
- ❌ No persistir prefijos con espacios (ej. `" +51"`) — `CallBlockingService` los limpia pero genera basura visual.
- ❌ No validar con regex menos estricta — permitir letras o caracteres especiales rompe el matching `startsWith`.
- ❌ No usar `AssistChip` — su semántica es "acción contextual", no "tag eliminable".

---

## Notes

- **Storage intencionalmente igual**: cambiar a `Set<String>` en DataStore (`stringSetPreferencesKey`) sería más limpio pero rompería backups previos y obligaría a migración. Para una mejora puramente de UX no vale el costo.
- **Mejora opcional descartada del scope** (mencionar al usuario): un row de chips de **sugerencias** ("+51", "0800", "01") arriba del input para tap-añadir. Se puede meter en una iteración posterior si lo pide.
- **Confidence**: 8/10 — patrón Material3 estándar, los riesgos están claros (compatibilidad CSV) y mitigados.
