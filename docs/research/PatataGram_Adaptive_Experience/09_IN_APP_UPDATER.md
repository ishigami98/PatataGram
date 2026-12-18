# 09 — In-App Updater

## 1. Componentes implementados
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataUpdateInfo.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataUpdateManager.java`
- Integración en `PatataSettingsActivity.java` (`SCREEN_UPDATES`, `ITEM_CATEGORY_UPDATES`) y cadenas EN/ES en `strings.xml`.

## 2. Comparación de versiones
- Lee `installedVersionCode` vía `PackageInfoCompat.getLongVersionCode(...)` e `installedVersionName` desde `PackageManager` (con respaldo en `PatataConfig`).
- Si el `body` de la release incluye metadato `versionCode: <número>`, prioriza la comparación numérica de `versionCode`; en su defecto compara numéricamente segmento a segmento `remoteVersionName` vs `installedVersionName` (`compareVersionNames`).
- Nunca ofrece una versión igual o inferior como actualización.
- Cuando está actualizada, muestra exactamente: *"PatataGram está actualizado. Estás utilizando la última versión disponible."* (y su equivalente en inglés).

## 3. Estados gestionados
`IDLE`, `CHECKING`, `UP_TO_DATE`, `UPDATE_AVAILABLE`, `DOWNLOADING`, `PAUSED`, `READY_TO_INSTALL`, `ERROR` (con códigos específicos `NETWORK_ERROR`, `GITHUB_UNAVAILABLE`, `NO_COMPATIBLE_APK`, `DEBUG_BUILD_MISMATCH`, `DOWNLOAD_INTERRUPTED`, `INVALID_APK`, `SIGNATURE_MISMATCH`, `PACKAGE_MISMATCH`, `VERSION_DOWNGRADE`, `SHA256_MISMATCH`, `MIN_SDK_INCOMPATIBLE`).
