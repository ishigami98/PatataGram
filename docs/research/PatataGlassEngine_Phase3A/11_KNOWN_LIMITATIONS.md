# 11 — Limitaciones Conocidas en Fase 3A

1. **Consumidores secundarios sin guardia propio en `blur3_InvalidateBlur`:** Fragmentos secundarios (`ProfileActivity`, `StatisticActivity`, `TopicsFragment`, `ChatAttachAlert`, `ShareAlert`, `StarGiftPreviewSheet`) heredan el desvío a `TINT` en `BlurredBackgroundDrawableViewFactory` y `BlurredBackgroundSourceRenderNode.draw(...)`, pero sus propios `blur3_InvalidateBlur` no fueron editados aún (se unificarán en `GlassEngine` en fases posteriores).
2. **`DownscaleScrollableNoiseSuppressor` sigue usando `k = 1` en `FULL` y política actual en `FROST`:** La captura adaptativa (`k = 2` / `k = 4`) pertenece a la **Fase 3B**.
3. **`liquid_glass_shader.agsl` sin modificar:** El `clamp(uv)` y las mejoras Fresnel/Specular/RGB dispersion pertenecen a la **Fase 3C**.
4. **Consumidores legacy `makeGlobalBlurBitmap`:** Siguen independientes hasta la **Fase 3D** (`SnapshotBackdrop`).
5. **Proveedores estáticos en `BlurredBackgroundProviderImpl`:** Usan `LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS)` (`0.85f` vs `0.76f`), lo cual ya distingue `FULL` (`0.85f`) de `FROST`/`TINT` (`0.76f`), mientras `BlurredBackgroundColorProviderThemed` ya usa `PatataGlassConfig.getTintAlpha(...)`.
