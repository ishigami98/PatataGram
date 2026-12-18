# 03 — Status Bar and Edge-to-Edge

## 1. Comportamiento verificado
- `AndroidUtilities.enableEdgeToEdge(Window)` configura `WindowCompat.setDecorFitsSystemWindows(window, false)`, `statusBarColor = Color.TRANSPARENT`, `navigationBarColor = Color.TRANSPARENT`, `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` (API 30+) y `setStatusBarContrastEnforced(false)` (API 29+).
- `LaunchActivity` controla los iconos claros/oscuros de la barra de estado mediante `AndroidUtilities.setLightStatusBar(...)` según el tema activo (Claro, Oscuro, Twilight, Cotton Candy, Material You, One UI y Samsung DeX).
- Las cabeceras con `BlurredBackgroundDrawableRenderNode` (`DialogsActivity`, `CallLogActivity`, `SettingsActivity.actionBarBackground`, `ProfileActivity`, `ChatActivity`) dibujan detrás de la barra de estado respetando los `WindowInsets`, sin crear ninguna barra de estado falsa ni ocultar iconos del sistema.
