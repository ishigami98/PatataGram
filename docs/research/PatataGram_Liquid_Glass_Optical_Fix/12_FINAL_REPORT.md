# 12 — Final Report: Liquid Glass Optical Fix

## 1. Causas exactas de los fallos ópticos
1. **Lente sin contenido real debajo:** `iBlur3SourceTabGlass` recibía `DRAW_GLASS` (reducido 4x y desenfocado 6dp en Chats, o color sólido en otras pestañas) y `refract_length` se desbordaba en el bisel (`/ 0.05`), saturando las coordenadas UV.
2. **Textos distorsionados en reposo:** `super.dispatchDraw(fc)` se grababa dentro de `lensFillNode`, aplicando refracción y dispersión RGB directamente sobre los textos e iconos de las pestañas.

## 2. Reparaciones aplicadas
- Captura directa y nítida 1:1 de `viewPager` mediante `magnifierBackdropView` en coordenadas de `contentView` (`isCapturingBackdrop` evita recursión).
- Domo convexo `smoothstep` y refracción periférica acotada en `liquid_glass_shader.agsl`.
- Composición de 4 capas con `drawCrispTabsOverlay` fuera del shader AGSL para mantener textos e iconos nítidos.
- Óptica diferenciada por estado (`IDLE`, `PRESS`, `DRAGGING`, `SETTLING`, `SELECTED`) y modos de diagnóstico `GlassDiagnosticMode`.

## 3. Validación pendiente en dispositivo
Compilar manualmente (`./gradlew assembleAfatDebug` o `./gradlew assembleAfatRelease`) y comprobar en dispositivo:
1. Que el contenido de chats/contactos/ajustes debajo y encima de la barra se ve nítido y ampliado dentro de la lente.
2. Que los textos de las pestañas en `IDLE` y `SELECTED` se leen sin deformación ni aberración cromática.
3. Que la transición `IDLE -> PRESS -> DRAGGING -> SETTLING -> SELECTED` mantiene continuidad óptica sin saltos.
