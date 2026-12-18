# 07 — Legacy Implementation Removal

## 1. Conflictos retirados en `MainTabsLayout.java` y `MainTabsActivity.java`
Para evitar doble refracción, doble captura, duplicación de iconos, dos sistemas de arrastre o dos superficies superpuestas, se retiraron los caminos experimentales previos en la barra de navegación:
- Eliminado `floatingLensOverlay` y `setFloatingLensOverlay(...)`.
- Eliminados `drawFloatingLens`, `drawExtremeAgslLens`, `drawFrostedLens` y `drawCrispTabsOverlay`.
- Eliminados `lensFillNode`, `lensContainerNode`, `lensLiquidGlassEffect`, `magnifierBackdropView`, `setMagnifierBackdropView`, `setGlassBackdropSource`, `isRenderingTabsForLens` e `isCapturingBackdrop`.
- Eliminados `LensState`, `GlassDiagnosticMode`, `lensPressSpring`, `lensRubberSpring`, `lensVelocityTracker` y `cancelledChildrenForLongPress`.

## 2. Fallback preservado
`MainTabsLayout` permanece limpio con el selector estándar de Telegram y `ClickHelper`, activo únicamente cuando `liquidGlassBar == null` (Android < 13 / API < 33 o `LiteMode.FLAG_LIQUID_GLASS` desactivado).
