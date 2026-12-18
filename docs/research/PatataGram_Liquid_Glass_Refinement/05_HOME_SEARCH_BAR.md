# 05 — Home Search Bar (`DialogsActivity` & `FragmentSearchField`)

## 1. Inspección
- En `DialogsActivity.java` (línea 5161), `fragmentSearchField` recibe:
  `iBlur3FactoryLiquidGlass.create(fragmentSearchField, BlurredBackgroundProviderImpl.topPanel(resourceProvider))`
- En `FragmentSearchField.java` (`setupBlurredBackground`, `dispatchDraw`), el `BlurredBackgroundDrawable` se dibuja con radio `20dp` y padding `4dp` detrás de `super.dispatchDraw(canvas)` (manteniendo nítidos el campo de texto, icono de búsqueda y botón de cerrar), respetando `setBlurredBackgroundVisibility(float)`.
- Al integrarse `PatataHomeWallpaperManager` en `iBlur3SourceGlass` de `DialogsActivity`, tanto `topPanelLayout` como `filterTabsView` y `fragmentSearchField` refractan en tiempo real el fondo personalizado del inicio junto con la lista de chats.
