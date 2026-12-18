# 04 — Análisis y Política de Noise Suppression (`allowNoiseSuppress`)

- `allowNoiseSuppress` **permanece desactivado por defecto** en `PatataCapturePolicy` para todos los perfiles adaptativos, evitando forzar `k = 1` globalmente.
- `PremiumPreviewFragment` conserva `new DownscaleScrollableNoiseSuppressor(true, true)` sin cambios.
- Corrección en `DownscaledRenderNode.onScrolled(float dx, float dy, int inputScale)`:
  - `renderNodeOriginalWithOffset` está en espacio físico (`1 / inputScale`), por lo que recibe `scrollX / inputScale` y `scrollY / inputScale`.
  - `renderNodeRestored` está en espacio lógico (`1:1`), por lo que recibe `-scrollX` y `-scrollY`.
  - Así se evita duplicar o desescalar el desplazamiento subpíxel si un consumidor habilita `allowNoiseSuppress` con `inputScale > 1`.
