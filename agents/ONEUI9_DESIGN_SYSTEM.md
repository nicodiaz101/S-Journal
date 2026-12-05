# ONEUI9_DESIGN_SYSTEM.md — Sistema de Diseño Nativo One UI 9 y Especificación de Pantallas

> Todos los valores cromáticos, radios, márgenes y proporciones de este documento fueron extraídos **píxel a píxel** de las 12 capturas reales de **Samsung Notes, Galería, Mis Archivos y Calendario** tomadas en la **Galaxy Tab S10 FE (`SM-X520`, `2304 × 1440 px`)** junto con el boceto maestro `S Journal_261205_173749.jpg` en `/New Prototype/`.

---

## 1. Anatomía Visual de One UI 9 en Galaxy Tab S10 FE

A diferencia de Material 3 (que usa barras superiores planas de lado a lado, cajones pegados al borde `x=0`, tintes violetas/azulados e interruptores gruesos con íconos), **One UI 9 en tablet** se define por 7 rasgos estructurales inconfundibles observados en las capturas:

1. **Fondo base OLED Puro (`#010101` en oscuro / `#F2F2F5` en claro):** El lienzo general y el área de contenido en modo oscuro descansan sobre negro casi absoluto `#010101` (`173857`, `174010`, `174042`, `175617`), fundiéndose con el bisel físico de la Tab S10 FE.
2. **Sidebar / Slim Rail como Cápsula Flotante con Margen Exterior:**
   - En `173857` (expandido) y `173902` (colapsado), la barra lateral **NO** toca los bordes izquierdo, superior ni inferior de la pantalla: flota con un margen exterior de **`10.dp`** (`18 px` medidos en `SM-X520`) y sus **4 esquinas redondeadas (`26.dp` squircle)**.
   - En **modo oscuro**, su superficie es gris carbón translúcido **`#3A3A3C`** con **desenfoque gaussiano de fondo (backdrop blur)** — visible en `173908` y `173914` donde las notas manuscritas se ven difuminadas detrás del cajón abierto.
3. **Separadores Horizontales Punteados (`· · · · · ·`):**
   - En Samsung Notes (`173857`, `173902`, `173914`), Mis Archivos (`174010`, `174013`) y Calendario (`174042`), las secciones del panel lateral **jamás** se dividen con una línea continua: usan una **hilera de puntos circulares de `1.5.dp` cada `5.dp`**.
4. **Área de Visualización Expansible al Deslizar Abajo (`Pull-Down Viewing Area`):**
   - Comparando `173908` (contraído) vs `174204` (expandido): al deslizar hacia abajo sobre el contenido o panel, el título crece (`20.sp` → `32.sp`), se centra horizontalmente junto con un subtítulo gris de conteo/estado debajo (`130 notes` / `No posts today`), ocupando el tercio superior y empujando los controles interactivos hacia la mitad inferior cómoda para la mano.
5. **Píldoras de Acción Esmeriladas (`Gallery Floating Glass Pill`):**
   - En `173931_Gallery.jpg` y `174042_Calendar.jpg`, las barras de herramientas inferiores y los botones superiores (`<` y `⟳ ⋮`) flotan sobre el contenido como cápsulas `50%` redondeadas en gris grafito oscuro **`#212123` / `#1E1E20` al ~82% con backdrop blur real** y un borde especular casi imperceptible (`1.dp` `#33FFFFFF` / `#2E2E32`).
6. **Configuraciones como Ventana Popover Flotante (`175617_Samsung Notes.jpg`):**
   - En tablet, tocar `⚙` **NO** navega a otra pantalla completa: despliega una **ventana flotante anclada arriba a la izquierda** (`392.dp` de ancho, fondo `#010101`, borde perimetral `1.dp` `#3D3D3D`, radio `28.dp`) con tarjetas agrupadas `#171719`, subtítulos de valor activo en azul `#5F8FF5` y switches cápsula `#377AFF`.
