# SPEC.md — Product Requirements Document (PRD v2.0): S Journal

> **Estado:** Aprobado para reinicio v2.0  
> **Hardware Objetivo:** Samsung Galaxy Tab S10 FE (`SM-X520`, `2304 × 1440`, `90 Hz`, S Pen pasivo Wacom EMR)  
> **Lenguaje Visual:** Samsung One UI 9 Nativo (fidelidad 1:1 con capturas en `/New Prototype/`)

---

## 1. Problema y Propuesta de Valor

- **Problema:** Las apps de diario y notas de terceros en Android utilizan componentes genéricos de Material 3 (íconos angulares de Google, barras superiores rígidas, switches con bordes gruesos, ausencia de desenfoque real y cajones pegados al borde) que rompen la cohesión visual y ergonómica de **One UI 9** en tablets Galaxy.
- **Resultado Objetivo:** Una aplicación de diario manuscrito con S Pen para **Galaxy Tab S10 FE** cuya interfaz, física de desplazamiento (`Pull-Down Viewing Area`), barra lateral flotante colapsable (`Sidebar` ↔ `Slim Rail`), píldoras de cristal esmerilado (`Haze`), ventana flotante de Ajustes y respuesta de tinta a `90 Hz` sean visual y táctilmente indistinguibles de una app preinstalada por Samsung.

---

## 2. Fuera de Alcance Explícito para v2.0 Base (Non-Goals en `main`)

Para evitar dispersión y garantizar excelencia absoluta en la experiencia base antes de avanzar a funciones futuras:
1. **Sin Sincronización Cloud ni Permiso `INTERNET` en `main`:** El backup cifrado (SQLCipher AES-256 + Google Drive / Samsung Cloud UI flow) permanece reservado exclusivamente para la rama `feature/encryption-sync` una vez cerrada la base v2.0.
2. **Sin Editor de Texto Enriquecido Mecanografiado Mixto en MVP Inicial:** El lienzo principal es 100% manuscrito con S Pen sobre plantillas (`Ruled`, `Grid`, `Dotted`, `Blank`). El soporte de cajas de texto con teclado queda diferido a una fase posterior.
3. **Sin Reconocimiento OCR ni IA Generativa:** Cero procesamiento de escritura a texto.
4. **Sin Exportación PDF Multipágina en MVP:** Se prioriza persistencia vectorial `.sjink` instantánea y sin fallos.

---

## 3. Flujos de Usuario y Criterios de Aceptación (`Given / When / Then`)

### Flujo 1: Navegación Adaptativa Sidebar ↔ Slim Rail (Landscape y Portrait)
- **Happy Path (Landscape `>= 840.dp`):**
  - *Given* la tablet en horizontal con el Sidebar expandido (`296.dp`), *When* el usuario toca `≡`, *Then* el panel se contrae con animación `PanelSpring` a un `Slim Rail` flotante de `68.dp` mostrando `≡`, la tira vertical de 5 días cercanos, `Trash` y los íconos de cada diario, expandiendo el lienzo de escritura automáticamente.
- **Happy Path (Portrait `< 840.dp`):**
  - *Given* la tablet rotada a vertical, *When* se renderiza la pantalla, *Then* el `Slim Rail` (`68.dp`) aparece acoplado a la izquierda con margen `10.dp` y al tocar `≡` el Sidebar completo (`296.dp`) se desliza **por encima** del lienzo con desenfoque `Haze` y scrim oscuro, cerrándose al tocar fuera o hacer gesto **Predictive Back**.
- **Edge Case (Cambio rápido de día desde Slim Rail):**
  - *Given* trazos pendientes de guardar en el día `5`, *When* el usuario toca el día `4` en la tira vertical del `Slim Rail`, *Then* el `Mutex` de E/S vuelca primero los trazos del día `5` a disco/Room antes de cargar los trazos del día `4`, sin pérdida ni mezcla de datos.

### Flujo 2: Cabecera Expansible Estilo One UI (`Pull-Down Viewing Area`)
- **Happy Path:**
  - *Given* el Sidebar abierto (o la vista `Trash`), *When* el usuario desliza hacia abajo sobre el encabezado/contenido, *Then* el área de título se expande suavemente centrando el mensaje de estado (`"No posts today"` / fecha o `"Trash"`) a `32.sp` con subtítulo secundario debajo y desplazando el calendario o la grilla hacia la mitad inferior de la pantalla.
- **Snap al soltar:**
  - *Given* un arrastre parcial entre estado expandido y contraído, *When* el usuario levanta el dedo, *Then* la cabecera hace snap suave al estado más cercano (`< 50%` contraído, `>= 50%` expandido).

