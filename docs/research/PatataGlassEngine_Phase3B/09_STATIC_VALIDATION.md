# 09 — Validación Estática y Matemática

| Caso | Resultado Estático / Matemático | Estado |
|---|---|---|
| `k = 1, 2, 4, 8` en `SourcePart` | `rectF` alineado a 16px → divisiones exactas; `logicalWidth = physicalWidth * inputScale` conserva `160px` | `VERIFICADO` |
| Dimensiones impares antes de alinear | `setPosition` redondea a múltiplos de 16 y `Math.max(1, ...)` evita 0 | `VERIFICADO` |
| Cadena `renderNodesForGlass` → `renderNodesForBlur` | `inputScale = k` en etapa 1, `inputScale = 1` en etapa 2 (`renderNodeRestored[0]` ya en 1:1) | `VERIFICADO` |
| `TINT` sin captura | `blur3_InvalidateBlur` / `invalidateMergedVisibleBlurredPositionsAndSources*` retornan al inicio | `VERIFICADO` |
| `FROST` sin AGSL | `isAgslRefractionEnabled() == false` → `LiquidGlassEffect` no instanciado | `VERIFICADO` |
| `FULL` API 31–32 | Fallback a `TIER_1_GPU_FROST` sin `RuntimeShader` | `VERIFICADO` |
| FPS, temperatura y batería en S20 FE / Tab S10 FE | Requiere ejecución física tras compilación manual | `NO VERIFICABLE` |
