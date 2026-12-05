# AGENT.md — S Journal v2: Manual Operativo para Agentes

> **Lectura obligatoria antes de tocar cualquier archivo del repositorio.**  
> Esta versión reemplaza por completo la documentación v1. El proyecto se reinicia desde cero a nivel de UI, navegación, estado y persistencia para replicar con fidelidad nativa **Samsung One UI 9** en **Samsung Galaxy Tab S10 FE (`SM-X520`)**, rescatando **únicamente** el motor de escritura del S Pen.

---

## 1. Mapa de Documentación (`agents/`)

Toda la documentación de arquitectura, diseño, producto y ejecución vive en `/agents/`:

| Archivo | Propósito |
| :--- | :--- |
| [`agents/AGENT.md`](./AGENT.md) | Reglas innegociables, prohibiciones de Material 3, flujo de trabajo y gates de validación. |
| [`agents/ONEUI9_DESIGN_SYSTEM.md`](./ONEUI9_DESIGN_SYSTEM.md) | Tokens exactos medidos píxel a píxel de capturas reales de la Tab S10 FE (`New Prototype/`), componentes One UI 9 y wireframes de cada pantalla. |
| [`agents/ICON_SPEC.md`](./ICON_SPEC.md) | Pack propio de ~18 íconos vectoriales One UI 9 (`res/drawable/ic_oui_*.xml`) calcado en proporciones y estilo de `assets/oneui9_icons_reference.png` (sin depender de `oneui-icons` antiguo). |
| [`agents/ARCHITECTURE.md`](./ARCHITECTURE.md) | Clean Architecture + MVVM, esquema Room v2 (Multi-Journal + Papelera), DataStore, motor S Pen rescatado, ADRs e integraciones de sistema One UI. |
| [`agents/SPEC.md`](./SPEC.md) | PRD v2.0: alcance MVP, Non-Goals explícitos y criterios de aceptación `Given / When / Then`. |
| [`agents/IMPLEMENTATION_PLAN.md`](./IMPLEMENTATION_PLAN.md) | Órdenes secuenciales y atómicas por fase para los agentes ejecutores. |

Las capturas de referencia visual tomadas directamente de la **Galaxy Tab S10 FE** del usuario y el boceto maestro viven en [`/New Prototype/`](../New%20Prototype/). **Ante cualquier duda visual, las capturas de `/New Prototype/` son la fuente de verdad absoluta.**

---

## 2. Identidad Técnica del Proyecto (v2.0)

- **Nombre:** S Journal
- **Dispositivo Objetivo Principal:** **Samsung Galaxy Tab S10 FE (`SM-X520`)**
  - Pantalla: `10.9"`, `2304 × 1440 px` (WUXGA+, relación `16:10`), `90 Hz`
  - S Pen: Wacom EMR pasivo incluido en caja (`4096` niveles de presión, `AXIS_TILT`, hover sin batería)
- **Compatibilidad Secundaria:** Serie Galaxy Tab S8 / S9 / S10 / S11, Tab S6 Lite (2024), plegables Galaxy Z Fold y teléfonos Galaxy (modo compacto).
- **OS Mínimo / Target:** `minSdk = 34` (Android 14) · `targetSdk = 36` · `compileSdk = 36`.
- **Lenguaje & Stack:** 100% Kotlin · Jetpack Compose (custom One UI 9 Design System) · Hilt · Room + Preferences DataStore · Navigation 3 · Haze (`dev.chrisbanes.haze` para blur real) · Pack propio de vectores One UI 9 (`res/drawable/ic_oui_*.xml`, ver [`ICON_SPEC.md`](./ICON_SPEC.md)).
- **Ramas:**
  - `main`: Aplicación local 100% offline, **cero permisos de red** (`INTERNET` prohibido).
  - `feature/encryption-sync`: Fase futura de cifrado SQLCipher AES-256 + Keystore + Google Drive / Samsung Cloud flow.

---

## 3. Regla de Reinicio: Qué se Rescata y Qué se Descarta

En la **Fase 0** de [`IMPLEMENTATION_PLAN.md`](./IMPLEMENTATION_PLAN.md), el código legado de la iteración v1 se limpia bajo esta regla estricta:

### 3.1 ÚNICO código que se rescata (Motor S Pen)
Se conservan y migran al paquete `core/ink/` los siguientes 7 archivos probados en hardware real:
1. `StrokePoint.kt` (`x`, `y`, `pressure`, `timestamp`, `tilt`)
2. `Stroke.kt` (modelo inmutable con bounding-box precalculado)
3. `SpenTool.kt` (`PEN`, `PENCIL`, `HIGHLIGHTER`, `ERASER`)
4. `StrokeProcessor.kt` (extracción de `historicalPoints`, filtro sub-píxel y suavizado EMA de presión)
5. `StrokeBuffer.kt` (pila Undo/Redo + borrador continuo anti-tunneling `eraseStrokesAlongSegment`)
6. `StrokeRenderer.kt` (tinta caligráfica Ribbon de un solo `Path`, caché LRU y tinta neutra adaptativa)
7. `SpenCanvasView.kt` (`MotionPredictor`, `requestUnbufferedDispatch`, palm rejection estricto, hover reticle + mejoras de Fase 4 como `PointerIcon.TYPE_NULL` y 90Hz)