7. **Iconografía Propia One UI 9 (`ic_oui_*`) y Tipografía Variable `One UI Sans` + `SECNumFixed`:**
   - Pack propio de ~18 vectores XML en `res/drawable/ic_oui_*.xml` (ver [`ICON_SPEC.md`](./ICON_SPEC.md) y lámina aumentada [`assets/oneui9_icons_reference.png`](./assets/oneui9_icons_reference.png)): línea fina `1.65dp`, engrane de 6 lóbulos suaves, borrador cápsula bicolor y resaltador bitono, sin usar Material Icons ni librerías viejas de One UI 5.

---

## 2. Tokens Exactos de Color (`OneUiColors`)

> **Prohibición:** Ningún color fuera de esta tabla puede usarse como literal en vistas. `MaterialTheme.colorScheme.surfaceTint` debe fijarse en `Color.Transparent`.

| Token Semántico | Modo Oscuro (Medido en `SM-X520`) | Modo Claro (Equivalente One UI 9) | Uso Exacto |
| :--- | :--- | :--- | :--- |
| `windowBackground` | `#010101` | `#F4F4F6` | Fondo raíz detrás de paneles y grillas (`173857`, `174204`) |
| `canvasPaper` | `#030303` | `#FCFCFD` | Superficie de escritura del diario (`173844`) |
| `canvasSurround` | `#2F2F31` | `#E6E6EA` | Marco exterior cuando la página tiene zoom/encuadre (`173844`) |
| `sidebarGlass` | `#3A3A3C` (alpha `0.86f` + Haze blur) | `#EAEAEF` (alpha `0.88f` + Haze blur) | Cápsula lateral expandida y Slim Rail (`173857`, `173902`, `173914`) |
| `sidebarItemActive` | `#4E4E50` | `#DADAE2` | Fila activa en sidebar expandido (`All notes` en `173857`) |
| `railIconActivePill` | `#FCFCFE` | `#1C1C1E` | Pastilla activa cuadrada-redondeada en Slim Rail (`173902`) |
| `railIconActiveTint` | `#010101` | `#FFFFFF` | Tint del ícono/día activo sobre `railIconActivePill` (`173902`) |
| `sidebarManagePill` | `#616163` | `#DCDCE4` | Botón píldora inferior `Manage journals` (`Manage folders` en `173914`) |
| `dottedDivider` | `#636366` | `#C2C2CA` | Puntos del separador horizontal `· · · ·` |
| `floatingToolbarGlass` | `#212123` (alpha `0.84f` + Haze blur) | `#F0F0F5` (alpha `0.86f` + Haze blur) | Píldora flotante inferior del S Pen (`173931_Gallery`) |
| `floatingTopCapsuleGlass` | `#1E1E20` (alpha `0.82f` + Haze blur) | `#EFEFF4` (alpha `0.85f` + Haze blur) | Cápsula flotante superior derecha `( 🔒  ⛶ )` (`173931_Gallery`) |
| `floatingGlassBorder` | `#2E2E32` | `#DCDCE3` | Borde de `0.75.dp` en píldoras flotantes y popovers |
| `toolbarActiveToolCircle` | `#515151` | `#D8D8E0` | Círculo de herramienta activa en barra S Pen (`173844`) |
| `popoverWindowBg` | `#010101` | `#F4F4F6` | Fondo de la ventana flotante de Ajustes (`175617`) |
| `popoverWindowBorder` | `#3D3D3D` | `#D4D4DC` | Borde perimetral de `1.dp` de la ventana de Ajustes (`175617`) |
| `settingsCardGroupBg` | `#171719` | `#FFFFFF` | Contenedor redondeado de grupos en Ajustes y tarjetas de Papelera (`175617`) |
| `settingsItemDivider` | `#262629` | `#EBEBF0` | Divisor fino `0.75.dp` entre filas de un mismo grupo en Ajustes (`175617`) |
| `accentPrimary` | `#377AFF` | `#2A75F3` | Pista activa de `OneUiSwitch`, botones primarios (`175617`) |
| `accentSummaryText` | `#5F8FF5` | `#1E65DF` | Subtítulo de valor seleccionado en filas de Ajustes (`Wi-Fi only`, `Auto` en `175617`) |
| `calendarSundayRed` | `#E65A5A` | `#D93F3F` | Letra `D`/`S` de domingo y números de domingo (`174042_Calendar`) |
| `calendarTodayBadgeBg` | `#FFFFFF` | `#18181B` | Pastilla del día actual `Today` en calendario (`174042_Calendar`) |
| `calendarTodayBadgeText` | `#010101` | `#FFFFFF` | Número en negrita dentro de `calendarTodayBadgeBg` (`174042_Calendar`) |
| `calendarSelectedBorder` | `#9A9AC6` | `#2A75F3` | Borde `1.25.dp` de celda seleccionada cuando no es hoy (`174042_Calendar`) |
| `textPrimary` | `#FAFAFA` | `#17171A` | Títulos y textos primarios (`173857`) |
| `textSecondary` | `#9E9EA4` | `#686870` | Contadores, fechas secundarias y encabezados de sección (`175617`) |
| `textDisabled` | `#58585E` | `#AEAEB6` | Días fuera de mes y acciones deshabilitadas |
| `ruledLine` | `#19191D` | `#E4E6ED` | Renglones sutiles de cuaderno sobre `canvasPaper` |
| `danger` | `#F54242` | `#D93025` | Acciones destructivas (Vaciar papelera / Eliminar diario) |

