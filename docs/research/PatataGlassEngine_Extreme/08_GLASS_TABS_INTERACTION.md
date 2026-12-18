# 08 — Glass Tabs Interaction

## 1. Hallazgo clave de integración
Durante la inspección de la base de código se verificó que:
- `MainTabsActivity` utiliza `MainTabsLayout` (subclase de `AnimatedLinearLayout`) como barra de navegación inferior real.
- `GlassTabsView` existía como componente desacoplado/scaffolded.

Para garantizar que la experiencia **Liquid Glass Extreme** sea visible e interactiva tanto en la barra real de PatataGram como en el componente reutilizable `GlassTabsView`, se evolucionaron **ambas** clases de forma coherente.

## 2. Máquina de estados de la lente (`LensState`)
Tanto `GlassTabsView` como `MainTabsLayout` modelan el ciclo de interacción de la lente en 5 estados:
1. `IDLE`: reposo alineado sobre la pestaña activa.
2. `PRESS`: compresión/elevación al tocar una pestaña (`ACTION_DOWN`).
3. `DRAGGING`: seguimiento continuo del dedo horizontalmente entre pestañas con deformación dinámica.
4. `SETTLING`: transición física tras `ACTION_UP` / `ACTION_CANCEL` hacia la pestaña destino mediante resortes.
5. `SELECTED`: confirmación del destino seleccionado y retorno al reposo.

## 3. Gestión táctil (`ClickHelper` y `VelocityTracker`)
- En `MainTabsLayout`, `ClickHelper` intercepta eventos de presión, arrastre horizontal y liberación, midiendo la velocidad horizontal con `VelocityTracker`.
- En `onDetachedFromWindow()`, `MainTabsLayout` y `GlassTabsView` cancelan resortes activos, limpian el `VelocityTracker` y liberan los recursos gráficos asociados para evitar fugas de memoria.
