# 03 — Floating Lens Design

## 1. Geometría flotante y protrusión
En `MainTabsLayout.drawFloatingLens(Canvas overlayCanvas)`:
- **En reposo (`IDLE` / `lensPressProgress == 0`):** la lente se posiciona sobre la pestaña seleccionada (`findSelectedTab()`) en modo `FULL`.
- **Al elevarse (`PRESS` / `DRAGGING` / `SETTLING`):**
  - `extraWidth = dp(28f) * lensPressProgress`
  - `extraTop = dp(18f) * lensPressProgress` (sobresale claramente por encima de la barra)
  - `extraBottom = dp(8f) * lensPressProgress`
  - `radius = (localB - localT) * 0.5f` (cápsula convexa continua).
- **Sombra de elevación 3D:** `lensElevationPaint.setShadowLayer(dp(14f * lensPressProgress), 0f, dp(5f * lensPressProgress), ...)` dibuja una sombra suave bajo la lente sobre `overlayCanvas`, acompañada de `PatataInnerShadowHelper` en el borde interior.

## 2. Máquina de estados (`LensState`)
- `IDLE`: reposo alineado con la pestaña activa.
- `PRESS`: activado en `onLongPressRequestedAt`; `lensPressSpring` lleva `lensPressProgress` hacia `1f`.
- `DRAGGING`: activado en `onLongPressMove`; sigue al dedo con `VelocityTracker`, *squash & stretch* (`squashX`, `squashY`) y *rubber-band* (`lensRubberBandX`).
- `SETTLING`: activado al soltar o cancelar; `lensPressSpring` y `lensRubberSpring` vuelven a `0f` y `selectedTabPositionX` interpola al destino sin saltos.
- `SELECTED`: confirma la pestaña seleccionada y transiciona a `IDLE` al terminar el resorte.