---

## 3. Tipografía, Geometría y Física de Movimiento

### 3.1 Tipografía Nativa `One UI Sans` y `SECNum` (`Type.kt`)
Verificado directamente vía `adb` en `/system/etc/fonts.xml` y `/system/fonts/` de la **Galaxy Tab S10 FE (`SM-X520`)**, el firmware incluye `OneUISans-VF.ttf` mapeado al alias `<family name="sec">` (y `<family name="sec-no-flip">`), además de `SECNum-VF.ttf` / `SECNumFixed-VF.ttf` para numerales tabulares. Se carga sin empaquetar binarios `.ttf` en el APK:

```kotlin
val OneUiFontFamily = FontFamily(
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.Normal),
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.Medium),
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.SemiBold),
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.Bold)
)
```
*(Android hace fallback automático al sans-serif del sistema si corre en un emulador AOSP sin ROM Samsung; para números de calendario y badges aplicar `fontFeatureSettings = "tnum"`).*

| Estilo One UI | Tamaño / Línea | Peso | Uso |
| :--- | :--- | :--- | :--- |
| `expandedViewingTitle` | `32.sp` / `38.sp` | `SemiBold` | Título grande centrado al deslizar hacia abajo (`All notes`, `Trash`, `No posts today`) |
| `collapsedBarTitle` | `21.sp` / `26.sp` | `Bold` | Título compacto en cabecera (`Samsung Notes settings`, mes contraído) |
| `sectionSubheader` | `13.sp` / `18.sp` | `SemiBold` | Cabeceras de grupo en Ajustes (`Writing & S Pen`, `General`, `Privacy`) |
| `listItemTitle` | `16.sp` / `22.sp` | `Normal` (`Medium` si seleccionado) | Filas del sidebar (`Trash`, `Default journal`) y filas de Ajustes |
| `listItemSummary` | `13.sp` / `18.sp` | `Normal` | Subtítulo azul `#5F8FF5` en Ajustes o conteo debajo del título |
| `calendarDayNumber` | `13.sp` / `16.sp` | `Medium` (`Bold` en Today) | Números del calendario y del Quick-Day Strip en el Slim Rail |
| `pillButtonLabel` | `14.sp` / `18.sp` | `SemiBold` | Botón `Manage journals` y acciones de diálogo |

