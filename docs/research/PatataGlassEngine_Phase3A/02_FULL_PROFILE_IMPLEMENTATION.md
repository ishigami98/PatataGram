# 02 — Implementación del Perfil `FULL`

- **Selección:** `PatataGlassProfile.FULL` (`"full"`).
- **API 33+ (`TIER_2_AGSL_LIQUID`):**
  - `PatataConfig.setGlassProfile(FULL)` activa `LiteMode.FLAG_LIQUID_GLASS` y `LiteMode.FLAG_CHAT_BLUR`.
  - `PatataGlassConfig.isCaptureAndBlurEnabled()` → `true`; `PatataGlassConfig.isAgslRefractionEnabled()` → `true`.
  - `BlurredBackgroundDrawableViewFactory.create(...)` instancia `LiquidGlassEffect` sobre `BlurredBackgroundDrawableRenderNode` usando el `liquid_glass_shader.agsl` existente.
  - `BlurredBackgroundColorProviderThemed` aplica `alpha = 0.85f`.
- **API 31–32 (`TIER_1_GPU_FROST` fallback):**
  - `DownscaleScrollableNoiseSuppressor` mantiene captura y blur `6dp` + `SaturationX3`, pero `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` es `false` y `isAgslRefractionEnabled()` es `false`, evitando instanciar `LiquidGlassEffect` o `RuntimeShader`.
