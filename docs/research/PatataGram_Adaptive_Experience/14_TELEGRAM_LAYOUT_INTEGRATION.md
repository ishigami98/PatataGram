# 14 — Telegram Layout Integration

## 1. Reutilización de la infraestructura nativa de Telegram
No se introdujo un segundo gestor de fragmentos paralelo. Se reutilizó íntegramente el mecanismo nativo de `LaunchActivity`:
- `AndroidUtilities.checkDisplaySize(context, newConfiguration)` actualiza `currentWindowWidthDp`.
- `AndroidUtilities.isTabletForce()` delega en `PatataAdaptiveLayoutHelper.isWideWindowForTabletUi(currentWindowWidthDp, resTablet)`.
- En `LaunchActivity.onConfigurationChanged` y `LaunchActivity.onMultiWindowModeChanged`, `AndroidUtilities.resetTabletFlag()` + `invalidateTabletMode()` migra automáticamente `mainFragmentsStack`, `rightFragmentsStack` y `layerFragmentsStack`, reconstruye `setupActionBarLayout()` y preserva la conversación abierta (`setOpenedDialogId`).
- En `LaunchActivity.setupActionBarLayout()` (`onMeasure`, `onLayout`) y `checkLayout()`, la decisión de dos columnas utiliza `PatataAdaptiveLayoutHelper.shouldUseTwoColumnSplit(...)` en lugar de `!AndroidUtilities.isInMultiwindow`.

## 2. Preservación de estado
Al cambiar entre ancho estrecho, intermedio y amplio en DeX o multiventana, las pilas de fragmentos, el historial y la conversación activa se conservan mediante `invalidateTabletMode()`.
