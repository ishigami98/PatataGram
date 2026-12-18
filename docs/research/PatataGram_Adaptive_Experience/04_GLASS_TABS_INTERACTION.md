# 04 — Glass Tabs Integration

## 1. Respuesta dinámica a la interacción
Tanto `MainTabsLayout` como `GlassTabsView` modulan los uniformes del shader en cada frame activo:
- `motionBoost = 1f + 0.25f * lensPressProgress + 0.15f * Math.min(1f, Math.abs(lensVelocityNorm))`
- La magnificación se multiplica por `motionBoost`, de modo que la lupa resulta claramente perceptible en reposo y se intensifica al presionar o arrastrar entre pestañas.
- El grosor óptico escala con `PatataGlassConfig.getOpticalThicknessMultiplier()`.
- Las físicas de resorte (`posSpring`, `pressSpring`, `rubberSpring`) y `VelocityTracker` conservan *squash & stretch* y *rubber-band*.

## 2. Compatibilidad con perfiles
- **`FULL` (API 33+):** lupa óptica completa + refracción de Snell + Fresnel + especular dual + sombra interna + dispersión cromática opcional.
- **`FROST` (API 31–32 o selección manual):** cristal esmerilado con blur nativo, sombra interna `PatataInnerShadowHelper` y tinte sin shader AGSL.
- **`TINT` (API < 31 o modo ligero):** cápsula translúcida estándar conservada.

## 3. Presets en Ajustes
`PatataSettingsActivity.cycleGlassIntensityPreset()` sincroniza también `magnification`, `curvature` y `edge_distortion` entre los tres modos (*Balanced*, *Expressive*, *Extreme*).
