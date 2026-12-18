# 01 — Liquid Magnifier Architecture

## 1. Diagnóstico de la versión anterior
En la iteración previa (`Liquid Glass Extreme`), `liquid_glass_shader.agsl` calculaba normales y refracción de Snell únicamente en la banda exterior `sd > -thickness`. En el interior central de la cápsula (`sd <= -thickness`), el gradiente SDF era nulo (`normal = (0, 0, 1)`), lo que dejaba `refract_delta = (0, 0)` y hacía que el centro de la lente se viera plano.

## 2. Nueva arquitectura óptica
La arquitectura de lupa óptica mantiene el pipeline `blur3` + `RenderNode` + `RuntimeShader` + `LiquidGlassEffect` y añade una capa de **domo convexo central** combinada con **refracción de bisel por ley de Snell**:

- **`PatataConfig` / `PatataGlassConfig`:** exponen los nuevos parámetros ópticos (`magnification_intensity`, `magnification_radius`, `curvature`, `optical_thickness`, `edge_distortion`).
- **`liquid_glass_shader.agsl`:** combina el desplazamiento radial de lupa en el interior del SDF con la refracción de Snell en los bordes y dispersión cromática proporcional al desplazamiento total.
- **`LiquidGlassEffect`:** añade la sobrecarga `update(...)` de 25 argumentos con dirty-tracking granular (`GEOMETRY_EPSILON_PX = 0.25f`, `OPTICAL_EPSILON = 0.001f`).
- **`MainTabsLayout` y `GlassTabsView`:** modulan la magnificación y distorsión de bordes en tiempo real según `lensPressProgress` y `lensVelocityNorm`.
