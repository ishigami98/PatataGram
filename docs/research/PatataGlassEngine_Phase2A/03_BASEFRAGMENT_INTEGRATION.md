# 03 — Integración con `BaseFragment`

**Archivo modificado:** `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BaseFragment.java`

---

## 1. Separación de Destrucción de Vista vs. Destrucción de Fragmento

1. **`clearViews()`:**
   - Añadido `glassEngine.clearViews();` al inicio del método.
   - Cuando `BaseFragment` retira `fragmentView` y la establece en `null` (ej. cambio de `parentLayout` o limpieza de vistas antes de una posible recreación), `glassEngine` libera `rootView` (`ViewOnPostDrawListener`) y los `ViewPositionState` asociados a las vistas eliminadas, pero **permanece vivo y reutilizable** si el fragmento vuelve a ejecutar `createView()` / `onViewCreated()`.
2. **`onFragmentDestroy()`:**
   - Añadido `glassEngine.destroy();` al inicio del método.
   - Cuando el fragmento termina definitivamente (`isFinished = true`), el motor se destruye de forma permanente, liberando todas las listas, listeners de color, condiciones y callbacks.
   - `ChannelAdminLogActivity` (que registra `glassInvalidationListener` y `positionsMerger` en su constructor) conserva su comportamiento intacto durante toda la vida del fragmento y se limpia al destruirse.
