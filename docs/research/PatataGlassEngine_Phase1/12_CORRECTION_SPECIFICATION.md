# 12 — Especificación Técnica de Correcciones (Para Autorización de Fase 2)

**IMPORTANTE:** Ninguna de estas correcciones ha sido aplicada. Este documento sirve como especificación exacta para la Fase 2.

---

## 1. Corrección `PGE-P1-001` (P1) — `BlurredBackgroundSourceBitmap.java`

- **Líneas 55-68 (`draw`):** Eliminar `matrixForDraw` (código muerto). Mantener `bitmapShader.setLocalMatrix(bitmapMatrix);`.
- **Líneas 83-95 (`beginRecording`):**
```java
public Canvas beginRecording(int width, int height, float scale) {
    if (width <= 0 || height <= 0 || scale <= 0f) {
        throw new IllegalArgumentException("Invalid recording dimensions");
    }
    final int bitmapWidth = Math.max(1, Math.round(width / scale));
    final int bitmapHeight = Math.max(1, Math.round(height / scale));
    if (bitmapInternal == null
            || bitmapInternal.isRecycled()
            || bitmapInternal.getWidth() != bitmapWidth
            || bitmapInternal.getHeight() != bitmapHeight) {
        bitmapInternal = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888);
    } else {
        bitmapInternal.eraseColor(0);
    }

    final Canvas canvas = new Canvas(bitmapInternal);
    canvas.scale((float) bitmapWidth / width, (float) bitmapHeight / height);
    return canvas;
}
```
- **Riesgo de la corrección:** Mínimo. Corrige la deformación `120x120` en `WallpaperBitmapProvider.java:58` y protege cualquier uso futuro con `scale != 1`.

---

## 2. Corrección `PGE-P1-004` (P1) — `GlassEngine.java` y `BaseFragment.java`

- **En `GlassEngine.java`:**
  1. Hacer `registerDrawable(View, BlurredBackgroundDrawable)` **idempotente** (reemplazar o ignorar si `view` ya está registrada).
  2. Añadir `unregisterDrawable(@NonNull View view)`.
  3. Añadir `destroy()` que llame a `setRoot(null)` y limpie `viewPositionStates`, `themedSourceColorStates`, `additionalInvalidationCondition` y `glassInvalidationListener`.
  4. En `checkDrawablePositionsIfNeeded()`, evitar retener vistas que hayan sido desadjuntadas permanentemente si se registraron con auto-limpieza o purgar referencias débiles nulas.
- **En `BaseFragment.java`:** Llamar a `glassEngine.destroy()` en `onFragmentDestroy()`.
- **Riesgo de la corrección:** Bajo. Debe verificarse que vistas temporalmente desadjuntadas (ej. transición de páginas en `ViewPager`) no pierdan su registro si vuelven a adjuntarse.

---

## 3. Corrección `PGE-P1-003` (P3) — `BlurredBackgroundDrawableRenderNode.java`

- **Línea 132:** Cambiar `c.save();` por `c.restore();`.
- **Riesgo de la corrección:** Nulo (empareja el `c.save()` de la línea 115).

---

## 4. Preparación `PGE-P1-005` / `PGE-P1-006` (P2) — Para Diseño de `PatataGlassEngine`

- Añadir constructor o setter en `DownscaleScrollableNoiseSuppressor` para factor de captura adaptativo (`k = 1` vs `k = 2`), ajustando `renderNodesForGlass.setScale(4 / k, 4 / k)` para mantener constante la resolución de salida del blur (`1/4`).
- Añadir `clamp(uv, float2(0.5), resolution - float2(0.5))` en `liquid_glass_shader.agsl`.
- Separar en `PatataConfig` el soporte de **Blur GPU (API 31+)** y **Refracción AGSL (API 33+)**.
