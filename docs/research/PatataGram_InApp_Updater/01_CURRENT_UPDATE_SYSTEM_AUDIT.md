# 01 — Auditoría del Sistema de Actualización Previo

## 1. Componentes Auditados

- `PatataUpdateManager.java` (`org.telegram.messenger.patatagram.updater`)
- `PatataUpdateInfo.java` (`org.telegram.messenger.patatagram.updater`)
- `PatataSettingsActivity.java` (`SCREEN_UPDATES`)
- `AndroidManifest.xml` (`REQUEST_INSTALL_PACKAGES` y `androidx.core.content.FileProvider` con `${applicationId}.provider`)
- `res/xml/provider_paths.xml` (`<files-path name="cache" path="/cache/"/>`)

## 2. Hallazgos Principales

1. `PatataUpdateManager` ya implementaba consulta a `https://api.github.com/repos/ishigami98/PatataGram/releases/latest`, descarga HTTPS con validación de redirecciones confiables, SHA-256, `getPackageArchiveInfo`, verificación de `packageName`, `minSdkVersion`, anti-downgrade y comparación de certificados SHA-256, además de `FileProvider` e invocación de `Intent.ACTION_VIEW`.
2. Limitaciones detectadas frente al flujo deseado:
   - La interfaz anterior en `PatataSettingsActivity` consistía en filas planas sin diálogo modal flotante ni notas enriquecidas.
   - Faltaban estados explícitos para `VERIFYING`, `WAITING_FOR_PERMISSION`, `INSTALLING` y `CANCELLED`.
   - `cancelDownload()` solo levantaba `cancelRequested` sin desconectar la conexión HTTP activa ni proteger frente a callbacks rezagados con contador generacional.
   - Al regresar de `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES`, no había reanudación automática vía `onHostActivityResumed(Activity)`.
