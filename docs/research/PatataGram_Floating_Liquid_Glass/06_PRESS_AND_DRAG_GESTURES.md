# 06 — Press and Drag Gestures

## 1. Desbloqueo de las 5 pestañas en `MainTabsActivity`
En `MainTabsActivity.createView()` se eliminaron las llamadas a `tabsView.addTabToIgnoreClick(...)` sobre `INDEX_CHATS`, `INDEX_CONTACTS`, `INDEX_PROFILE` y `INDEX_CALLS`. De esta forma, `ClickHelper.Delegate.needClickAt()` en `MainTabsLayout` acepta la pulsación prolongada en todas las pestañas visibles (Chats, Contactos, Ajustes, Llamadas y Perfil), manteniendo desactivados los menús contextuales (`setOnLongClickListener(null)`, `setLongClickable(false)`).

## 2. Flujo de pulsación corta vs pulsación prolongada + arrastre
En `MainTabsLayout.dispatchTouchEvent(MotionEvent ev)`:
1. **Pulsación corta:** si el usuario levanta el dedo antes de `getLongPressDuration()` (`75%` de `ViewConfiguration.getLongPressTimeout()`), `isInLongPress` permanece `false` y `super.dispatchTouchEvent(ev)` entrega el clic normal al `GlassTabView` correspondiente.
2. **Pulsación prolongada:**
   - `ClickHelper` tiene `needCancelTouchBySlopMove() == false`, por lo que pequeños desplazamientos del dedo no cancelan la activación.
   - `onLongPressRequestedAt` activa `isInLongPress = true`, emite `HapticFeedbackConstants.LONG_PRESS`, pasa `LensState` a `PRESS`, eleva la lente (`lensPressSpring.animateToFinalPosition(1f)`) y cancela la pulsación corta de la vista hija enviando un único `MotionEvent.ACTION_CANCEL` (`cancelledChildrenForLongPress = true`).
3. **Arrastre (`DRAGGING`):**
   - Mientras `isInLongPress` es `true`, `dispatchTouchEvent` consume los eventos y actualiza `onLongPressMove`: calcula velocidad (`VelocityTracker`), actualiza `lensRubberBandX`, mueve la lente continuamente, emite `CLOCK_TICK` al cruzar a una nueva pestaña y actualiza `setTabSelected(found, true)`.
4. **Soltar (`SETTLING` -> `SELECTED` -> `IDLE`):**
   - `onLongPressFinish` dispara `lastLongSelectedView.performClick()` para navegar a la pestaña destino y devuelve suavemente la lente a su tamaño y posición normal.
