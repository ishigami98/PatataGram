# 07 — Análisis Forense: `LiquidGlassEffect` y Actualización de `RenderEffect`

**Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/LiquidGlassEffect.java` (102 líneas)  
**Clasificación:** **P2 — Medio** | **Certeza:** `VERIFICADO`

---

## 1. Ciclo de Creación y Actualización (`VERIFICADO`)

1. **Creación (`líneas 20-25`):**
   - `RuntimeShader` se compila **una sola vez** en el constructor `LiquidGlassEffect(RenderNode node)` leyendo `R.raw.liquid_glass_shader`.
   - `effect = RenderEffect.createRuntimeShaderEffect(shader, "img")` se asigna inicialmente con `node.setRenderEffect(...)`.
   - **El `RuntimeShader` se reutiliza durante toda la vida del `BlurredBackgroundDrawableRenderNode`.**
2. **Actualización (`update(...)`, líneas 39-100):**
   - Calcula `resolutionX/Y`, `centerX/Y`, `sizeX/Y`, y ajusta `radiusLeftTop/Bottom` y `radiusRightTop/Bottom` si su suma supera `height`.
   - Compara los 13 parámetros `float` con tolerancia `> 0.1f` y `this.foregroundColor != foregroundColor`.
   - Si **cualquiera** supera `0.1f`, escribe **todos** los uniforms en `shader` y ejecuta:
     `node.setRenderEffect(effect = RenderEffect.createRuntimeShaderEffect(shader, "img"));` (`línea 98`).

---

## 2. Comportamiento Durante Animaciones (`VERIFICADO`)

- **Cuando cambia `center` o `size` (ej. animación de ancho de `ActionBar` o expansión de barra):**
  `update(...)` supera el umbral `0.1f` en cada frame animado, por lo que ejecuta `RenderEffect.createRuntimeShaderEffect(shader, "img")` y `node.setRenderEffect(...)` en cada frame.
- **Cuando la vista solo se mueve en pantalla (`setSourceOffset`) sin cambiar tamaño:**
  En `BlurredBackgroundDrawableRenderNode.updateDisplayList()` (`líneas 122-129`), `left=0, top=0, right=width, bottom=height`. Por tanto, `center` y `size` **no cambian** al hacer scroll o trasladar la vista; `update(...)` **no** recrea el `RenderEffect` durante scroll estático de tamaño.
- **¿Implica recompilación del shader?**
  **No necesariamente:** `RuntimeShader` ya está compilado; `RenderEffect.createRuntimeShaderEffect` crea un objeto wrapper Java/Skia con una instantánea de los uniforms actuales. Sin embargo, sí produce una asignación de objeto `RenderEffect` por frame animado y fuerza la invalidación de propiedades del `RenderNode`. El impacto real en GPU/CPU en Android 16/17 es `NO VERIFICABLE` sin profiler.

---

## 3. Propuesta de Separación en `PatataGlassEngine`

- Separar en `LiquidGlassEffect`:
  1. `init()` (compilación única de `RuntimeShader`).
  2. `setGeometry(w, h, radii, thickness)` (solo actualiza uniforms geométricos si cambian `> 0.1f`).
  3. `setOpticalParams(intensity, index, foregroundColor)` (solo actualiza parámetros ópticos).
  4. `applyIfDirty()` (una sola llamada a `createRuntimeShaderEffect` + `setRenderEffect` al final de `update` si `dirty == true`).
- Adicionalmente, añadir `clamp(uv, float2(0.5), resolution - float2(0.5))` en `liquid_glass_shader.agsl` para evitar muestreo transparente en los bordes.
