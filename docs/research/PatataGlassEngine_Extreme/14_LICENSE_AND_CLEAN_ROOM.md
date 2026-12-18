# 14 — License and Clean-Room Compliance

## 1. Marco de licencias de PatataGram
PatataGram es un fork de Telegram Android y mantiene estrictamente su licencia **GPL-2.0-only**.

## 2. Proyectos analizados como referencia conceptual
- **sKernelSU Manager** (componentes UI bajo **GPL-3.0-or-later**): incompatible para copia directa de código en un proyecto `GPL-2.0-only`.
- **Miuix**, **AndroidLiquidGlass**, **BitChord** y ejemplos Compose/AGSL externos (**Apache-2.0** u otras licencias/arquitecturas): no se copió ningún archivo, función, shader ni implementación.

## 3. Garantías Clean-Room aplicadas en esta implementación
1. **Cero código copiado:** todo el código Java y AGSL nuevo o modificado fue escrito desde cero para la arquitectura de Android Views + `blur3` + `GlassEngine` de PatataGram.
2. **Sin Jetpack Compose:** la UI de navegación (`MainTabsLayout`, `MainTabsActivity`, `GlassTabsView`) y los ajustes (`PatataSettingsActivity`) permanecen 100% en Android Views.
3. **Sin dependencias externas nuevas:** no se modificaron `build.gradle`, `libs`, ni submódulos; únicamente se utilizan APIs estándar de Android SDK y AndroidX ya presentes en Telegram 13.0.2 (`RenderNode`, `RenderEffect`, `RuntimeShader`, `SpringAnimation`, `VelocityTracker`).
4. **Propiedad intelectual clara:** el nuevo archivo `PatataInnerShadowHelper.java` y las extensiones de `liquid_glass_shader.agsl`, `LiquidGlassEffect.java`, `MainTabsLayout.java` y `GlassTabsView.java` pertenecen íntegramente a la base clean-room de PatataGram bajo `GPL-2.0-only`.
