# 08 — Auditoría de Entrega del URI (Settings → Editor)

## 1. Recorrido Verificado

1. **`PatataSettingsActivity` (`ITEM_HOME_WALLPAPER_CHOOSE`)**: llama a `PatataGalleryPicker.launchImagePicker(this, REQ_CODE_HOME_WALLPAPER)`.
2. **Resultado (`onActivityResultFragment`)**: comprueba `requestCode == REQ_CODE_HOME_WALLPAPER && resultCode == Activity.RESULT_OK && data != null && data.getData() != null`.
   - `RESULT_CANCELED` o `data == null` se ignoran limpiamente sin errores.
3. **Entrega a `PatataWallpaperEditorActivity`**: recibe `Uri sourceUri` directamente sin convertir a ruta física.
4. **Carga (`loadInitialBitmap` → `PatataHomeWallpaperManager.loadPreviewFromUri`)**:
   - Abre el `Uri` mediante `context.getContentResolver().openInputStream(uri)` dentro de `try/catch (Throwable)`.
   - Calcula `inSampleSize` y aplica orientación EXIF.
   - Si `bmp == null`, no bloquea ni cierra la app.
5. **Persistencia al pulsar Apply (`commitWallpaper`)**:
   - Guarda una copia JPEG propia en `ctx.getFilesDir()/patata_home_wallpaper.jpg`, por lo que no depende del permiso temporal del `content://` URI tras cerrar el editor ni solicita permisos amplios de almacenamiento.
