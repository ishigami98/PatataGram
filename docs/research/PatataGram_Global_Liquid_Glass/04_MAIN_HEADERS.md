# 04 — Main Headers

## 1. Integración unificada en encabezados
- **Chats (`DialogsActivity`), Llamadas (`CallLogActivity`), Perfil (`ProfileActivity`) y Chat (`ChatActivity`):** ya emplean `BlurredBackgroundDrawableViewFactory` con `setLiquidGlassEffectAllowed(...)` y `BlurredBackgroundProviderImpl.topPanel` / `topPanelChatActivity`. Al actualizar `BlurredBackgroundDrawableRenderNode` y calibrar el alfa en `BlurredBackgroundProviderImpl` (`0.38f` en modo PR #1 Liquid Glass), sus encabezados pasan a renderizar refracción periférica, vibrancy y borde especular 1dp sobre el contenido real que se desplaza por detrás.
- **Ajustes (`SettingsActivity`):** se actualizó `actionBarBackground` para crear un `BlurredBackgroundDrawable` desde `iBlur3SourceGlass` con `setLiquidGlassEffectAllowed(true)` y `topPanel`, manteniendo `contentView.drawBlurRect(...)` como fallback cuando Liquid Glass no está disponible.
- **Legibilidad:** los títulos, botones e iconos permanecen en la capa superior de `ActionBar` fuera del `RenderEffect`, conservando nitidez total.
