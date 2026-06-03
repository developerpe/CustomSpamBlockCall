# PRP: Quitar el gráfico de "Motivos de bloqueo" de Estadísticas

> **Version:** 1.0
> **Created:** 2026-06-02
> **Status:** Ready
> **Project:** CustomSpamBlockCall (`pe.bloqueallamadas.antispam`)

---

## Goal
Eliminar por completo la sección **"Motivos de bloqueo"** (título + Card con el donut chart + breakdown porcentual por motivo) en la pantalla de Estadísticas, junto con todo su stack muerto: StateFlow del ViewModel, método del Repository, query del DAO y la data class `BlockReasonCount`. El campo `blockReason` en `CallLogEntity` se **mantiene intacto** porque otras pantallas y la exportación CSV lo siguen consumiendo.

## Why
- En la práctica del usuario casi siempre dispara una sola regla (un único `blockReason`), de modo que el donut termina mostrando un sector único al 100% → aporta ruido visual sin información útil.
- Reduce código mantenido: ~80 líneas en `StatsScreen.kt` (sección + composables `DonutChart`, `ReasonRow`, helper `reasonColor`) + el StateFlow del ViewModel + 1 query Room + 1 entity.
- Simplifica la pantalla: queda enfocada en *summary cards* + chart semanal, que sí varían y son útiles.

## What
- La pantalla **Estadísticas** ya no muestra el título "Motivos de bloqueo" ni la Card con el donut.
- El último elemento de la pantalla pasa a ser la Card del chart semanal ("Últimos 7 días").
- Sin cambios de comportamiento en Historial, bloqueo o exportación CSV.
- Sin cambios de schema Room (solo se borra una `@Query` que produce un agregado — la tabla y el campo `blockReason` siguen iguales).

### Success Criteria
- [ ] `StatsScreen` no contiene ninguna referencia a `blockReasons`, `DonutChart`, `ReasonRow`, `reasonColor` ni la cadena `"Motivos de bloqueo"`.
- [ ] `StatsViewModel` no expone `blockReasons` ni importa `BlockReasonCount`.
- [ ] `CallRepository` no expone `getBlockReasonCounts()` ni importa `BlockReasonCount`.
- [ ] `CallLogDao` no declara `getBlockReasonCounts()` ni importa `BlockReasonCount`.
- [ ] El archivo `data/db/entity/BlockReasonCount.kt` se elimina.
- [ ] `CallLogEntity.blockReason` y todos sus usos en `HistoryScreen` y `CsvExporter` se conservan sin cambios.
- [ ] `./gradlew :app:compileDebugKotlin` y `./gradlew :app:lintDebug` pasan sin errores nuevos.
- [ ] Smoke test: abrir Estadísticas → ya no aparece la sección, el resto se ve igual.

---

## All Needed Context

### Documentation & References
```yaml
# Archivos del proyecto a modificar (todos los cambios son LOCALES a estos)
- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/stats/StatsScreen.kt
  why: Eliminar líneas 115-173 (título + Card "Motivos de bloqueo" + bloque DonutChart),
       eliminar composables privados DonutChart (272-299), ReasonRow (301-333)
       y la función reasonColor (335-342). Limpiar imports huérfanos.

- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/stats/StatsViewModel.kt
  why: Eliminar val blockReasons (líneas 29-30) y su import BlockReasonCount (línea 6).

- file: app/src/main/java/pe/bloqueallamadas/antispam/data/repository/CallRepository.kt
  why: Eliminar fun getBlockReasonCounts() (~línea 90) y su import BlockReasonCount.

- file: app/src/main/java/pe/bloqueallamadas/antispam/data/db/dao/CallLogDao.kt
  why: Eliminar la @Query getBlockReasonCounts() (~líneas 95-101) y su import BlockReasonCount.

- file: app/src/main/java/pe/bloqueallamadas/antispam/data/db/entity/BlockReasonCount.kt
  why: ELIMINAR el archivo completo (data class huérfana tras los cambios anteriores).

# Archivos a NO TOCAR (consumen blockReason por otros motivos)
- file: app/src/main/java/pe/bloqueallamadas/antispam/data/db/entity/CallLogEntity.kt
  why: El campo blockReason se conserva — lo escribe el servicio y lo lee Historial/CSV.

- file: app/src/main/java/pe/bloqueallamadas/antispam/service/CallBlockingService.kt
  why: Sigue guardando el motivo al bloquear — no cambia.

- file: app/src/main/java/pe/bloqueallamadas/antispam/ui/screens/history/HistoryScreen.kt
  why: La línea ~216 traduce blockReason a texto ("No registrado", "Lista negra", etc.). Se conserva.

- file: app/src/main/java/pe/bloqueallamadas/antispam/util/CsvExporter.kt
  why: Línea ~23 exporta blockReason al CSV. Se conserva.
```

