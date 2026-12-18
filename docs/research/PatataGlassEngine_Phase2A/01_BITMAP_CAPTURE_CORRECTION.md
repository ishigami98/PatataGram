# 01 — Corrección `PGE-P1-001`: `BlurredBackgroundSourceBitmap`

**Archivo modificado:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/source/BlurredBackgroundSourceBitmap.java`

---

## 1. Cambios Realizados

1. **`beginRecording(int width, int height, float scale)`:**
   - Añadida validación de parámetros (`width <= 0 || height <= 0 || scale <= 0f || Float.isNaN(scale) || Float.isInfinite(scale)`).
   - `bitmapWidth = Math.max(1, Math.round(width / scale))`
   - `bitmapHeight = Math.max(1, Math.round(height / scale))` (antes usaba `width`).
   - Condición de recreación corregida: `bitmapInternal.getWidth() != bitmapWidth || bitmapInternal.getHeight() != bitmapHeight`.
   - Escala corregida: `canvas.scale((float) bitmapWidth / width, (float) bitmapHeight / height)`.
2. **`draw(Canvas, float left, float top, float right, float bottom)`:**
   - Eliminado `matrixForDraw` (código muerto que no se pasaba a `setLocalMatrix`). Se mantiene `bitmapShader.setLocalMatrix(bitmapMatrix)` porque `bitmapMatrix` ya está en coordenadas del contenedor padre, coincidiendo con `drawRect(left, top, right, bottom)`.

---

## 2. Verificación Matemática Completa

| Caso | Ancho (`w`) | Alto (`h`) | Escala (`s`) | `bitmapWidth` | `bitmapHeight` | `canvas.scale(sx, sy)` | Mapeo final `(w, h) * (sx, sy)` |
|---|---:|---:|---:|---:|---:|---|---|
| Cuadrado | 500 | 500 | 1.0 | 500 | 500 | `(1.0, 1.0)` | `(500, 500)` exacto |
| Horizontal | 900 | 400 | 1.0 | 900 | 400 | `(1.0, 1.0)` | `(900, 400)` exacto |
| Vertical | 400 | 900 | 1.0 | 400 | 900 | `(1.0, 1.0)` | `(400, 900)` exacto |
| Horizontal reducido | 900 | 400 | 0.5 | 1800 | 800 | `(2.0, 2.0)` | `(1800, 800)` exacto |
| Vertical reducido | 400 | 900 | 0.5 | 800 | 1800 | `(2.0, 2.0)` | `(800, 1800)` exacto |
| Horizontal ampliado | 900 | 400 | 2.0 | 450 | 200 | `(0.5, 0.5)` | `(450, 200)` exacto |
| Fraccionario | 853 | 479 | 0.75 | 1137 | 639 | `(1137/853 ≈ 1.3329, 639/479 ≈ 1.3340)` | `(1137, 639)` exacto (desviación por redondeo < 0.09%) |
| `WallpaperBitmapProvider` | 120 | 160 | 1.0 | 120 | 160 | `(1.0, 1.0)` | `(120, 160)` (antes era `120x120`) |
