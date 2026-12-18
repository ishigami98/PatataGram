# 07 — Inner Shadow

## 1. Objetivo
Proporcionar profundidad física dentro de la cápsula de vidrio mediante una sombra interna suave en el perímetro interior, diferenciando la lente elevada del fondo subyacente.

## 2. Arquitectura Dual (AGSL + Helper Canvas/RenderNode)
La sombra interna se implementa en dos capas complementarias:

1. **Nivel Shader (`liquid_glass_shader.agsl`):**
   - Uniforme `inner_shadow_intensity` (valor por defecto `0.35f` en `PatataConfig`, leído desde `PatataGlassConfig.getInnerShadowIntensity()`).
   - Atenúa ligeramente el interior cercano al contorno del SDF en función de la dirección opuesta a la luz, integrando la sombra con la refracción en un único pase cuando `FULL` + API 33+ está activo.

2. **Nivel Helper Clean-Room (`PatataInnerShadowHelper.java`):**
   - Ubicación: `TMessagesProj/src/main/java/org/telegram/ui/Components/glass/PatataInnerShadowHelper.java`.
   - Implementación independiente basada en `RenderNode`, `RenderEffect.createBlurEffect(..., Shader.TileMode.DECAL)` y recorte interior con `PorterDuff.Mode.CLEAR`.
   - Permite dibujar sombra interna limpia sobre cápsulas redondeadas tanto en la lente interactiva de `GlassTabsView` como en `MainTabsLayout`, funcionando también fuera del shader AGSL (por ejemplo en `FROST` o en transiciones).

## 3. Gestión de recursos
- `PatataInnerShadowHelper` reutiliza su `RenderNode` y evita asignaciones por frame cuando geometría, radio o intensidad no cambian.
- Se libera al desvincular la vista (`onDetachedFromWindow`).
