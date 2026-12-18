# 05 — Global Swipe Navigation

## 1. Arquitectura centralizada en `MainTabsActivity` y `ViewPagerFixed`
`MainTabsActivity` extiende `ViewPagerActivity`, cuyo contenedor `viewPager` (`ViewPagerActivityPagerLayout extends ViewPagerFixed`) actúa como controlador único y centralizado de navegación horizontal entre las 4 secciones principales:
- `POSITION_CHATS` (`0`): `DialogsActivity`
- `POSITION_CONTACTS` (`1`): `ContactsActivity`
- `POSITION_CALLS_OR_SETTINGS` (`2`): `CallLogActivity` o `SettingsActivity`
- `POSITION_PROFILE` (`3`): `ProfileActivity`

## 2. Corrección de bloqueo en `DialogsActivity.canParentTabsSlide`
En Telegram 13.0.2, `DialogsActivity.canParentTabsSlide(MotionEvent ev, boolean forward)` devolvía `isLastTab && !isFirstTab` para `forward`. Cuando el usuario no tenía carpetas adicionales (`filterTabsView == null || filterTabsView.getTabsCount() < 2`), `isFirstTab` e `isLastTab` eran ambos `true`, bloqueando el deslizamiento hacia Contactos.

Se corrigió la lógica en `DialogsActivity.java`:
- Si `!isLastTab`, devuelve `false` para permitir cambiar primero de carpeta.
- En la última pestaña (o sin carpetas), permite deslizar hacia adelante (`true`), salvo cuando un gesto por fila de chat está configurado y el toque recae sobre un `DialogCell`.

## 3. Sincronización con la barra inferior
Durante el gesto, `ViewPagerActivityPagerLayout` invoca `MainTabsActivity.onViewPagerTabAnimationUpdate(false)`, que actualiza `setGestureSelectedOverride(position, true)`, `selectTab(Math.round(position), true)` y `tabsView.invalidate()`, manteniendo la lente sincronizada con el desplazamiento.
