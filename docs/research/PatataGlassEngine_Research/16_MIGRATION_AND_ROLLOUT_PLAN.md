# 16 — Plan de Migración e Implementación Incremental

La evolución hacia `PatataGlassEngine` debe ejecutarse en **fases pequeñas, reversibles y verificables**, sin reescrituras "big-bang".

---

## Fase 1 — Corrección de Bugs Base y Limpieza de Ciclo de Vida
- **Alcance:**
  - Corregir `BlurredBackgroundSourceBitmap.java:85-86` (`height` en lugar de `width`) y `:65` (`matrixForDraw` en lugar de `bitmapMatrix`).
  - Corregir `BlurredBackgroundDrawableRenderNode.java:132` (`c.restore()` emparejado con `c.save()`).
  - Añadir limpieza automática de `ViewPositionState` en `GlassEngine.java` al hacer `detach` o mediante `WeakReference`.
- **Riesgo:** Muy bajo.
- **Criterio de éxito:** Compilación limpia, cero regresiones visuales en fallbacks de wallpaper y menor retención de memoria en `EmojiView` / `ChannelAdminLogActivity`.

## Fase 2 — Endurecimiento de `LiquidGlassEffect` y `liquid_glass_shader.agsl`
- **Alcance:**
  - Añadir clamping de `uv` dentro de `[0.5, resolution - 0.5]` en `liquid_glass_shader.agsl` para eliminar muestreo fuera de borde.
  - Introducir uniforms opcionales controlados por `PatataGlassProfile` (ej. `specular_intensity`, `dispersion_strength`), manteniendo valores por defecto idénticos al comportamiento actual cuando no estén activos.
  - Diferenciar claramente en `PatataConfig` / `PatataSettingsActivity` el tier *Blur GPU (API 31+)* vs *Liquid Glass AGSL (API 33+)*.
- **Riesgo:** Bajo.

## Fase 3 — Perfilado de Rendimiento y Optimización de `DownscaleScrollableNoiseSuppressor`
- **Alcance:**
  - Medir en dispositivo real (ej. Galaxy S20 FE / API 33–36) tiempos de frame con `dumpsys gfxinfo` y GPU Profiler.
  - Evaluar `k = 2` vs `k = 1` en modo Liquid Glass y `allowNoiseSuppress = true` en `DialogsActivity` / `ChatActivity`.
- **Riesgo:** Medio (requiere validación visual en scroll rápido).

## Fase 4 — Adopción Progresiva de `GlassEngine` y Lente Interactiva
- **Alcance:**
  - Completar el renderizado de la lente en `GlassTabsView` (`MainTabsActivity`) usando `LiquidGlassEffect`.
  - Migrar progresivamente `DialogsActivity` y `ChatActivity` a `GlassEngine` para eliminar lógica duplicada de cálculo de rectángulos.
  - Evaluar migración selectiva de consumidores `makeGlobalBlurBitmap` de alta visibilidad (`ScrimOptions`, `ItemOptions`, `AlertDialog`) hacia `BlurredBackgroundSourceRenderNode`.
- **Riesgo:** Medio-Alto; cada migración debe ir detrás de flag y validarse por pantalla.
