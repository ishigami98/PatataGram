# 03 — UV Coordinates

## 1. Mapeo `contentView` -> `lensFillNode` -> Shader UV
1. En `MainTabsLayout.drawFloatingLens`:
   - La lente calcula su rectángulo local en `tabsView` (`localL, localT, localR, localB`) incluyendo la protrusión (`extraWidth`, `extraTop`, `extraBottom`) y `lensRubberBandX`.
   - Suma `(offsetX, offsetY)` de `tabsView` dentro de `contentView` para obtener `(l, t, r, b)` en coordenadas de `floatingLensOverlay`.
2. En `drawExtremeAgslLens`:
   - `lensFillNode` tiene dimensiones exactas `(w, h)` (`Math.round(r - l)`, `Math.round(b - t)`), con resolución 1:1.
   - `magnifierBackdropView.draw(fc)` se traslada `(vpX - l, vpY - t)` para que el píxel `(0, 0)` de `lensFillNode` coincida exactamente con el píxel `(l, t)` de `contentView`.
3. En `liquid_glass_shader.agsl`:
   - `resolution = (w, h)`, `center = (w * 0.5, h * 0.5)`, `size = (w * 0.5, h * 0.5)`.
   - Todas las lecturas `img.eval(...)` se acotan estrictamente con `clamp(uv, float2(0.5), max(float2(0.5), resolution - float2(0.5)))`.
   - Fuera del SDF (`sd >= 0.0`), devuelve `img.eval(clamp(fragCoord, safeMinOut, safeMaxOut))` sin alterar.
