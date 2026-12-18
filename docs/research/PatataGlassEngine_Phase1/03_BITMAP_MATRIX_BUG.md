# 03 — Validación Forense: `BlurredBackgroundSourceBitmap` (Matriz)

**ID:** `PGE-P1-002`  
**Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/source/BlurredBackgroundSourceBitmap.java`  
**Método:** `draw(Canvas canvas, float left, float top, float right, float bottom)` (líneas 58-68)  
**Clasificación:** **P3 — Bajo (DEUDA TÉCNICA / HIPÓTESIS DE BUG DESCARTADA)** | **Certeza:** `VERIFICADO`

---

## 1. Evidencia y Flujo Completo de Coordenadas (`VERIFICADO`)

```java
// BlurredBackgroundSourceBitmap.java:55-68
private final Matrix matrixForDraw = new Matrix();

@Override
public void draw(Canvas canvas, float left, float top, float right, float bottom) {
    if (bitmap == null || bitmap.isRecycled() || bitmapShader == null) {
        return;
    }

    matrixForDraw.set(bitmapMatrix);
    matrixForDraw.postTranslate(left, top);
    bitmapShader.setLocalMatrix(bitmapMatrix);

    canvas.drawRect(left, top, right, bottom, bitmapPaint);
}
```

### ¿Cómo se construye `bitmapMatrix`?
En `WallpaperBitmapProvider` + `ChatActivity.onMeasure` (`ChatActivity.java:18376-18378`) y `ChannelAdminLogActivity.onMeasure` (`1010-1012`):
- Se llama a `setParentSize(widthSize, heightSize, 0)`, que ejecuta `buildCenterCropMatrix(bitmapMatrix, bitmapW, bitmapH, parentW, parentH, 0)`.
- `bitmapMatrix` mapea píxeles del bitmap al sistema de coordenadas **del padre/fragmento completo** `[0, parentW] x [0, parentH]`.

### ¿Cómo llaman los consumidores a `BlurredBackgroundSourceBitmap.draw(canvas, left, top, right, bottom)`?
1. **`BlurredBackgroundDrawableRenderNode.updateDisplayList()`** (`líneas 109-131`):
   - `sL = boundProps.boundsWithPadding.left + offsetX` (coordenada X del drawable en el **padre**).
   - `sT = boundProps.boundsWithPadding.top + offsetY` (coordenada Y del drawable en el **padre**).
   - `c.translate(-sL, -sT);` (mueve el origen del `RenderNode` a `(sL, sT)` del padre).
   - `source.draw(c, sL, sT, sR, sB);` (vía `BlurredBackgroundSourceRenderNode.underSource`).
2. **`BlurredBackgroundDrawable.drawSourceAny()`** (`líneas 625-643`):
   - `canvas.translate(boundsWithPadding.left, boundsWithPadding.top);`
   - `canvas.translate(-sL, -sT);`
   - `source.draw(canvas, sL, sT, sR, sB);`

### Por qué la hipótesis de Fase 0 era INCORRECTA (`VERIFICADO`)
En el momento de `canvas.drawRect(left, top, right, bottom, bitmapPaint)`:
- `left, top, right, bottom` son `(sL, sT, sR, sB)` en **coordenadas del padre**, y `canvas` está trasladado por `(-sL, -sT)`.
- Por tanto, `BitmapShader` evalúa la matriz local en **coordenadas del padre** `(sL..sR, sT..sB)`.
- `bitmapMatrix` ya está en **coordenadas del padre**.
- Si se hubiera pasado `matrixForDraw` (`bitmapMatrix` + `postTranslate(sL, sT)`), el wallpaper se habría **desplazado doblemente** por `(+sL, +sT)`, quedando desalineado respecto al fondo del chat!
- En contraste, `BlurredBackgroundDrawable.drawSourceBitmap()` (`líneas 705-710`) dibuja `boundProps.draw(canvas, backgroundBitmapPaint)` en coordenadas locales `[0, w] x [0, h]`, y por eso allí sí hace `bitmapShaderMatrix.postTranslate(-sourceOffsetX, -sourceOffsetY)`.

---

## 2. Conclusión y Propuesta Mínima

- **Clasificación:** No es un bug visual en `bitmapShader.setLocalMatrix(bitmapMatrix)`. El bug real es **código muerto** (`matrixForDraw` se calcula en cada `draw()` sin usarse).
- **Corrección recomendada (limpieza P3):** Eliminar `matrixForDraw`, `matrixForDraw.set(bitmapMatrix)` y `matrixForDraw.postTranslate(left, top)` en `BlurredBackgroundSourceBitmap.draw(...)` para evitar operaciones de `Matrix` inútiles por frame. **No** sustituir `bitmapMatrix` por `matrixForDraw`.
