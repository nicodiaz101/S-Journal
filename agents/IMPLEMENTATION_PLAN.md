# IMPLEMENTATION_PLAN.md — Órdenes Secuenciales de Ejecución para Agentes (v2.0)

> **Instrucción para el Agente Ejecutor:**  
> Ejecutar las fases y tareas en estricto orden secuencial. Cada tarea está dimensionada para tocar pocos archivos y ser verificable de forma independiente.  
> **Antes de marcar cualquier tarea como `[x]`**, ejecutar `ANDROID_HOME=/home/nicolas/Android/Sdk ./gradlew verifyAgentChanges --console=plain` y confirmar `BUILD SUCCESSFUL`.

---

## Alcance y Restricciones Globales
- **Stack:** Kotlin 2.2 · Compose BOM 2026.03 · Hilt · Room · DataStore Preferences · Navigation 3 · `dev.chrisbanes.haze:2.1.0` · Pack propio de vectores One UI 9 (`res/drawable/ic_oui_*.xml` según `agents/ICON_SPEC.md`).
- **Fuera de Alcance:** Cifrado SQLCipher, login OAuth2, Google Drive sync, editor de texto enriquecido con teclado, permisos de red.

---

## FASE 0 — Rescate del Motor S Pen y Limpieza Total de v1

### [ ] Tarea 0.1: Aislar el motor S Pen en `core/ink/` y eliminar todo el código legado v1
- **Archivos a rescatar (mover y actualizar `package` a `com.example.s_journal.core.ink.*`):**
  - `ui/canvas/model/StrokePoint.kt` → `core/ink/model/StrokePoint.kt`
  - `ui/canvas/model/Stroke.kt` → `core/ink/model/Stroke.kt`
  - `ui/canvas/model/SpenTool.kt` → `core/ink/model/SpenTool.kt`
  - `ui/canvas/engine/StrokeProcessor.kt` → `core/ink/engine/StrokeProcessor.kt`
  - `ui/canvas/engine/StrokeBuffer.kt` → `core/ink/engine/StrokeBuffer.kt`
  - `ui/canvas/engine/StrokeRenderer.kt` → `core/ink/engine/StrokeRenderer.kt`
  - `ui/canvas/engine/StrokeSerializer.kt` → `core/ink/engine/StrokeSerializer.kt`
  - `ui/canvas/view/SpenCanvasView.kt` → `core/ink/view/SpenCanvasView.kt`
- **Archivos a eliminar por completo:**
  - Todo `ui/calendar/`, `ui/components/`, `ui/entry/`, `ui/main/`, `ui/canvas/`, `theme/`, `data/`, `domain/`, `Navigation.kt`, `NavigationKeys.kt`, `app/schemas/.../1.json`, y tests unitarios de ViewModels/DAOs v1 (conservando únicamente `StrokeBufferTest`, `StrokeProcessorTest`, `StrokeSerializerTest` actualizados al nuevo paquete, y `ProjectGuardrailsTest`).
- **Scaffold mínimo temporal:** Dejar `MainActivity.kt` y `SJournalApplication.kt` compilando con una pantalla vacía temporal para pasar el gate antes de construir v2.
- **Criterio de Aceptación:**
  - Cero archivos restantes en `ui/`, `theme/` o `data/` de v1.
  - `./gradlew verifyAgentChanges` pasa en verde con los tests del motor `core/ink/`.

---

## FASE 1 — Dependencias, Sistema de Diseño One UI 9, Tipografía `sec`, `Haze` e Íconos

### [ ] Tarea 1.1: Configurar Version Catalog (`libs.versions.toml`) y `app/build.gradle.kts`
- **Archivos Objetivo:** `gradle/libs.versions.toml`, `app/build.gradle.kts`
- **Detalles de Implementación:**
  - Añadir `androidx.datastore:datastore-preferences:1.1.7` (o última estable en caché/Maven) y `dev.chrisbanes.haze:haze:2.1.0` (verificar artefactos exactos de Haze 2.x). **No** agregar `io.github.oneuiproject:icons` (antiguo One UI 5/6).
  - Eliminar `com.google.code.gson:gson` y eliminar `androidx.compose.material:material-icons-extended` para impedir a nivel de compilación el uso de `Icons.Default.*`.
