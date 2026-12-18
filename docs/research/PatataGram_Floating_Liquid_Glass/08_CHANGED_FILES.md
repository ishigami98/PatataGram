# 08 — Changed Files

En esta fase se modificaron exclusivamente dos archivos (conservando intactos el actualizador GitHub, Samsung DeX, el shader AGSL y el resto de PatataGram):

1. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java`
   - Añadido `LensState` (`IDLE`, `PRESS`, `DRAGGING`, `SETTLING`, `SELECTED`).
   - Añadida integración con `floatingLensOverlay` (`setFloatingLensOverlay`, `drawFloatingLens`, `isRenderingTabsForLens`).
   - Añadida expansión geométrica flotante (`+dp(28)` ancho, `+dp(18)` arriba, `+dp(8)` abajo), sombra ambiental de elevación y `PatataInnerShadowHelper`.
   - Corregido `dispatchTouchEvent` (`cancelledChildrenForLongPress`) y añadida retroalimentación háptica (`LONG_PRESS`, `CLOCK_TICK`).
   - Ampliada la limpieza en `onDetachedFromWindow()`.
2. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java`
   - Retiradas las llamadas `tabsView.addTabToIgnoreClick(...)` para habilitar pulsación prolongada + arrastre en todas las pestañas.
   - Configurados `setClipChildren(false)` y `setClipToPadding(false)` en `tabsViewWrapper` / `tabsView`.
   - Creado `floatingLensOverlay` sobre `contentView` y conectado a `tabsView.setFloatingLensOverlay(floatingLensOverlay)`.
