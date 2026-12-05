# ICON_SPEC.md — Especificación del Pack Propio de Íconos Vectoriales One UI 9 (`ic_oui_*`)

> **Por qué no usamos `io.github.oneuiproject:icons` ni Material Icons:**  
> `androidx.compose.material.icons` delata inmediatamente estética Google (engrane de 8 dientes cuadrados, trazos rígidos de `2.0dp`, esquinas rectas), mientras que `oneuiproject:icons` quedó detenido en One UI 5/6 (~4 años de antigüedad).  
> S Journal define su **propio set limpio de ~18 `VectorDrawable` XML en `app/src/main/res/drawable/ic_oui_*.xml`**, libre de copyright propietario y diseñado sobre las proporciones exactas de **One UI 9 en la Galaxy Tab S10 FE (`SM-X520`)** documentadas en [`agents/assets/oneui9_icons_reference.png`](./assets/oneui9_icons_reference.png).

---

## 1. Reglas Geométricas Globales de Todo `ic_oui_*.xml`

Todos los archivos `res/drawable/ic_oui_*.xml` deben respetar estrictamente esta grilla óptica de One UI 9:

| Propiedad XML | Valor Estándar One UI 9 | Notas |
| :--- | :--- | :--- |
| `android:width` / `android:height` | `24dp` / `24dp` | Escala base uniforme |
| `android:viewportWidth` / `viewportHeight` | `24` / `24` | Coordenadas limpias en punto flotante |
| Zona viva (Live Area) | `3.2 .. 20.8` (`17.6 × 17.6`) | Margen óptico de `3.2` unidades alrededor para respiración estilo Samsung |
| `android:strokeWidth` | `1.65` (`1.5` en flechas finas Undo/Redo) | Más fino y refinado que los `2.0` de Material Design |
| `android:strokeLineCap` | `round` | **Siempre** terminaciones redondeadas |
| `android:strokeLineJoin` | `round` | **Siempre** uniones suaves, cero ingletes puntiagudos |
| Radios de esquina internos | `2.2` a `3.5` | Esquinas continuas suaves en cajas, libros, gomas y papeleras |

---

## 2. Catálogo Exacto de los 18 Íconos a Crear en `res/drawable/`

Antes de escribir cada XML en la **Tarea 1.3**, el agente debe inspeccionar visualmente [`agents/assets/oneui9_icons_reference.png`](./assets/oneui9_icons_reference.png) para validar la silueta exacta:

### 2.1 Navegación y Estructura del Sidebar / Slim Rail
1. **`ic_oui_drawer.xml` (`≡` Menú Lateral):**
   - **Rasgo One UI 9:** 3 líneas horizontales equidistantes (`x = 4.5 .. 19.5`, `y = 6.5, 12.0, 17.5`), `strokeWidth="1.65"`, `strokeLineCap="round"`.
2. **`ic_oui_settings.xml` (`⚙` Ajustes — Rasgo Crítico):**
   - **Rasgo One UI 9:** **Engranaje orgánico de 6 lóbulos redondeados** con valles cóncavos continuos (tipo flor sinusoidal suave, **NUNCA** 8 dientes rectangulares estilo Material) + círculo central de radio `2.8` (`strokeWidth="1.65"`).
3. **`ic_oui_journal_outline.xml` y `ic_oui_journal_filled.xml` (`📓` Diario / Cuaderno):**
   - **Rasgo One UI 9:** Rectángulo vertical redondeado (`x = 5.5 .. 19.0`, `y = 3.5 .. 20.5`, `rx = 2.6`) con **3 pequeñas pestañas/muescas de espiral en el lomo izquierdo** (`y = 7.5, 12.0, 16.5`, sobresaliendo a `x = 4.2`). Versión `_filled` sólida para el ítem seleccionado (`All notes` en `173857`) y `_outline` coloreable por diario.
4. **`ic_oui_trash.xml` (`🗑` Papelera):**
   - **Rasgo One UI 9:** Vaso ligeramente trapezoidal con base redondeada (`rx = 2.4`), tapa horizontal superior (`x = 4.5 .. 19.5`, `y = 6.2`), asa superior en arco suave (`x = 9.5 .. 14.5`, `y = 3.8 .. 6.2`), y **2 líneas verticales internas** (`x = 10.2` y `13.8`, `y = 10.0 .. 16.8`).
5. **`ic_oui_chevron_left.xml` y `ic_oui_chevron_right.xml` (`‹` / `›`):**
   - **Rasgo One UI 9:** Ángulo abierto de ~`95°` con vértice redondeado (`strokeWidth="1.7"`, `round` cap/join), usado tanto en cambio de mes como en botón volver.
