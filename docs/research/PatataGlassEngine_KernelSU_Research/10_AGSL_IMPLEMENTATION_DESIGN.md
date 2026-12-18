# 10 — Diseño Clean-Room de Shaders AGSL

Diseño independiente sobre `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl` (sin copiar código de `Lens.kt` ni de `InteractiveHighlight.kt`).

---

## 1. Mejoras Planificadas sobre `liquid_glass_shader.agsl`

1. **Edge UV Clamping:**
   - Limitar `uv` tras la refracción dentro de `[0.5, resolution - 0.5]` en el espacio del `RenderNode`, eliminando muestreo transparente en bordes con `outset` pequeño.
2. **Fresnel Rim + Specular Direccional (en el mismo shader):**
   - Reutilizar `n_cos` y `normal` ya calculados en el bisel (`sd > -thickness`) para calcular:
     - Un brillo direccional (`max(dot(normal, light_dir), 0.0)`) en el borde superior/inferior.
     - Un realce Fresnel sutil (`pow(n_cos, 2.0)`) que aporte volumen vítreo adaptándose al modo claro/oscuro.
3. **Dispersión Cromática Eficiente (Opcional en `FULL`):**
   - En lugar de las **7 muestras** de textura por píxel observadas en la referencia, usar **3 muestras** (`R`, `G`, `B` con desplazamiento `±dispersion_offset` en el bisel cuando `dispersion_strength > 0.001`), reduciendo en ~57% teórico las lecturas de textura respecto a 7 muestras.
4. **Highlight Táctil Radial (Opcional):**
   - Un shader ligero o gradiente radial (`RadialGradient` en `Canvas` con `PorterDuff.Mode.ADD` / `Plus`, que incluso funciona sin AGSL en API < 33) para evitar compilar un segundo `RuntimeShader` solo para el destello táctil.
