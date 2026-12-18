# 03 — Three-Dot Overflow Menus

## 1. Rutas inspeccionadas
- **`ItemOptions.java`:** ya habilitado con `menuFactory.setLiquidGlassEffectAllowed(...)` y `scrimMenuBackground` (`0.48f–0.52f`).
- **`ActionBarMenuItem.java`:** los menús con `subMenuFactory` (ej. `headerItem` en `ChatActivity`) invocaban `subMenuFactory.create(popupLayout, true)` sin asegurarse de que `subMenuFactory` tuviera `setLiquidGlassEffectAllowed(...)`.

## 2. Cambio realizado en `ActionBarMenuItem.java`
Tanto en `createPopupLayout()` como en `setBlurredBackgroundFactory(...)`, cuando `subMenuFactory != null`, se llama:
`subMenuFactory.setLiquidGlassEffectAllowed(LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS));`

## 3. Nota técnica sobre menús sin `subMenuFactory`
Los `ActionBarMenuItem` que no reciben un `BlurredBackgroundDrawableViewFactory` del fragmento padre siguen utilizando el recurso estándar `R.drawable.popup_fixed_alert4` porque carecen de fuente de backdrop `blur3` vinculada.
