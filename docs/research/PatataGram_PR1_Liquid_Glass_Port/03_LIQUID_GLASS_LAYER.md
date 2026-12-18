# 03 — LiquidGlassLayer

## 1. Arquitectura de renderizado
`org.telegram.ui.Components.liquidglass.LiquidGlassLayer` se portó sin cambios desde el PR #1:
- Utiliza un `RenderNode("patata_glass")` en API 29+ (`RecordingCanvas` para grabar `Recorder.record(rc)`).
- Preasigna `Paint`, `Path`, `RectF` y `float[] radiiBuf = new float[4]` para evitar asignaciones en `draw()`.
- Dibuja sombra opcional (`BlurMaskFilter` cacheado por `shadowBlurKey`) antes del `RenderNode`.

## 2. Cadena `RenderEffect` (API 31+ / 33+)
- **Vibrancy:** `ColorMatrixColorFilter` con saturación `1.5f` (`VIBRANCY_SATURATION`).
- **Blur opcional:** `RenderEffect.createBlurEffect(blurPx, blurPx, ...)` cuando `blurPx > 0`.
- **Refracción AGSL (API 33+):** compila `REFRACTION_SHADER` o `REFRACTION_DISPERSION_SHADER` (`"content"` como shader de entrada) y encadena mediante `RenderEffect.createChainEffect(l, e)`.
- **Caché de parámetros:** solo reconstruye el `RenderEffect` cuando cambian `w`, `h`, `radius`, `blurPx`, `vibrancy`, `lensHeightPx`, `lensAmountPx`, `chromatic`, `chromaticAmount` o `depth`.
