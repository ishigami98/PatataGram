# 13 — Matriz de Compatibilidad de Licencias

| Elemento | Origen | Licencia | ¿Permitido en PatataGram (`GPL-2.0-only`)? |
|---|---|---|---|
| Código fuente de `sKernelSU` (`FloatingBottomBar.kt`, etc.) | `doubledashdot/sKernelSU` | GPL-3.0-or-later | **NO** |
| Módulos Miuix (`miuix-ui`, `miuix-blur`, `miuix-glass`) | `compose-miuix-ui/miuix` | Apache 2.0 | **NO** |
| Primitivas `AndroidLiquidGlass` (`Lens.kt`, `InnerShadow.kt`, etc.) | `Kyant0/AndroidLiquidGlass` | Apache 2.0 | **NO** |
| Conceptos gráficos y ecuaciones ópticas generales (SDF, Snell, Fresnel, spring physics) | Dominio público / gráficos 3D estándar | No aplica a ideas | **SÍ** (implementación clean-room propia) |
| `blur3`, `GlassEngine`, `LiquidGlassEffect`, `androidx.dynamicanimation` | Ya presentes en PatataGram | GPL-2.0-only / AndroidX existente | **SÍ** |
