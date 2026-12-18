# 11 — Profile Integration

## 1. Integración unificada en `PatataGlassEngine`
La evolución **Liquid Glass Extreme** respeta estrictamente la arquitectura de tres perfiles establecida en la Fase 3A sin crear motores paralelos:

1. **`FULL` (API 33+ con AGSL habilitado):**
   - Activa `liquid_glass_shader.agsl` en `LiquidGlassEffect` con refracción configurable (`getRefractionIntensity()`), Fresnel (`getFresnelIntensity()`, exponente `2.4f`), especular dual (`getSpecularIntensity()`), sombra interna (`getInnerShadowIntensity()`) y dispersión cromática condicional (`getDispersionIntensity()`).
   - En `BlurredBackgroundDrawableRenderNode`, conecta `PatataGlassConfig.getRefractionIntensity()` cuando la refracción AGSL está activa.
   - En `MainTabsLayout` y `GlassTabsView`, renderiza mediante `drawExtremeAgslLens` + `PatataInnerShadowHelper`.

2. **`FROST` (API 31–32 o selección manual):**
   - Desactiva el shader AGSL (`getDispersionIntensity()` devuelve `0f`) y utiliza desenfoque gaussiano estándar + `drawFrostedLens` con borde especular simulado en Canvas y `PatataInnerShadowHelper` cuando aplica.
   - Conserva las físicas de resorte (`posSpring`, `pressSpring`, `rubberSpring`) y el doble estado táctil.

3. **`TINT` (API < 31 o modo de máximo rendimiento):**
   - Omite captura de backdrop pesada y shaders; dibuja una cápsula translúcida tintada con contorno limpio y animaciones de resorte ligeras.

## 2. Consistencia entre superficies
- Todas las decisiones de intensidad y habilitación de efectos pasan por `PatataGlassConfig` y `PatataConfig`, garantizando que los ajustes de usuario apliquen de manera uniforme a `MainTabsLayout`, `GlassTabsView` y consumidores `BlurredBackgroundDrawableRenderNode`.
