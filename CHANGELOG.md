# Registro de cambios (Changelog)

## [0.2.1-alpha] — 2026-11-27

- **Versión de PatataGram:** `0.2.1-alpha` (`PATATA_VERSION_CODE = 2`)
- **Proyecto base:** Telegram para Android `13.0.2` (`APP_VERSION_CODE = 7175`, `versionCode` `afat` = `71759`, commit base `68c6775ac`)
- **Identificador de paquete Release:** `org.telegram.messenger.patatagram`

### Nuevas funcionalidades
- **Identidad independiente y paquetes:**
  - Configuración de `org.telegram.messenger.patatagram` en Release, `org.telegram.messenger.patatagram.debug` en Debug y `org.telegram.messenger.patatagram.web` en Standalone.
  - Temas integrados **Twilight** y **Cotton Candy** (`.attheme`) e iconografía adaptativa propia.
  - Panel de ajustes de PatataGram (`PatataSettingsActivity`) organizado por tarjetas y subpantallas.
- **Traducción:**
  - Traducción manual (`PatataTranslateAlert`) y barra continua (`PatataContinuousTranslateController`).
  - Proveedores configurables (`google_web` y `telegram_native`), modos de visualización (*solo traducción* o *traducción + original*) y bandera del idioma original detectado.
- **Historial de mensajes eliminados y multimedia:**
  - Base de datos SQLite local (`PatataDeletedMessagesDatabase`), bóveda multimedia física (`PatataDeletedMessagesManager`) y visor dedicado (`PatataDeletedMessagesActivity`).
  - Opción *«Conservar en el chat si los elimino yo»*.
- **Privacidad, red y utilidades:**
  - Controlador para ocultar mensajes de usuarios bloqueados en grupos (`PatataBlockedUsersController`).
  - Opciones de nota de voz a música, copia/reenvío, capturas de pantalla y modo fantasma.
  - Inyección segura de `PATATAGRAM_API_ID` y `PATATAGRAM_API_HASH` desde `local.properties` / variables de entorno hacia `BuildConfig` con validación en `preBuild`.
- **Documentación y capturas:**
  - Incorporación de capturas reales en `docs/screenshots/` (`01-modo-claro.jpg` y `02-modo-oscuro.jpg`) e integración en `README.md`.
  - Documentación completa (`README.md`, `NOTICE.md`, `THIRD_PARTY_LICENSES.md`, `CONTRIBUTING.md`, `SECURITY.md`).

### Correcciones y estabilidad
- Manejo explícito de errores de `TLRPC.TL_auth_sendCode` en `AlertsCreator.processError` y `LoginActivity`, más fallbacks en el flujo de permisos previos al SMS (`requestCode == 6`).
- Verificación funcional manual de la compilación `Release` por parte del desarrollador en dispositivo físico (instalación independiente, inicio de sesión, traducción manual y continua, historial de mensajes eliminados y visualización multimedia).

### Características experimentales / en evolución
- **Material You** (`PatataMaterialYouHelper`), **Liquid Glass** (desenfoque GPU en Android 12+), **Transcripción de voz** (`PatataVoiceTranscriptionController` + `audio.c`), **Suspensión profunda (Deep Sleep)** (`PatataBackgroundManager`) y **Optimizador de transferencias** (`PatataTransferOptimizer`, `DownloadRequestBudget.h`).

### Notas de migración y limitaciones conocidas
- **Cambio de `applicationId`:** Al pasar de `.beta` (`org.telegram.messenger.beta`) a `org.telegram.messenger.patatagram`, Android requiere instalación limpia.
- **Notificaciones Push (FCM):** El `google-services.json` incluido contiene clientes de ejemplo para compilación; las notificaciones push propias requieren un `google-services.json` de Firebase Console.
