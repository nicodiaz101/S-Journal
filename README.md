# S Journal

Diario manuscrito nativo para Android diseñado específicamente para **Samsung Galaxy Tab S10 FE (`SM-X520`)** con soporte **S Pen** de ultra-baja latencia (`90 Hz` + `MotionPredictor`) e interfaz fiel a **Samsung One UI 9**.

## Arquitectura y Especificación (v2.0)

Toda la especificación técnica, tokens del sistema de diseño medidos de capturas reales en One UI 9 y el plan de ejecución para agentes residen en [`/agents/`](./agents/):

- [`agents/AGENT.md`](./agents/AGENT.md) — Reglas operativas, prohibiciones de Material 3 y gates de verificación.
- [`agents/ONEUI9_DESIGN_SYSTEM.md`](./agents/ONEUI9_DESIGN_SYSTEM.md) — Paleta exacta, tipografía `One UI Sans` (`sec`), blur `Haze` y especificación de pantallas.
- [`agents/ICON_SPEC.md`](./agents/ICON_SPEC.md) — Especificación geométrica del pack propio de íconos vectoriales One UI 9 (`res/drawable/ic_oui_*.xml`).
- [`agents/ARCHITECTURE.md`](./agents/ARCHITECTURE.md) — Clean Architecture + MVVM, Room Multi-Journal + Papelera, motor `core/ink/` rescatado e integraciones de sistema One UI.
- [`agents/SPEC.md`](./agents/SPEC.md) — Product Requirements Document (PRD v2.0) y criterios de aceptación.
- [`agents/IMPLEMENTATION_PLAN.md`](./agents/IMPLEMENTATION_PLAN.md) — Fases y órdenes atómicas para la reconstrucción desde cero.

## Requisitos

- JDK 17
- Android SDK `compileSdk = 36` (`minSdk = 34`)
- Dispositivo recomendado: Samsung Galaxy Tab S10 FE (`SM-X520`) o tablet Samsung con S Pen

## Compilación y Verificación

Ejecutar el gate completo (compilación, tests unitarios, guardrails de arquitectura, Android Lint estricto y ensamblado de APK debug):

```bash
ANDROID_HOME=/home/nicolas/Android/Sdk ./gradlew verifyAgentChanges --console=plain
```
