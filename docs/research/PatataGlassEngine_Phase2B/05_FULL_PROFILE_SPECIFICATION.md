# 05 — Especificación del Perfil `FULL` (Liquid Glass Completo)

**Objetivo:** Máxima fidelidad visual estilo cristal líquido mediante implementación clean-room sobre `blur3` + AGSL.

---

## 1. Pipeline Gráfico de `FULL`

1. **Captura:** `DownscaleScrollableNoiseSuppressor` con `k` adaptativo (`k = 1` en barras pequeñas / 60Hz, `k = 2` en listas grandes / 120Hz / tablets).
2. **Procesamiento GPU (`renderNodesForGlass`):** Blur `6dp` (`downscaleRadius`) + saturación x3 (`RenderNodeEffects.getSaturationX3RenderEffect()`), restaurado a escala lógica.
3. **Shader AGSL (`LiquidGlassEffect` en API 33+):**
   - `sdfRect` con 4 radios independientes.
   - Refracción de Snell en el borde (`thickness = dp(11)` o configurable, `refract_index = 1.5f`, `refract_intensity = 0.75f`).
   - `clamp(uv)` seguro dentro de `[0.5, resolution - 0.5]`.
   - **Fresnel rim + Specular direccional** calculado en AGSL sobre la normal del borde (`sd > -thickness`) para brillo vítreo continuo alrededor de toda la cápsula.
   - **Dispersión RGB** configurable (desactivada por defecto en 120 Hz / gama media; activable en preset ultra/gama alta).
   - Composición `srcOver` con tinte `foreground_color_premultiplied` ajustado por tema (aprox. `0.80f–0.85f` según contraste).
4. **Composición final (`BlurredBackgroundDrawableRenderNode`):** Clip por `Outline`, `strokeTop`/`strokeBottom` suaves y sombra externa en modo claro.

---

## 2. Fallback de `FULL` en API 31–32 (Android 12 / 12L)

En API 31–32 no existe `RuntimeShader` ni `RenderEffect.createRuntimeShaderEffect`. Si el usuario selecciona `FULL`:
- Ejecuta captura + `renderNodesForGlass` (blur `6dp` + saturación x3, que sí funciona desde API 31) + `strokeTop`/`strokeBottom` reforzados + tinte, degradando únicamente la refracción AGSL de forma transparente y sin errores.
- En API < 31 o sin hardware acceleration: cae a `FROST`/`TINT` según `SharedConfig.chatBlurEnabled()`.
