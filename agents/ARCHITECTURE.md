# ARCHITECTURE.md — Arquitectura Limpia, Motor S Pen Rescatado e Integraciones One UI

---

## 1. Visión Arquitectónica y Regla de Dependencias

S Journal v2 adopta **Clean Architecture pragmática + MVVM Unidireccional (UDF)** dentro de un proyecto Android modularizado por paquetes claros (evitando sobre-ingeniería de decenas de submódulos Gradle para un proyecto personal, pero imponiendo fronteras estrictas verificadas por `ProjectGuardrailsTest`).

```
com.example.s_journal/
├── core/
│   ├── designsystem/       # Tokens One UI 9, OneUiTheme, OneUiFontFamily("sec"),
│   │                       # OneUiGlassSurface (Haze), OneUiSwitch, OneUiCollapsingHeader,
│   │                       # OneUiDottedDivider, OneUiBottomDialog, iconos ic_oui_*
│   └── ink/                # MOTOR S PEN RESCATADO (aislado de UI de pantallas y DB):
│       ├── model/          # StrokePoint, Stroke, SpenTool, PageTemplate
│       ├── engine/         # StrokeProcessor, StrokeBuffer, StrokeRenderer, StrokeSerializer
│       └── view/           # SpenCanvasView (MotionPredictor, 90Hz, PointerIcon.TYPE_NULL)
├── domain/                 # KOTLIN PURO (cero imports de Compose o Room):
│   ├── model/              # Journal, JournalEntrySummary, CanvasPage, UserPreferences
│   ├── repository/         # JournalRepository, EntryRepository, PreferencesRepository, StrokeFileRepository
│   └── usecase/            # EnsureDefaultJournalUseCase, SwitchJournalEntryUseCase, PurgeExpiredTrashUseCase
├── data/
│   ├── local/
│   │   ├── database/       # SJournalDatabase (Room v2), Converters
│   │   ├── dao/            # JournalDao, JournalEntryDao
│   │   ├── entity/         # JournalEntity, JournalEntryEntity
│   │   ├── datastore/      # SJournalPreferencesDataStore (Preferences DataStore)
│   │   └── inkstorage/     # StrokeFileRepositoryImpl (archivos binarios .sjink v2)
│   └── repository/         # Implementaciones de los contratos de domain/repository/
├── feature/
│   ├── workspace/          # JournalWorkspaceScreen, WorkspaceViewModel, Sidebar, SlimRail,
│   │                       # EmbeddedMonthCalendar, FloatingSpenPill, PenStudioPopover
│   ├── settings/           # SettingsPopoverSheet, SettingsViewModel
│   ├── trash/              # TrashContentView, TrashViewModel
│   └── journals/           # ManageJournalsDialog, ManageJournalsViewModel
├── system/                 # Integraciones nativas con el SO Samsung One UI:
│   ├── tile/               # TodayJournalTileService (Quick Settings Tile de One UI)
│   ├── shortcuts/          # AppShortcutHelper (Air Command & Launcher shortcuts)
│   └── spen/               # SpenSystemIntents (enlace directo a ajustes S Pen de Samsung)
└── di/                     # AppModule, DatabaseModule, DataStoreModule, RepositoryModule
```

**Dirección obligatoria de dependencias:**
`feature/*` ──► `domain/` ◄── `data/*`  
*(Tanto `feature/workspace` como `data/local/inkstorage` pueden usar los modelos de `core/ink/model`, manteniendo el motor gráfico desacoplado de Room).*

---

## 2. Dependencias Externas Clave (`gradle/libs.versions.toml`)

Además del stack base actual (Kotlin `2.2.x`, Compose BOM `2026.03.01`, Hilt `2.60.x`, Room `2.7.x`, Coroutines `1.10.x`, Navigation 3 `1.0.x`), se incorporan únicamente **2 dependencias livianas Apache 2.0** (descartando `io.github.oneuiproject:icons` por corresponder a One UI 5/6 y construyendo nuestro propio pack `res/drawable/ic_oui_*.xml` fiel a One UI 9 según [`ICON_SPEC.md`](./ICON_SPEC.md)):

1. **Glassmorphism / Desenfoque Gaussiano Real en Tiempo Real (`RenderEffect`):**
   - `dev.chrisbanes.haze:haze:2.1.0` (verificar artefactos exactos en Maven Central al configurar Fase 1) — Desenfoca por GPU (`RenderNode` en Android 14+) los trazos y notas que pasan por detrás de la píldora flotante del S Pen y del cajón lateral en Portrait.
2. **Preferencias Reactivas Tipadas:**
   - `androidx.datastore:datastore-preferences:1.1.x` — Almacena las configuraciones de `SettingsPopoverSheet` (`defaultTemplate`, `spenOnlyMode`, `adaptDarkInk`, `autoSave`, `appTheme`, `firstDayOfWeek`, `isSidebarExpanded`) sin usar `SharedPreferences`.

---

## 3. Modelo de Datos Local (Room v2 — Nuevo desde Cero)