6. **`ic_oui_more_vert.xml` (`⋮` Más opciones):**
   - **Rasgo One UI 9:** 3 círculos rellenos de radio `1.35` centrados en `x = 12`, `y = 5.5, 12.0, 18.5`.
7. **`ic_oui_add.xml` (`+` Añadir):**
   - **Rasgo One UI 9:** Cruz limpia simétrica (`x = 5.5 .. 18.5`, `y = 5.5 .. 18.5`, `strokeWidth="1.7"`, `round` cap).
8. **`ic_oui_check.xml` (`✓` Selección):**
   - **Rasgo One UI 9:** Tilde suave redondeada (`strokeWidth="1.9"`, `round` cap/join) para swatches de color y selectores de Ajustes.

### 2.2 Cápsula Superior Derecha del Lienzo (`TopRightCanvasCapsule`)
9. **`ic_oui_reading_mode.xml` (`📖` Modo Lectura — igual a esquina superior derecha de `173844`):**
   - **Rasgo One UI 9:** Libro abierto simétrico de dos páginas curvas unidas al centro (`x = 3.8 .. 20.2`, `y = 5.2 .. 18.8`, lomo central `x = 12.0`, `strokeWidth="1.6"`). Cuando Modo Lectura está activo, se rellena suavemente o cambia al ícono `ic_oui_edit_mode.xml` (lápiz de edición de Galería `173931`).
10. **`ic_oui_fullscreen.xml` y `ic_oui_fullscreen_exit.xml` (`⛶` Pantalla Completa — igual a `173844`):**
    - **Rasgo One UI 9:** 4 escuadras redondeadas (`rx = 2.0`) en las esquinas de un cuadrado `5.0 .. 19.0` dejando una abertura limpia de `4.8` unidades en el centro de cada lado (`strokeWidth="1.65"`).

### 2.3 Píldora Flotante del S Pen (`FloatingSpenPill` — igual a `173844`)
11. **`ic_oui_pen.xml` (Pluma / Bolígrafo):**
    - **Rasgo One UI 9:** Silueta inclinada a `45°`: cuerpo cilíndrico suave con anillo divisorio y punta cónica fina apuntando abajo a la izquierda (`(5.2, 18.8)`), permitiendo superponer un acento del color de tinta actual.
12. **`ic_oui_pencil.xml` (Lápiz de Grafito):**
    - **Rasgo One UI 9:** Silueta inclinada a `45°` en trazo fino `1.6` con virola superior, línea zig-zag/curva suave del cono de madera y punta rellena.
13. **`ic_oui_highlighter.xml` (Resaltador Biselado — dos capas):**
    - **Rasgo One UI 9:** Cuerpo ancho inclinado a `45°` en contorno blanco/gris + **punta biselada saliente** diseñada como segundo `<path>` independiente (o Composable de 2 capas) para teñirse dinámicamente con el color activo del resaltador (tal como se ve el bisel amarillo en `173844`).
14. **`ic_oui_eraser.xml` (Borrador Bicolor en Cápsula — igual a `173844`):**
    - **Rasgo One UI 9:** Rectángulo tipo estadio/píldora inclinado a `-45°` (`rx = 3.2`), mitad superior derecha **rellena sólida** y mitad inferior izquierda **en contorno `1.65`** separadas por una diagonal limpia.
15. **`ic_oui_undo.xml` y `ic_oui_redo.xml` (`↶` / `↷` — igual a `173844`):**
    - **Rasgo One UI 9:** Flecha de retorno horizontal en `U` acostada (`strokeWidth="1.55"`, más esbelta): tramo superior recto con punta `‹` en `(6.0, 9.0)`, giro semicircular derecho (`r = 4.0`) y tramo inferior recto hasta `x = 9.5` en `y = 17.0`. (`ic_oui_redo.xml` es su espejo horizontal `android:autoMirrored="true"` o invertido).
16. **`ic_oui_page_template.xml` (Plantilla de Renglones / Cuadrícula):**
    - **Rasgo One UI 9:** Hoja redondeada (`rx = 2.4`) con 3 líneas horizontales sutiles internas (`strokeWidth="1.55"`).

---

## 3. Regla de Consumo en Compose (`OneUiIcon.kt`)

En `core/designsystem/icon/OneUiIcons.kt` se centralizan todos los `@DrawableRes` y un wrapper `OneUiIcon`:
```kotlin
@Composable
fun OneUiIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 22.dp
) {
    Icon(
        painter = painterResource(id = iconRes),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size)
    )
}
```
*(Para `ic_oui_highlighter` e `ic_oui_pen`, proveer además variante bitono `OneUiToolIcon` que reciba `inkAccentColor: Color` para teñir únicamente la punta/collar).*
