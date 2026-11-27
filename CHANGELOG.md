# Registro de cambios (Changelog)

Todas las modificaciones relevantes de PatataGram se documentan en este archivo.

## [0.2.1-alpha] — Base Telegram 13.0.2 (2026-11-27)

Primera publicación pública del código fuente de **PatataGram** en GitHub.

### Añadido
- **Identidad visual y temas propios:**
  - Temas integrados **Twilight** (oscuro) y **Cotton Candy** (claro) mediante archivos `.attheme`.
  - Soporte opcional para **Material You** (colores dinámicos en Android 12+) y **Liquid Glass** (desenfoque acelerado por GPU en Android 12+).
- **Panel de ajustes de PatataGram (`PatataSettingsActivity`):**
  - Pantalla principal organizada por tarjetas nativas con subpáginas dedicadas (*Apariencia*, *Traducción*, *Transcripción de voz*, *Privacidad*, *Batería y red*, *Acerca de*).
- **Historial de mensajes eliminados (`PatataDeletedMessagesManager` / `PatataDeletedMessagesDatabase`):**
  - Base de datos SQLite local para registrar mensajes eliminados y conservar archivos multimedia compatibles antes de su borrado físico.
  - Visor dedicado (`PatataDeletedMessagesActivity`).
  - Opciones independientes para mostrar mensajes eliminados en el chat y controlar si se conservan en el chat los mensajes eliminados por el propio usuario.
- **Traducción integrada:**
  - Traducción manual mediante diálogo (`PatataTranslateAlert`) y barra de traducción continua (`PatataContinuousTranslateController`).
  - Soporte de proveedores configurable (`google_web` y `telegram_native`).
  - Modos de visualización (solo traducción o traducción + original) e indicador con bandera del idioma original detectado.
- **Transcripción de voz (`PatataVoiceTranscriptionController`):**
  - Integración con transcripción nativa de Telegram y decodificación local PCM 16k en `audio.c` (experimental).
- **Control de batería y red:**
  - Modo opcional **Suspensión profunda** (`PatataBackgroundManager`) para pausar conexiones en segundo plano.
  - Optimizador de transferencias (`PatataTransferOptimizer` y ajuste de presupuesto en `DownloadRequestBudget.h`).
- **Privacidad y utilidades:**
  - Controlador para ocultar mensajes de usuarios bloqueados en grupos (`PatataBlockedUsersController`).
  - Opciones configurables en ajustes de PatataGram (nota de voz a música, permitir copia/reenvío, permitir capturas de pantalla y opciones de modo fantasma).
- **Seguridad de credenciales y compilación:**
  - Lectura de `PATATAGRAM_API_ID` y `PATATAGRAM_API_HASH` desde `local.properties` o variables de entorno, inyectados en `BuildConfig` con validación en `preBuild`.
  - Verificación obligatoria de keystore privado para tareas `release` / `standalone`.

### Corregido
- Manejo explícito de errores de `TLRPC.TL_auth_sendCode` en `AlertsCreator.processError` y `LoginActivity`, evitando silencios ante errores del servidor o cancelaciones de permisos en Android 16.
