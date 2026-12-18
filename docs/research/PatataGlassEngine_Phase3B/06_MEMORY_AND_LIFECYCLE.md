# 06 — Gestión de Memoria y Ciclo de Vida

- **TINT:** No instancia capturas nuevas y retorna en `blur3_InvalidateBlur` / `invalidateMergedVisibleBlurredPositionsAndSources*`.
- **Cambio de escala dinámico (`k`):** Si cambia la orientación, el tamaño de ventana o el perfil, `DownscaleScrollableNoiseSuppressor` reinicia `lastHash = 0` en los `SourcePart` existentes reutilizando los `RenderNode` ya asignados sin reservar bitmaps por frame.
- **Limpieza en `BlurredBackgroundDrawableRenderNode.java:132`:** Corregido `c.save();` → `c.restore();` para emparejar el `c.save()` de la línea 115.
- **Conservación Fase 2A:** Se mantienen intactos `GlassEngine` (`unregisterDrawable`, `clearViews`, `destroy`), `BaseFragment` y `EmojiView`.