### Flujo 3: Escritura con S Pen a 90 Hz, Modo Lectura y Píldora Flotante
- **Happy Path (Escritura):**
  - *Given* Modo Escritura activo y `"S Pen only mode"` activado, *When* el usuario apoya la palma y escribe con el S Pen, *Then* los dedos/palma son ignorados al 100%, el puntero celeste del sistema no se duplica (`PointerIcon.TYPE_NULL`), la tinta aparece a `90 Hz` con `MotionPredictor`, y la píldora inferior esmerilada atenúa su opacidad para no distraer.
- **Modo Lectura (`🖊🔒`):**
  - *Given* una página con notas escritas, *When* el usuario toca el botón superior derecho de Modo Lectura, *Then* la píldora inferior del S Pen se oculta suavemente y el lienzo rechaza trazos accidentales hasta volver a activar Modo Escritura.
- **Auto-contraste de tinta neutra:**
  - *Given* trazos escritos con tinta predeterminada en Modo Oscuro (`#030303`), *When* el usuario cambia el tema a Modo Claro (`#FCFCFD`) y `Adapt dark ink` está activo, *Then* los trazos neutros se ven nítidos en carbón oscuro sin modificar los colores cromáticos (azul, rojo, verde, ámbar).

### Flujo 4: Multi-Journal (`Manage Journals`) y Papelera (`Trash`)
- **Crear y alternar diarios:**
  - *Given* el diario inicial `"Default journal"`, *When* el usuario toca `Manage journals` y crea `"Job"` con color ámbar, *Then* `"Job"` aparece en el Sidebar y en el Slim Rail, y mantiene sus propias entradas por fecha independientes de `"Default journal"`.
- **Enviar a Papelera y Restaurar:**
  - *Given* una entrada existente en el día actual, *When* el usuario elige mover la página a la papelera, *Then* desaparece del calendario activo (`isDeleted = true`), incrementa el contador de `Trash`, aparece como tarjeta con miniatura en `TrashContentView`, y al tocar `Restore` vuelve intacta a su diario y fecha original.

### Flujo 5: Ventana Flotante de Ajustes (`SettingsPopoverSheet`)
- **Happy Path (Tablet):**
  - *Given* el Sidebar visible en tablet, *When* el usuario toca `⚙`, *Then* se abre una ventana flotante (`392.dp` de ancho, fondo `#010101`, borde `#3D3D3D`, grupos `#171719`) anclada arriba a la izquierda, cuyos cambios (`Default page style`, `S Pen only mode`, `App theme`, `First day of week`) persisten en `DataStore` y se reflejan en tiempo real sin reiniciar la app.

---

## 4. Trade-Offs Técnicos y de Producto

| Decisión | Enfoque Elegido | Alternativa Rechazada | Trade-Off Aceptado |
| :--- | :--- | :--- | :--- |
| **Controles e Iconografía UI** | Componentes One UI 9 propios + Pack propio de ~18 `VectorDrawable` XML (`ICON_SPEC.md`) + `Haze` | Material 3 / `oneui-icons` (One UI 5/6) / extraer assets propietarios crudos | Diseñamos ~18 XML propios con la geometría exacta de One UI 9 (engrane de 6 lóbulos, borrador cápsula bicolor, libro lectura), logrando fidelidad 100% actual y licencia Open Source limpia. |
| **Motor de Lápiz** | Motor Kotlin Ribbon rescatado (`core/ink/`) | Motor de Saber (GPL v3, Flutter) | No trae herramientas avanzadas de formas geométricas el día 1, pero evita licencia viral GPL v3 y mantiene latencia nativa en Kotlin. |
| **Botón S Pen en el aire** | Borrador al apoyar con botón pulsado + acceso directo a Ajustes S Pen / Rutinas | Hackear servicios privados de Samsung | Las apps sin firma de sistema no pueden bloquear `aircommand` en clic aéreo si el usuario lo tiene activo globalmente; se guía con 1 toque desde Ajustes. |

---

## 5. Riesgos y Mitigaciones

- **Riesgo 1 — Costo GPU del blur en tiempo real (`Haze`) mientras se dibuja a 90 Hz:**
  - *Mitigación:* Limitar `Haze` exclusivamente a la píldora flotante inferior y al cajón superpuesto en Portrait; cuando el cajón está fijo al lado del lienzo en Landscape no se superpone a los trazos, por lo que el lienzo corre a 90 Hz puros sin costo extra de composición.
- **Riesgo 2 — Regresión a estilos Material 3 por parte de agentes futuros:**
  - *Mitigación:* `ProjectGuardrailsTest` fallará automáticamente el build si detecta imports de `androidx.compose.material.icons`, `androidx.compose.material3.Switch`, `TopAppBar`, `NavigationRail` o literales `Color(0x...)` fuera de `core/designsystem/`.
