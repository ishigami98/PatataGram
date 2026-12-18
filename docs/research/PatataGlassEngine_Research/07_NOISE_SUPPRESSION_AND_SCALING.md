# 07 — Downsampling, Supresión de Ruido y `RenderNodeEffects`

`VERIFICADO` Análisis de `DownscaleScrollableNoiseSuppressor.java` (531 líneas) y `RenderNodeEffects.java` (53 líneas).

---

## 1. Configuración de `SourcePart` y Modos de Blur

En `DownscaleScrollableNoiseSuppressor.java:38-48, 409-446`:

| Modo | Condición | `k` | `renderNodesForGlass` | `renderNodesForBlur` |
|---|---|---|---|---|
| **Liquid Glass** | `LiteMode.isEnabled(FLAG_LIQUID_GLASS)` | `1` | `scale=(4,4)`, blur `dpf2(6f)` + `SaturationX3`, `simpleModeNotAllowed=true` | `scale=(8,8)`, blur `dpf2(40 - 1.66f)` (alimentado desde `renderNodesForGlass.renderNodeRestored[0]`) |
| **Simple (sin Glass)** | `!isLiquidGlassEnabled && simpleMode` | `allowNoiseSuppress ? 1 : 8` | `null` | `scale=(16 o 8)`, blur `dpf2(40)` + `SaturationX3` |
| **Dual (sin Glass, `!simpleMode`)** | `!isLiquidGlassEnabled && !simpleMode` | `allowNoiseSuppress ? 1 : 8` | `null` | `subeffects=1`, `scale=(8,8)`, primario blur `dpf2(40)`, secundario `SaturationX3` |

### Hallazgo Clave sobre `k` y `allowNoiseSuppress` (`VERIFICADO`)
- En el constructor por defecto `DownscaleScrollableNoiseSuppressor()` (`simple = true, allowNoiseSuppress = false`), si `isLiquidGlassEnabled == true`, **`k = 1`** (`DownscaleScrollableNoiseSuppressor.java:41`). Esto significa que `SourcePart.renderNode` graba la captura **a resolución 1:1** y luego `DownscaledRenderNode` la reduce 4x4 para Glass y 8x8 para Blur.
- Si `isLiquidGlassEnabled == false` y `allowNoiseSuppress == false`, `k = 8`: la captura inicial ya se escala a `1/8` en `beginRecordingRect` (`c.scale(1f/k, 1f/k)`), reduciendo drásticamente el coste de rasterización inicial.
- **Compensación de scroll subpíxel (`allowNoiseSuppress`):** Cuando `allowNoiseSuppress == true`, `onScrolled(dx, dy)` acumula `(scrollX + dx) % scaleX` y traslada `renderNodeOriginalWithOffset` por `+scrollX/+scrollY` antes de downsampled y `renderNodeRestored` por `-scrollX/-scrollY` después (`DownscaleScrollableNoiseSuppressor.java:240-253`), estabilizando los píxeles muestreados durante el scroll para eliminar el parpadeo ("shimmer").
- Sin embargo, en el constructor por defecto (`DownscaleScrollableNoiseSuppressor()`), **`allowNoiseSuppress` es `false`**, por lo que `onScrolled(dx, dy)` actualiza `scrollX/scrollY` pero **no aplica las traslaciones de supresión de ruido** en `DialogsActivity` y `ChatActivity` cuando usan el constructor sin argumentos.

---

## 2. Cálculo de Radio Escalado (`downscaleRadius`)

`DownscaleScrollableNoiseSuppressor.java:262-274`:
- Convierte `radius` a `sigma` con la fórmula de Skia/HWUI: `sigma = 0.57735f * radius + 0.5f`.
- Divide `sigma / scale` y reconvierte a `radius`, aplicando `Math.max(1, ...)`.
- `roundDown(position, 16)` y `roundUp(position, 16)` alinean cada `SourcePart.position` a múltiplos de **16 px** para que el downsampling 4x4, 8x8 y 16x16 caiga en límites enteros de bloque.

---

## 3. `RenderNodeEffects` (`RenderNodeEffects.java:11-53`)

- Provee singletons estáticos para `SaturationX2`, `SaturationX3` y `SaturationX4` mediante `RenderEffect.createColorFilterEffect(new ColorMatrixColorFilter(colorMatrix))` (API 31+).
- En modo `Liquid Glass`, `renderNodesForGlass` encadena el blur suave (`6dp`) con `SaturationX3`, y `renderNodesForBlur` encadena su blur fuerte (`38.34dp`) **tomando como entrada `renderNodesForGlass.renderNodeRestored[0]`** (`DownscaleScrollableNoiseSuppressor.java:441-442`), ahorrando volver a capturar desde `renderNode`.
