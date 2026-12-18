# 03 — Validación Matemática de Coordenadas y Escalas

**Resultado matemático (`VERIFICADO`):**
`SourcePart.position` alinea los rectángulos a múltiplos de `16 px` (`roundDown`/`roundUp`). Por tanto, `rectF.width()` y `rectF.height()` son múltiplos de 16 (divisibles exactamente por `k = 1, 2, 4, 8`).

Sea `W = rectF.width()` (ej. `160`, o caso límite `16`):
- `beginRecordingRect`: `physicalWidth = Math.max(1, W / k)`, `c.scale(1f / k, 1f / k)`.
- `DownscaledRenderNode.invalidateRenderNodes(renderNode, inputScale)`:
  - `logicalWidth = physicalWidth * inputScale`
  - `downsampledWidth = Math.max(1, Math.round((float) logicalWidth / scaleX))`
  - `scaleDownX = (float) downsampledWidth / physicalWidth`
  - `scaleRevX = (float) logicalWidth / downsampledWidth`

| `k` | `physicalWidth` (`W=160`) | Etapa 1 (`glass`, `scaleX=4`, `inputScale=k`) | `renderNodeRestored[0]` | Etapa 2 (`blur`, `scaleX=8`, `inputScale=1`) | Salida lógica final |
|---:|---:|---|---|---|---:|
| **1** | `160` | `down=40`, `scaleDown=0.25`, `scaleRev=4.0` | `160 px` | `down=20`, `scaleDown=0.125`, `scaleRev=8.0` | **`160 px`** |
| **2** | `80` | `down=40`, `scaleDown=0.50`, `scaleRev=4.0` | `160 px` | `down=20`, `scaleDown=0.125`, `scaleRev=8.0` | **`160 px`** |
| **4** | `40` | `down=40`, `scaleDown=1.00`, `scaleRev=4.0` | `160 px` | `down=20`, `scaleDown=0.125`, `scaleRev=8.0` | **`160 px`** |
| **8** (`FROST`) | `20` | *(omitido)* | *(omitido)* | `inputScale=8`: `down=20`, `scaleDown=1.0`, `scaleRev=8.0` | **`160 px`** |
