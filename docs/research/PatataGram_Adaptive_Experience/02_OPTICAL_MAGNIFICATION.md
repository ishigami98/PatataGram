# 02 — Optical Magnification

## 1. Modelo matemático del domo convexo
Dentro de la cápsula (`sd < 0.0`) en `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl`:

1. Se normaliza la posición relativa al centro de la lente: `normP = p / max(size, half2(1.0))` y `r2 = dot(normP, normP)`.
2. Se calcula el perfil de domo dentro de `magnification_radius`:
   - `domeFactor = clamp(1.0 - r2 / max(magnification_radius * magnification_radius, 0.08), 0.0, 1.0)`
   - `domeProfile = pow(domeFactor, 0.75)`
3. Se aplica desplazamiento radial hacia el centro para producir ampliación óptica:
   - `magDelta = -p * (magnification_intensity * domeProfile * curvature * 0.42)`

## 2. Refracción de bordes y continuidad
En la zona perimetral (`sd > -thickness`), la normal combina el gradiente del SDF (`edgeGrad`) con una componente suave del domo (`domeGrad`), aplicando `refract(half3(0, 0, -1), normal, 1.0 / refract_index)` escalado por `refract_intensity * edge_distortion`. La suma `total_delta = magDelta + refract_delta` garantiza transición continua desde el centro ampliado hasta el bisel refractivo.

## 3. Valores predeterminados configurables
- `KEY_GLASS_MAGNIFICATION_INTENSITY`: `0.42f`
- `KEY_GLASS_MAGNIFICATION_RADIUS`: `0.78f`
- `KEY_GLASS_CURVATURE`: `1.35f`
- `KEY_GLASS_OPTICAL_THICKNESS`: `1.20f`
- `KEY_GLASS_EDGE_DISTORTION`: `1.15f`
