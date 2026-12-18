# 06 — Matriz de Validación del Actualizador In-App

| Escenario | Verificación estática | Prueba física pendiente |
|---|---|---|
| Detección de Release nueva (`UPDATE_AVAILABLE`) | Revisado flujo en `PatataUpdateManager` y `PatataSettingsActivity` | Sí |
| Diálogo modal Frosted Glass (claro / oscuro / DeX / tablet) | Revisado `PatataUpdateDialog` con `SurfacePreset.DIALOG` | Sí |
| Notas Markdown + enlaces + imagen promocional opcional | Revisado `PatataReleaseNotesParser` | Sí |
| Descarga en curso (`DOWNLOADING`) con progreso y tamaños | Revisado `startDownload()` y `SmoothProgressBar` | Sí |
| Cancelación real (`CANCELLED`) y limpieza `.part` | Revisado `cancelDownload()` y `downloadGeneration` | Sí |
| Verificación (`VERIFYING`) -> `READY_TO_INSTALL` + `Later` | Revisado `verifyApkFile()` y persistencia del APK | Sí |
| Permiso `ACTION_MANAGE_UNKNOWN_APP_SOURCES` + retorno en `onResume` | Revisado `onHostActivityResumed()` en `LaunchActivity` | Sí |
| Instalador nativo `FileProvider` ("Update this app?") | Revisado `installDownloadedApk()` y `provider_paths.xml` | Sí |
