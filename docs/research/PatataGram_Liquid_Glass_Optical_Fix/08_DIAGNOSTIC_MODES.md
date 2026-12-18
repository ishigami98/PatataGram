# 08 — Diagnostic Modes

## 1. Enumeración `MainTabsLayout.GlassDiagnosticMode`
Se añadieron cuatro modos temporales en `MainTabsLayout`:
- `FINAL_GLASS` *(por defecto)*: composición completa de 4 capas (backdrop + lupa + cristal + pestañas nítidas).
- `BACKDROP_ONLY`: desactiva magnificación, refracción, Fresnel, especular, dispersión, sombra interna, tinte y capa de texto para inspeccionar directamente si `magnifierBackdropView` está capturando la región exacta del contenido inferior.
- `MAGNIFICATION_ONLY`: activa únicamente la magnificación radial convexa sobre el backdrop.
- `REFRACTION_ONLY`: activa únicamente la refracción periférica de Snell sobre el backdrop.

## 2. Activación y desactivación
- Por defecto permanece en `GlassDiagnosticMode.FINAL_GLASS` sin alterar preferencias de usuario.
- Para depuración en tiempo de ejecución o desde código de prueba: `tabsView.setDiagnosticMode(MainTabsLayout.GlassDiagnosticMode.<MODO>)` y `tabsView.getDiagnosticMode()`.
