# Registro de cambios (Changelog)

## [0.2.1-alpha] — 2026-11-27

- **Versión de PatataGram:** `0.2.1-alpha` (`PATATA_VERSION_CODE = 2`)
- **Proyecto base:** Telegram para Android `13.0.2` (`APP_VERSION_CODE = 7175`, `versionCode` `afat` = `71759`, commit base `68c6775ac`)
- **Identificador de paquete Release:** `org.telegram.messenger.patatagram`

### Cambios propios de PatataGram
- **Identidad y configuración:**
  - Paquete oficial `org.telegram.messenger.patatagram` en Release (`org.telegram.messenger.patatagram.debug` en Debug y `org.telegram.messenger.patatagram.web` en Standalone).
  - Temas integrados **Twilight** y **Cotton Candy** (`.attheme`) e iconografía adaptativa propia.
  - Panel de ajustes propio (`PatataSettingsActivity`) organizado por tarjetas y subpantallas.
- **Traducción:**
  - Diálogo manual (`PatataTranslateAlert`) y barra continua (`PatataContinuousTranslateController`).
  - Proveedores configurables (`google_web` y `telegram_native`), modos de visualización (*solo traducción* o *traducción + original*) y bandera del idioma original detectado.
- **Historial de mensajes eliminados:**
  - Base de datos SQLite local (`PatataDeletedMessagesDatabase`), bóveda multimedia (`PatataDeletedMessagesManager`) y visor dedicado (`PatataDeletedMessagesActivity`).
  - Opción independiente *«Conservar en el chat si los elimino yo»*.
- **Privacidad y utilidades:**
  - Ocultar mensajes de usuarios bloqueados en grupos (`PatataBlockedUsersController`).
  - Opciones para nota de voz a música, copia/reenvío, capturas de pantalla y modo fantasma.
- **Credenciales y firma:**
  - Inyección de `PATATAGRAM_API_ID` y `PATATAGRAM_API_HASH` desde `local.properties` / variables de entorno hacia `BuildConfig` con validación en `preBuild`.
  - Exigencia de keystore privado en compilaciones `release` y `standalone`.

### Correcciones incluidas (pendientes de validación final en dispositivo)
- Manejo explícito de errores de `TLRPC.TL_auth_sendCode` en `AlertsCreator.processError` y `LoginActivity`, más fallbacks en el flujo de permisos previos al SMS (`requestCode == 6`).

### Características experimentales
- Personalización **Material You** (`PatataMaterialYouHelper`).
- **Liquid Glass** (desenfoque acelerado por GPU en Android 12+).
- **Transcripción de voz** (`PatataVoiceTranscriptionController` + `audio.c`).
- **Suspensión profunda (Deep Sleep)** (`PatataBackgroundManager`).
- **Optimizador de transferencias** (`PatataTransferOptimizer`, `DownloadRequestBudget.h`).

### Problemas conocidos y notas de migración
- **Cambio de `applicationId`:** Al pasar de `.beta` (`org.telegram.messenger.beta`) a `org.telegram.messenger.patatagram`, Android tratará esta compilación como una aplicación nueva; requiere instalación limpia y no conservará datos de instalaciones anteriores con otro paquete.
- **Notificaciones Push (FCM) y Play Integrity:** Con el `google-services.json` de ejemplo heredado y firma fuera de Google Play, las notificaciones push FCM y la atestación Play Integrity requieren configuración de Firebase propia / validación en dispositivo.
- **Historial de eliminados:** La independencia total entre las opciones de mostrar eliminados de terceros vs. propios y el respaldo en SQLite ante cierre abrupto siguen pendientes de ajuste/prueba en dispositivo tras la auditoría técnica.
