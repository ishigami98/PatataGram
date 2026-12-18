# 06 — Especificación del Perfil `FROST` (Cristal Esmerilado)

**Objetivo:** Translucidez elegante con desenfoque pronunciado, coste GPU medio y cero dependencia obligatoria de `RuntimeShader` AGSL.

---

## 1. Pipeline Gráfico de `FROST`

1. **Captura:** `DownscaleScrollableNoiseSuppressor` con **`k = 4`** (o `k = 8` en dispositivos `PERFORMANCE_CLASS_LOW/AVERAGE`), reduciendo drásticamente el coste de rasterización inicial.
2. **Procesamiento GPU (`renderNodesForBlur`):**
   - `scale = (8, 8)` relativo a la dimensión lógica (ej. `scale = 2` cuando `k = 4`, o `scale = 1` cuando `k = 8`).
   - Blur pronunciado (`40dp` equivalente) + `RenderNodeEffects.getSaturationX3RenderEffect()` (como ya implementa `DownscaleScrollableNoiseSuppressor.java:417-421` en modo `simpleMode` cuando `isLiquidGlassEnabled == false`).
3. **Sin `RuntimeShader` AGSL por defecto:**
   - `setLiquidGlassEffectAllowed(false)` en `BlurredBackgroundDrawableViewFactory`.
   - Cero asignaciones de `LiquidGlassEffect` y cero pasadas de refracción por píxel.
4. **Composición final (`BlurredBackgroundDrawableRenderNode`):**
   - Dibuja `renderNodeFill` (el fondo esmerilado), aplica `c.drawColor(backgroundColor)` con tinte configurable (`alpha ≈ 0.76f` o `0.80f`), `clipToOutline` con radios de esquina compartidos, y bordes suaves `strokeTop` / `strokeBottom` + sombra.

---

## 2. Compatibilidad y Ventaja Arquitectónica

- Funciona de forma **nativa e idéntica en API 31–32 y API 33–37** (usa únicamente `RenderEffect.createBlurEffect` + `ColorMatrixColorFilter`, disponibles desde API 31).
- Reutiliza el camino `DRAW_FROSTED_GLASS` / `simpleMode` ya existente en `blur3`, optimizado con `k` configurable y el mismo sistema de colores/geometría de `FULL`.
