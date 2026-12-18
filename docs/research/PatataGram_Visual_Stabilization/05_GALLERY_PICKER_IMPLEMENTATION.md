# 05 — Implementación del Selector Inteligente de Galerías

## 1. Componentes

- **`PatataGalleryPicker.java`** (`org.telegram.messenger.patatagram.ui`):
  - `getPrioritizedCandidatePackages()`: ordena los candidatos anteponiendo el fabricante actual (`Build.MANUFACTURER` / `Build.BRAND`).
  - `buildPrioritizedIntents(Context)`: verifica instalación con `pm.getPackageInfo(...)`, construye `Intent.ACTION_PICK` (`MediaStore.Images.Media.EXTERNAL_CONTENT_URI`, `image/*`) o `Intent.ACTION_GET_CONTENT` (`CATEGORY_OPENABLE`, `image/*`) con `setPackage(pkg)` y `FLAG_GRANT_READ_URI_PERMISSION`, y valida con `pm.resolveActivity(..., PackageManager.MATCH_DEFAULT_ONLY)` que la Activity exista y esté exportada para ese paquete.
  - `launchImagePicker(BaseFragment, int)`: intenta lanzar la galería priorizada capturando `ActivityNotFoundException` / `SecurityException` y recurriendo al siguiente candidato o a `createSystemFilesFallbackIntent()` (`ACTION_OPEN_DOCUMENT`).
- **`AndroidManifest.xml`**: declarados los 14 paquetes dentro de `<queries>`.
- **`PatataSettingsActivity.java`**: `ITEM_HOME_WALLPAPER_CHOOSE` invoca `PatataGalleryPicker.launchImagePicker(this, REQ_CODE_HOME_WALLPAPER)`, manteniendo intacto `onActivityResultFragment` -> `PatataWallpaperEditorActivity`.
