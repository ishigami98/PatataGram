# 09 — Changed Files

Se modificaron exclusivamente tres archivos relacionados con Liquid Glass (sin tocar el actualizador GitHub ni el modo adaptable Samsung DeX):

1. `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl`
   - Domo convexo `smoothstep` en el centro con `magStrength` acotado a `[0.0, 0.52]`.
   - Refracción periférica acotada `(h + 2.4 * thickness) / max(-refract_vec.z, 0.25) * 0.42`.
   - Retorno limpio sin alterar fuera de `sd < 0.0`.
2. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java`
   - Añadidos `magnifierBackdropView`, `setMagnifierBackdropView(...)`, `isCapturingBackdrop` y `GlassDiagnosticMode`.
   - Captura 1:1 directa de `viewPager` en `lensFillNode` sin duplicar texto dentro del shader.
   - Añadida `drawCrispTabsOverlay(...)` (Capa 4) en `drawExtremeAgslLens` y `drawFrostedLens`.
   - Parámetros ópticos diferenciados por estado (`IDLE`, `PRESS`, `DRAGGING`, `SETTLING`, `SELECTED`).
   - Liberación de `magnifierBackdropView = null` en `onDetachedFromWindow()`.
3. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java`
   - Conectado `tabsView.setMagnifierBackdropView(viewPager, contentView)` en `createView()`.
