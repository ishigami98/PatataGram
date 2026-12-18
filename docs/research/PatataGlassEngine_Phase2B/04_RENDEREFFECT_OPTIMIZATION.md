# 04 — Optimización de `RenderEffect` y Uniforms en `LiquidGlassEffect`

**Archivo analizado:** `LiquidGlassEffect.java` (102 líneas).  
**Certeza:** `VERIFICADO` (comportamiento del código) / `INFERENCIA TÉCNICA` (comportamiento interno de HWUI/Skia).

---

## 1. Análisis de Asignaciones y Trabajo Real (`VERIFICADO`)

1. **`RuntimeShader` (línea 23):** Se instancia y compila **una sola vez** por `BlurredBackgroundDrawableRenderNode`. No se recompila en `update(...)`.
2. **`RenderEffect.createRuntimeShaderEffect(shader, "img")` (línea 98):**
   - Se invoca cuando cualquiera de los 13 `float` difiere en `> 0.1f` o cuando `foregroundColor` cambia.
   - Escribe **los 8 uniforms** (`resolution`, `center`, `size`, `radius`, `thickness`, `refract_intensity`, `refract_index`, `foreground_color_premultiplied`) en bloque y llama a `node.setRenderEffect(...)`.
   - En Android 13+, `RuntimeShader` mutado requiere volver a llamar a `node.setRenderEffect(RenderEffect.createRuntimeShaderEffect(...))` para que el `RenderNode` invalide su propiedad de efecto y tome los nuevos uniforms; eso **no** implica recompilar el código AGSL, pero sí crea una instancia nueva de `RenderEffect` y actualiza la propiedad nativa del `RenderNode`.

---

## 2. Estrategia de Optimización Propuesta

1. **Separación de parámetros estáticos y dinámicos:**
   - **Estáticos / de tema:** `refract_index`, `refract_intensity`, `thickness`, `foreground_color_premultiplied`, `fresnel_intensity`, `dispersion_strength`. Solo se escriben en `shader` cuando cambia el perfil o el tema.
   - **Dinámicos / de layout:** `resolution`, `center`, `size`, `radius`. Solo se escriben cuando cambia el `bounds` del drawable.
2. **Dirty tracking granular con umbrales diferenciados:**
   - Si el drawable está en `alpha == 0` o fuera de pantalla, diferir `update(...)` hasta que sea visible.
   - Mantener umbral `> 0.25f` px para `resolution`/`size`/`center` durante animaciones rápidas (sub-cuarto de píxel es imperceptible en `sdfRect`, reduciendo recreaciones redundantes por interpolaciones finales de `SpringAnimation`).
   - Escribir en `shader` **únicamente** los uniforms cuyo grupo cambió, y ejecutar `createRuntimeShaderEffect` **una sola vez** al final de `update(...)` si `dirty == true`.
3. **Bypass total en perfil `TINT` y `FROST` puro:**
   - Si `refract_intensity <= 0.001f` y no hay efectos AGSL activos (perfil `FROST`), **no instanciar `LiquidGlassEffect`** ni asignar `RenderEffect` sobre `renderNodeFill` (el color se dibuja directamente en `renderNode` con `c.drawColor(backgroundColor)`, como ya hace `BlurredBackgroundDrawableRenderNode.java:141-143`).