### 3.2 Código que se descarta por completo
Todo el resto del código v1 (`ui/calendar/`, `ui/components/`, `ui/entry/`, `ui/main/`, `theme/`, `data/`, `Navigation.kt`) **se elimina y se reescribe desde cero** siguiendo [`ONEUI9_DESIGN_SYSTEM.md`](./ONEUI9_DESIGN_SYSTEM.md) y [`ARCHITECTURE.md`](./ARCHITECTURE.md).

---

## 4. Prohibiciones Estrictas de UI (Por qué falló v1 y cómo evitarlo)

El mayor error de v1 fue construir con controles estándar de Material 3 y apenas cambiarles el color. En v2 rigen las siguientes **prohibiciones bloqueantes** (auditadas por `ProjectGuardrailsTest`):

1. **PROHIBIDO `androidx.compose.material.icons.*` y librerías de íconos desactualizadas en código de producción.**
   - Nunca importar `Icons.Default.*`, `Icons.Filled.*`, `Icons.Outlined.*` ni `io.github.oneuiproject:icons` (congelado en One UI 5/6).
   - **Obligatorio:** Usar exclusivamente nuestro pack limpio de vectores One UI 9 en `res/drawable/ic_oui_*.xml` especificado en [`ICON_SPEC.md`](./ICON_SPEC.md) y validado contra [`assets/oneui9_icons_reference.png`](./assets/oneui9_icons_reference.png) (p. ej., engrane de **6 lóbulos suaves**, borrador bicolor en cápsula, pluma/resaltador bitono, libro de Modo Lectura).
2. **PROHIBIDO usar componentes Material 3 con estética Google sin reemplazar:**
   - ❌ Prohibido `androidx.compose.material3.Switch` (tiene borde grueso y proporciones Pixel). **Usar `OneUiSwitch`** (`36.dp × 20.dp`, pista cápsula `#377AFF` sin borde, pulgar circular blanco puro).
   - ❌ Prohibido `TopAppBar`, `LargeTopAppBar`, `MediumTopAppBar` de Material 3. **Usar `OneUiCollapsingHeader`** (Viewing Area expansible al deslizar hacia abajo estilo `SeslCollapsingToolbarLayout`).
   - ❌ Prohibido `NavigationRail` y `ModalNavigationDrawer` de Material 3. **Usar `OneUiAdaptiveSidebar`** (cápsula flotante con margen exterior de `10.dp`, radio `26.dp`, que muta entre `68.dp` Slim Rail y `296.dp` Drawer con divisores punteados `· · · ·`).
   - ❌ Prohibido `AlertDialog` centrado estilo Material. **Usar `OneUiBottomDialog`** (anclado abajo con margen, radio `26.dp`) o **`OneUiFloatingPopover`** (como la ventana flotante de Ajustes en tablet).
   - ❌ Prohibido `Slider` gordo de Material 3 M3 Expressive. **Usar `OneUiSlider`** (pista fina de `4.dp` y thumb limpio de `20.dp`).
3. **PROHIBIDO `tonalElevation > 0.dp` y `surfaceTint` de Material 3.**
   - Samsung One UI 9 **jamás** tiñe las superficies grises con el color primario. Toda elevación usa colores exactos de [`ONEUI9_DESIGN_SYSTEM.md`](./ONEUI9_DESIGN_SYSTEM.md) + desenfoque gaussiano real de fondo (`Haze` / `RenderEffect`).
4. **PROHIBIDO hardcodear `Color(0x...)` o strings literales en `feature/` o `ui/`.**
   - Todos los colores provienen exclusivamente de `OneUiTheme.colors.*`.
   - Todos los textos visibles usan `stringResource(R.string.*)` con paridad exacta 1:1 entre `values/strings.xml` (EN) y `values-es/strings.xml` (ES).
5. **PROHIBIDO `FontFamily.Default` / Roboto puro sin resolver las fuentes nativas del sistema Samsung.**
   - Verificado en el firmware real de la Tab S10 FE (`/system/etc/fonts.xml` y `/system/fonts/`): usar `DeviceFontFamilyName("sec")` (resuelve a `OneUISans-VF.ttf` respetando FlipFont del usuario) para texto general y `SECNumFixed-VF.ttf` / `tnum` para números alineados en calendario y contadores, con fallback limpio a `FontFamily.SansSerif`.

---

## 5. Reglas Innegociables de Ingeniería y Arquitectura

