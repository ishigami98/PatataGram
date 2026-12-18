# 04 — Integración en `EmojiView` y Consumidores Existentes

**Archivo modificado:** `TMessagesProj/src/main/java/org/telegram/ui/Components/EmojiView.java`

---

## 1. Cambios en `EmojiView.java`

1. **`setBlurredBackgroundDrawableFactory(BlurredBackgroundDrawableViewFactory factory)`:**
   - Antes de asignar un nuevo fondo mediante `factory.create(...)` en `backspaceButton`, `searchButton`, `typeTabs` y `stickerSettingsButton`, se invoca `unregisterBackgroundDrawable(view)`.
   - `unregisterBackgroundDrawable(View)` comprueba `view.getBackground() instanceof BlurredBackgroundDrawable` y llama a `glassEngine.unregisterDrawable(...)` antes de sustituir el drawable.
2. **`onDestroy()`:**
   - Invoca `glassEngine.destroy()` para liberar el `ViewOnPostDrawListener` y todos los estados del motor cuando se destruye el `EmojiView`.

---

## 2. Verificación de Otros Consumidores Existentes

- **`ChannelAdminLogActivity`:** Usa `glassEngine` heredado de `BaseFragment` (`setGlassInvalidationListener`, `setPositionsMerger`, `navbarContentDrawableFactory`, `glassBackgroundDrawableFactory`). Al destruirse el fragmento, `BaseFragment.onFragmentDestroy()` ejecuta `glassEngine.destroy()`. Si sus vistas se limpian y recrean, `BaseFragment.clearViews()` ejecuta `glassEngine.clearViews()` preservando `glassInvalidationListener` y `positionsMerger`.
- **`ActionBar.setupGlass(...)`:** Crea 3 `BlurredBackgroundDrawable` distintos (`glassDrawable`, `glassDrawableBack`, `glassDrawableMenu`) pasando la misma instancia `View` (`this`). Como `GlassEngine` identifica registros por identidad de `BlurredBackgroundDrawable` (`state.drawable == drawable`), los 3 drawables coexisten sin sobrescribirse.
- **`DialogsActivity`, `ChatActivity`, `MainTabsActivity`:** No utilizan `GlassEngine` todavía (mantienen su invalidación manual); no se ven afectados por los cambios.
