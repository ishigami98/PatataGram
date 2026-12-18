# 00 — Executive Summary: PatataGlassEngine Fase 0 Audit

**Proyecto:** PatataGram (fork de Telegram Android 13.0.2, `7175`/`7177`)  
**Rama:** `yulexgram-dev`  
**Alcance:** Auditoría técnica integral de solo lectura sobre `blur3`, `GlassEngine`, `LiquidGlassEffect`, `liquid_glass_shader.agsl`, `PatataConfig`, `LiteMode` y consumidores UI.

---

## 1. Hallazgo Principal

`VERIFICADO` PatataGram **ya posee** una infraestructura moderna de renderizado de cristal y desenfoque acelerado por GPU heredada de la base Telegram 13.0.2 y conectada parcialmente a los ajustes propios de PatataGram:

1. **Motor `blur3` (`org.telegram.ui.Components.blur3`):** 27 clases que implementan captura de fondo (`IBlur3Capture`, `ViewGroupPartRenderer`), supresión de ruido y downsampling por `RenderNode` (`DownscaleScrollableNoiseSuppressor`), caching por hash (`IBlur3Hash`, `Blur3HashImpl`, `RenderNodeWithHash`), fuentes (`BlurredBackgroundSource*`), drawables (`BlurredBackgroundDrawable*`) y proveedores de color (`BlurredBackgroundProviderImpl`).
2. **Motor `GlassEngine` (`org.telegram.utils.glass`):** 3 clases (`GlassEngine`, `GlassPositionsArray`, `GlassPositionsMerger`) ya instanciadas en `BaseFragment` (`BaseFragment.java:259`), aunque **solo conectadas en un subconjunto de consumidores** (como `ChannelAdminLogActivity` y `EmojiView`), mientras que pantallas principales como `DialogsActivity` y `ChatActivity` gestionan su propio ciclo de invalidación manualmente.
3. **Shader AGSL y refracción real (`LiquidGlassEffect` + `liquid_glass_shader.agsl`):** Implementación nativa en API 33+ mediante `RuntimeShader` y `RenderEffect.createRuntimeShaderEffect(shader, "img")`, aplicando un SDF de rectángulo con radios independientes por esquina y refracción física (`refract(...)`) en el borde (`thickness`), más composición `srcOver` con color premultiplicado.
4. **Control PatataGram (`PatataConfig` + `PatataSettingsActivity` + `LiteMode`):** PatataGram ya expone `KEY_LIQUID_GLASS_ENABLED` (`PatataConfig.java:88`), `isLiquidGlassSupported()` (API 31+, `PatataConfig.java:706-708`), y sincronización bidireccional con `LiteMode.FLAG_LIQUID_GLASS` (`1 << 18`, `LiteMode.java:44`).

---

## 2. Conclusión Arquitectónica

- **No debemos crear un motor separado desde cero.** `PatataGlassEngine` debe construirse **como evolución y unificación** sobre `blur3` + `GlassEngine` + `LiquidGlassEffect`.
- **Diferencia de versiones Android crítica (`VERIFICADO`):**
  - `DownscaleScrollableNoiseSuppressor` y `RenderNodeEffects` requieren **API 31+** (`Build.VERSION_CODES.S`).
  - `LiquidGlassEffect` (`RuntimeShader` + `createRuntimeShaderEffect`) requiere **API 33+** (`Build.VERSION_CODES.TIRAMISU`).
  - `PatataConfig.isLiquidGlassSupported()` devuelve `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` (API 31+), por lo que en API 31–32 se activa el modo Glass de `DownscaleScrollableNoiseSuppressor` (blur débil 6dp + saturación x3), pero **sin refracción AGSL** (`BlurredBackgroundDrawableViewFactory.java:100`).
