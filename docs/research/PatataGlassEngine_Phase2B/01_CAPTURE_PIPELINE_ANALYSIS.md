# 01 — Análisis del Pipeline Actual de Captura

**Estado:** `VERIFICADO` sobre `DownscaleScrollableNoiseSuppressor.java`, `BlurredBackgroundSourceRenderNode.java` y `BlurredBackgroundDrawableRenderNode.java`.

---

## 1. Diagrama del Pipeline Actual (Modo Liquid Glass, API 33+)

```mermaid
flowchart LR
    A["1. Captura Inicial (IBlur3Capture)\nSourcePart.renderNode\nResolución: W/k x H/k (k=1)"] --> B["2. Offset Scroll\nrenderNodeOriginalWithOffset\n(W/k x H/k)"]
    B --> C["3. Downscale Glass\nrenderNodesForGlass.downsampled\nscale=(4,4) -> W/4 x H/4\nBlur 6dp + SaturationX3"]
    C --> D["4. Restore Glass\nrenderNodesForGlass.restored\nscaleRev=(4,4) -> W x H"]
    D --> E["5. Downscale Frosted\nrenderNodesForBlur\nscale=(8,8) -> W/8 x H/8\nBlur 38.34dp"]
    D --> F["6. Composición Source\nresultRenderNodes[0] / drawInline"]
    E --> F
    F --> G["7. Drawable + AGSL (1:1)\nBlurredBackgroundDrawableRenderNode\nLiquidGlassEffect (RuntimeShader)\n+ Clip Outline + Strokes + Shadow"]
```

---

## 2. Desglose de Resoluciones por Etapa (`VERIFICADO`)

| Etapa | Nodo | Factor actual (`FLAG_LIQUID_GLASS=true`) | Factor actual (`FLAG_LIQUID_GLASS=false`) |
|---|---|---|---|
| **1. Captura origen** | `SourcePart.renderNode` | `1/1` (`k = 1`) | `1/8` (`k = 8`, o `k = 1` si `allowNoiseSuppress`) |
| **2. Glass downsampled** | `renderNodesForGlass.renderNodeDownsampled[0]` | `1/4` (`scale = 4`) | No existe (`null`) |
| **3. Glass restored** | `renderNodesForGlass.renderNodeRestored[0]` | `1/1` lógico (`scaleRev = 4`) | No existe (`null`) |
| **4. Blur downsampled** | `renderNodesForBlur.renderNodeDownsampled[0]` | `1/8` (`scale = 8`) | `1/16` (simple+suppress) o `1/8` |
| **5. Shader AGSL** | `BlurredBackgroundDrawableRenderNode.renderNodeFill` | `1/1` (tamaño del drawable) | No existe (`liquidGlassEffect == null`) |

---

## 3. Observaciones Clave (`VERIFICADO` / `INFERENCIA TÉCNICA`)

- **Cuello de botella en captura (`VERIFICADO`):** Con `k = 1`, la etapa 1 rasteriza vistas complejas (celdas, avatares, texto, stickers) a resolución nativa completa, aunque la etapa 3 reduce inmediatamente a `1/4` antes de aplicar el blur `6dp`.
- **Doble reescalado (`INFERENCIA TÉCNICA`):** `renderNodesForGlass` escala a `1/4`, luego `renderNodeRestored[0]` escala hacia arriba `4x` al tamaño original, y `LiquidGlassEffect` vuelve a muestrear a `1/1` en `renderNodeFill`. Esto es correcto para mantener coordenadas de espacio de pantalla consistentes, pero confirma que la fuente que alimenta el AGSL tiene densidad de información efectiva de `1/4` lineal (`1/16` en píxeles).
