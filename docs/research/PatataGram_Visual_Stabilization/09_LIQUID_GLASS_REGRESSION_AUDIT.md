# 09 — Auditoría de Regresión Liquid Glass y Submenús

## 1. Separación Estricta de Estilos (`LIQUID_GLASS` / `BLUR` / `SOLID`)

- Corregido el último punto detectado en `ProfileActionsView.java` (`!isDesignSolid()` → `isDesignLiquidGlass()`), alineándolo con `PatataSectionGlassHelper`, `RecyclerListView`, `SectionsScrollView`, `AutoDeleteMessagesActivity` y `UniversalAdapter`.
- `ContactsActivity.java:340` mantiene `searchGlassBg` (`PatataLiquidGlassDrawable`) para Liquid Glass y Blur porque `PatataLiquidGlassDrawable` adapta internamente su renderizado entre `isLiquid` y `isBlur`.

## 2. Transición al Eliminar Wallpaper y Submenús

- `PatataHomeWallpaperManager`: `wallpaperGeneration` evita callbacks asíncronos tardíos; `resetWallpaper()` difiere `.recycle()` tras `notifyListeners()`; `drawWallpaper()` verifica `isWallpaperActive()`; `createDrawable(..., resourcesProvider)` resuelve dinámicamente `Theme.key_windowBackgroundGray`.
- `PatataSectionGlassHelper` y `UniversalFragment`: limpian `drawablePool` e invocan `listView.invalidateItemDecorations()` al cambiar wallpaper o estilo.
- Submenús revisados (`SettingsActivity`, `PatataSettingsActivity`, `UserInfoActivity`, `ThemeActivity`, `PrivacySettingsActivity`, `PrivacyControlActivity`, `PrivacyUsersActivity`, `NotificationsSettingsActivity`, `DataSettingsActivity`, `FiltersSetupActivity`, `SessionsActivity`, `LiteModeSettingsActivity`, `LanguageSelectActivity`, `AutoDeleteMessagesActivity`, `ProfileActivity`, `ContactsActivity` y pantallas `RecyclerListView.setSections()`): mantienen secciones consistentes y `PremiumPreviewFragment` conserva su diseño propio.
