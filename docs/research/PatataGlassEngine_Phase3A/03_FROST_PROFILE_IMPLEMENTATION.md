# 03 — Implementación del Perfil `FROST`

- **Selección:** `PatataGlassProfile.FROST` (`"frost"`).
- **Comportamiento (`TIER_1_GPU_FROST` en API 31+, `TIER_0_TINT` en API < 31):**
  - `PatataConfig.setGlassProfile(FROST)` desactiva `LiteMode.FLAG_LIQUID_GLASS` y mantiene `LiteMode.FLAG_CHAT_BLUR` activo.
  - `PatataGlassConfig.isCaptureAndBlurEnabled()` → `true`; `PatataGlassConfig.isAgslRefractionEnabled()` → `false`.
  - `DownscaleScrollableNoiseSuppressor` utiliza la rama estándar de desenfoque esmerilado (`renderNodesForBlur` con `40dp` + `SaturationX3`), conservando la resolución y política de captura actuales (sin `k=4`/`k=8` todavía, reservado para Fase 3B).
  - `BlurredBackgroundDrawableViewFactory.create(...)` **no instancia `LiquidGlassEffect`** ni ejecuta `RuntimeShader`.
  - `BlurredBackgroundColorProviderThemed` aplica `alpha = 0.76f`.
