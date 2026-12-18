# 03 — Arquitectura Actual de `blur3` (End-to-End)

`VERIFICADO` La arquitectura de `blur3` separa claramente **cuatro responsabilidades**: captura del contenido subyacente, procesamiento/desenfoque en GPU, distribución como `BlurredBackgroundSource`, y consumo mediante `BlurredBackgroundDrawable`.

---

## 1. Flujo de Datos Completo

```text
[1. CAPTURA]
  Lista / Fondo / Wallpaper (IBlur3Capture / ViewGroupPartRenderer / RenderNodeWithHash.Renderer)
        │
        ▼ (solo regiones visibles fusionadas: RectF[] o GlassPositionsArray)
[2. PROCESAMIENTO GPU (API 31+)]
  DownscaleScrollableNoiseSuppressor
    ├── SourcePart.renderNode (grabación 1/k del contenido bajo cada rectángulo)
    ├── DownscaledRenderNode ("glass", scale=4x4, blur=6dp + SaturationX3)  [si FLAG_LIQUID_GLASS]
    ├── DownscaledRenderNode ("blur",  scale=8x8, blur=38.34dp o 40dp)
    └── resultRenderNodes[0..1] (composición de todos los SourcePart)
        │
        ▼
[3. FUENTES (BlurredBackgroundSource)]
  ├── BlurredBackgroundSourceRenderNode (API 29+, delega a RenderNode o NoiseSuppressor.drawInline)
  ├── BlurredBackgroundSourceBitmap     (fallback o wallpaper pre-blurred)
  ├── BlurredBackgroundSourceColor      (fallback sólido o API < 31 sin chatBlur)
  └── BlurredBackgroundSourceWrapped    (proxy intercambiable en tiempo de ejecución)
        │
        ▼ (creado vía BlurredBackgroundDrawableViewFactory)
[4. CONSUMO (BlurredBackgroundDrawable)]
  ├── BlurredBackgroundDrawableRenderNode (API 29+)
  │     ├── renderNodeFill -> [API 33+ opcional: LiquidGlassEffect (liquid_glass_shader.agsl)]
  │     └── renderNode     -> clipToOutline + backgroundColor + strokeTop/Bottom + shadow
  └── BlurredBackgroundDrawableSource (drawSourceColor vía NinePatch / drawSourceBitmap / drawSourceAny)
```

---

## 2. Mecanismos de Coordinación de Posición

Existen **dos mecanismos paralelos** en el código actual:

1. **Mecanismo Legacy / Directo de `BlurredBackgroundDrawableViewFactory` (`BlurredBackgroundDrawableViewFactory.java:117-126`):**
   - `ViewPositionWatcher` escucha `ViewTreeObserver.OnPreDrawListener`.
   - Cuando la vista se mueve respecto al `parent`, llama a `drawable.setSourceOffset(pos.left, pos.top)` e invalida la vista.
   - `BlurredBackgroundDrawableRenderNode.onSourceRelativePositionChanged(...)` llama a `source.dispatchOnDrawablesRelativePositionChange()`.
   - En `ChatActivity`, ese callback dispara `invalidateMergedVisibleBlurredPositionsAndSourcesPositions()`, que recalcula el bounding box fusionado (`RectFMergeBounding.mergeOverlapping`) y actualiza `scrollableViewNoiseSuppressor`.

2. **Mecanismo Nuevo `GlassEngine` (`GlassEngine.java` + `BaseFragment.java:259`):**
   - `BaseFragment` crea `protected final GlassEngine glassEngine = new GlassEngine()` y lo enlaza en `onViewCreated` (`glassEngine.setRoot(view)`).
   - `GlassEngine` usa `ViewOnPostDrawListener` (`onPostDraw`) para detectar cambios de scroll (`addScrolledView`), cambios de posición de todos los drawables registrados (`registerDrawable`), cambios de color en fuentes temáticas (`addColorSource`) y condiciones adicionales.
   - Agrupa rectángulos con `GlassPositionsMerger` y notifica a `GlassInvalidationListener.onGlassInvalidated(flags)`.
   - Actualmente está adoptado en `ChannelAdminLogActivity` y `EmojiView`, pero **no** en `DialogsActivity`, `ChatActivity` ni `MainTabsActivity`.
