# 04 — AGSL Shaders

`org.telegram.ui.Components.liquidglass.LiquidGlassShaders` reproduce exactamente los tres shaders AGSL del PR #1:

1. **`REFRACTION_SHADER`:**
   - SDF de rectángulo redondeado (`sdRoundedRect`, `gradSdRoundedRect`, `radiusAt`) y perfil `circleMap(x) = 1.0 - sqrt(1.0 - x * x)`.
   - Calcula desplazamiento refractivo en la banda `refractionHeight` con `depthEffect` radial hacia el centro.
2. **`REFRACTION_DISPERSION_SHADER`:**
   - Mismo modelo geométrico/refractivo combinado con **dispersión cromática de 7 bandas** (`red`, `orange`, `yellow`, `green`, `cyan`, `blue`, `purple`) modulada por `chromaticAberration * ((centeredCoord.x * centeredCoord.y) / (halfSize.x * halfSize.y))`.
3. **`RIM_HIGHLIGHT_SHADER`:**
   - Calcula la intensidad direccional sobre el gradiente del borde (`dot(grad, float2(cos(angle), sin(angle)))`) elevada a `falloff`, usada por `LiquidGlassRimHighlight` con `BlendMode.PLUS` en API 33+.
