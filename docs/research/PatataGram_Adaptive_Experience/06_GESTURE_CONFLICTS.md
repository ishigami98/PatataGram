# 06 — Gesture Conflicts

## 1. Mecanismos de prevención de conflictos
Para evitar romper gestos propios de Telegram o del sistema Android, la intercepción respeta cuatro niveles de exclusión:

1. **Bordes del sistema Android (`MainTabsActivity.canScrollInternal`):**
   - Los toques dentro de los primeros `20dp` desde el borde izquierdo o derecho de `contentView` devuelven `false`, preservando el gesto de retroceso del sistema Android.
2. **Barra inferior (`tabsViewWrapper`):**
   - Los toques con `ev.getY() >= tabsViewWrapper.getTop()` devuelven `false` para que `MainTabsLayout.ClickHelper` gestione el arrastre de la lente sin interferencia del `ViewPagerFixed`.
3. **Hijos con desplazamiento horizontal (`ViewPagerFixed.onTouchEventInternal`):**
   - `findScrollingChild(this, ev.getX(), ev.getY())` verifica `child.canScrollHorizontally(1) || child.canScrollHorizontally(-1)`, respetando carruseles multimedia, listas horizontales y barras de pestañas internas.
   - `ProfileActivity.isSwipeBackEnabled(ev)` excluye explícitamente `avatarsViewPager` cuando tiene más de 1 avatar y la sección `sharedMediaLayout`.
4. **Acciones de deslizamiento por chat (`DialogsActivity.canParentTabsSlide`):**
   - Cuando `SharedConfig.getChatSwipeAction(currentAccount)` no es `SWIPE_GESTURE_DISABLED` ni `SWIPE_GESTURE_FOLDERS` y el toque cae sobre un `DialogCell` dentro de `listView`, cede el gesto al `ItemTouchHelper` de la lista; en cabecera, pestañas de carpetas, barra de historias y zonas vacías permite cambiar de sección principal.
