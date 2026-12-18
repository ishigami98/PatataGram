# 04 — Composer and Media Panels (`ChatActivityEnterView` & `EmojiView`)

## 1. `ChatActivityEnterView`
- Utiliza `glassBackgroundDrawableFactory` con `BlurredBackgroundProviderImpl.bottomPanelChatActivity(resourceProvider)`.
- `BlurredBackgroundDrawableRenderNode.resolvePreset()` detecta `h <= 68dp` con radio `>= 18dp` y aplica `SurfacePreset.INPUT_BAR` (`LiquidGlassShaders.REFRACTION_DISPERSION_SHADER`, vibrancy `1.5f`, borde especular 1dp), manteniendo legible el campo de texto y nítidos los botones de adjuntar, stickers, grabación y envío.

## 2. `EmojiView`
- Ya configura `blurredBackgroundDrawableFactory.setLiquidGlassEffectAllowed(LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS))` en Android 12+/13+ sobre `backspaceButton`, `searchButton`, `typeTabs` y `stickerSettingsButton` con `emojiViewButton` (`0.36f` alfa).
- `backgroundView` mantiene `key_chat_emojiPanelBackground` porque `blurredBackgroundSourceRenderNode` captura `emojiGridView`, `gifGridView` y `stickersGridView` (hijos de `EmojiView`); de este modo se evita auto-captura recursiva y los stickers, emojis y GIFs conservan su nitidez original.
