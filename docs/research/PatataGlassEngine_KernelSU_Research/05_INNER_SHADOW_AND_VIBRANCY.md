# 05 — Análisis de `InnerShadow.kt` y `Vibrancy.kt`

`VERIFICADO` Análisis conceptual de `InnerShadow.kt` (160 líneas) y `Vibrancy.kt` (15 líneas).

---

## 1. `InnerShadow.kt` (Sombra Interna)

Técnica de renderizado en 2 pasos sobre una capa offscreen (`GraphicsLayer` con `CompositingStrategy.Offscreen`):
1. Aplica `BlurEffect(radius, radius, TileMode.Decal)` al `GraphicsLayer` (cacheando `prevRadius` para no recrear el efecto cada frame).
2. Dentro del `GraphicsLayer`:
   - Recorta al contorno de la forma (`clipPath`).
   - Dibuja el contorno relleno con el color de la sombra.
   - Traslada `(offsetX, offsetY)` y dibuja el mismo contorno con `BlendMode.Clear` (`ShadowMaskPaint`), dejando únicamente el borde interno desplazado, que luego se difumina con el `BlurEffect`.
3. Dibuja el `GraphicsLayer` resultante sobre el contenido original recortado nuevamente a `clipPath`.

**Adaptación a Android Views / `RenderNode`:** Puede reproducirse en Java usando un `RenderNode` dedicado (`setRenderEffect(RenderEffect.createBlurEffect(...))` en API 31+) + `PorterDuff.Mode.CLEAR` + `canvas.clipPath(...)`, evitando Compose.

---

## 2. `Vibrancy.kt` (Realce de Saturación)

- Aplica `colorControls(brightness = 0f, contrast = 1f, saturation = 1.5f)` antes del blur y de la lente.
- **Comparación con PatataGram:** `DownscaleScrollableNoiseSuppressor` ya aplica `RenderNodeEffects.getSaturationX3RenderEffect()` (`saturation = 3.0f`) sobre `renderNodesForGlass` y `renderNodesForBlur`! Por tanto, PatataGram **ya posee** un realce de saturación equivalente (incluso más intenso) integrado en GPU.
