# 07 — Integración con Consumidores

## 1. Consumidores Integrados con los Tres Perfiles (`FULL` / `FROST` / `TINT`)

- **Núcleo `blur3` compartido:** `BlurredBackgroundDrawableViewFactory`, `BlurredBackgroundSourceRenderNode`, `BlurredBackgroundColorProviderThemed`.
- **ActionBar (`ActionBar.java`)**: Utiliza `BlurredBackgroundDrawableViewFactory`, respondiendo automáticamente a `FULL` (AGSL), `FROST` (blur sin AGSL) y `TINT` (`NinePatchDrawable` sin captura).
- **Barra de navegación inferior (`MainTabsActivity`)**: Responde vía `BlurredBackgroundDrawableViewFactory` y guardia en `blur3_invalidateBlur()`.
- **Lista de chats (`DialogsActivity`)**: Responde vía `blur3_InvalidateBlur()` + fábricas `iBlur3Factory*`.
- **Conversaciones (`ChatActivity` y `ChatActivityEnterView`)**: Responde vía `invalidateMergedVisibleBlurredPositionsAndSources*` + `glassBackgroundDrawableFactory*` (manteniendo intactas las burbujas individuales sin refracción).
- **Selector de emojis/stickers (`EmojiView`)**: Responde vía `invalidateBlurCaptures()` + `blurredBackgroundDrawableFactory` (preservando la limpieza Fase 2A en `onDestroy` y `setBlurredBackgroundDrawableFactory`).
- **Paneles adicionales (`SettingsActivity`, `ContactsActivity`, `CallLogActivity`, `ChannelAdminLogActivity`)**: Responden vía `blur3_InvalidateBlur()` / `invalidateMergedVisibleBlurredPositionsAndSourcesImpl()` + fábricas `blur3`.

## 2. Consumidores Legacy No Migrados (Fuera de Alcance de Fase 3A)

- Los 19 archivos que usan `AndroidUtilities.makeGlobalBlurBitmap` (`AlertDialog`, `ScrimOptions`, `ItemOptions`, `ActionBarMenuSlider`, etc.) continúan usando su mecanismo actual, preservando compatibilidad sin regresiones (planificados para `SnapshotBackdrop` en Fase 3D).
- Otros fragmentos secundarios (`ProfileActivity`, `StatisticActivity`, `TopicsFragment`, `ChatAttachAlert`, `ShareAlert`, `StarGiftPreviewSheet`) heredan el comportamiento de `BlurredBackgroundDrawableViewFactory` y `BlurredBackgroundSourceRenderNode` (`TINT` desactiva AGSL y `draw` de `RenderNode`), aunque sus propios métodos `blur3_InvalidateBlur` aún pueden ejecutar `setupRenderNodes` hasta que se añada el mismo guardia o se unifiquen en `GlassEngine`.
