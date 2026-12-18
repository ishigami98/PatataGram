# 03 — Cobertura de Submenús y Superficies

## 1. Inventario de Pantallas Inspeccionadas y Corregidas

| Pantalla / Componente | Mecanismo | Estado |
|---|---|---|
| `SettingsActivity` | `UniversalRecyclerView` + `PatataSectionGlassHelper` | Cubierto |
| `PatataSettingsActivity` (`UniversalFragment`) | `UniversalAdapter` + `PatataSectionGlassHelper` + `invalidateItemDecorations()` | Corregido |
| `UserInfoActivity` (Cuenta) | `UniversalFragment` + `UniversalAdapter` + `onInsets` | Cubierto |
| `ThemeActivity` (Chat Settings) | `PatataSectionGlassHelper` + `onInsets` | Cubierto |
| `PrivacySettingsActivity` | `PatataSectionGlassHelper` + `onInsets` | Cubierto |
| `PrivacyControlActivity` / `PrivacyUsersActivity` | `PatataSectionGlassHelper.attachToSettingsScreen` | Cubierto |
| `NotificationsSettingsActivity` / `DataSettingsActivity` / `FiltersSetupActivity` / `SessionsActivity` / `LiteModeSettingsActivity` / `LanguageSelectActivity` | `PatataSectionGlassHelper.attachToSettingsScreen` + `BaseFragment.onInsetsInternal` | Cubierto |
| Submenús con `RecyclerListView.setSections()` (45+ pantallas: `CacheControlActivity`, `PasscodeActivity`, `TwoStepVerificationActivity`, `DataAutoDownloadActivity`, `DataUsage2Activity`, `NotificationsCustomSettingsActivity`, `FilterCreateActivity`, `WallpapersListActivity`, `StickersActivity`, etc.) | `RecyclerListView.setSections(int, float, boolean)` + `BaseFragment.onBecomeFullyVisible()` (`propagateGlobalWallpaperIfEligible`) + `ActionBar.adaptive_updateColor()` | Corregido (aislado a `isDesignLiquidGlass()`) |
| `AutoDeleteMessagesActivity` / `SectionsScrollView` | `SectionsScrollView` + `checkBoxContainer` | Corregido (aislado a `isDesignLiquidGlass()`) |
| `ProfileActivity` / `ContactsActivity` | `PatataSectionGlassHelper` + `AboutLinkCell` | Cubierto |
| `PremiumPreviewFragment` | Diseño con cabecera gradiente propia (`GradientHeaderActivity`) | Pendiente / Excluido intencionalmente por diseño propio |
