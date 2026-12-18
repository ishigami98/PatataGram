# 05 — Optimización de `LiquidGlassEffect`

**Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/LiquidGlassEffect.java`

- `RuntimeShader` se compila una única vez en el constructor y se reutiliza durante toda la vida del efecto.
- **Separación de dirty flags:**
  - `geometryDirty`: evalúa `resolutionX/Y`, `centerX/Y`, `sizeX/Y` y los 4 radios con umbral `GEOMETRY_EPSILON_PX = 0.25f` (y transición exacta `0f` vs `!= 0f` para evitar acumular errores en bordes cero).
  - `opticalDirty`: evalúa `thickness` (`0.25f`), `intensity` (`0.001f`), `index` (`0.001f`) y `foregroundColor` (`!=`).
- Solo se escriben los uniforms del grupo modificado y solo se invoca `RenderEffect.createRuntimeShaderEffect(shader, "img")` + `node.setRenderEffect(...)` cuando `geometryDirty || opticalDirty` es `true`.
- Reporta actualizaciones/omisiones a `PatataGlassDiagnostics.recordRenderEffectUpdate(...)`.
- Sin cambios en `liquid_glass_shader.agsl`.