### Current Codebase Structure (zona afectada)
```bash
app/src/main/java/pe/bloqueallamadas/antispam/
├── data/
│   ├── db/
│   │   ├── dao/CallLogDao.kt              # eliminar 1 @Query + 1 import
│   │   └── entity/
│   │       ├── BlockReasonCount.kt        # ELIMINAR archivo
│   │       └── CallLogEntity.kt           # SIN cambios
│   └── repository/CallRepository.kt       # eliminar 1 método + 1 import
└── ui/screens/stats/
    ├── StatsScreen.kt                     # eliminar sección + 2 composables + 1 helper + imports
    └── StatsViewModel.kt                  # eliminar 1 StateFlow + 1 import
```

### Desired Structure
```bash
# Igual a la actual, MENOS el archivo BlockReasonCount.kt
app/src/main/java/pe/bloqueallamadas/antispam/data/db/entity/
├── BlockedNumberEntity.kt
├── BlockedNumberStats.kt
└── CallLogEntity.kt
# (BlockReasonCount.kt eliminado)
```

### Known Gotchas & Library Quirks
```kotlin
// CRÍTICO: NO eliminar la columna blockReason de CallLogEntity. Sigue siendo escrita
// por CallBlockingService y leída por HistoryScreen + CsvExporter. Si la quitas:
//   - Cambia el schema Room → requiere migración o fallbackToDestructive (pérdida de datos)
//   - Rompe el historial y la exportación.

// CRÍTICO: Verificar antes de borrar BlockReasonCount.kt:
//   grep -rn "BlockReasonCount" app/src
// Solo deberían quedar matches en los 4 archivos del scope (DAO, Repository, ViewModel,
// y el propio entity). Si aparece en otro lado → revisar antes de eliminar.

// GOTCHA Imports huérfanos en StatsScreen.kt: al borrar DonutChart desaparece el uso de:
//   - androidx.compose.foundation.Canvas (también lo usa WeeklyBarChart → SE CONSERVA)
//   - androidx.compose.ui.geometry.{CornerRadius, Offset, Size} (los usa WeeklyBarChart → SE CONSERVAN)
//   - androidx.compose.ui.graphics.drawscope.Stroke (SOLO DonutChart → ELIMINAR si queda huérfano)
// Al borrar ReasonRow desaparece el uso de:
//   - androidx.compose.foundation.shape.CircleShape (verificar si lo usa otro composable)
//   - androidx.compose.ui.draw.clip (idem)
//   - androidx.compose.material.icons.* (no afectado)
//   - androidx.compose.ui.text.font.FontWeight (también lo usa SummaryCard → SE CONSERVA)
// La regla: tras editar, dejar que IntelliJ/AndroidStudio reporte unused imports, o
// confiar en el lint (warning UnusedImport).

// GOTCHA Room: borrar una @Query NO altera el schema. No requiere bumping de version.

// GOTCHA: NO tocar versionCode/versionName. Esto es un cambio de UI/limpieza, no release.
```

---

## Implementation Blueprint

### Tasks (en orden de ejecución)

