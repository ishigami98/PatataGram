# 07 — Resolución Determinista en PatataGalleryPicker

## 1. Defecto Corregido en la Auditoría

En la versión inicial de `PatataGalleryPicker.createPickIntent(pkg)`:
- Se construía `new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)` y luego `intent.setType("image/*")`, lo que en Android sobrescribe/limpia el `data` URI.
- Además, `resolveGalleryIntent` validaba `activityInfo.packageName` pero no fijaba el `ComponentName` resuelto.

## 2. Resolución Determinista Actual

1. `getPrioritizedCandidatePackages()` antepone los paquetes del fabricante detectado (`Build.MANUFACTURER` / `Build.BRAND`), seguido por el resto de candidatos OEM y Google Photos.
2. Para cada paquete instalado (`pm.getPackageInfo(pkg, 0)`):
   - Prueba `createPickUriIntent(pkg)` usando `intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")` + `setPackage(pkg)`.
   - Si no resuelve, prueba `createPickTypeIntent(pkg)` (`ACTION_PICK` + `setType("image/*")` + `setPackage(pkg)`).
   - Si no resuelve, prueba `createGetContentIntent(pkg)` (`ACTION_GET_CONTENT`, `CATEGORY_OPENABLE`, `setType("image/*")` + `setPackage(pkg)`).
3. `resolveGalleryIntent(...)` comprueba `pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)` verificando `activityInfo.exported == true` y `packageName.equals(info.activityInfo.packageName)`, y fija `intent.setClassName(info.activityInfo.packageName, info.activityInfo.name)` para impedir que Android abra otra app.
4. Si ningún candidato resuelve o falla al lanzar, recurre a `ACTION_OPEN_DOCUMENT` (`CATEGORY_OPENABLE`, `image/*`, `FLAG_GRANT_READ_URI_PERMISSION`).
