# 12 — Recomendaciones para la Fase 3B

Tras compilar y validar Debug y Release de la Fase 3A en **Galaxy S20 FE** y **Galaxy Tab S10 FE**:

1. Implementar captura adaptativa (`k = 1` vs `k = 2` en `FULL`, `k = 4` en `FROST`) en `DownscaleScrollableNoiseSuppressor`, manteniendo `allowNoiseSuppress` selectivo.
2. Implementar dirty tracking granular en `LiquidGlassEffect.java` y la limpieza `c.restore()` en `BlurredBackgroundDrawableRenderNode.java:132`.
3. Realizar pruebas `dumpsys gfxinfo ... framestats` comparando `FULL`, `FROST` y `TINT` antes de pasar a la Fase 3C (mejoras AGSL).