- **Criterio de Aceptación:**
  - Sincronización y compilación limpia sin `gson` ni `material-icons-extended`.

### [ ] Tarea 1.2: Implementar Tokens One UI 9 (`OneUiColors`, `OneUiTypography`, `SquircleShape`, `OneUiTheme`)
- **Archivos Objetivo:**
  - `app/src/main/java/com/example/s_journal/core/designsystem/theme/OneUiColors.kt`
  - `app/src/main/java/com/example/s_journal/core/designsystem/theme/OneUiTypography.kt`
  - `app/src/main/java/com/example/s_journal/core/designsystem/theme/SquircleShape.kt`
  - `app/src/main/java/com/example/s_journal/core/designsystem/theme/AnimationTokens.kt`
  - `app/src/main/java/com/example/s_journal/core/designsystem/theme/OneUiTheme.kt`
- **Detalles de Implementación:**
  - Copiar exactamente la tabla cromática de `agents/ONEUI9_DESIGN_SYSTEM.md § 2` (`#010101`, `#3A3A3C`, `#4E4E50`, `#FCFCFE`, `#616163`, `#212123`, `#171719`, `#3D3D3D`, `#377AFF`, `#5F8FF5`, `#E65A5A`, más modo claro).
  - Definir `OneUiFontFamily` usando `Font(DeviceFontFamilyName("sec"), ...)` para todos los pesos.
  - Exponer `OneUiTheme.colors`, `OneUiTheme.typography` y `surfaceTint = Color.Transparent`.
- **Criterio de Aceptación:**
  - Tests unitarios de `SquircleShape` y compilación en verde.

### [ ] Tarea 1.3: Crear el Pack Propio de 18 Vectores One UI 9 (`res/drawable/ic_oui_*.xml`) y Wrapper `OneUiIcon`
- **Archivos Objetivo:**
  - `app/src/main/res/drawable/ic_oui_drawer.xml`, `ic_oui_settings.xml`, `ic_oui_journal_outline.xml`, `ic_oui_journal_filled.xml`, `ic_oui_trash.xml`, `ic_oui_chevron_left.xml`, `ic_oui_chevron_right.xml`, `ic_oui_more_vert.xml`, `ic_oui_add.xml`, `ic_oui_check.xml`, `ic_oui_reading_mode.xml`, `ic_oui_edit_mode.xml`, `ic_oui_fullscreen.xml`, `ic_oui_fullscreen_exit.xml`, `ic_oui_pen.xml`, `ic_oui_pencil.xml`, `ic_oui_highlighter.xml`, `ic_oui_eraser.xml`, `ic_oui_undo.xml`, `ic_oui_redo.xml`, `ic_oui_page_template.xml`
  - `core/designsystem/icon/OneUiIcons.kt`
- **Detalles de Implementación:**
  - Abrir con `read_file` la lámina `agents/assets/oneui9_icons_reference.png` y seguir punto por punto `agents/ICON_SPEC.md` (`viewport 24×24`, `strokeWidth="1.65"`, `strokeLineCap="round"`, engrane de **6 lóbulos redondeados**, borrador cápsula bicolor, libro de Modo Lectura, pluma/resaltador bitono).
- **Criterio de Aceptación:**
  - Los XML compilan sin errores en `mergeDebugResources` y `ProjectGuardrailsTest` verifica su existencia.

