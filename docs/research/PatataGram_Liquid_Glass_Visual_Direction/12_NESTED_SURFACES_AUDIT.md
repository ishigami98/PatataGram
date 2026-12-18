# 12 — Auditoría de Subpantallas y Navegación Anidada

## 1. Mecanismo Común Encontrado (Problema A)

Más de 45 pantallas y subsecciones nativas de Telegram 13.0.2 (`CacheControlActivity`, `DataAutoDownloadActivity`, `DataUsage2Activity`, `FilterCreateActivity`, `NotificationsCustomSettingsActivity`, `NotificationsSoundActivity`, `PasscodeActivity`, `TwoStepVerificationActivity`, `WallpapersListActivity`, `StickersActivity`, `ProxyListActivity`, `ArchiveSettingsActivity`, `SaveToGallerySettingsActivity`, `PrivacyControlActivity`, `PrivacyUsersActivity`, etc.) comparten el mismo patrón:
1. `listView.setSections()` -> `RecyclerListView.setSections(int padding, float roundRadius, boolean topPadding)`, que pasaba `this::drawBackgroundRect` (relleno opaco `Theme.key_windowBackgroundWhite`).
2. `SectionsScrollView.drawSectionBackground(...)` (usado en `AutoDeleteMessagesActivity`) llamaba directamente a `RecyclerListView.drawBackgroundRect(...)`.
3. `actionBar.setAdaptiveBackground(listView)` (`ActionBar.adaptive_updateColor()`) pintaba `Theme.key_windowBackgroundGray` opaco sobre la barra superior.
4. `fragmentView` asignaba `ColorDrawable(Theme.key_windowBackgroundGray)` sin recibir el fondo global al navegar en profundidad.

## 2. Solución Arquitectónica Compartida

- **`RecyclerListView.setSections(int, float, boolean)`**: utiliza un `PatataSectionGlassHelper` (`SETTINGS_PANEL`, `frostedBlurMode = true`) con listeners adjuntos al ciclo de vista cuando `!PatataGlassConfig.isDesignSolid() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`, manteniendo `drawBackgroundRect` como fallback en modo Sólido o API < 31.
- **`SectionsScrollView`**: delega en `PatataSectionGlassHelper` bajo las mismas condiciones, y `AutoDeleteMessagesActivity` evita fijar `windowBackgroundWhite` opaco en `checkBoxContainer` fuera del modo Sólido.
- **`ActionBar.adaptive_updateColor()`**: mantiene transparencia cuando `adaptive_topColorKey == Theme.key_windowBackgroundGray` y está activo Liquid Glass o el wallpaper global.
- **`BaseFragment.onBecomeFullyVisible()` + `PatataSectionGlassHelper.propagateGlobalWallpaperIfEligible(...)`**: propaga `PatataHomeWallpaperManager.createDrawable(...)` a cualquier `fragmentView` con `ColorDrawable(windowBackgroundGray)` que contenga un `RecyclerListView` con secciones o un `SectionsScrollView`.
