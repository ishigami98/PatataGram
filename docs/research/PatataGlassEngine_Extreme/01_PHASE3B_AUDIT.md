# 01 — Auditoría de la Fase 3B

**Estado:** `VERIFICADO` estáticamente sobre `DownscaleScrollableNoiseSuppressor.java`, `PatataCapturePolicy.java`, `PatataGlassDiagnostics.java`, `LiquidGlassEffect.java`.

---

## 1. Hallazgos de la Auditoría

1. **`roundDown` / `roundUp` con valores negativos (`CORREGIDO`):**
   - `DialogsActivity.java:14223` usa `top = -dp(48)`. En `DownscaleScrollableNoiseSuppressor.java:449-455`, `value - value % N` y `value + (N - value % N)` tenían comportamiento asimétrico para valores negativos cuando `value % N != 0`.
   - **Corrección aplicada:** `Math.floor(value / N) * N` en `roundDown` y `Math.ceil(value / N) * N` en `roundUp`.
2. **Cambio en vivo `FROST/TINT -> FULL` en `DownscaleScrollableNoiseSuppressor` (`LIMITACIÓN DOCUMENTADA`):**
   - `isLiquidGlassEnabled` es `final` en el constructor de `DownscaleScrollableNoiseSuppressor`. Si un fragmento ya estaba creado antes de cambiar a `FULL`, mantiene su configuración inicial de `SourcePart` hasta reabrir el fragmento (comportamiento esperado y avisado por `PatataLiquidGlassRestartNotice`).
3. **`LiquidGlassEffect` dirty flags (`VERIFICADO`):** Separación `geometryDirty` (`0.25f` px) y `opticalDirty` (`0.001f`) correcta y extendida en esta fase a los nuevos uniforms.
4. **`PatataCapturePolicy` y `PatataGlassDiagnostics` (`VERIFICADO`):** Sin fugas ni logs por frame por defecto.
