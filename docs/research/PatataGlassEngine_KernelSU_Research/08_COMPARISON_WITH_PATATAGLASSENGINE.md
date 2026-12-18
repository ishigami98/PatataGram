# 08 — Comparación con PatataGlassEngine

| Capacidad | sKernelSU (Miuix + Compose) | PatataGlassEngine Actual (`blur3` + `GlassEngine`) | Brecha / Oportunidad Real |
|---|---|---|---|
| **Captura de fondo sin recursión** | `layerBackdrop` en `HorizontalPager` | `IBlur3Capture` + `DownscaleScrollableNoiseSuppressor` + `BlurredBackgroundSourceRenderNode` | **Ya resuelto en PatataGram** (incluso con downsampling adaptativo `k` y hash incremental). |
| **Realce de saturación (`Vibrancy`)** | `colorControls(saturation = 1.5f)` | `RenderNodeEffects.getSaturationX3RenderEffect()` (`3.0f`) | **Ya resuelto en PatataGram.** |
| **Refracción SDF en bordes** | `Lens.kt` (gradiente analítico + `circleMap`) | `LiquidGlassEffect.java` + `liquid_glass_shader.agsl` (ley de Snell + SDF 4 radios) | **Ya existe en PatataGram**; mejorable con `clamp(uv)` y dispersión/rim opcional. |
| **Perfiles de calidad** | Binario (`isBlurEnabled` / `isRuntimeShaderSupported`) | `FULL`, `FROST`, `TINT` (`PatataGlassConfig` + `PatataCapturePolicy`) | **PatataGram es superior** en granularidad y ahorro. |
| **Lente móvil interactiva entre pestañas** | `FloatingBottomBar` + `CombinedBackdrop` (refracta fondo + capa acento) | `GlassTabsView.java` tiene campos `lensBounds`, `lensVisibility`, `lensPaint`, **pero aún sin renderizado ni shader** | **Oportunidad real de mejora** en `MainTabsActivity` / `GlassTabsView`. |
| **Física de resorte y squash/stretch** | `DampedDragAnimation` | `SpringAnimation` disponible vía `androidx.dynamicanimation` (ya en `build.gradle`), no conectado a lente | **Oportunidad real de mejora** en `GlassTabsView`. |
| **Sombra interna + highlight táctil + rim especular** | `InnerShadow`, `InteractiveHighlight`, `EdgeStroke` | Solo `strokeTop`/`strokeBottom` planos y sombra externa | **Oportunidad real de mejora** en `FULL` (Fase 3C/4). |