### 3.2 Geometría Squircle y Dimensiones Medidas (`SM-X520`)
- **Margen exterior de la cápsula Sidebar / Slim Rail:** `10.dp` (izquierda, arriba debajo de `statusBarsPadding`, abajo encima de `navigationBarsPadding`).
- **Ancho del Slim Rail (colapsado / Portrait por defecto):** `68.dp` (`126 px` en `SM-X520`).
- **Ancho del Sidebar Expandido:** `296.dp` (`525 px` en `SM-X520`).
- **Radio de esquina de Sidebar / Slim Rail:** `SquircleShape(26.dp)` en las **4 esquinas**.
- **Radio de ítems activos dentro del Sidebar:** `SquircleShape(18.dp)` (alto de fila `46.dp`, padding horizontal interno `8.dp`).
- **Pastilla activa dentro del Slim Rail:** `44.dp × 38.dp` con `SquircleShape(14.dp)`.
- **Píldora flotante inferior S Pen:** Alto `58.dp`, `CircleShape` (`50%` cápsula pura), margen inferior `16.dp` sobre `navigationBarsPadding()`, padding horizontal interno `18.dp`, separación entre íconos `12.dp`.
- **Cápsula flotante superior derecha `( 🔒  ⛶ )`:** Alto `44.dp`, `CircleShape`, margen superior `12.dp` bajo `statusBarsPadding()` y derecho `16.dp`.
- **Ventana Popover de Ajustes (Tablet):** Ancho `392.dp`, alto máximo `72%` de la ventana, `SquircleShape(28.dp)`, borde `1.dp` `#3D3D3D`, grupos internos con `SquircleShape(22.dp)`.

### 3.3 Componentes Atómicos Propios a Construir en `core/designsystem/`
1. **`OneUiGlassSurface`:** Envuelve `Haze` (`Modifier.hazeEffect(state = hazeState, style = ...)` en Android 14+) + color translúcido + borde fino `0.75.dp`.
2. **`OneUiSwitch`:** `36.dp × 20.dp`. Desactivado: pista `#48484D` con thumb `#C8C8CE` (`14.dp`). Activado: pista `#377AFF` con thumb `#FFFFFF` (`15.dp`), animado con `SnappySpring` y háptica `CLOCK_TICK`.
3. **`OneUiDottedDivider`:** `Canvas` de `1.5.dp` de alto que dibuja círculos de radio `0.85.dp` espaciados cada `5.dp` con `padding(horizontal = 16.dp, vertical = 8.dp)`.
4. **`OneUiCollapsingHeader`:** Contenedor con `NestedScrollConnection` que interpola continuamente `expansionFraction` (`0f..1f`):
   - En `1f` (deslizado hacia abajo): área superior expandida (`30%` de alto en vistas de página completa como Papelera; `132.dp` compacta-expansible dentro del Sidebar), título centrado grande + subtítulo secundario debajo, empujando el calendario/contenido hacia abajo.
   - En `0f` (deslizado hacia arriba): cabecera compacta alineada a la izquierda (`52.dp`), con snap automático al soltar el dedo (`expansionFraction < 0.5f -> 0f`, `>= 0.5f -> 1f`).
5. **`OneUiSlider`:** Pista horizontal redondeada de `4.dp` de espesor y thumb circular limpio de `20.dp` con halo táctil de `48.dp`.

---

## 4. Especificación Exacta de Pantallas y Estados

### Pantalla 1: `JournalWorkspaceScreen` — Modo Landscape Expandido (`width >= 840.dp` y `isSidebarExpanded = true`)
*(Referencia directa: Boceto superior en `S Journal_261205_173749.jpg` + `Screenshot_20261205_173857_Samsung Notes.jpg`)*

