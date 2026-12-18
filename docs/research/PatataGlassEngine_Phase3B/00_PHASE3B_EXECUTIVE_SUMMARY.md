# 00 — Phase 3B Executive Summary

**Proyecto:** PatataGram (fork de Telegram Android 13.0.2)  
**Rama:** `yulexgram-dev` | **Línea base:** Fase 3A (`FULL`, `FROST`, `TINT`)  
**Alcance:** Captura adaptativa (`PatataCapturePolicy`), corrección matemática de escala en `DownscaleScrollableNoiseSuppressor`, optimización por dirty flags en `LiquidGlassEffect`, limpieza `c.restore()` en `BlurredBackgroundDrawableRenderNode` e instrumentación desactivable (`PatataGlassDiagnostics`).

---

## 1. Hallazgo Crítico Corregido Durante Fase 3B (`VERIFICADO`)

Al implementar `k > 1` en `DownscaleScrollableNoiseSuppressor.DownscaledRenderNode`:
- En la etapa `renderNodesForGlass` (`simpleMode = false`), `renderNodeRestored[a]` usaba `originalWidth` (`rectF.width() / k`) en lugar del ancho lógico (`physicalWidth * inputScale`), lo que habría **recortado** la salida restaurada al usar `k > 1`, y la segunda etapa `renderNodesForBlur` habría multiplicado por `k` por segunda vez.
- **Solución implementada:** `invalidateRenderNodes(RenderNode, int inputScale)` separa explícitamente `physicalWidth/Height` de `logicalWidth/Height = physical * inputScale` (usando `inputScale = k` para la captura inicial y `inputScale = 1` cuando `renderNodesForBlur` consume `renderNodesForGlass.renderNodeRestored[0]`).

---

## 2. Resumen de Implementación

1. **`PatataCapturePolicy` + `PatataSurfaceType`:** Selecciona `k` (`1`, `2`, `4`, `8`) y `allowNoiseSuppress` según perfil, tipo/área de superficie, `SharedConfig.getDevicePerformanceClass()`, `AndroidUtilities.isTablet()` y `AndroidUtilities.screenRefreshRate`.
2. **`LiquidGlassEffect` optimizado:** Dirty flags separados (`geometryDirty` con umbral `0.25f` px, `opticalDirty` con `0.001f` y color exacto), evitando escrituras de uniforms y recreaciones de `RenderEffect` cuando no hay cambios relevantes.
3. **`PatataGlassDiagnostics`:** Instrumentación ligera y desactivada por defecto (`enabled = false`).
4. **Cero cambios en `liquid_glass_shader.agsl`** (reservado para Fase 3C).
