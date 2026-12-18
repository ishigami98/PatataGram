# 04 — Implementación del Perfil `TINT`

- **Selección:** `PatataGlassProfile.TINT` (`"tint"`).
- **Comportamiento (`TIER_0_TINT` en todas las versiones de Android):**
  - `PatataGlassConfig.isCaptureAndBlurEnabled()` → `false`; `PatataGlassConfig.isAgslRefractionEnabled()` → `false`.
  - `PatataConfig.setGlassProfile(TINT)` desactiva `LiteMode.FLAG_LIQUID_GLASS` **sin** apagar `LiteMode.FLAG_CHAT_BLUR` globalmente.
  - `BlurredBackgroundDrawableViewFactory.create(...)` sustituye `BlurredBackgroundSourceRenderNode` por `fallbackSource` / `underSource` / `TINT_FALLBACK_SOURCE` (`BlurredBackgroundSourceColor`), creando un `BlurredBackgroundDrawableSource` respaldado por `NinePatchDrawable` (`BlurredBackgroundDrawable.drawSourceColorImpl`).
  - `BlurredBackgroundSourceRenderNode.draw(...)` retorna sin dibujar `scrollableNoiseSuppressor` ni `renderNode`.
  - `DialogsActivity`, `ChatActivity`, `MainTabsActivity`, `EmojiView`, `SettingsActivity`, `ContactsActivity`, `CallLogActivity` y `ChannelAdminLogActivity` retornan inmediatamente en sus métodos `blur3_InvalidateBlur` / `invalidateBlurCaptures` / `invalidateMergedVisibleBlurredPositionsAndSources*`.
  - `BlurredBackgroundColorProviderThemed` aplica `alpha = 0.92f` (oscuro) / `0.90f` (claro) para mantener legibilidad sin blur.
