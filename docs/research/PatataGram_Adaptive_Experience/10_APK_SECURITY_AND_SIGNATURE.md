# 10 — APK Security and Signature Verification

## 1. Controles previos a la descarga
- Validación estricta HTTPS y host permitido (`github.com`, `api.github.com`, `*.githubusercontent.com`) en la URL inicial y en cada redirección (`MAX_REDIRECTS = 5`, `instanceFollowRedirects = false`).
- Bloqueo explícito si la app instalada es compilación Debug (`packageName.endsWith(".debug")` o `BuildConfig.DEBUG`) frente a una release oficial (`DEBUG_BUILD_MISMATCH`).

## 2. Controles posteriores a la descarga (`verifyApkFile`)
Antes de permitir la instalación, `PatataUpdateManager.verifyApkFile(...)` verifica:
1. **Tamaño exacto:** `totalRead == info.assetSize` (cuando `assetSize > 0`).
2. **SHA-256 (cuando existe en release):** compara el hash calculado durante el streaming contra `asset.digest` (`sha256:...`) o el hash publicado en `body`.
3. **Integridad APK:** `PackageManager.getPackageArchiveInfo(path, GET_SIGNING_CERTIFICATES | GET_SIGNATURES)` debe devolver `PackageInfo` válido.
4. **Identidad de paquete:** `archiveInfo.packageName` debe coincidir exactamente con `context.getPackageName()`.
5. **Compatibilidad `minSdkVersion`:** en API 24+, `archiveInfo.applicationInfo.minSdkVersion <= Build.VERSION.SDK_INT`.
6. **Protección anti-downgrade:** `archiveVersionCode >= installedVersionCode` (y si es igual, `versionName` estrictamente mayor).
7. **Verificación de firma criptográfica:** extrae el conjunto de huellas SHA-256 de los certificados firmantes de la app instalada y del APK descargado (`SigningInfo` en API 28+ / `signatures` en API < 28). Si no coinciden exactamente, elimina el APK y bloquea con `SIGNATURE_MISMATCH`.
