# 12 — Limitaciones, Bugs Verificados y Deuda Técnica

---

## 1. Bugs Reales Detectados en `blur3` (`VERIFICADO`)

1. **`BlurredBackgroundSourceBitmap.java:85-86` (Bug de dimensiones en `beginRecording`):**
   ```java
   final int bitmapWidth = Math.round(width / scale);
   final int bitmapHeight = Math.round(width / scale); // BUG: usa width en lugar de height
   if (bitmapInternal == null || bitmapInternal.isRecycled() || bitmapInternal.getWidth() != bitmapHeight || bitmapInternal.getHeight() != bitmapHeight) {
   ```
   Crea un bitmap cuadrado `width x width` en lugar de `width x height` y compara `getWidth() != bitmapHeight`.

2. **`BlurredBackgroundSourceBitmap.java:63-65` (Bug de matriz en `draw`):**
   ```java
   matrixForDraw.set(bitmapMatrix);
   matrixForDraw.postTranslate(left, top);
   bitmapShader.setLocalMatrix(bitmapMatrix); // BUG: pasa bitmapMatrix en vez de matrixForDraw
   ```
   Ignora la traslación `(left, top)` calculada en `matrixForDraw`.

3. **`BlurredBackgroundDrawableRenderNode.java:132` (`c.save()` sin `c.restore()`):**
   ```java
   source.draw(c, sL, sT, sR, sB);
   c.save(); // BUG: debería ser c.restore()
   renderNodeFill.endRecording();
   ```

4. **`GlassEngine.java:56-58` (Sin desregistro ni limpieza de vistas):**
   `viewPositionStates` solo crece con `registerDrawable(...)` y nunca elimina vistas destruidas/desadjuntadas.

5. **`DownscaleScrollableNoiseSuppressor` constructor por defecto (`allowNoiseSuppress = false`):**
   `DialogsActivity` y `ChatActivity` llaman a `new DownscaleScrollableNoiseSuppressor()`, que fija `allowNoiseSuppress = false`. En ese modo, `onScrolled(dx, dy)` no aplica la traslación de compensación subpíxel (`DownscaleScrollableNoiseSuppressor.java:244`).

---

## 2. Deuda Técnica Arquitectónica (`VERIFICADO`)

- **Fragmentación entre `GlassEngine` y la invalidación manual:** `BaseFragment` ya tiene `glassEngine`, pero `DialogsActivity` (`blur3_InvalidateBlur`), `ChatActivity` (`invalidateMergedVisibleBlurredPositionsAndSourcesImpl`) y `MainTabsActivity` (`blur3_invalidateBlur`) no lo usan; solo `ChannelAdminLogActivity` y `EmojiView` están migrados.
- **Lente de `GlassTabsView` incompleta:** `GlassTabsView.java` declara `lensBounds`, `lensBoundsForeground`, `lensVisibility`, `lensPaint`, pero no dibuja ni aplica refracción a la lente activa.
- **Shaders y efectos limitados:** `liquid_glass_shader.agsl` carece de aberración cromática opcional, highlight especular Fresnel y protección de `uv` fuera de bordes cuando `outset` es pequeño.
- **Coexistencia con 19 consumidores legacy de `makeGlobalBlurBitmap`:** Diálogos (`AlertDialog`), menús (`ItemOptions`, `ScrimOptions`) y reproductores siguen tomando capturas síncronas/asíncronas a `Bitmap` en CPU (`stackBlurBitmap`) en vez de compartir un pipeline GPU unificado.