```
┌──────────────────────────────────────────────────────────────────────────────┐
│  ╭──────────────────────────╮                                   ╭─────────╮  │
│  │ ≡                      ⚙ │                                   │ 🖊🔒  ⛶ │  │
│  │                          │                                   ╰─────────╯  │
│  │      No posts today      │   (Pull-down Viewing Area:                     │
│  │       Sat, Dec 5         │    al deslizar abajo crece y baja el resto)    │
│  │                          │                                                │
│  │   December 2026    ‹  ›  │   ───────────────────────────────────────────  │
│  │   S  M  T  W  T  F  S    │                                                │
│  │         1  2  3  4 [5]   │   (Lienzo S Pen de baja latencia a 90 Hz       │
│  │   6  7  8  9 10 11 12    │    sin marcos interiores pesados;              │
│  │   •     •        •       │    renglones sutiles opcionales)               │
│  │  ......................  │                                                │
│  │  🗑  Trash            3  │   ───────────────────────────────────────────  │
│  │  ......................  │                                                │
│  │  📓  Default journal 42  │                                                │
│  │  📓  Job             11  │                                                │
│  │                          │            ╭───────────────────────────╮       │
│  │    ( Manage journals )   │            │  ✒  ✏  🖍  ⌫ │ ● ● ● ━ │ ↶ ↷ │    │
│  ╰──────────────────────────╯            ╰───────────────────────────╯       │
└──────────────────────────────────────────────────────────────────────────────┘
```
- **Interacciones clave:**
  - Tocar `≡` colapsa suavemente la cápsula izquierda de `296.dp` a `68.dp` (`Slim Rail`) con `PanelSpring`.
  - Tocar `⚙` abre `SettingsPopoverSheet` flotando justo encima del panel izquierdo (ver Pantalla 2).
  - Tocar un día en el calendario cambia instantáneamente la hoja derecha a la entrada de `(activeJournalId, selectedDate)`. Los días con trazos muestran un punto `•` sutil debajo del número.
  - Tocar un diario (`Default journal`, `Job`, etc.) cambia el diario activo, actualiza los indicadores del calendario a ese diario y carga la página del día seleccionado en ese diario.
  - Tocar `Manage journals` abre `ManageJournalsDialog`.
  - En la esquina superior derecha del lienzo:
    - **Botón `🖊🔒` (Modo Lectura / Bloqueo de Lienzo):** Alterna entre *Modo Escritura* y *Modo Lectura* (oculta la píldora inferior del S Pen e impide trazos accidentales al revisar notas pasadas).
    - **Botón `⛶` (Pantalla Completa Inmersiva):** Oculta incluso el Slim Rail para ocupar el 100% de los `2304 × 1440 px`.

---

### Pantalla 1B: `JournalWorkspaceScreen` — Modo Slim Rail (Portrait por defecto `width < 840.dp` o Landscape Colapsado)
*(Referencia directa: Boceto inferior en `S Journal_261205_173749.jpg` + `173902` + `173908` + `173914`)*

```
┌───────────────────────────────────────────────┐
│  ╭─────╮                             ╭─────╮  │
│  │  ≡  │                             │ 🔒 ⛶│  │
│  │     │                             ╰─────╯  │
│  │  3  │  ──────────────────────────────────  │
│  │  4  │                                      │
│  │ [5] │  (Lienzo S Pen completo a la         │
│  │  6  │   derecha de la barra compacta)      │
│  │  7  │                                      │
│  │ ··· │  ──────────────────────────────────  │
│  │  🗑 │                                      │
│  │ ··· │                                      │
│  │  📓 │                                      │
│  │  📓 │        ╭─────────────────────╮       │
│  │     │        │ ✒ ✏ 🖍 ⌫ │ ● ━ │ ↶ ↷│       │
│  ╰─────╯        ╰─────────────────────╯       │
└───────────────────────────────────────────────┘
```
- **Quick-Day Strip Vertical (`3, 4, [5], 6, 7`):** Muestra ventana deslizable de 5 días centrada en `selectedDate` (con punto indicador si ese día tiene nota). El día seleccionado usa `railIconActivePill` (`#FCFCFE` con texto `#010101`). Permite cambiar de día en Portrait con un solo toque sin abrir el cajón completo.
- **Apertura de Cajón en Portrait (`173914_Samsung Notes.jpg`):** Al tocar `≡` en Portrait, el Sidebar completo (`296.dp`) se despliega **en overlay flotante** sobre el lienzo con `Haze` backdrop blur y un scrim sutil (`#66000000`), soportando cierre con gesto **Predictive Back**.