1. **100% Kotlin y Gradle Kotlin DSL (`.gradle.kts`).** Cero archivos `.java` en producción.
2. **Clean Architecture Pragmática + MVVM:**
   - Dirección estricta de dependencias: `feature/* -> domain <- data`.
   - `domain/` es Kotlin puro (cero imports de `android.*` o `androidx.compose.*`, salvo anotaciones si aplica; preferir modelos puros).
   - Ningún Composable accede a DAOs, repositorios ni `StrokeStorage`; todo pasa por `@HiltViewModel` exponiendo un único `StateFlow<UiState>` inmutable (`@Immutable`) consumido con `collectAsStateWithLifecycle()`.
3. **Hilt para toda inyección de dependencias:** `Clock`, `CoroutineDispatcher` (`@IoDispatcher`, `@DefaultDispatcher`, `@MainDispatcher`), Room DAOs, DataStore y repositorios se inyectan siempre por constructor.
4. **Privacidad Offline en `main`:**
   - `AndroidManifest.xml` **jamás** debe declarar `android.permission.INTERNET` ni `ACCESS_NETWORK_STATE` en `main`.
   - `android:allowBackup="false"` obligatorio.
5. **Reglas estrictas de Lint y Rendimiento en `minSdk = 34`:**
   - **Cero `ObsoleteSdkInt`:** Como `minSdk = 34`, está prohibido escribir `Build.VERSION.SDK_INT >= ...` para APIs `<= 34`.
   - **Cero `DrawAllocation`:** Prohibido instanciar objetos (`Paint()`, `Path()`, `Rect()`, colecciones o lambdas con captura) dentro de `View.onDraw()` o bloques `Canvas { }` de alta frecuencia.
   - **`ModifierParameter`:** Todo `@Composable` público o interno que acepte `modifier: Modifier = Modifier` debe declararlo como **primer parámetro opcional** y aplicarlo a su nodo raíz.

---

## 6. Flujo de Ejecución para Agentes y Gate de Verificación

Al ejecutar cualquier tarea de [`IMPLEMENTATION_PLAN.md`](./IMPLEMENTATION_PLAN.md):

1. Leer la tarea asignada en `agents/IMPLEMENTATION_PLAN.md`, los tokens correspondientes en `agents/ONEUI9_DESIGN_SYSTEM.md` y el contrato de capa en `agents/ARCHITECTURE.md`.
2. Si la tarea involucra UI, abrir con `read_file` la captura de referencia indicada en `/New Prototype/` antes de escribir el Composable para verificar proporciones, márgenes y jerarquía visual.
3. Escribir o actualizar los tests unitarios de la tarea (ViewModels, UseCases, DAOs/Fakes, Serialización y `ProjectGuardrailsTest`).
4. **Ejecutar obligatoriamente el gate unificado antes de dar una tarea por terminada:**
   ```bash
   ANDROID_HOME=/home/nicolas/Android/Sdk ./gradlew verifyAgentChanges --console=plain
   ```
   El resultado **DEBE** ser `BUILD SUCCESSFUL` con:
   - `compileDebugKotlin`, `compileDebugUnitTestKotlin`, `compileDebugAndroidTestKotlin`: **0 errores**.
   - `testDebugUnitTest` (incluyendo `ProjectGuardrailsTest`): **100% pasando**.
   - `lintDebug`: **0 errores** (`DrawAllocation`, `MissingTranslation`, `ExtraTranslation`, `HardcodedText`, `ModifierParameter`, `ObsoleteSdkInt`, `NewApi`).
   - `assembleDebug`: APK generado en `app/build/outputs/apk/debug/app-debug.apk`.
5. Marcar la tarea `[x]` en `agents/IMPLEMENTATION_PLAN.md` al finalizar con evidencia real de terminal.
6. **Nota operativa ADB en Linux para Galaxy Tab S10 FE (`SM-X520`):** El backend `libusb` por defecto de `adb` en Linux puede colgar transferencias USB con controladores Samsung Exynos. Iniciar siempre el servidor ADB con `ADB_LIBUSB=0`:
   ```bash
   adb kill-server && ADB_LIBUSB=0 adb start-server
   ADB_LIBUSB=0 adb install -r -d app/build/outputs/apk/debug/app-debug.apk
   ```

---

## 7. Convención de Commits

Usar **Conventional Commits** atómicos por tarea o subfase:
- `chore(reset): salvage S Pen ink engine and clean legacy v1 UI`
- `feat(design): implement One UI 9 color tokens, One UI Sans font, and Haze glass`
- `feat(data): implement Room v2 multi-journal schema, soft-delete trash, and DataStore`
- `feat(workspace): build collapsible One UI sidebar, slim day rail, and pull-down header`
- `feat(settings): implement floating One UI settings popover and S Pen system links`
- `test(guardrails): enforce ban on Material icons, Material Switch, and hardcoded hex colors`
