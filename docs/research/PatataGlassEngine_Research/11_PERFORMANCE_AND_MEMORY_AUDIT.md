# 11 — Auditoría Estática de Rendimiento y Memoria

`VERIFICADO` (análisis estático de código; sin benchmarks en dispositivo en Fase 0, marcados como `NO VERIFICABLE` sin ejecución).

---

## 1. Coste por Frame y Presupuesto GPU

1. **Captura a resolución completa (`k = 1`) en modo Liquid Glass:**
   - En `DownscaleScrollableNoiseSuppressor.java:41`, cuando `isLiquidGlassEnabled == true`, `k = 1`. Cada `SourcePart` graba la lista/fondo en su `renderNode` a resolución nativa 1:1 antes de escalar a `1/4` (`renderNodesForGlass`) y `1/8` (`renderNodesForBlur`).
   - En `ChatActivity`, donde hay wallpaper + burbujas + medios + stickers animados, grabar a 1:1 durante scroll rápido puede aumentar el tiempo de `beginRecording`/`endRecording` y el tráfico de textura en GPU.
2. **Recreación de `RenderEffect` en `LiquidGlassEffect.update`:**
   - `LiquidGlassEffect.java:98` llama a `node.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "img"))` cada vez que algún uniform cambia más de `0.1f` (incluyendo `center` o `size` durante animaciones de expansión de la barra o `ActionBar`).
   - `HIPÓTESIS`: En dispositivos con driver Vulkan/Skia lento al compilar/actualizar `RuntimeShader` o `RenderNode`, animar `bounds` cada frame puede causar caídas de frame si muchos drawables animan tamaño simultáneamente. Requiere perfilado con `dumpsys gfxinfo` en Fase 1 (`NO VERIFICABLE` estáticamente).
3. **Doble pasada en `BlurredBackgroundDrawableRenderNode`:**
   - `renderNodeFill` ejecuta el shader AGSL sobre la salida de `DownscaleScrollableNoiseSuppressor`, y `renderNode` compone `renderNodeFill` + clip + strokes.
   - Adicionalmente, `boundProps.drawShadows` dibuja sombra fuera del `renderNode` usando `paintShadow.setShadowLayer(...)` en `BlurredBackgroundDrawableRenderNode.java:189-192` cuando `shadowColor != 0` (modo claro). `setShadowLayer` en rutas dinámicas puede ser costoso en algunos GPUs móviles si no está respaldado por `NinePatchDrawable`.

---

## 2. Memoria y Posibles Fugas (Leaks)

1. **`GlassEngine.viewPositionStates` (`GlassEngine.java:48, 56-58`):**
   - `ArrayList<ViewPositionState>` guarda referencias **fuertes** a `View` y `BlurredBackgroundDrawable`.
   - `BlurredBackgroundDrawableViewFactory.create(...)` añade cada vista/drawable a `engine.registerDrawable(view, drawable)` (`BlurredBackgroundDrawableViewFactory.java:113-115`), pero **`GlassEngine` no tiene método `unregister` ni limpia vistas detached/destruidas**.
   - Aunque `BaseFragment` tiene un `GlassEngine` por fragmento (por lo que muere con el fragmento), vistas de vida larga como `EmojiView` o celdas recicladas que llamen a `create(...)` repetidamente acumularán entradas en `viewPositionStates`!
2. **`BlurredBackgroundDrawable.tmpPath` estático (`BlurredBackgroundDrawable.java:363-381`):**
   - `private static Path tmpPath = new Path();` es seguro solo porque toda la UI corre en el hilo principal, pero no es thread-safe si algún drawable se mide fuera del main thread.
3. **Reutilización sin asignaciones en `GlassPositionsArray` (`VERIFICADO`):**
   - `GlassPositionsArray` y `GlassPositionsMerger` operan in-place sin asignaciones por frame una vez alcanzada la capacidad máxima.
