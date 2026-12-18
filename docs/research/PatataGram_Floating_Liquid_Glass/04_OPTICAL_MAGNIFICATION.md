# 04 — Optical Magnification

## 1. Transformación UV en `liquid_glass_shader.agsl`
La lente utiliza el shader `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl` ya evolucionado:
- **Domo convexo central:** calcula coordenadas normalizadas `normP = p / max(size, half2(1.0))` y aplica `magDelta = -p * (magnification_intensity * domeProfile * curvature * 0.42)`, ampliando ópticamente el contenido situado bajo el centro de la lente.
- **Refracción de Snell en bordes:** calcula el gradiente del SDF y aplica `refract(...)` multiplicado por `refract_intensity * edge_distortion`.
- **Dispersión cromática, Fresnel y especular dual:** muestreo de 5 puntos en el borde con clamping seguro `[0.5, resolution - 0.5]`, rim Fresnel y reflejo especular direccional dual.

## 2. Respuesta dinámica en `MainTabsLayout.drawExtremeAgslLens`
- `activeBoost = lerp(0.75f, 1.30f, lensPressProgress)`
- `motionBoost = 1f + 0.35f * lensPressProgress + 0.18f * Math.min(1f, Math.abs(lensVelocityNorm))`
- Al presionar y arrastrar, tanto `magnification_intensity` como `edge_distortion`, `refract_intensity`, `fresnel_intensity` y `specular_intensity` se intensifican suavemente sobre el contenido real capturado en `lensFillNode`.
