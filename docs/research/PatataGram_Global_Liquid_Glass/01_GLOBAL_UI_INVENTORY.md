# 01 — Global UI Inventory

## Inventario de superficies inspeccionadas y su soporte `blur3` / Liquid Glass

| Categoría | Superficie / Pantalla | Clase responsable | Estado tras esta fase |
|---|---|---|---|
| **Barra inferior** | Barra flotante principal | `LiquidGlassBar` (PR #1) / `MainTabsLayout` (fallback) | Conservado intacto del PR #1; añade `OnTabLongClickListener` para Perfil. |
| **A. Barras superiores** | Encabezado de Chats, búsqueda, pestañas de carpetas | `DialogsActivity` (`iBlur3FactoryLiquidGlass`, `BlurredBackgroundProviderImpl.topPanel`) | Liquid Glass global PR #1 + rim especular. |
| **A. Barras superiores** | Encabezado de Llamadas | `CallLogActivity` (`iBlur3FactoryLiquidGlass`, `topPanel`) | Liquid Glass global PR #1 + rim especular. |
| **A. Barras superiores** | Encabezado de Perfil | `ProfileActivity` (`iBlur3FactoryLiquidGlass`) | Liquid Glass global PR #1 + rim especular. |
| **A. Barras superiores** | Encabezado de Ajustes | `SettingsActivity` (`actionBarBackground`) | Actualizado de `drawBlurRect` a `BlurredBackgroundDrawableViewFactory(iBlur3SourceGlass)` con Liquid Glass PR #1. |
| **A. Barras superiores** | Contactos | `ContactsActivity` (`iBlur3SourceGlass`) | Conserva fuente `blur3` y compatibilidad; barra estándar preservada cuando no usa drawable flotante. |
| **B. Conversaciones** | Barra superior, barra de escritura, panel de respuestas, edición, tags | `ChatActivity`, `ChatActivityEnterView` (`glassBackgroundDrawableFactory`, `bottomPanelChatActivity`, `topPanelChatActivity`) | Liquid Glass global PR #1 con preset `INPUT_BAR` / `HEADER_BAR`. |
| **C. Stickers y multimedia** | Panel de stickers, emojis, GIF, categorías, búsqueda | `EmojiView` (`blurredBackgroundDrawableFactory`, `emojiViewButton`) | Superficie del panel con preset `PANEL_SHEET` (stickers y emojis internos nítidos). |
| **D. Menús y popups** | Menús contextuales y selector rápido de perfiles | `ItemOptions` (`scrimBlur3SourceBitmap`, `scrimMenuBackground`) | `setLiquidGlassEffectAllowed` habilitado + transparencia calibrada (`0.48f–0.52f`). |
| **D. Ajustes PatataGram** | Pantallas de configuración propia | `PatataSettingsActivity` | Conservado limpio para legibilidad de listas y controles. |
