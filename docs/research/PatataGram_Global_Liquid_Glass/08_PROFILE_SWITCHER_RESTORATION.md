# 08 — Profile Switcher Restoration

## 1. Investigación en `MainTabsActivity.java`
En el historial de `MainTabsActivity.java`, el selector rápido de cuentas existía en `openAccountSelector(View button)` (líneas 669–742):
- Lista todas las cuentas activadas (`UserConfig.getInstance(a).isClientActivated()`), ordenadas por `loginTime`.
- Muestra "Añadir cuenta" si hay huecos disponibles (`LoginActivity` / `LimitReachedBottomSheet`).
- Construye cada fila con `accountView(acc, currentAccount == acc)` (avatar real, anillo indicador de cuenta activa y nombre real con `UserObject.getUserName(user)`).
- Cambia de cuenta con `LaunchActivity.instance.switchToAccount(account, true)`.
- Estaba desconectado porque se había retirado el `OnLongClickListener` de `tabs[INDEX_PROFILE]` y `LiquidGlassBar` no tenía callback de pulsación larga sobre la pestaña Perfil.

## 2. Restauración
- **`LiquidGlassBar.java`:** añadido `OnTabLongClickListener`, `getTabAnchorView(int index)` y temporizador `longPressRunnable` (`ViewConfiguration.getLongPressTimeout()`) que se cancela al arrastrar (`dragging`) o soltar antes de tiempo, y evita disparar el tap normal si ya abrió el selector (`longPressFired`).
- **`MainTabsActivity.java`:**
  - Conectado `liquidGlassBar.setOnTabLongClickListener(...)` únicamente para `index == indexToPosition(INDEX_PROFILE)`, llamando a `openAccountSelector(anchor != null ? anchor : liquidGlassBar)`.
  - Restaurado `tabs[INDEX_PROFILE].setOnLongClickListener(this::openAccountSelector)` y `setLongClickable(true)` para el modo fallback (manteniendo `CHATS`, `CONTACTS` y `CALLS` sin menús rápidos).
  - Gracias a `ItemOptions.setLiquidGlassEffectAllowed(...)` y `scrimMenuBackground` calibrado, el selector de perfiles adopta automáticamente el acabado Liquid Glass.
