# 02 — Validación Forense: `BlurredBackgroundSourceBitmap` (Dimensiones)

**ID:** `PGE-P1-001`  
**Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/source/BlurredBackgroundSourceBitmap.java`  
**Método:** `beginRecording(int width, int height, float scale)` (líneas 83-95)  
**Clasificación:** **P1 — Alto (BUG CONFIRMADO)** | **Certeza:** `VERIFICADO`

---

## 1. Evidencia Exacta en Código

```java
// BlurredBackgroundSourceBitmap.java:79-100
public Canvas beginRecording(int width, int height) {
    return beginRecording(width, height, 1);
}

public Canvas beginRecording(int width, int height, float scale) {
    final int bitmapWidth = Math.round(width / scale);
    final int bitmapHeight = Math.round(width / scale);
    if (bitmapInternal == null || bitmapInternal.isRecycled() || bitmapInternal.getWidth() != bitmapHeight || bitmapInternal.getHeight() != bitmapHeight) {
        bitmapInternal = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888);
    } else {
        bitmapInternal.eraseColor(0);
    }

    final Canvas canvas = new Canvas(bitmapInternal);
    canvas.scale((float) width / bitmapWidth, (float) height / bitmapHeight);
    return canvas;
}
```

### Llamador Real Verificado (`WallpaperBitmapProvider.java:57-65`)
Cuando el fondo del chat es un `Drawable` genérico (ni `ColorDrawable`, ni `MotionBackgroundDrawable`, ni `BitmapDrawable`, ni `ChatBackgroundDrawable`):
```java
Canvas canvas = sourceBitmap.beginRecording(120, 160);
tmpRect.set(drawable.getBounds());
drawable.setBounds(0, 0, 120, 160);
drawable.draw(canvas);
drawable.setBounds(tmpRect);
sourceBitmap.endRecording();
```

---

## 2. Análisis Geométrico por Escenarios (`VERIFICADO`)

| Escenario | `bitmapWidth` | `bitmapHeight` (Bug) | Dimensiones reales creadas | Escala aplicada al `Canvas` | Resultado real |
|---|---|---|---|---|---|
| 1. Cuadrada (`120x120`, `scale=1`) | `120` | `120` | `120x120` | `(1.0, 1.0)` | Correcto por coincidencia (`width == height`). |
| 2. Horizontal (`160x120`, `scale=1`) | `160` | `160` | `160x160` | `(1.0, 0.75)` | **Deformación:** comprime verticalmente 25% y desperdicia `160x40` px de RAM. |
| 3. Vertical (`120x160`, `scale=1`, **caso real `WallpaperBitmapProvider`**) | `120` | `120` | `120x120` | `(1.0, 1.3333)` | **Deformación / pérdida de resolución vertical:** estira el eje Y 1.333x dentro de un bitmap cuadrado `120x120`, y `BitmapShader` luego mapea ese bitmap `120x120` en `buildCenterCropMatrix` esperando relación `120:160`. |
| 4. No múltiplo de escala (`100x150`, `scale=3`) | `33` | `33` | `33x33` | `(3.03, 4.54)` | Relación de aspecto rota. |
| 5. Escala fraccionaria (`120x160`, `scale=1.5f`) | `80` | `80` | `80x80` | `(1.5, 2.0)` | Misma distorsión de aspecto. |
| 6. Ancho cambia (`120x160` → `140x160`) | `140` | `140` | `140x140` | Reasigna bitmap | Reasigna correctamente solo porque `bitmapHeight` copió `width`. |
| 7. Altura cambia (`120x160` → `120x200`) | `120` | `120` | Reutiliza `120x120` | `(1.0, 1.6667)` | **Reutilización incorrecta:** como `bitmapHeight` ignora `height`, **nunca reasigna** el bitmap aunque `height` cambie de 160 a 1000. |

---

## 3. Consecuencias Demostradas

- **Deformación de aspecto (`VERIFICADO`):** `canvas.scale((float) width / bitmapWidth, (float) height / bitmapHeight)` compensa el tamaño lógico al grabar, pero al crear `bitmapInternal` cuadrado (`width x width`), pierde resolución en el eje Y (cuando `height > width`) o desperdicia memoria (cuando `width > height`), y `buildCenterCropMatrix` asume `bitmap.getWidth() / bitmap.getHeight()` real del contenido.
- **Reutilización errónea al cambiar solo `height` (`VERIFICADO`):** `bitmapInternal.getWidth() != bitmapHeight` compara el ancho real con el alto erróneo, ignorando cambios exclusivos de altura.
- **Guardas ausentes (`VERIFICADO`):** Si `width <= 0`, `height <= 0` o `scale <= 0`, `Bitmap.createBitmap(0, ...)` lanzaría `IllegalArgumentException`.

---

## 4. Propuesta de Corrección (Sin Aplicar)

```java
public Canvas beginRecording(int width, int height, float scale) {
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
    canvas.scale((float) bitmapWidth / width, (float) bitmapHeight / height); // Nota: verificar escala inversa!
    return canvas;
}
```
**ATENCIÓN CRÍTICA SOBRE `canvas.scale` (`VERIFICADO`):**  
Observando la línea 93 original:
`canvas.scale((float) width / bitmapWidth, (float) height / bitmapHeight);`
Si `width = 120`, `scale = 2`, entonces `bitmapWidth = 60`. El llamador dibuja en `[0, 120]` sobre un bitmap de tamaño `[0, 60]`. Si escalamos por `width / bitmapWidth = 2.0`, el dibujo `[0, 120]` se multiplicará por 2 y ocupará `[0, 240]` (¡4x fuera del bitmap!). Para que `[0, width]` quepa en `[0, bitmapWidth]`, la escala debe ser `(float) bitmapWidth / width` (o `1f / scale`) — exactamente como hace `DownscaleScrollableNoiseSuppressor.beginRecordingRect` en línea 509 (`c.scale(1f / k, 1f / k)`).  
Cuando `scale = 1` (`WallpaperBitmapProvider`), ambos dan `1.0f`, por lo que el bug de `canvas.scale` queda oculto hasta que alguien use `scale != 1`.

### Pruebas de Validación
- Test unitario / instrumentado con `beginRecording(120, 160, 1f)`: verificar `getBitmap().getWidth() == 120` y `getHeight() == 160`.
- Test con `beginRecording(120, 160, 2f)`: verificar bitmap `60x80` y que un rectángulo dibujado en `(0, 0, 120, 160)` rellena exactamente `(0, 0, 60, 80)` sin recorte ni desplazamiento.
- Test de cambio de altura (`120x160` → `120x200`): verificar que `bitmapInternal` se recrea con `120x200`.
