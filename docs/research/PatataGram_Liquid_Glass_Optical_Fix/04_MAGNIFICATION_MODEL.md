# 04 — Magnification Model

## 1. Domo convexo estable en el centro
En `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl`:
```glsl
half2 normP = p / safeSize;
half r2 = dot(normP, normP);
half magRad2 = max(magnification_radius * magnification_radius, 0.12);
half domeFactor = clamp(1.0 - r2 / magRad2, 0.0, 1.0);
half domeProfile = domeFactor * domeFactor * (3.0 - 2.0 * domeFactor);
half magStrength = clamp(magnification_intensity * curvature * 0.36, 0.0, 0.52);
half2 magDelta = -p * (magStrength * domeProfile);
```
- `domeProfile` usa una curva `smoothstep` continua que alcanza `1.0` en el centro y decae suavemente a `0.0` al acercarse a `magnification_radius`.
- `magStrength` está acotado a `[0.0, 0.52]` para garantizar una ampliación óptica perceptible (~1.2x–1.5x) sin invertir ni colapsar coordenadas en el centro.
