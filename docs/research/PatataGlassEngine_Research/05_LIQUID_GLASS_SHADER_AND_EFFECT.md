# 05 — Análisis del Shader AGSL y `LiquidGlassEffect`

`VERIFICADO` Inspección completa de `LiquidGlassEffect.java` (102 líneas) y `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl` (46 líneas).

---

## 1. Requisitos de Plataforma y API

- `LiquidGlassEffect` está anotado con `@RequiresApi(api = 33)` (Android 13 / `TIRAMISU`).
- Usa `android.graphics.RuntimeShader` y `RenderEffect.createRuntimeShaderEffect(shader, "img")`.
- Se instancia únicamente en `BlurredBackgroundDrawableRenderNode.setLiquidGlassEffectAllowed()` (`BlurredBackgroundDrawableRenderNode.java:58-60`), invocado desde `BlurredBackgroundDrawableViewFactory.create(...)` cuando `isLiquidGlassEffectAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` (`BlurredBackgroundDrawableViewFactory.java:100-104`).
- Se aplica sobre `renderNodeFill` (el nodo que contiene el fondo capturado/desenfocado), **no** sobre `renderNode` completo (que envuelve `renderNodeFill` + bordes `strokeTop/Bottom` + clip por `Outline`).

---

## 2. Uniforms y Parámetros (`LiquidGlassEffect.java:39-99`)

| Uniform AGSL | Tipo | Origen en Java (`BlurredBackgroundDrawable.Props`) |
|---|---|---|
| `img` | `uniform shader` | Entrada implícita del `RenderNode` (`renderNodeFill`) |
| `resolution` | `float2` | `node.getWidth()`, `node.getHeight()` |
| `center` | `float2` | `(left + right) / 2`, `(top + bottom) / 2` |
| `size` | `float2` | `width / 2`, `height / 2` |
| `radius` | `float4` | `(radiusRightBottom, radiusRightTop, radiusLeftBottom, radiusLeftTop)` con clamping proporcional si `top+bottom > height` |
| `thickness` | `float` | `clamp(liquidThickness <= 0 ? dp(11) : liquidThickness, 1, min(w,h)/5)` (`BlurredBackgroundDrawableRenderNode.java:118-120`) |
| `refract_intensity` | `float` | `boundProps.liquidIntensity` (default `0.75f`) |
| `refract_index` | `float` | `boundProps.liquidIndex` (default `1.5f`) |
| `foreground_color_premultiplied` | `float4` | `backgroundColor` convertido a RGBA premultiplicado |

### Optimización de Actualización
`LiquidGlassEffect.update(...)` compara todos los floats con umbral `> 0.1f` (y `foregroundColor != this.foregroundColor`) antes de actualizar uniforms y recrear `RenderEffect.createRuntimeShaderEffect(shader, "img")`.  
`OBSERVACIÓN`: Recrear `RenderEffect` cada vez que cambia el tamaño/color es necesario en Android 13 porque `RuntimeShader` mutado requiere re-asignar `setRenderEffect` para invalidar el `RenderNode` en HWUI.

---

## 3. Análisis Matemático del Shader (`liquid_glass_shader.agsl`)

1. **SDF de rectángulo con 4 radios (`sdfRect`, líneas 12-17):**
   - Selecciona el radio según cuadrante (`p.x > 0`, `p.y > 0`) y calcula la distancia firmada exacta `sd` respecto al borde de la cápsula/rectángulo redondeado.
2. **Zona de refracción (`if (sd < 0.0)`, líneas 29-43):**
   - Calcula el gradiente discreto del SDF en X e Y (`sdX - sd`, `sdY - sd`) con paso `1.0` px.
   - `n_cos = max(thickness + sd, 0.0) / thickness`: en el borde exterior (`sd = 0`), `n_cos = 1.0`; a profundidad `-thickness` o más hacia el centro, `n_cos = 0.0` (la normal apunta recto en Z: `(0, 0, 1)`, sin refracción en el interior plano).
   - Calcula `normal = normalize(half3((sdX - sd) * n_cos, (sdY - sd) * n_cos, n_sin))`.
   - Aplica la ley de Snell vía `refract(half3(0.0, 0.0, -1.0), normal, 1.0 / refract_index)`.
   - Desplaza `uv += refract_vec.xy * refract_length * refract_intensity`.
3. **Muestreo y Tinte (`srcOver`, líneas 19-23 y 45):**
   - Evalúa `img.eval(uv)` **una sola vez** (sin dispersión cromática RGB).
   - Compone el tinte premultiplicado encima mediante `srcOver(half4(foreground_color_premultiplied), img.eval(uv))`.

---

## 4. Qué Falta en el Shader Actual para PatataGlassEngine

- **Sin dispersión cromática (aberración RGB opcional):** Actualmente evalúa un único `uv`.
- **Sin luz especular dinámica / Fresnel en el shader:** Los brillos top/bottom se dibujan aparte en Java con `drawStroke(...)` en `BlurredBackgroundDrawableRenderNode.java:145-154`.
- **Sin soporte de forma compuesta (ej. dos píldoras fusionándose o lente deslizante):** `sdfRect` solo soporta un único rectángulo redondeado por `RenderNode`.
- **Sin clamping de `uv` explícito:** Si `uv` sale fuera de `[0, resolution]`, depende del `TileMode` implícito del `RenderNode` de entrada (en `DownscaleScrollableNoiseSuppressor` el blur usa `CLAMP`, pero el borde de `renderNodeFill` coincide exactamente con `[0, width] x [0, height]`, por lo que refracciones fuertes cerca del borde pueden muestrear contenido recortado o transparente si no hay `outset` suficiente).
