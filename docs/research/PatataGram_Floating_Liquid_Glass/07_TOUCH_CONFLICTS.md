# 07 — Touch Conflicts Resolution

## 1. Aislamiento respecto a otros gestos
- **`floatingLensOverlay`:** configurado con `setClickable(false)` y `setFocusable(false)`, por lo que es completamente transparente a los eventos táctiles y no intercepta toques sobre el contenido principal ni sobre la barra.
- **Gestos de borde del sistema Android:** `MainTabsActivity.canScrollInternal` excluye los bordes de `20dp` y la región `ev.getY() >= tabsViewWrapper.getTop()`, evitando que `ViewPagerFixed` robe el arrastre horizontal dentro de la barra inferior.
- **Cancelación limpia de hijos en `MainTabsLayout`:** al activarse `isInLongPress`, se envía `ACTION_CANCEL` a los hijos (`GlassTabView`) una sola vez (`cancelledChildrenForLongPress`) para evitar que al soltar se dispare el `onClick` de la pestaña donde comenzó el toque en lugar de `lastLongSelectedView`.
- **Preservación de long-clicks internos:** los menús contextuales de mensajes, archivos, conversaciones y listas de Telegram permanecen intactos.