---

### Pantalla 2: `SettingsPopoverSheet` — Configuraciones de la App
*(Referencia exacta 1:1: `Screenshot_20261205_175617_Samsung Notes.jpg`)*

- **Presentación:**
  - **En Tablet (`width >= 600.dp`):** Ventana flotante anclada en `Alignment.TopStart` con `offset(x = 10.dp, y = 12.dp)` (bajo barra de estado), `width = 392.dp`, fondo `popoverWindowBg` (`#010101`), borde `1.dp` `popoverWindowBorder` (`#3D3D3D`), `SquircleShape(28.dp)`, cerrable al tocar afuera o con gesto Back.
  - **En Teléfono Compacto (`width < 600.dp`):** Pantalla completa con `OneUiCollapsingHeader(title = "S Journal settings")`.
- **Estructura Interna (Grupos redondeados `settingsCardGroupBg` `#171719`):**
  1. **Sección `Writing & S Pen`**
     - **Default page style** → Subtítulo azul `#5F8FF5`: `Ruled lines` / `Grid` / `Dotted` / `Blank` (abre selector One UI).
     - **S Pen only mode** → Subtítulo azul: `Ignore finger and palm touches on canvas` | Divisor vertical `|` + `OneUiSwitch` (`#377AFF`).
     - **Adapt dark ink** → `Automatically adjust black & white ink to theme` + `OneUiSwitch`.
     - **Auto save entries** + `OneUiSwitch`.
     - **S Pen & Air Command settings** → Abre directamente el panel nativo de S Pen de One UI (`com.samsung.settings.SPEN_SETTINGS`) para configurar el botón del lápiz o Rutinas de Samsung.
  2. **Sección `General`**
     - **App theme** → Subtítulo azul: `Match system` / `Light` / `Dark`.
     - **First day of week** → Subtítulo azul: `Monday` / `Sunday` / `System default`.
  3. **Sección `Data & Privacy`** *(Tarjeta agrupada)*
     - **Trash retention** → Subtítulo azul: `Keep deleted entries for 30 days`.
     - **About S Journal** → Versión de compilación y licencias Apache 2.0.

---

### Pantalla 3: `TrashContentView` y `ManageJournalsDialog`
*(Referencia directa: `Screenshot_20261205_174204_Samsung Notes.jpg` + `Manage folders` en `173914`)*

1. **`TrashContentView`:** Cuando el usuario selecciona `🗑 Trash` en el Sidebar/Rail, el área derecha reemplaza el lienzo por una grilla responsiva de tarjetas de notas eliminadas encabezada por **`OneUiCollapsingHeader(title = "Trash", subtitle = "N entries")`** (al deslizar hacia abajo el título `"Trash"` crece y desplaza la grilla igual que `"All notes"` en `174204`). Cada tarjeta muestra la miniatura real de los trazos sobre papel oscuro/claro, la fecha, el diario de origen, y acciones para **Restaurar** o **Eliminar definitivamente** (más botón `Empty` arriba a la derecha).
2. **`ManageJournalsDialog`:** Diálogo inferior/flotante estilo One UI (`SquircleShape(26.dp)`) que lista los diarios (`Default journal`, `Job`, etc.), permite crear uno nuevo con nombre + color de ícono (paleta de carpetas de Samsung Notes: Azul, Esmeralda, Ámbar, Coral, Violeta, Gris), renombrar, reordenar o eliminar diarios (protegiendo siempre al menos un diario por defecto).