### [ ] Tarea 1.4: Construir Componentes Atómicos Nativos One UI 9
- **Archivos Objetivo:**
  - `core/designsystem/component/OneUiGlassSurface.kt` (backdrop blur `Haze` + borde `0.75.dp`)
  - `core/designsystem/component/OneUiSwitch.kt` (`36.dp × 20.dp`, pista `#377AFF` sin borde, thumb blanco)
  - `core/designsystem/component/OneUiDottedDivider.kt` (separador punteado `· · · ·` idéntico a `173857` y `174013`)
  - `core/designsystem/component/OneUiCollapsingHeader.kt` (`NestedScrollConnection` con expansión al deslizar abajo, título centrado `32.sp` ↔ contraído `21.sp` y snap automático)
  - `core/designsystem/component/OneUiSlider.kt` y `OneUiSettingsGroupCard.kt` (`#171719`, `22.dp` squircle, divisores internos)
- **Criterio de Aceptación:**
  - Todos los componentes cumplen `ModifierParameter` (primer parámetro opcional `modifier: Modifier = Modifier`) y `48.dp` de zona táctil mínima.

---

## FASE 2 — Dominio, Room v2 (Multi-Journal + Papelera) y Preferencias DataStore

### [ ] Tarea 2.1: Modelos y Contratos Puros en `domain/`
- **Archivos Objetivo:**
  - `domain/model/Journal.kt`, `JournalEntrySummary.kt`, `PageTemplate.kt`, `UserPreferences.kt`, `AppThemeMode.kt`, `FirstDayOfWeekPref.kt`
  - `domain/repository/JournalRepository.kt`, `EntryRepository.kt`, `PreferencesRepository.kt`, `StrokeFileRepository.kt`
  - `domain/usecase/EnsureDefaultJournalUseCase.kt`, `PurgeExpiredTrashUseCase.kt`
- **Criterio de Aceptación:**
  - Cero imports de `androidx.room.*` o `androidx.compose.*` dentro de `domain/` (salvo `@Immutable` si se desea estabilidad, o wrappers en UI).

### [ ] Tarea 2.2: Implementar Room v2 (`SJournalDatabase`), `DataStore` y `StrokeFileRepositoryImpl`
- **Archivos Objetivo:**
  - `data/local/entity/JournalEntity.kt`, `JournalEntryEntity.kt`
  - `data/local/dao/JournalDao.kt`, `JournalEntryDao.kt`
  - `data/local/database/SJournalDatabase.kt` (`exportSchema = true`)
  - `data/local/datastore/PreferencesRepositoryImpl.kt`
  - `data/local/inkstorage/StrokeFileRepositoryImpl.kt` (`filesDir/strokes/<journalId>/<entryId>.sjink`)
  - `data/repository/JournalRepositoryImpl.kt`, `EntryRepositoryImpl.kt`
  - `di/AppModule.kt`, `DatabaseModule.kt`, `DataStoreModule.kt`, `RepositoryModule.kt`
- **Detalles de Implementación:**
  - Sembrar `"Default journal"` automáticamente mediante `EnsureDefaultJournalUseCase` si la tabla `journals` está vacía.
  - Implementar soft-delete (`moveToTrash`, `restoreFromTrash`, `permanentlyDelete`, `emptyTrash` borrando también el `.sjink` en disco).
- **Criterio de Aceptación:**
  - Tests unitarios completos de repositorios, DataStore y `StrokeFileRepositoryImpl` pasando al 100%; esquema Room exportado en `app/schemas/`.

---

## FASE 3 — Shell Principal One UI 9: Sidebar Flotante, Slim Rail, Pull-Down Header y Calendario

### [ ] Tarea 3.1: Implementar `EmbeddedMonthCalendar` y `QuickDayStrip` (Estilo Samsung Calendar `174042`)
- **Archivos Objetivo:**
  - `feature/workspace/components/EmbeddedMonthCalendar.kt`
  - `feature/workspace/components/QuickDayStrip.kt`
- **Detalles de Implementación:**
  - Inspeccionar `New Prototype/Screenshot_20261205_174042_Calendar.jpg` y `S Journal_261205_173749.jpg` antes de codificar.
  - Domingos en `calendarSundayRed` (`#E65A5A`); día `Today` con pastilla `calendarTodayBadgeBg` (`#FFFFFF` en oscuro con número `#010101` bold); día seleccionado (no hoy) con borde `1.25.dp` `calendarSelectedBorder`; punto inferior `•` en días con entrada activa del diario seleccionado.
  - `QuickDayStrip` para el `Slim Rail`: columna vertical de 5 días centrada en `selectedDate` con pastilla `#FCFCFE` para el día activo.

