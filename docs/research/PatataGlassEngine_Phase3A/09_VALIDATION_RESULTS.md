# 09 — Resultados de Validación Estática

**Nota:** No se ejecutó compilación ni pruebas físicas en dispositivo (compilación manual por el usuario).

- **FULL:** Captura y blur GPU activos vía `DownscaleScrollableNoiseSuppressor`; `BlurredBackgroundDrawableViewFactory` activa `LiquidGlassEffect` únicamente cuando `isAgslRefractionEnabled()` (`SDK_INT >= TIRAMISU`) es `true`; fallback limpio en API 31–32.
- **FROST:** Captura y blur GPU activos (`FLAG_LIQUID_GLASS = false`, `FLAG_CHAT_BLUR = true`); `isAgslRefractionEnabled()` devuelve `false` y `LiquidGlassEffect` nunca se instancia.
- **TINT:** `isCaptureAndBlurEnabled()` devuelve `false`; los métodos de invalidación de captura retornan de inmediato; `BlurredBackgroundSourceRenderNode.draw(...)` y `BlurredBackgroundDrawableViewFactory.create(...)` desvían a `fallbackSource` / `BlurredBackgroundSourceColor` + `NinePatchDrawable` sin `RenderNode` de blur ni `RenderEffect`.
- **Preferencias y ciclo de vida:** `KEY_GLASS_PROFILE` almacena strings estables (`"full"`, `"frost"`, `"tint"`), migra desde `KEY_LIQUID_GLASS_ENABLED`, resiste valores corruptos y conserva las correcciones Fase 2A de `GlassEngine` y `BlurredBackgroundSourceBitmap`.
- **Validación pendiente en dispositivo:** Pruebas visuales, cambio en vivo `FULL ↔ FROST ↔ TINT`, cierre/reapertura de app y mediciones `dumpsys gfxinfo` en S20 FE y Tab S10 FE.
