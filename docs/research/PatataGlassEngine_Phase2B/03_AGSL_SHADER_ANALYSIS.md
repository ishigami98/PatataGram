# 03 — Análisis y Mejoras Propuestas para el Shader AGSL

**Archivos analizados:** `LiquidGlassEffect.java` (102 líneas) y `res/raw/liquid_glass_shader.agsl` (46 líneas).  
**Certeza:** `VERIFICADO` en código actual; mejoras propuestas marcadas como diseño para Fase 3.

---

## 1. Análisis de Coordenadas UV y Límites (`VERIFICADO`)

En `liquid_glass_shader.agsl:25-45`:
- `fragCoord` está en espacio de píxeles de `renderNodeFill`: `[0, resolution.x] x [0, resolution.y]`.
- `uv = fragCoord;` y dentro de `if (sd < 0.0)`:
  `uv += refract_vec.xy * refract_length * refract_intensity;`
- **Problema actual:** No existe limitación de `uv`. Si `thickness` es alto (hasta `min(w, h) / 5`) o `refract_intensity` es alto cerca de los bordes (`sd` cercano a `0`), `refract_vec.xy * refract_length * refract_intensity` puede apuntar **fuera** de `[0, resolution]`:
  - Cuando el consumidor tiene `outset = 0` o pequeño (`dp(8)` en `ChannelAdminLogActivity`), `renderNodeFill` solo contiene exactamente `[0, width] x [0, height]`. Muestrear `uv < 0` o `uv > resolution` puede devolver negro/transparente o bordes estirados del `RenderNode`.
- **Dónde y cómo aplicar `clamp`:**
  - **Espacio:** Píxeles de `renderNodeFill` (mismo espacio que `fragCoord` y `resolution`).
  - **Márgenes seguros:** `float2(0.5)` hasta `max(float2(0.5), resolution - float2(0.5))` para mantenerse en el centro de los texels válidos de borde sin caer fuera de la superficie (con guarda `resolution > 1.0` para evitar inversión si el nodo mide `0`).
  - **Alternativa suave:** Aplicar `clamp(uv, float2(0.5), resolution - float2(0.5))` **solo después** de calcular `uv += ...` y **solo cuando `sd < 0.0`**, sin alterar los píxeles exteriores ni el `sdfRect`.

---

## 2. Estudio de Mejoras Visuales (Clean-Room, Sin Implementar Todavía)

| Mejora | Mecanismo AGSL Clean-Room | Coste Adicional en Fragment Shader | Utilidad Visual | Perfiles |
|---|---|---|---|---|
| **1. `uv` Edge Clamping** | `clamp(uv, half2(0.5), half2(resolution) - half2(0.5))` | Despreciable (2 ops vectoriales) | Elimina artefactos en bordes con `outset` bajo | `FULL` |
| **2. Fresnel Rim Highlight** | Usar `n_cos` / `1.0 - n_sin` ya calculados en el borde (`sd > -thickness`) para añadir brillo sutil en el bisel usando ángulo de incidencia | Muy bajo (reutiliza `n_cos`, `n_sin` ya computados!) | Aporta volumen vítreo realista estilo cristal líquido sin dibujar paths extra | `FULL` (y opcional muy sutil en `FROST` si usa shader) |
| **3. Specular Highlight Direccional** | Producto escalar `dot(normal, lightDir)` con `lightDir` normalizado fijo (ej. luz superior izquierda `normalize(half3(-0.35, -0.75, 0.55))`) modulando `rimSpecular` | Bajo (1 `dot` + `pow`/`max` por píxel en el borde `sd > -thickness`) | Reflejo superior/inferior coherente con la iluminación de Material/iOS | `FULL` |
| **4. Dispersión RGB Opcional** | Evaluar `img.eval(uv + offsetR).r`, `img.eval(uv).g`, `img.eval(uv - offsetB).b` con `dispersion_strength` solo en la zona refractada (`n_cos > 0.05`) | **Alto (3x texture lookups `img.eval` en el borde)** | Efecto prismático premium en bordes curvos | `FULL` (solo flag opcional / gama alta) |
| **5. Control Independiente de Refracción y Tinte** | Separar `refract_intensity` (`0..1.5`), `distortion_curve` y `foreground_color_premultiplied` | Nulo | Permite ajustar contraste de texto y estética por tema (`Twilight`, `Cotton Candy`, `Material You`) | `FULL`, `FROST` |
