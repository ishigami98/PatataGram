# 02 — Arquitectura del Shader AGSL (`liquid_glass_shader.agsl`)

**Archivo:** `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl` (113 líneas)  
**Wrapper Java:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/LiquidGlassEffect.java`

- **Uniforms existentes conservados:** `img`, `resolution`, `center`, `size`, `radius`, `thickness`, `refract_index`, `refract_intensity`, `foreground_color_premultiplied`.
- **Uniforms nuevos:** `fresnel_intensity`, `fresnel_exponent`, `rim_color_premultiplied`, `specular_intensity`, `light_dir`, `dispersion_intensity`, `inner_shadow_intensity`.
- **Compatibilidad API:** Mantiene sobrecarga de 12 argumentos en `LiquidGlassEffect.update(...)` (que lee los valores de `PatataGlassConfig`) y añade sobrecarga completa de 21 argumentos para control dinámico por `pressProgress` en la lente interactiva.
- **UV Clamp:** `clamp(uv, float2(0.5), max(float2(0.5), resolution - float2(0.5)))` aplicado a todas las lecturas `img.eval(...)`.
