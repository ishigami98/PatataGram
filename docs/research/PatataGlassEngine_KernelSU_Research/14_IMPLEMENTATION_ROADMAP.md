# 14 — Hoja de Ruta de Implementación Sugerida (Clean-Room)

Secuencia recomendada tras validar físicamente la Fase 3B:

1. **Fase 3C — Endurecimiento AGSL y Óptica Base (`FULL`):**
   - Añadir `clamp(uv)` seguro en `liquid_glass_shader.agsl`.
   - Implementar Fresnel rim y specular direccional clean-room en `liquid_glass_shader.agsl`, más dispersión RGB opcional de 3 muestras (desactivada por defecto en 120 Hz hasta medir).
2. **Fase 4A — Lente Interactiva en `GlassTabsView` (`MainTabsActivity`):**
   - Completar el renderizado de `lensBounds` / `lensVisibility` en `GlassTabsView.java` usando `SpringAnimation` (`androidx.dynamicanimation`) + `VelocityTracker` + `onInterceptTouchEvent` para arrastre horizontal suave.
   - Composición dual sin re-capturar el fondo de página (reutilizando `iBlur3SourceTabGlass` + un `RenderNode` cacheado para iconos en color acento), respetando `FULL`, `FROST` y `TINT`.
3. **Fase 4B — `InnerShadow` y Highlight Táctil Opcional:**
   - Añadir `InnerShadow` en `RenderNode` (activo solo durante `pressProgress > 0` en `FULL`) y highlight táctil radial ligero en `GlassTabsView`.
4. **Fase 4C — Unificación `GlassEngine` y `SnapshotBackdrop`:**
   - Migrar popups clave (`ItemOptions`, `ScrimOptions`) desde `makeGlobalBlurBitmap` hacia `SnapshotBackdrop`.