### [ ] Tarea 3.2: Implementar `OneUiAdaptiveSidebar` (Landscape Push + Portrait Frosted Overlay)
- **Archivos Objetivo:**
  - `feature/workspace/components/OneUiAdaptiveSidebar.kt`
- **Detalles de Implementación:**
  - Inspeccionar `173857`, `173902`, `173914` y `S Journal_261205_173749.jpg`.
  - Margen exterior `10.dp`, radio `26.dp` en las 4 esquinas, fondo `sidebarGlass` (`#3A3A3C` + `Haze` blur).
  - Arriba: `≡` a la izquierda y `⚙` a la derecha.
  - Cabecera pull-down con estado del día (`"No posts today"` / fecha) que al arrastrar hacia abajo crece y desplaza el calendario y la lista de diarios.
  - `OneUiDottedDivider` separando Calendario → `Trash` (con contador) → `OneUiDottedDivider` → Lista de Diarios (ícono cuaderno coloreado + nombre + contador) → botón inferior centrado `Manage journals` (`#616163` pill).
  - En Portrait (`< 840.dp`), mostrar `Slim Rail` (`68.dp`) fijo a la izquierda y abrir el cajón `296.dp` en overlay con scrim + `PredictiveBackHandler` al pulsar `≡`.

---

## FASE 4 — Integración del Lienzo S Pen a 90 Hz, Hover Fix y Píldora de Cristal

### [ ] Tarea 4.1: Pulir `SpenCanvasView` (`PointerIcon.TYPE_NULL`, `90 Hz`, `isReadOnly`, `PageTemplate`)
- **Archivos Objetivo:**
  - `core/ink/view/SpenCanvasView.kt`, `core/ink/view/SpenCanvasComposable.kt`, `core/ink/model/PageTemplate.kt`
- **Detalles de Implementación:**
  - Implementar `onResolvePointerIcon` devolviendo `PointerIcon.TYPE_NULL` cuando `!isReadOnly` para suprimir el círculo de hover duplicado del sistema One UI.
  - Dibujar la plantilla de fondo (`RULED`, `GRID`, `DOTTED`, `BLANK`) directamente o como capa limpia alineada al papel `#030303` / `#FCFCFD`.
  - Configurar solicitud de alto refresco (`90 Hz` / máximo modo del display) en `MainActivity` / ventana.

### [ ] Tarea 4.2: Implementar `FloatingSpenPill`, `PenStudioPopover` y `TopRightCanvasCapsule`
- **Archivos Objetivo:**
  - `feature/workspace/components/FloatingSpenPill.kt`
  - `feature/workspace/components/PenStudioPopover.kt`
  - `feature/workspace/components/TopRightCanvasCapsule.kt`
  - `feature/workspace/WorkspaceViewModel.kt`, `feature/workspace/JournalWorkspaceScreen.kt`
- **Detalles de Implementación:**
  - Inspeccionar `173931_Gallery.jpg` y `173844_Samsung Notes.jpg`.
  - `TopRightCanvasCapsule`: cápsula esmerilada `#1E1E20` con dos acciones: `Modo Lectura / Escritura` y `Pantalla Completa [⛶]`.
  - `FloatingSpenPill`: cápsula esmerilada `#212123` + `Haze` blur con círculo `#515151` en herramienta activa, 3 círculos de colores rápidos + barra de grosor `━` (exacto a `173844`), Undo y Redo. Se oculta cuando `isReadOnly == true` y atenúa opacidad mientras el S Pen está apoyado escribiendo.
  - `WorkspaceViewModel`: orquesta `(activeJournalId, selectedDate)` con `Mutex` secuencial de guardado/carga y `externalLoadVersion` `O(1)`.

---

## FASE 5 — Ventana Flotante de Ajustes, Vista Papelera y Gestión de Diarios

