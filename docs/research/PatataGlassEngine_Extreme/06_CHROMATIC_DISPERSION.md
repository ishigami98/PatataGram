# 06 — Chromatic Dispersion

## 1. Propósito
La dispersión cromática (aberración óptica en los bordes del vidrio) separa sutilmente los canales rojo, verde y azul en las zonas de mayor curvatura del bisel, reforzando la sensación de refracción física propia de un lente de cristal.

## 2. Diseño Clean-Room en `liquid_glass_shader.agsl`
En `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl` se implementó un muestreo cromático clean-room de **5 muestras**:
- Uniforme: `dispersion_intensity` (`0.45f` cuando está habilitado en modo `FULL` con AGSL activo, `0.0f` cuando está desactivado o en perfiles no AGSL, consultado mediante `PatataGlassConfig.getDispersionIntensity()`).
- El desplazamiento UV se escala por el gradiente de distancia al borde del SDF para que el centro de la lente permanezca nítido y legible mientras los bordes muestran separación espectral.
- Cada coordenada UV muestreada se restringe estrictamente al rango seguro `[0.5, resolution - 0.5]` para evitar artefactos de borde o sangrado de píxeles fuera del `RenderNode`.

## 3. Control desde Ajustes de PatataGram
- `PatataConfig.KEY_GLASS_DISPERSION_ENABLED` (booleano, por defecto `true`).
- En `PatataSettingsActivity`, el interruptor `ITEM_GLASS_DISPERSION` (`UItem.asCheck`) permite activar o desactivar la dispersión cromática en tiempo real, acompañado de su descripción en `UItem.asShadow`.

## 4. Consideraciones de rendimiento
- Cuando `dispersion_intensity <= 0.0f` o el perfil activo no usa AGSL (`FROST` / `TINT`), el shader evita trabajo espectral innecesario y mantiene el muestreo estándar.
- El usuario puede desactivarla en dispositivos de gama media o si prefiere menor coste de ancho de banda de memoria en GPU.
