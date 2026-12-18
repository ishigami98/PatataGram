# 14 — Arquitectura Objetivo de `PatataGlassEngine`

La arquitectura propuesta **reutiliza y extiende** la infraestructura `blur3` + `GlassEngine` existente sin duplicar pipelines de captura ni de `RenderNode`.

---

## 1. Diagrama de Capas Propuesto

```text
+-----------------------------------------------------------------------+
|                       PatataGlassConfig / Profiles                    |
|  - QualityTier (TIER_FALLBACK, TIER_GPU_BLUR_S, TIER_AGSL_TIRAMISU)   |
|  - PatataGlassProfile (refraction, dispersion, specular, tintAlpha)   |
+-----------------------------------------------------------------------+
                                   │
                                   ▼
+-----------------------------------------------------------------------+
|                    GlassEngine (Coordinador Unificado)                |
|  - Weak/Lifecycle-safe ViewPositionState (auto-cleanup on detach)     |
|  - GlassPositionsMerger + GlassPositionsArray (zero-alloc)            |
|  - Frame-coalesced invalidation (ViewOnPostDrawListener)              |
+-----------------------------------------------------------------------+
                                   │
          ┌────────────────────────┴────────────────────────┐
          ▼                                                 ▼
+-----------------------------------+   +-------------------------------+
|  DownscaleScrollableNoiseSuppress |   |  PatataGlassShaderPipeline    |
|  - Adaptive k (1 / 2 / 4 / 8)     |   |  - LiquidGlassEffect v2 (AGSL)|
|  - allowNoiseSuppress configurable|   |  - Clamped UV + Specular rim  |
|  - Shared Capture (IBlur3Capture) |   |  - Optional RGB dispersion    |
+-----------------------------------+   +-------------------------------+
          │                                                 │
          └────────────────────────┬────────────────────────┘
                                   ▼
+-----------------------------------------------------------------------+
|              BlurredBackgroundSource & Drawable Layer                 |
|  - BlurredBackgroundSourceRenderNode / Bitmap (fixed) / Color         |
|  - BlurredBackgroundDrawableRenderNode / Source / WithFadeDrawable    |
+-----------------------------------------------------------------------+
```

---

## 2. Componentes a Reutilizar Directamente vs. Extender

### Reutilizar sin reescribir
- `IBlur3Capture`, `IBlur3Hash`, `Blur3HashImpl`, `RenderNodeWithHash`, `ViewGroupPartRenderer`
- `GlassPositionsArray`, `GlassPositionsMerger`
- `BlurredBackgroundSource` y jerarquía `BlurredBackgroundDrawable`
- `BlurredBackgroundProviderImpl`, `BlurredBackgroundProviderBuilder`, `BlurredBackgroundColorProviderThemed`
- `NinePatchBuilder`, `BitmapChangeTracker`, `BitmapMemoizedMetadata`

### Extender / Evolucionar
1. **`GlassEngine.java`:** Añadir limpieza de `ViewPositionState` cuando la vista se desadjunta o es recolectada (`WeakReference`), y migrar gradualmente `DialogsActivity` y `ChatActivity` para eliminar su código duplicado de cálculo de rectángulos.
2. **`LiquidGlassEffect.java` + `liquid_glass_shader.agsl`:**
   - Añadir clamping seguro de `uv` dentro de `[0, resolution]` para evitar artefactos en bordes sin `outset`.
   - Añadir parámetro opcional `specular_intensity` / `dispersion` controlado por `PatataGlassProfile` (desactivable en perfiles de bajo consumo).
3. **`DownscaleScrollableNoiseSuppressor.java`:**
   - Parametrizar `k` en modo Liquid Glass según `DevicePerformanceClass` (ej. `k = 1` en gama alta, `k = 2` en gama media para reducir a 1/4 el área de captura inicial sin perder calidad visual apreciable tras el downscale 4x4).
   - Evaluar activación selectiva de `allowNoiseSuppress = true` en listas con texto pequeño.
4. **`PatataConfig.java`:** Diferenciar soporte de *Blur GPU* (API 31+) y *Refracción AGSL* (API 33+) en UI/ajustes (`PatataSettingsActivity`), evitando prometer refracción en Android 12.
