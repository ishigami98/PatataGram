# 05 — Specular Highlights

## 1. Propósito
Los reflejos especulares direccionales añaden la percepción de volumen curvo y brillo superficial sobre los bordes del vidrio líquido, simulando luz ambiental incidente sobre un bisel redondeado sin requerir iluminación 3D completa.

## 2. Integración en `liquid_glass_shader.agsl`
El shader AGSL (`TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl`) implementa un sistema de **iluminación especular dual direccional**:
- Uniformes dedicados:
  - `specular_intensity`: intensidad global del brillo especular (valor por defecto en `PatataConfig`: `0.80f`, expuesto vía `PatataGlassConfig.getSpecularIntensity()`).
  - `light_dir`: vector de dirección de luz normalizado en espacio 2D de pantalla.
- En el borde interno del SDF de la cápsula redondeada, el shader calcula la normal de superficie proyectada en 2D y evalúa el producto escalar respecto a `light_dir` (reflejo primario) y un lóbulo secundario opuesto/atenuado (reflejo de rebote), modulados por un factor de caída estrecho en el borde y multiplicados por `specular_intensity`.

## 3. Control de dirty-tracking en `LiquidGlassEffect.java`
- `LiquidGlassEffect` expone la sobrecarga `update(...)` de 21 argumentos que recibe `specularIntensity` y el ángulo/dirección de luz.
- La sobrecarga de 12 argumentos delega automáticamente a `PatataGlassConfig.getSpecularIntensity()`.
- Los cambios menores que `0.001f` (`opticalDirty`) evitan reconstruir innecesariamente el `RuntimeShader` / `RenderEffect` en frames estáticos.

## 4. Perfiles y degradación
- **FULL (API 33+):** Especular dual completo en shader AGSL.
- **FROST (API 31–32 / modo Frost):** Se sustituye el shader AGSL por un trazo de gradiente lineal/radial en Canvas sobre el borde de la cápsula (`MainTabsLayout.drawFrostedLens` y `GlassTabsView`), manteniendo la lectura visual del bisel sin `RuntimeShader`.
- **TINT (API < 31 / modo Tint):** Trazo sutil de contorno plano con baja opacidad.
