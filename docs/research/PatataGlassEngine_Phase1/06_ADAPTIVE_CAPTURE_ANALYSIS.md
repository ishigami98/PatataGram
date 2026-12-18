# 06 — Análisis de Captura Adaptativa (`k = 1`, `k = 2`, `k = 4`)

**Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/DownscaleScrollableNoiseSuppressor.java`  
**Clasificación:** **P2 — Medio** | **Certeza:** `VERIFICADO` (estructura y cálculo teórico de píxeles) / `NO VERIFICABLE` (tiempos reales de GPU sin profiler)

---

## 1. Reconstrucción Exacta del Pipeline (10 Pasos)

1. **Cálculo de regiones:** El consumidor (`DialogsActivity`, `ChatActivity`, `GlassEngine`) genera rectángulos `RectF` visibles (p. ej. ActionBar, barra inferior, botones flotantes) y los fusiona.
2. **Alineación (`SourcePart.setPosition`, líneas 432-437):** Cada región se alinea a múltiplos de **16 px** (`roundDown(left/top, 16)`, `roundUp(right/bottom, 16)`).
3. **Resolución de captura (`beginRecordingRect`, líneas 504-510):**
   - `width = rectF.width() / k`, `height = rectF.height() / k`.
   - `sourcePart.renderNode.beginRecording(width, height)` con `c.scale(1f / k, 1f / k)`.
   - Cuando `isLiquidGlassEnabled == true`, **`k = 1`** (`línea 41`). Cuando es `false` y `!allowNoiseSuppress`, **`k = 8`**.
4. **Grabación (`invalidateResultRenderNodes`, líneas 368-400):** Evalúa `IBlur3Capture.captureCalculateHash`. Si el hash no coincide o es `unsupported`, ejecuta `capture.capture(c, tmpRectF)` en `sourcePart.renderNode`.
5. **Offset de scroll (`renderNodeOriginalWithOffset`, líneas 198-201):** Copia `renderNode` (con traslación subpíxel si `allowNoiseSuppress == true`).
6. **Downscale Glass (`renderNodesForGlass`, líneas 410-413, 203-231):** `scale = (4, 4)` respecto al tamaño de `renderNode` (`originalWidth / 4` cuando `k = 1`).
7. **RenderEffect Glass (`línea 413`):** Blur `downscaleRadius(dpf2(6f), 4)` + `RenderNodeEffects.getSaturationX3RenderEffect()`. Luego restaura escala (`scaleRevX = originalWidth * k / downsampledWidth`) en `renderNodeRestored[0]`.
8. **Downscale Blur/Frosted (`renderNodesForBlur`, líneas 414-416, 442):** `scale = (8, 8)` tomando como entrada `renderNodesForGlass.renderNodeRestored[0]`. Aplica blur `downscaleRadius(dpf2(40 - 1.66f), 8)`.
9. **Composición de resultados (`resultRenderNodes`, líneas 300-350):** Agrupa todos los `SourcePart` en `resultRenderNodes[0]` (Glass) y `resultRenderNodes[1]` (Blur/Frosted).
10. **Entrega y presentación:** `BlurredBackgroundSourceRenderNode.draw(...)` llama a `drawInline(...)` (`líneas 73-99`) para dibujar solo los `SourcePart` que no son rechazados por `canvas.quickReject(...)`, y `BlurredBackgroundDrawableRenderNode` aplica encima `LiquidGlassEffect` (AGSL a resolución 1:1 del drawable).

---

## 2. Análisis Matemático de `k` (`VERIFICADO` como estimación teórica)

Sea una región de `W x H` píxeles en pantalla (ej. `1080 x 240` px = `259,200` px):

| Etapa | `k = 1` (Actual en Glass) | `k = 2` | `k = 4` |
|---|---|---|---|
| **1. `SourcePart.renderNode` (Captura)** | `W x H` (`100%` = `259,200` px) | `(W/2) x (H/2)` (`25%` = `64,800` px) | `(W/4) x (H/4)` (`6.25%` = `16,200` px) |
| **2. `renderNodesForGlass` (`scaleX=4` vs relativo)** | `downsampled = (W*1)/4` (`W/4 x H/4`) | Si `scale=2` (para mantener salida final `1/4`!), `downsampled = W/4 x H/4` | Si `scale=1`, `downsampled = W/4 x H/4` |
| **3. `renderNodesForBlur` (`scale=8`)** | `W/8 x H/8` | `W/8 x H/8` (con `scale=4` relativo) | `W/8 x H/8` (con `scale=2` relativo) |
| **4. `LiquidGlassEffect` (AGSL en drawable)** | `W x H` (100% nativo, independiente de `k`) | `W x H` (100% nativo) | `W x H` (100% nativo) |

**Conclusión crítica (`VERIFICADO`):**
- `k = 2` **NO** reduce a 1/4 el coste total del pipeline GPU: **sí** reduce en 75% teórico los píxeles rasterizados en `SourcePart.renderNode` (la grabación de vistas/texto/avatares), **pero** las pasadas de blur (`W/4 x H/4` y `W/8 x H/8`) y el shader AGSL final (`W x H`) procesan **exactamente la misma cantidad de píxeles** si se ajusta `scale` para conservar la densidad de blur!
- Además, en `DownscaleScrollableNoiseSuppressor.java:165`:
  `downsampledWidth = Math.round((float) originalWidth * k / scaleX);`
  `originalWidth` ya es `rectF.width() / k`, por lo que `originalWidth * k = rectF.width()`, y `scaleRevX = originalWidth * k / downsampledWidth = rectF.width() / downsampledWidth`! Es decir, la clase **ya está matemáticamente preparada** para que `k > 1` produzca el mismo tamaño lógico final `rectF.width() x rectF.height()`!

---

## 3. Evaluación de Escenarios A–F

- **A. ActionBar:** Superficie pequeña (`~1080x180`), movimiento moderado en transiciones. `k = 2` ahorra 75% de rasterización inicial sin impacto visible tras blur 6dp.
- **B. Barra inferior (`MainTabsActivity`):** Superficie pequeña (`~1080x200`), muy sensible a nitidez si la refracción es baja. `k = 1` o `k = 2` son viables; `k = 4` coincide justo con el 1/4 del blur Glass, pero puede introducir aliasing en textos pequeños al capturar sin mipmaps.
- **C. Chat (`ChatActivity`):** Superficie muy dinámica (scroll + stickers + multimedia + burbujas + wallpaper). Aquí la captura `IBlur3Capture` (`contentView::drawList`) es el mayor cuello de botella CPU/GPU; `k = 2` ofrece el mayor ahorro teórico en grabación.
- **D. Lista de conversaciones (`DialogsActivity`):** Muchas celdas (`DialogCell` con avatares, badges, textos) en scroll continuo. `k = 2` reduce 75% el relleno de píxeles de captura.
- **E. Popups (`ActionBarPopupWindow`, `ItemOptions`, `ScrimOptions`):** Superficie estática mientras el menú está abierto. **Captura única (`SnapshotBackdrop`)** elimina trabajo por frame durante animaciones del menú.
- **F. Tablet (`Galaxy Tab S10 FE`):** Múltiples paneles (`DialogsActivity` + `TopicsFragment`) y anchos mucho mayores (`~2304x1440` o similar). Aquí `k = 1` escala mal con el área de pantalla; `k = 2` es altamente recomendable.

---

## 4. Evaluación de Estrategias de Optimización (A–G)

| Estrategia | Beneficio esperado | Coste impl. | Riesgos visuales | Compatibilidad | Requiere prueba física |
|---|---|---|---|---|---|
| **A. Captura adaptativa (`k=1` vs `k=2`)** | -75% píxeles en captura `SourcePart` (teórico) | Bajo | Posible aliasing leve en líneas de 1px antes del blur 6dp | API 31+ | Sí (S20 FE y Tab S10 FE) |
| **B. Captura compartida** | Evita recapturar mismo fondo para ActionBar/pills cercanas | Medio | Ninguno si fusión (`GlassPositionsMerger`) es exacta | API 31+ | Sí |
| **C. Captura parcial** | Ya implementada (`quickReject` + `SourcePart`) | Ya existe | Artefactos en bordes si `outset` < radio de refracción | API 31+ | No (ya en prod) |
| **D. Downscale previo** | Es exactamente lo que hace `k > 1` en `beginRecordingRect` (`c.scale(1f/k)`) | Bajo | Pérdida de nitidez en texto pequeño si `k >= 4` | API 31+ | Sí |
| **E. SnapshotBackdrop en popups** | Elimina `makeGlobalBlurBitmap` CPU y evita re-captura por frame | Medio | Desincronización si el fondo anima bajo el popup | API 29+ / 31+ | Sí |
| **F. Invalidación inteligente (`IBlur3Hash`)** | Evita re-grabar cuando lista no scrollea ni muta | Ya existe parcial | Falta hash en `ViewGroupPartRenderer` fallback y `TopicsFragment` | API 29+ | Sí |
| **G. Perfiles (`FULL`, `FROST`, `TINT`)** | Control predecible de GPU/batería en cualquier gama | Bajo-Medio | Diferencia estética entre perfiles | API 23–36 | Sí |
