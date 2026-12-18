# 05 — Validación Estática y Matriz de Casos

**Nota:** No se ejecutó compilación ni pruebas en dispositivo en esta fase (compilación manual a cargo del usuario). Todas las verificaciones siguientes son de análisis estático y revisión de código.

---

## 1. Validación Estática de `PGE-P1-001` (`BlurredBackgroundSourceBitmap`)

- Ancho y alto calculados con `Math.max(1, Math.round(dim / scale))` → sin dimensiones cero ni negativas.
- Parámetros inválidos (`<= 0`, `NaN`, `Infinite`) rechazados explícitamente con `IllegalArgumentException`.
- Comparación de caché corregida (`getWidth() != bitmapWidth || getHeight() != bitmapHeight`).
- `canvas.scale((float) bitmapWidth / width, (float) bitmapHeight / height)` conserva proporciones exactas en `scale = 1`, `scale = 0.5`, `scale = 2` y `scale = 0.75`.
- `draw(...)` mantiene `bitmapShader.setLocalMatrix(bitmapMatrix)` sin alterar el sistema de coordenadas del padre.

---

## 2. Validación Estática de `PGE-P1-004` (`GlassEngine` + `BaseFragment` + `EmojiView`)

| Caso de Prueba Conceptual | Resultado Verificado en Código |
|---|---|
| 1. Registrar el mismo `(view, drawable)` dos veces | `state.drawable == drawable && state.view == view` → retorna sin duplicar. |
| 2. Registrar dos drawables diferentes en la misma `View` (`ActionBar`) | `state.drawable != drawable` → ambos permanecen registrados. |
| 3. Eliminar uno con `unregisterDrawable(d1)` | Elimina solo `d1`, marca `positionsDirty = true`, `d2` intacto. |
| 4. Eliminar un drawable inexistente o `null` | Bucle sin coincidencia / retorno temprano; cero excepciones. |
| 5. Eliminar dos veces el mismo drawable | Segunda llamada no encuentra coincidencia; idempotente. |
| 6. Llamar `destroy()` dos veces | Segunda llamada retorna por `if (destroyed) return;`. |
| 7. Registrar drawable tras `destroy()` | `if (destroyed) return;` ignora el registro. |
| 8. Recrear vista en `BaseFragment` (`clearViews()` → `createView()`) | `clearViews()` limpia vistas y `rootView`, pero mantiene `destroyed == false` y listeners/merger; `onViewCreated()` re-asigna `setRoot(view)` correctamente. |
| 9. Reconstruir `EmojiView` (`setBlurredBackgroundDrawableFactory`) | `unregisterBackgroundDrawable()` elimina los 4 drawables anteriores antes de registrar los nuevos. |
| 10. Separar y re-adjuntar vista (`ViewOnPostDrawListener`) | `ViewOnPostDrawListener` desengancha en `onViewDetachedFromWindow` y re-engancha en `onViewAttachedToWindow` sin pérdida de registro en `GlassEngine`. |

---

## 3. Pruebas Físicas Pendientes para el Usuario (S20 FE y Tab S10 FE)

1. Abrir un chat con fondo `Drawable` personalizado (`WallpaperBitmapProvider`) y verificar ausencia de deformación vertical.
2. Abrir/cerrar `EmojiView` y cambiar tema en vivo repetidamente.
3. Abrir/cerrar `ChannelAdminLogActivity` y navegar en `DialogsActivity` / `ChatActivity` para confirmar estabilidad visual sin regresiones.