```yaml
Task 1: Verificar que BlockReasonCount no se usa fuera del scope
  - RUN: grep -rn "BlockReasonCount\|getBlockReasonCounts\|blockReasons\b" app/src
  - VERIFICAR: matches solo en CallLogDao, CallRepository, StatsViewModel, StatsScreen, BlockReasonCount.kt
  - SI hay matches en otros archivos: PARAR y revisar antes de continuar.

Task 2: Eliminar la sección UI de StatsScreen.kt
  - MODIFY: ui/screens/stats/StatsScreen.kt
  - DELETE: el bloque "Block reasons breakdown" (Text "Motivos de bloqueo" + Card { ... })
           desde la línea ~115 hasta el cierre del Card en ~173.
  - DELETE: composable privado @Composable fun DonutChart(...) (líneas ~272-299).
  - DELETE: composable privado @Composable fun ReasonRow(...) (líneas ~301-333).
  - DELETE: private fun reasonColor(reason: String): Color (líneas ~335-342).
  - DELETE: val blockReasons by viewModel.blockReasons.collectAsState() (línea ~38).
  - LIMPIAR imports huérfanos:
    - androidx.compose.ui.graphics.drawscope.Stroke (lo usaba DonutChart)
    - Cualquier otro que el IDE/lint reporte sin uso.
  - PRESERVAR: WeeklyBarChart, SummaryCard, todos los composables que no son de "Motivos".

Task 3: Eliminar el StateFlow del ViewModel
  - MODIFY: ui/screens/stats/StatsViewModel.kt
  - DELETE: val blockReasons: StateFlow<List<BlockReasonCount>> = ... (líneas ~29-30)
  - DELETE: import pe.bloqueallamadas.antispam.data.db.entity.BlockReasonCount

Task 4: Eliminar el método del Repository
  - MODIFY: data/repository/CallRepository.kt
  - DELETE: fun getBlockReasonCounts() = dao.getBlockReasonCounts() (línea ~90)
  - DELETE: import pe.bloqueallamadas.antispam.data.db.entity.BlockReasonCount

Task 5: Eliminar la query del DAO
  - MODIFY: data/db/dao/CallLogDao.kt
  - DELETE: el @Query getBlockReasonCounts() completo (líneas ~95-101)
  - DELETE: import pe.bloqueallamadas.antispam.data.db.entity.BlockReasonCount

Task 6: Eliminar el archivo de la entity
  - DELETE: app/src/main/java/pe/bloqueallamadas/antispam/data/db/entity/BlockReasonCount.kt

Task 7: Validación
  - RUN: grep -rn "BlockReasonCount\|getBlockReasonCounts\|blockReasons\b" app/src
         → no debe devolver NINGÚN match.
  - RUN: grep -rn "DonutChart\|ReasonRow\|reasonColor\|\"Motivos de bloqueo\"" app/src
         → no debe devolver NINGÚN match.
  - RUN: ./gradlew :app:compileDebugKotlin
  - RUN: ./gradlew :app:lintDebug
  - INSTALL: ./gradlew :app:installDebug y verificar visualmente la pantalla.
```

### Pseudocode (snippets concretos del borrado)

```kotlin
// ── StatsScreen.kt ── eliminar este bloque completo (líneas ~115-173):
//
//     // Block reasons breakdown
//     Text(
//         text = "Motivos de bloqueo",
//         style = MaterialTheme.typography.titleMedium,
//         color = TextSecondary
//     )
//     Card(
//         shape = RoundedCornerShape(16.dp),
//         colors = CardDefaults.cardColors(containerColor = DarkSurface)
//     ) {
//         if (blockReasons.isEmpty()) { ... }
//         else { ... DonutChart + ReasonRow forEach ... }
//     }
//
// Y eliminar los composables privados DonutChart, ReasonRow y la función reasonColor.

// ── StatsViewModel.kt ── eliminar:
//
//     val blockReasons: StateFlow<List<BlockReasonCount>> = repository.getBlockReasonCounts()
//         .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
//
// y el import correspondiente.

// ── CallRepository.kt ── eliminar:
//
//     fun getBlockReasonCounts() = dao.getBlockReasonCounts()
//
// y el import correspondiente.

// ── CallLogDao.kt ── eliminar:
//
//     @Query("""
//         SELECT blockReason, COUNT(*) as count
//         FROM call_logs
//         WHERE callType = 'blocked' AND blockReason IS NOT NULL
//         GROUP BY blockReason
//     """)
//     fun getBlockReasonCounts(): Flow<List<BlockReasonCount>>
//
// y el import correspondiente.

// ── BlockReasonCount.kt ── eliminar el archivo entero.
```

