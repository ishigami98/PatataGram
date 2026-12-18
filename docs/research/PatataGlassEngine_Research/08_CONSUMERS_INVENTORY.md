# 08 — Inventario de Consumidores de `blur3` y Blur Legacy

`VERIFICADO` Búsqueda exhaustiva en `TMessagesProj/src/main/java`.

---

## 1. Consumidores con `FLAG_LIQUID_GLASS` y/o `blur3` Moderno

### Pantallas Principales y Navegación
- **`MainTabsActivity.java`**: Barra inferior de pestañas (`tabsViewBackground`) con `setLiquidGlassEffectAllowed`, más `fadeView` con `BlurredBackgroundWithFadeDrawable`. Compone `getGlassSource()` de `TabFragmentDelegate`.
- **`DialogsActivity.java`**: Usa `DownscaleScrollableNoiseSuppressor` + `iBlur3FactoryGlass` + `iBlur3FactoryFrostedLiquidGlass` + `iBlur3FactoryBlur` + `iBlur3FactoryFade`. Soporta `TopicsFragment` en panel derecho (`rightSlidingDialogContainer`).
- **`ChatActivity.java`**: Usa `DownscaleScrollableNoiseSuppressor` + `navbarContentSourceWallpaper` (`BlurredBackgroundSourceWrapped` backed by `WallpaperBitmapProvider`) + `glassBackgroundDrawableFactory` + `glassBackgroundDrawableFactoryFrosted` + `scrimBlur3Factory` (menús contextuales, reacciones, `MessagePreviewView`).
- **`SettingsActivity.java`**, **`ContactsActivity.java`**, **`CallLogActivity.java`**, **`ProfileActivity.java`**, **`StatisticActivity.java`**, **`TopicsFragment.java`**, **`ChannelAdminLogActivity.java`**, **`PeerColorActivity.java`**: Implementan fuentes/fábricas `blur3` y `iBlur3FactoryLiquidGlass`.

### Componentes UI y ActionBar
- **`ActionBar.java`** (`lines 210-253, 2243-2288`): `setupGlass(...)` crea hasta 3 `BlurredBackgroundDrawable`: `glassDrawable` (título/cápsula central), `glassDrawableBack` (botón atrás) y `glassDrawableMenu` (menú derecho).
- **`ChatActivityEnterView.java`**, **`ChatActivitySearchContainer.java`**, **`ChatInputViewsContainer.java`**, **`ChatActivityTopPanelLayout.java`**, **`DialogsActivityTopPanelLayout.java`**, **`SearchTabsAndFiltersLayout.java`**, **`FilterTabsView.java`**, **`TopicsTabsView.java`**, **`FragmentSearchField.java`**, **`FragmentFloatingButton.java`**.
- **Botones/Layouts de Chat**: `ChatActivityBlurredRoundButton`, `ChatActivityBlurredRoundPageDownButton`, `ChatActivityActionsButtonsLayout`, `ChatActivityChannelButtonsLayout`, `ChatActivitySideControlsButtonsLayout`, `ChatActivityFadeView`.
- **Sheets y Selectores**: `ChatAttachAlert` (y sus layouts internos), `ShareAlert`, `EmojiView`, `StarGiftPreviewSheet`, `SelectAudioAlert`, `GiftSheet`, `NewBottomSheet` (Wallet), `CustomEmojiReactionsWindow`, `ReactionsContainerLayout`, `RichMediaCell`/`RichEditor`, `PeerStoriesView`/`CommentButton`/`MuteButton`/`PaidReactionButton`.

---

## 2. Consumidores de Blur Legacy (`AndroidUtilities.makeGlobalBlurBitmap`)

`VERIFICADO` 19 archivos todavía utilizan `makeGlobalBlurBitmap` (captura de pantalla a `Bitmap` + `Utilities.stackBlurBitmap`):
- `AlertDialog.java`
- `ScrimOptions.java`
- `ItemOptions.java`
- `ActionBarMenuSlider.java`
- `AudioPlayerAlert.java`
- `AvatarPreviewer.java`
- `ContentPreviewViewer.java`
- `GroupCallActivity.java`
- `MessageSendPreview.java`
- `PollItemMenu.java` / `TodoItemMenu.java`
- `SecretVoicePlayer.java`
- `StarGiftSheet.java`
- `HintView2.java`
- `QuickShareSelectorDrawable.java`
- `StoryLinkPreviewDialog.java`

`ActionBarPopupWindow.java` y `BottomSheet.java` no usan `blur3` para sus propios fondos de ventana (solo `BottomSheet.java:166` chequea `AndroidUtilities.makingGlobalBlurBitmap`).

---

## 3. Control de Usuario en PatataGram (`VERIFICADO`)

- **`PatataConfig.java:88, 706-752`**: `KEY_LIQUID_GLASS_ENABLED = "patata_liquid_glass_enabled"` (default `false`). `setLiquidGlassEnabled(true)` activa simultáneamente `LiteMode.FLAG_LIQUID_GLASS` y `LiteMode.FLAG_CHAT_BLUR`.
- **`PatataSettingsActivity.java:411-418, 775-818`**: Muestra el interruptor en **Apariencia** si `PatataConfig.isLiquidGlassSupported()` (API 31+), pide confirmación con diálogo de advertencia de rendimiento y llama a `parentLayout.rebuildAllFragmentViews(false, false)`.
- **`LiteModeSettingsActivity.java:268, 630`**: También expone `LiteOptionsLiquidGlass` sincronizado de vuelta con `PatataConfig.syncLiquidGlassFromLiteMode(...)` (`LiteMode.java:172-173`).
