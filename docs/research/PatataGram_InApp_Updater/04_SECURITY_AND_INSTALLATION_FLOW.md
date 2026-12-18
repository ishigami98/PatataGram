# 04 — Flujo de Seguridad e Instalación

## 1. Verificaciones Conservadas

Antes de permitir instalar (`READY_TO_INSTALL` -> `installDownloadedApk`):
1. Origen HTTPS obligatorio y validación de host confiable (`github.com`, `api.github.com`, `*.githubusercontent.com`) en cada salto de redirección (`MAX_REDIRECTS = 5`).
2. Comprobación de tamaño exacto respecto a `assetSize`.
3. Verificación SHA-256 durante la descarga cuando `expectedSha256` está presente.
4. Validación de integridad del archivo APK (`PackageManager.getPackageArchiveInfo`).
5. Comprobación de `packageName` exacto y bloqueo en compilaciones Debug (`DEBUG_BUILD_MISMATCH`).
6. Comprobación de `minSdkVersion <= Build.VERSION.SDK_INT`.
7. Protección anti-downgrade por `versionCode` y `versionName`.
8. Comparación de certificados de firma SHA-256 con la app instalada.

## 2. Permiso de Instalación e Instalador Nativo

- Si `!canRequestPackageInstalls(activity)`, `PatataUpdateManager` cambia a `WAITING_FOR_PERMISSION` y abre `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES`.
- Al volver a la actividad, `LaunchActivity.onResume()` llama a `onHostActivityResumed(this)`: si el permiso fue concedido, continúa automáticamente con `Intent.ACTION_VIEW` usando `FileProvider` (`ApplicationLoader.getApplicationId() + ".provider"`); si no, el diálogo permanece abierto explicando el paso pendiente.
- Se respetan las restricciones del sistema operativo y de Samsung Auto Blocker.
