# 00 — Executive Summary: Liquid Glass Optical Fix

## 1. Diagnóstico de los dos síntomas reportados
1. **La lente parecía un cristal vacío o sin contenido real al crecer:**
   - `MainTabsLayout.drawExtremeAgslLens` utilizaba únicamente `iBlur3SourceTabGlass` como backdrop. En `DialogsActivity`, `getGlassSource()` (`iBlur3SourceGlass`) dibuja `DownscaleScrollableNoiseSuppressor.DRAW_GLASS`, que **reduce 4x la resolución (`setScale(4, 4)`) y aplica un blur gaussiano de `6dp`**. En pestañas sin `getGlassSource()`, `iBlur3SourceTabGlass` dibujaba únicamente un color sólido (`windowBackgroundWhite`).
   - Además, `refract_length` en `liquid_glass_shader.agsl` usaba `/ max(-refract_vec.z, 0.05)`, disparando desplazamientos enormes en los bordes y haciendo que los UVs se saturaran contra el borde de la textura.
2. **Los textos e iconos en reposo aparecían excesivamente distorsionados:**
   - `MainTabsLayout.drawExtremeAgslLens` dibujaba `super.dispatchDraw(fc)` (los textos e iconos de las pestañas) **dentro** de `lensFillNode`, sometiéndolos directamente al shader AGSL (magnificación, refracción y dispersión cromática RGB) mientras debajo existía otra copia en `MainTabsLayout`.

## 2. Solución implementada
- **Backdrop real y nítido (`magnifierBackdropView`):** `MainTabsActivity` conecta `viewPager` como fuente nítida de captura (`tabsView.setMagnifierBackdropView(viewPager, contentView)`), capturando únicamente el rectángulo `(w x h)` bajo la lente en coordenadas 1:1 de `contentView`, sin recursión (`isCapturingBackdrop`).
- **Composición en 4 capas:**
  1. Backdrop real (`viewPager`).
  2. Transformación óptica en `liquid_glass_shader.agsl` (domo convexo `smoothstep` + refracción de Snell acotada en el bisel).
  3. Superficie de cristal (Fresnel, especular dual, sombra interna y dispersión moderada).
  4. Elementos de navegación nítidos (`drawCrispTabsOverlay`) recortados a `lensClipPath`, fuera del shader AGSL.
- **Óptica diferenciada por estado y modos de diagnóstico:** intensidades diferenciadas para `IDLE`, `PRESS`, `DRAGGING`, `SETTLING` y `SELECTED`, además de `GlassDiagnosticMode` (`FINAL_GLASS`, `BACKDROP_ONLY`, `MAGNIFICATION_ONLY`, `REFRACTION_ONLY`).
