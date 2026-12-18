# 02 — Diseño del Actualizador In-App

## 1. Arquitectura de Capas

- **Lógica y máquina de estados (`PatataUpdateManager`)**: `IDLE`, `CHECKING`, `UP_TO_DATE`, `UPDATE_AVAILABLE`, `DOWNLOADING`, `VERIFYING`, `PAUSED`, `READY_TO_INSTALL`, `WAITING_FOR_PERMISSION`, `INSTALLING`, `CANCELLED`, `ERROR`.
- **Metadatos (`PatataUpdateInfo`)**: conserva todos los campos previos y añade `promoImageUrl`, `commitSha` y `publishedAt` opcionales.
- **Procesamiento seguro de notas (`PatataReleaseNotesParser`)**: convierte Markdown limitado a `SpannableStringBuilder` sin HTML arbitrario ni WebView, y carga imágenes promocionales HTTPS de forma asíncrona.
- **Presentación modal (`PatataUpdateDialog`)**: diálogo centrado Frosted Glass (`PatataLiquidGlassDrawable` con `SurfacePreset.DIALOG` y `frostedBlurMode = true`), encabezado y barra de progreso fijos arriba, cuerpo `What's new` desplazable en el centro y botones inferiores fijos con divisores finos.
- **Integración de ciclo de vida**: `PatataSettingsActivity` muestra `PatataUpdateDialog` y `LaunchActivity.onResume()` invoca `PatataUpdateManager.getInstance().onHostActivityResumed(this)`.
