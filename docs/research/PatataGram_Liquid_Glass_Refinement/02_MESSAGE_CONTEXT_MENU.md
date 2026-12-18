# 02 — Message Context Menu & Selection ActionMode

## 1. Hallazgos en `ChatActivity.java`
1. `scrimBlur3Factory` (línea 1029) se creaba con `new BlurredBackgroundDrawableViewFactory(scrimBlur3SourceBitmap)` pero nunca invocaba `setLiquidGlassEffectAllowed(...)`, por lo que `headerItem` y los menús de acciones de mensajes solo recibían blur tradicional.
2. `createActionMode()` (línea 10341) creaba `actionMode` usando únicamente el fondo sólido `Theme.key_actionBarActionModeDefault`.

## 2. Cambios realizados
- En `ChatActivity` (constructor/inicialización de factories):
  `scrimBlur3Factory.setLiquidGlassEffectAllowed(LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS));`
- En `ChatActivity.createActionMode()`:
  Cuando `LiquidGlassBar.isSupported() && LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS) && glassBackgroundDrawableFactory != null`, se asigna a `actionMode` un `BlurredBackgroundDrawable` de `glassBackgroundDrawableFactory` con `BlurredBackgroundProviderImpl.topPanelChatActivity(resourceProvider)`.
- Los iconos, contadores y animaciones `LayoutTransition` originales de Telegram se conservan intactos.
