# 15 — Compatibility

## 1. Matriz por capacidades y versiones Android
- **Liquid Glass Magnifier:**
  - API 33+ (Android 13–17): lupa óptica AGSL completa (`FULL`).
  - API 31–32 (Android 12/12L): perfil `FROST` con blur nativo y sombra interna.
  - API < 31: perfil `TINT` sin shaders ni `RenderEffect`.
- **Navegación gestual y eliminación de long-press en pestañas:** compatible con todas las versiones soportadas por PatataGram.
- **Actualizador GitHub Releases:**
  - `FileProvider` (`${applicationId}.provider`) y `REQUEST_INSTALL_PACKAGES` compatibles en Android 8.0+ (`canRequestPackageInstalls()` + `ACTION_MANAGE_UNKNOWN_APP_SOURCES`) y anteriores.
  - **Release (`org.telegram.messenger.patatagram`) vs Debug (`org.telegram.messenger.patatagram.debug`):** `PatataUpdateManager` bloquea explícitamente la instalación de APKs Release sobre compilaciones Debug por diferencia de `packageName` y certificado de firma.
- **UI adaptativa DeX / escritorio:**
  - API 30+: `WindowManager.getCurrentWindowMetrics()` (incluyendo Samsung DeX, Android Desktop Mode y monitores externos).
  - API < 30: `Configuration.screenWidthDp` y `displaySize`.