Como la app se reinicia desde cero en desarrollo, la base de datos `s_journal_v2.db` arranca limpia en **`version = 1`** con `exportSchema = true`:

### 3.1 Tabla `journals` (`JournalEntity`)
Soporta múltiples cuadernos/diarios (`Default journal`, `Job`, etc., según el boceto `S Journal_261205_173749.jpg`):
```kotlin
@Entity(tableName = "journals")
data class JournalEntity(
    @PrimaryKey val id: String,          // UUID (ej. "default" para el diario inicial)
    val name: String,                    // "Default journal", "Job", etc.
    val colorArgb: Int,                  // Color del ícono de cuaderno en el sidebar
    val sortOrder: Int,                  // Orden personalizado en Manage Journals
    val isDefault: Boolean,              // Protege contra borrado accidental del último diario
    val createdAtEpochMillis: Long
)
```

### 3.2 Tabla `journal_entries` (`JournalEntryEntity`)
Soporta una página por `(journalId, date)` y **borrado lógico (`Trash`)** con retención de 30 días:
```kotlin
@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntity::class,
            parentColumns = ["id"],
            childColumns = ["journalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["journalId", "date"], unique = true),
        Index(value = ["isDeleted", "deletedAtEpochMillis"])
    ]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,              // UUID
    val journalId: String,                   // FK -> journals.id
    val dateEpochDay: Long,                  // LocalDate.toEpochDay() (indexación entera ultrarrápida)
    val template: String,                    // RULED | GRID | DOTTED | BLANK
    val strokeDataPath: String,              // "strokes/<journalId>/<entryId>.sjink"
    val strokeCount: Int,                    // Conteo rápido para subtítulos sin abrir archivo
    val isFavorite: Boolean = false,
    val isDeleted: Boolean = false,          // true = movido a Papelera (Trash)
    val deletedAtEpochMillis: Long? = null,  // Para purga automática a los 30 días
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
```
> **Mejora de rendimiento respecto a v1:** Guardar `dateEpochDay: Long` en lugar de `String` ISO evita parseos de texto en cada query de rango mensual y hace el índice compuesto `(journalId, date)` mínimo en memoria.

---

## 4. Motor S Pen Rescatado (`core/ink/`) y Mejoras de Fase 4

El motor rescatado (`StrokePoint`, `Stroke`, `SpenTool`, `StrokeProcessor`, `StrokeBuffer`, `StrokeRenderer`, `SpenCanvasView`) se conserva íntegro y recibe **4 ajustes quirúrgicos** para la **Galaxy Tab S10 FE**:

1. **Supresión del Puntero Hover Duplicado del Sistema (`PointerIcon.TYPE_NULL`):**
   - Sobrescribir `override fun onResolvePointerIcon(event: MotionEvent, pointerIndex: Int): PointerIcon` devolviendo `PointerIcon.getSystemIcon(context, PointerIcon.TYPE_NULL)` cuando el lápiz está sobre `SpenCanvasView` en modo escritura. Esto evita que One UI dibuje su circulito celeste de Air View encima de nuestra retícula de grosor/borrador.
2. **Bloqueo de Tasa de Refresco a `90 Hz` en `SM-X520`:**
   - Al adjuntar `SpenCanvasView` o iniciar la `Activity`, configurar `window.attributes.preferredRefreshRate = 90f` (o el máximo `Display.Mode` disponible en el dispositivo, `90Hz` en Tab S10 FE / `120Hz` en Tab S10+) para evitar que el gobernador de energía de One UI baje la pantalla a `60Hz` entre trazos.
3. **Modo Lectura (`isReadOnly: Boolean`):**
   - Cuando el botón superior derecho `🖊🔒` activa Modo Lectura, `SpenCanvasView` ignora trazos nuevos del S Pen para evitar rayones accidentales mientras el usuario lee su diario.
4. **Plantillas de Papel Integradas (`PageTemplate`):**
   - `Ruled` (renglones horizontales sin margen rojo escolar intrusivo, fiel a Samsung Notes en `173857`), `Grid` (cuadrícula), `Dotted` (puntos) y `Blank` (liso).

---

## 5. Integraciones Profundas con el Sistema Operativo Samsung One UI 9

Hasta dónde podemos llegar legítimamente desde una app de usuario (sin firma de plataforma `system|signature` de Samsung) y cómo aprovechar **cada hook público de One UI**:

1. **Multi-Window, Pop-Up View y Samsung DeX (`AndroidManifest.xml`):**
   - `android:resizeableActivity="true"` + `<layout android:defaultWidth="1100dp" android:defaultHeight="760dp" android:minWidth="360dp" android:minHeight="480dp" />`.
   - Metadatos Samsung:
     - `com.samsung.android.sdk.multiwindow.enable = true`
     - `com.samsung.android.sdk.multiwindow.penwindow.enable = true`
     - `com.samsung.android.keepalive.density = true` (evita recreación destructiva al conectar a monitor DeX).
