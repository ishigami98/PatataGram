# 01 — Pending Surfaces Audit

## Auditoría de superficies `blur3` vs Liquid Glass real

| Superficie | Clase(s) | Hallazgo previo | Acción aplicada |
|---|---|---|---|
| **Menú contextual al seleccionar mensajes** | `ChatActivity` (`scrimBlur3Factory`, `createActionMode()`) | `scrimBlur3Factory` no llamaba `setLiquidGlassEffectAllowed(...)`; `actionMode` usaba fondo sólido `key_actionBarActionModeDefault`. | Activado `scrimBlur3Factory.setLiquidGlassEffectAllowed(...)` y fondo Liquid Glass en `actionMode`. |
| **Menús de tres puntos** | `ActionBarMenuItem` (`subMenuFactory`), `ItemOptions` | `ActionBarMenuItem` no forzaba `setLiquidGlassEffectAllowed(...)` sobre `subMenuFactory`; los menús sin `subMenuFactory` usan `popup_fixed_alert4` tradicional. | Activado `subMenuFactory.setLiquidGlassEffectAllowed(...)` en `createPopupLayout()` y `setBlurredBackgroundFactory(...)`. |
| **Barra de escritura** | `ChatActivityEnterView`, `ChatActivity` | Ya conectada a `glassBackgroundDrawableFactory` (`bottomPanelChatActivity` → `LiquidGlassSurfaceEffect` `INPUT_BAR`). | Verificada sin duplicar motores. |
| **Panel de emojis/stickers/GIF** | `EmojiView` (`blurredBackgroundDrawableFactory`) | Ya activa `setLiquidGlassEffectAllowed(...)` sobre `backspaceButton`, `searchButton`, `typeTabs` y `stickerSettingsButton`, dejando contenido interno nítido. | Verificada; `backgroundView` mantiene su color para evitar auto-captura recursiva. |
| **Barra de búsqueda del inicio** | `DialogsActivity` (`fragmentSearchField`, `topPanelLayout`) | Ya usa `iBlur3FactoryLiquidGlass.create(fragmentSearchField, topPanel)` → `LiquidGlassSurfaceEffect` `HEADER_BAR`. | Verificada integración con fondo personalizado del inicio. |
