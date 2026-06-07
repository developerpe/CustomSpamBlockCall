# CustomSpamBlockCall

Aplicación Android para bloquear llamadas spam de forma personalizable. Publicada en Google Play como `pe.bloqueallamadas.antispam`.

El bloqueo se realiza a nivel del sistema mediante `CallScreeningService` (Android 10+), por lo que las llamadas filtradas nunca llegan a sonar en el dispositivo.

## Características

- **Bloqueo por reglas combinables**:
  - Lista negra de números específicos.
  - Bloquear todas las llamadas entrantes.
  - Bloquear números no registrados en contactos.
  - Bloquear por prefijo (gestionado con chips dinámicos en Ajustes).
- **Regla de persistencia**: permite pasar llamadas si el mismo número insiste N veces en X minutos (útil para emergencias).
- **Historial paginado** con búsqueda por número o nombre de contacto.
- **Estadísticas** de llamadas bloqueadas / permitidas.
- **Notificaciones** de llamadas bloqueadas (opcional).
- **Backup y restore** local de configuración + historial.
- **Exportación CSV** del historial.

## Stack técnico

| Capa | Tecnología |
|------|------------|
| Lenguaje | Kotlin 2.0.21 (JVM 11) |
| UI | Jetpack Compose + Material3 (BOM 2024.09.00) |
| Navegación | `androidx.navigation.compose` |
| Persistencia | Room 2.7.1 (KSP) + DataStore Preferences |
| Concurrencia | Coroutines + StateFlow |
| Arquitectura | MVVM + Repository |
| Build | AGP 9.0.1, Gradle KTS, Version Catalog (`gradle/libs.versions.toml`) |
| SDK | `minSdk = 29`, `targetSdk = 36`, `compileSdk = 36` |

## Estructura del proyecto

```
app/src/main/java/pe/bloqueallamadas/antispam/
├── MainActivity.kt
├── data/
│   ├── db/          → Room (entities, DAOs, AppDatabase)
│   ├── preferences/ → SettingsDataStore (DataStore Preferences)
│   └── repository/  → CallRepository (única fuente de verdad)
├── service/
│   ├── CallBlockingService.kt   → CallScreeningService del sistema
│   └── NotificationHelper.kt
├── ui/
│   ├── navigation/
│   ├── screens/
│   │   ├── dashboard/   → Pantalla principal
│   │   ├── history/     → Historial paginado + búsqueda
│   │   ├── stats/       → Estadísticas
│   │   ├── blocklist/   → Lista negra
│   │   ├── settings/    → Ajustes + gestión de prefijos
│   │   ├── monitor/     → Monitor en tiempo real
│   │   ├── onboarding/  → Permisos y configuración inicial
│   │   └── privacy/
│   └── theme/
└── util/
    ├── BackupManager.kt
    └── CsvExporter.kt

PRPs/                    → Product Requirements Prompts (ver abajo)
play_store_assets/       → Iconos y assets para Play Store
```

## Setup local

### Requisitos

- Android Studio (versión compatible con AGP 9.0.1).
- JDK 11.
- Un dispositivo físico Android 10+ o emulador (la API de `CallScreeningService` requiere SDK 29+).

### Primer arranque

1. Clona el repositorio.
2. Abre el proyecto en Android Studio y deja que sincronice Gradle.
3. Crea el archivo `local.properties` (Android Studio lo genera automáticamente con la ruta del SDK).
4. Para builds debug, pulsa Run. No se necesita keystore.

### Builds de release

Los builds firmados requieren `keystore.properties` en la raíz del proyecto:

```properties
storeFile=release-keystore.jks
storePassword=...
keyAlias=...
keyPassword=...
```

> ⚠️ **El keystore (`release-keystore.jks`) y `keystore.properties` NO se versionan**. Pídelos al mantenedor por canal seguro si necesitas generar releases firmadas.

Comandos útiles:

```bash
# Build debug
./gradlew assembleDebug

# AAB firmado para Play Store
./gradlew bundleRelease

# APK release
./gradlew assembleRelease

# Lint + tests
./gradlew lint
./gradlew test
```

El AAB queda en `app/build/outputs/bundle/release/app-release.aab`.

## Cómo funciona el bloqueo

`CallBlockingService` extiende `CallScreeningService` y se declara en el manifest con el permiso `BIND_SCREENING_SERVICE`. Cada llamada entrante pasa por `onScreenCall()` que evalúa las reglas en este orden:

1. **Persistencia**: si el número ya llamó N veces en X minutos → se permite.
2. **Lista negra**: si está en la blocklist → bloquea (`reason = "blocklist"`).
3. **Bloquear todo**: si está activo → bloquea (`reason = "all_blocked"`).
4. **No registrados**: si está activo y el número no está en contactos → bloquea (`reason = "unregistered"`).
5. **Prefijos**: si el número empieza por alguno de los prefijos configurados → bloquea (`reason = "prefix_match"`).
6. En cualquier otro caso → permite.

Cada llamada bloqueada se persiste en Room y dispara una notificación si están habilitadas.

> Para que el servicio funcione, el usuario debe seleccionar la app como **"App de identificador de llamadas y spam"** en Ajustes del sistema. El flujo de onboarding guía al usuario hasta esa pantalla.

## Convención de cambios: PRPs

Los cambios significativos se planifican como **PRPs (Product Requirements Prompts)** en `PRPs/`. Cada PRP describe contexto, blueprint, archivos a tocar y validación. Ejemplos ya implementados:

- `PRPs/001--paginacion-busqueda-historial.md`
- `PRPs/002--quitar-grafico-motivos-bloqueo.md`
- `PRPs/003--gestion-dinamica-prefijos.md`

Para nuevos cambios grandes, crear un PRP nuevo siguiendo `PRPs/templates/prp_base.md` antes de implementar.

## Versionado y release

- Bumps de versión en `app/build.gradle.kts` (`versionCode` + `versionName`).
- Cada release sube a Play Console como AAB.
- Native debug symbols habilitados en release (`ndk { debugSymbolLevel = "FULL" }`) para que Play Console muestre stack traces nativos legibles.

Versión actual: **1.0.3** (versionCode 4).

## Permisos solicitados

| Permiso | Uso |
|---------|-----|
| `READ_PHONE_STATE` | Detectar llamadas entrantes |
| `READ_CALL_LOG` | Mostrar historial |
| `READ_CONTACTS` | Regla "bloquear no registrados" |
| `ANSWER_PHONE_CALLS` | Rechazar llamadas vía API |
| `POST_NOTIFICATIONS` | Notificar bloqueos (Android 13+) |

La app declara explícitamente que **no usa** `AD_ID` (cumplimiento Play Console).

## Flujo de trabajo sugerido para colaborar

1. Crear una rama desde `main`.
2. Si el cambio es no trivial, escribir un PRP en `PRPs/` y discutirlo antes de codificar.
3. Implementar + validar localmente (`./gradlew assembleDebug lint`).
4. Probar en dispositivo real con llamadas reales (los bloqueos no se simulan bien en emulador).
5. Abrir PR contra `main`.

## Licencia

Propietaria. Todos los derechos reservados.