2. **Integración con el Menú Air Command del S Pen y Launcher Shortcuts (`res/xml/shortcuts.xml`):**
   - Declarar shortcuts estáticos/dinámicos (`"Escribir hoy"`, `"Abrir diario principal"`). En tablets Galaxy, **Air Command permite fijar accesos directos de apps**; tener shortcuts bien declarados con ícono One UI hace que S Journal se integre directo en la rueda/menú del S Pen.
   - Declarar `<meta-data android:name="com.samsung.android.spen.remote.ACTIONS" android:resource="@xml/spen_remote_actions" />` para registrar compatibilidad con Air Actions en modelos S Pen Bluetooth y señalizar soporte nativo de S Pen al framework One UI.
3. **Enlace Directo al Panel S Pen de One UI (Solución al botón lateral de Air Command):**
   - *Realidad técnica del SO:* En One UI, el servicio del sistema `com.samsung.android.service.aircommand` intercepta el clic del botón del S Pen *en el aire* antes de que llegue a cualquier `View` de terceros si el ajuste global *"Abrir Comando aéreo con botón del lápiz"* está activo (en cambio, **mantener apretado el botón y apoyar la punta para borrar** nunca dispara Air Command).
   - *Integración en S Journal:* En `SettingsPopoverSheet -> Writing & S Pen`, incluir la fila **"S Pen & Air Command settings"** que lanza `Intent("com.samsung.settings.SPEN_SETTINGS")` (con fallback seguro a `Settings.ACTION_SETTINGS`) explicando cómo desactivar el disparo aéreo o automatizarlo con **Modos y Rutinas de Samsung** solo cuando S Journal está abierta.
4. **Quick Settings Tile en el Panel Rápido de One UI 9 (`TodayJournalTileService`):**
   - Un `android.service.quicksettings.TileService` con ícono `ic_oui_pen` llamado **"Nota de hoy (S Journal)"** que el usuario puede agregar al centro de control de One UI 9 para abrir directamente el día actual desde cualquier pantalla.
5. **Predictive Back Nativo de Android 14/15/16 (`enableOnBackInvokedCallback="true"`):**
   - Conectar `PredictiveBackHandler` tanto al `SettingsPopoverSheet` como al cajón lateral superpuesto en Portrait para que el gesto de volver desde el borde escale suavemente la tarjeta siguiendo el dedo, idéntico a las apps de sistema en One UI 9.

---

## 6. Architecture Decision Records (ADRs)

### ADR-01: Sistema de Diseño Propio One UI 9 en Compose + Pack Propio `ic_oui_*` + `Haze` vs. SESL XML / `oneui-icons`
- **Contexto:** `OneUIProject/oneui-design` (SESL) está basado en Views XML heredadas, `oneui-icons` quedó desactualizado en One UI 5/6 (~4 años atrás), y Material 3 puro en Compose se siente ajeno a Samsung.
- **Opciones consideradas:** (A) Reescribir toda la app en XML con SESL; (B) Usar `oneui-icons` antiguo o Material Icons; (C) Construir componentes atómicos One UI 9 en Compose + nuestro propio set limpio de ~18 `VectorDrawable` XML (`agents/ICON_SPEC.md`) inspirado en los glifos reales de One UI 9 de la `SM-X520` + `dev.chrisbanes.haze` para blur real.
- **Decisión:** **Opción C**.
- **Consecuencias:** Fidelidad visual 100% One UI 9 actual (engrane de 6 lóbulos suaves, borrador cápsula bicolor, libro de Modo Lectura, pluma/resaltador bitono), cero problemas de copyright para un repositorio Open Source y cero dependencias obsoletas.

### ADR-02: Rescatar Motor Kotlin Ribbon Propio vs. Portar Saber (GPL v3)
- **Contexto:** El usuario evaluó usar el motor de Saber (Flutter/Dart, licencia GPL v3) frente a conservar el motor Kotlin ya optimizado en S Journal.
- **Opciones consideradas:** (A) Portar/enlazar código de Saber; (B) Conservar y pulir nuestro motor `core/ink/` en Kotlin puro.
- **Decisión:** **Opción B**.
- **Consecuencias:** Cero contaminación copyleft GPL v3 para la futura rama de sincronización cloud/cifrado, cero overhead de Flutter Engine, latencia mínima con `MotionPredictor` nativo y control total sobre archivos `.sjink`.

### ADR-03: Esquema Room Multi-Journal con Soft-Delete (`Trash`) + `DataStore`
- **Contexto:** El nuevo prototipo introduce múltiples diarios (`Default journal`, `Job`, `Manage journals`), `Trash` y ventana de `Settings`.
- **Decisión:** Modelar `journals` (1:N) `journal_entries` en Room con borrado lógico (`isDeleted`, `deletedAtEpochMillis`), archivos vectoriales en `filesDir/strokes/<journalId>/<entryId>.sjink`, y preferencias de usuario en `Preferences DataStore`.
- **Consecuencias:** Cambiar entre diarios o restaurar entradas desde la Papelera es instantáneo (`O(1)` update en SQLite sin mover archivos en disco), y la purga de >30 días se ejecuta al iniciar la app vía `PurgeExpiredTrashUseCase`.
