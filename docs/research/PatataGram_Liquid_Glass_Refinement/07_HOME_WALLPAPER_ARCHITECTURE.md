# 07 — Home Wallpaper Architecture

## 1. Diseño independiente de los fondos de chat
`PatataHomeWallpaperManager` (`TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java`) gestiona exclusivamente el fondo de la pantalla principal de chats (`DialogsActivity` cuando `!isArchive() && !isCommunity()`), sin tocar `Theme.cachedWallpaper` ni los fondos individuales de conversaciones.

## 2. Almacenamiento y rendimiento
- **Selección sin permisos de almacenamiento:** utiliza `Intent.ACTION_OPEN_DOCUMENT` (`image/*`, `CATEGORY_OPENABLE`) desde `PatataSettingsActivity`.
- **Importación segura y asíncrona:** en `Utilities.globalQueue`, lee dimensiones (`inJustDecodeBounds`), aplica `inSampleSize` para limitar el lado mayor a `2048px`, corrige orientación mediante `ExifInterface` y guarda una copia persistente en `filesDir/patata_home_wallpaper.jpg` (calidad JPEG 92).
- **Resiliencia:** si el archivo privado es eliminado o no puede decodificarse, desactiva automáticamente `KEY_HOME_WALLPAPER_ENABLED` sin bloquear ni lanzar excepciones.
- **Caché en memoria:** mantiene `cachedBitmap` reutilizable con `Matrix` y `Paint` preasignados para evitar asignaciones en `onDraw()`.
