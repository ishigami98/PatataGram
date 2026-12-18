# 06 — Text and Icon Legibility

## 1. Eliminación de la deformación sobre textos e iconos
El problema de legibilidad en reposo se debía a que `super.dispatchDraw(fc)` se ejecutaba dentro de `lensFillNode`, pasando los textos e iconos de las pestañas a través del shader AGSL.

## 2. Composición en 4 capas
1. **Capa 1 (Backdrop):** `magnifierBackdropView` (`viewPager`) en `lensFillNode`.
2. **Capa 2 (Óptica):** `liquid_glass_shader.agsl` aplica magnificación convexa y refracción únicamente al backdrop.
3. **Capa 3 (Cristal):** Fresnel, reflejos especulares, sombra interna (`PatataInnerShadowHelper`) y tinte sutil (`alpha` `0.08–0.14`).
4. **Capa 4 (Navegación nítida):** `drawCrispTabsOverlay(...)` dibuja las pestañas recortadas a `lensClipPath` encima de `lensContainerNode` (con una escala sutil `1f + 0.06f * lensPressProgress`), fuera del shader AGSL y protegido por `isRenderingTabsForLens = true`. Así, el texto nunca sufre aberración cromática ni refracción, mientras el fondo real detrás y encima de la barra sí se magnifica ópticamente.
