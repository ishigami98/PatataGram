# 06 — Stickers and Media Panels

## 1. Panel de stickers, emojis y GIF (`EmojiView`)
- `EmojiView` utiliza `blurredBackgroundDrawableFactory` (con `setLiquidGlassEffectAllowed(LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS))`) y `BlurredBackgroundProviderImpl.emojiViewButton` / `attachMenuSearch`.
- Cuando la superficie del panel supera `120dp` de alto, `BlurredBackgroundDrawableRenderNode.resolvePreset()` aplica `SurfacePreset.PANEL_SHEET` (`lensHeightDp = 20`, `lensAmountDp = 18`, `blurDp = 6`, `rimAlpha = 0.75`), aplicando la refracción y el cristal únicamente a la superficie del panel y sus botones/pestañas, sin distorsionar individualmente los stickers, emojis ni GIFs internos.