- **Bugs reales detectados en el código base (`VERIFICADO`):**
  1. `BlurredBackgroundSourceBitmap.java:85-86`: `beginRecording(width, height, scale)` calcula `bitmapHeight = Math.round(width / scale)` usando `width` en lugar de `height` y compara `bitmapInternal.getWidth() != bitmapHeight`.
  2. `BlurredBackgroundSourceBitmap.java:65`: `draw(...)` actualiza `matrixForDraw` con `postTranslate(left, top)` pero pasa `bitmapMatrix` a `bitmapShader.setLocalMatrix(bitmapMatrix)`.
  3. `BlurredBackgroundDrawableRenderNode.java:132`: llama a `c.save()` antes de `renderNodeFill.endRecording()` sin un `c.restore()` emparejado (funciona porque `endRecording()` cierra el estado, pero es asimétrico).
  4. `BlurredBackgroundDrawableViewFactory.java:113-115` y `GlassEngine.java:56-58`: `GlassEngine.viewPositionStates` almacena referencias fuertes a `View` y `BlurredBackgroundDrawable` sin método `unregister` ni limpieza automática al hacer `detach`.

---

## 3. Índice de Informes

- `01_REPOSITORY_BASELINE.md` — Estado Git exacto y archivos previos preservados.
- `02_THIRD_PARTY_VS_LOCAL_FINDINGS.md` — Qué existe realmente frente a capacidades esperadas de Liquid Glass.
- `03_BLUR3_ARCHITECTURE_OVERVIEW.md` — Arquitectura end-to-end del pipeline `blur3`.
- `04_BLUR3_CORE_COMPONENTS.md` — Análisis detallado de las 27 clases de `blur3` y 3 de `org.telegram.utils.glass`.
- `05_LIQUID_GLASS_SHADER_AND_EFFECT.md` — Análisis matemático y técnico de `LiquidGlassEffect.java` y `liquid_glass_shader.agsl`.
- `06_CAPTURE_AND_LIFECYCLE.md` — Captura (`IBlur3Capture`, `ViewGroupPartRenderer`), hashing y sincronización de frames.
- `07_NOISE_SUPPRESSION_AND_SCALING.md` — Análisis de `DownscaleScrollableNoiseSuppressor` y `RenderNodeEffects`.
- `08_CONSUMERS_INVENTORY.md` — Inventario completo de consumidores (`DialogsActivity`, `ChatActivity`, `MainTabsActivity`, `ActionBar`, etc.).
- `09_FALLBACKS_AND_ANDROID_VERSIONS.md` — Matriz de compatibilidad API 23–36 (Software, NinePatch, Bitmap, API 31, API 33+).
- `10_THEMING_AND_COLOR_SYSTEM.md` — `BlurredBackgroundProviderImpl`, `BlurredBackgroundColorProviderThemed` y temas de PatataGram.
- `11_PERFORMANCE_AND_MEMORY_AUDIT.md` — Análisis estático de rendimiento, memoria GPU/RenderNode y leaks potenciales.
- `12_LIMITATIONS_AND_TECHNICAL_DEBT.md` — Bugs verificados, deuda técnica y cuellos de botella.
- `13_PATATAGLASSENGINE_REQUIREMENTS.md` — Requisitos funcionales, visuales y de estabilidad para `PatataGlassEngine`.
- `14_PATATAGLASSENGINE_TARGET_ARCHITECTURE.md` — Diseño de arquitectura objetivo sobre `blur3` + `GlassEngine`.
- `15_TABLET_AND_ADAPTIVE_UI_STRATEGY.md` — Estrategia para tablets, split-screen, `rightSlidingDialogContainer` y ventanas.
- `16_MIGRATION_AND_ROLLOUT_PLAN.md` — Plan incremental por fases (sin big-bang) con feature flags.
- `17_RISKS_AND_VERIFICATION_MATRIX.md` — Riesgos técnicos, mitigaciones y matriz de verificación en dispositivo.
- `18_FINAL_RECOMMENDATIONS.md` — Dictamen final y respuestas directas a las preguntas de Fase 0.