### [ ] Tarea 5.1: Implementar `SettingsPopoverSheet` y `SettingsViewModel`
- **Archivos Objetivo:**
  - `feature/settings/SettingsPopoverSheet.kt`, `feature/settings/SettingsViewModel.kt`
- **Detalles de Implementación:**
  - Inspeccionar `New Prototype/Screenshot_20261205_175617_Samsung Notes.jpg` y replicar su geometría, tipografía y colores al milímetro (`392.dp` ancho en tablet, anclado arriba a la izquierda sobre el sidebar, fondo `#010101`, borde `1.dp` `#3D3D3D`, tarjetas `#171719`, textos de valor en `#5F8FF5`, `OneUiSwitch` en `#377AFF`).
  - Conectar enlace directo a Ajustes del S Pen de Samsung (`SpenSystemIntents.openSamsungSpenSettings(context)`).

### [ ] Tarea 5.2: Implementar `TrashContentView` y `ManageJournalsDialog`
- **Archivos Objetivo:**
  - `feature/trash/TrashContentView.kt`, `feature/trash/TrashViewModel.kt`
  - `feature/journals/ManageJournalsDialog.kt`, `feature/journals/ManageJournalsViewModel.kt`
- **Detalles de Implementación:**
  - Inspeccionar `174204_Samsung Notes.jpg` para `TrashContentView`: cabecera `OneUiCollapsingHeader(title = stringResource(R.string.trash_title), subtitle = ...)` + grilla de miniaturas vectoriales de las notas en papelera con opciones `Restore` y `Delete permanently` + acción `Empty trash`.
  - `ManageJournalsDialog`: crear, renombrar, cambiar color y eliminar diarios (impidiendo borrar el último diario existente).

---

## FASE 6 — Integraciones de Sistema One UI 9, Localización EN/ES y Guardrails Finales

### [ ] Tarea 6.1: Integrar Quick Settings Tile, Shortcuts S Pen y Flags Multi-Window/DeX
- **Archivos Objetivo:**
  - `system/tile/TodayJournalTileService.kt`
  - `system/spen/SpenSystemIntents.kt`
  - `app/src/main/res/xml/shortcuts.xml`, `app/src/main/res/xml/spen_remote_actions.xml`
  - `app/src/main/AndroidManifest.xml`
- **Detalles de Implementación:**
  - Registrar `TodayJournalTileService` (`BIND_QUICK_SETTINGS_TILE`), `shortcuts.xml`, `enableOnBackInvokedCallback="true"`, y metadatos Samsung Multi-Window / PenWindow / DeX keepalive sin agregar ningún permiso de red.

### [ ] Tarea 6.2: Blindar `ProjectGuardrailsTest`, Traducciones EN/ES y QA Final
- **Archivos Objetivo:**
  - `app/src/main/res/values/strings.xml`, `app/src/main/res/values-es/strings.xml`
  - `app/src/test/java/com/example/s_journal/architecture/ProjectGuardrailsTest.kt`
- **Detalles de Implementación:**
  - Verificar en `ProjectGuardrailsTest`:
    1. Cero permisos `INTERNET` / `ACCESS_NETWORK_STATE` y `allowBackup="false"`.
    2. Paridad exacta 1:1 de claves y especificadores entre inglés y español.
    3. Cero archivos `.java`.
    4. **Prohibición automática de Material 3 intrusivo:** fallar si algún archivo en `src/main/java` importa `androidx.compose.material.icons`, `androidx.compose.material3.Switch`, `TopAppBar`, `NavigationRail`, `ModalNavigationDrawer`, o usa `Color(0x...)` fuera de `core/designsystem/` y `core/ink/`.
    5. Esquema Room v2 exportado con índices compuestos.
- **Criterio de Aceptación Final:**
  - `ANDROID_HOME=/home/nicolas/Android/Sdk ./gradlew verifyAgentChanges --console=plain` → `BUILD SUCCESSFUL` con 0 errores y APK listo para instalar en la **Galaxy Tab S10 FE (`SM-X520`)**.