### Integration Points
```yaml
ROOM_DATABASE:
  - sin migración necesaria — solo se elimina una @Query (no cambia el schema)
  - NO subir version de @Database

NAVIGATION / DATASTORE / PERMISOS:
  - sin cambios

OTROS CONSUMIDORES (verificar intactos):
  - HistoryScreen.kt línea ~216 (when (callLog.blockReason)) → SE CONSERVA
  - CsvExporter.kt línea ~23 → SE CONSERVA
  - CallBlockingService línea ~39 (blockReason = shouldBlock.second) → SE CONSERVA
  - CallLogEntity (campo blockReason: String?) → SE CONSERVA
```

---

## Validation Loop

### Level 1: Grep de sanidad (sin matches huérfanos)
```bash
grep -rn "BlockReasonCount\|getBlockReasonCounts\|blockReasons\b\|DonutChart\|ReasonRow\|reasonColor\|\"Motivos de bloqueo\"" app/src/main
# Esperado: SIN salida.
```

### Level 2: Compilación + Lint
```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:lintDebug
```

### Level 3: Smoke test manual
```bash
./gradlew :app:installDebug
# 1. Abrir Estadísticas → la sección "Motivos de bloqueo" YA NO debe aparecer.
# 2. Verificar que Summary cards y "Últimos 7 días" siguen funcionando.
# 3. Abrir Historial → cada llamada bloqueada sigue mostrando su motivo
#    ("No registrado", "Lista negra", etc.). El motivo se conserva.
# 4. Settings → Exportar CSV → abrir el archivo: la columna "Motivo" debe contener datos.
```

---

## Final Checklist

- [ ] `grep -rn "BlockReasonCount\|getBlockReasonCounts\|blockReasons" app/src/main` → vacío
- [ ] `grep -rn "DonutChart\|ReasonRow\|reasonColor" app/src/main` → vacío
- [ ] `grep -rn "\"Motivos de bloqueo\"" app/src/main` → vacío
- [ ] `./gradlew :app:compileDebugKotlin` sin errores
- [ ] `./gradlew :app:lintDebug` sin errores nuevos (warnings preexistentes admitidos)
- [ ] Archivo `BlockReasonCount.kt` eliminado del filesystem
- [ ] Historial sigue mostrando el texto del motivo en cada tarjeta bloqueada
- [ ] CSV export sigue incluyendo la columna de motivo
- [ ] Pantalla Estadísticas se ve limpia, último elemento es "Últimos 7 días"

---

## Anti-Patterns to Avoid

- ❌ No eliminar la columna `blockReason` de `CallLogEntity` — rompe Historial y CSV y requeriría migración Room.
- ❌ No borrar el archivo `BlockReasonCount.kt` antes de eliminar sus imports — quedará Kotlin sin compilar entre tareas.
- ❌ No subir `versionCode`/`versionName` — esto es limpieza interna, no release.
- ❌ No tocar `WeeklyBarChart` ni `SummaryCard` — son composables de la misma pantalla pero ajenos a este cambio.
- ❌ No reescribir imports a mano si no es necesario — eliminar SOLO los que quedan huérfanos.

---

## Notes

- Eliminación pura, sin lógica nueva. Riesgo bajo.
- Si en el futuro vuelve a ser útil tener un breakdown por motivos (p. ej. al sumar más tipos de regla), se puede recuperar desde el historial git: la query `SELECT blockReason, COUNT(*) ... GROUP BY blockReason` es trivial de reintroducir.
- **Confidence**: 9/10 — todo el código a borrar está localizado y verificable por grep antes/después.
