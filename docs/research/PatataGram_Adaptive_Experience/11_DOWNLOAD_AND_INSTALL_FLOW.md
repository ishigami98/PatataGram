# 11 — Download and Install Flow

## 1. Descarga en segundo plano
- `PatataUpdateManager` es un singleton a nivel de aplicación con un `ExecutorService` dedicado (`PatataUpdateWorker`), por lo que la descarga y verificación sobreviven cambios de orientación y recreación de `Activity` / `PatataSettingsActivity`.
- Se impiden descargas simultáneas duplicadas (`if (state == State.DOWNLOADING || state == State.CHECKING) return;`).
- El archivo se escribe temporalmente en `files/cache/patatagram_update.apk.part` y solo se renombra a `patatagram_update.apk` tras superar tamaño y SHA-256.
- El progreso (`0..100%`) se notifica al hilo principal cada ~150 ms y actualiza la UI sin bloquear el hilo principal.

## 2. Flujo oficial de instalación
1. Cuando la verificación pasa, el estado cambia a `READY_TO_INSTALL` y aparece el botón **Instalar actualización**.
2. En Android 8.0+ (API 26+), `canRequestPackageInstalls()` comprueba si el usuario concedió permiso de fuentes desconocidas; si no, abre `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` para el paquete actual.
3. Si está autorizado, genera una URI segura mediante `FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", apk)` (cubierto por `<files-path name="cache" path="/cache/"/>` en `res/xml/provider_paths.xml`) y lanza `Intent.ACTION_VIEW` con `application/vnd.android.package-archive` y `FLAG_GRANT_READ_URI_PERMISSION`.
4. No existe instalación silenciosa ni intento de ocultar el instalador del sistema.
