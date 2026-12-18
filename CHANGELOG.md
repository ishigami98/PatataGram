# Registro de cambios (Changelog)

## [1.2.4] — 2026-12-18

- **Versión de PatataGram:** `1.2.4` (`PATATA_VERSION_CODE = 6`)
- **Creador:** `Ishigami` (`@ishigami98`) — *Created by Ishigami (@ishigami98)*
- **Proyecto base:** Telegram para Android `13.0.2` (`APP_VERSION_CODE = 7179`, `versionCode` `afat` = `71799`, `bundleAfat` = `71791`, commit base `68c6775ac`)
- **Identificador de paquete Release:** `org.telegram.messenger.patatagram`

### Liquid Glass, Blur y fondo global
- Alineación vertical exacta del fondo global (`createScreenAlignedDrawable`) entre `ActionBar` y `fragmentView`, respetando los colores originales (`actionBarDefault`, `windowBackgroundWhite`, `windowBackgroundGray`) cuando no hay wallpaper personalizado.
- Activación completa de cristal esmerilado (`CONTENT_FROST` / `FROSTED_CHROME`) tanto en modo **Liquid Glass** como en modo **Blur** en `PatataSectionGlassHelper`, `RecyclerListView` y `UniversalAdapter`.
- Propagación de fondo global y cristal esmerilado a `QrActivity` (preservando la tarjeta QR blanca), `PatataDesignStyleActivity`, `ChatbotsActivity`, `StickersActivity`, `WebBrowserSettings`, `UserInfoActivity` (canal personal), `DefaultThemesPreviewCell` (*Browse Themes*), `ThemesHorizontalListCell` (*Build my own theme*), `CacheControlActivity`, `CachedMediaLayout`, `DataUsage2Activity`, `PremiumPreviewFragment` (tarjeta de planes), `GradientHeaderActivity` (*Telegram Stars*), `CallLogActivity`, `InviteContactsActivity`, `GroupCreateActivity` y `GroupCreateSectionCell` / `GraySectionCell`.

### Ventanas modales y BottomSheets
- Corrección de `AlertDialog`, `BottomSheet`, `BottomSheetWithRecyclerListView`, `NewContactBottomSheet`, `UserSelectorBottomSheet` (*Send a Gift*), `ChatAttachAlert`, `ChatAttachAlertPhotoLayout` (botón *Allow Access to Camera*) y `UsersAlertBase` (*Join Requests*) con cristal esmerilado en el panel inferior y área exterior superior limpia y transparente.
- Limpieza de ciclo de vida del backdrop (`unbindCrossWindowFrostedBackdrop`), actualización dinámica de `fallbackBg` en `ChatAttachAlert` y coordenadas relativas a `rootView` para compatibilidad con Samsung DeX y multiventana.

### Navegación, transiciones y Actualizador
- Eliminación del parpadeo de color sólido en frame 0 al presentar fragmentos en `ActionBarLayout`, restauración simétrica de visibilidad de `ActionBar` en swipe-back, `closeLastFragment()` y `bringToFront()`, y eliminación de fondo sólido inferior en `ProfileActivity` y recorte superior del avatar en `SettingsActivity`.
- Mejoras en el actualizador integrado: esquinas redondeadas limpias en `PatataUpdateDialog`, renderizado seguro de notas HTML en `PatataReleaseNotesParser` y eliminación del parpadeo de la lista en `PatataSettingsActivity` durante la descarga.

---

## [1.2.3] — 2026-12-18 (Update System Preview)

- **Versión de PatataGram:** `1.2.3` (`PATATA_VERSION_CODE = 5`)
- **Creador:** `Ishigami` (`@ishigami98`) — *Created by Ishigami (@ishigami98)*
- **Proyecto base:** Telegram para Android `13.0.2` (`APP_VERSION_CODE = 7178`, `versionCode` `afat` = `71789`, `bundleAfat` = `71781`, commit base `68c6775ac`)
- **Identificador de paquete Release:** `org.telegram.messenger.patatagram`

### Actualizador in-app (Vista previa)
- Diálogo modal flotante Frosted Glass (`PatataUpdateDialog`) con soporte adaptable (`MeasureSpec`) para móviles, tablets y Samsung DeX, y externalización completa de cadenas en inglés y español.
- Parser seguro de notas Markdown (`PatataReleaseNotesParser`) con enlaces exclusivamente HTTPS y validación manual por salto en redirecciones de imágenes promocionales.
- Máquina de estados ampliada en `PatataUpdateManager` (`VERIFYING`, `WAITING_FOR_PERMISSION`, `INSTALLING`, `CANCELLED`), control generacional `downloadGeneration`, verificación de APK antes del renombrado final y reanudación en `LaunchActivity.onResume()`.
- Conservadas todas las comprobaciones de seguridad: HTTPS + hosts GitHub, tamaño exacto, SHA-256, `packageName`, `minSdk`, anti-downgrade y comparación de certificados SHA-256.

### Liquid Glass, Wallpaper global y Galerías
- Perfiles ópticos diferenciados (`FOCAL_LENS`, `FLOATING_CONTROL`, `FROSTED_CHROME`, `CONTENT_FROST`) con material esmerilado neutro cuando no hay wallpaper en tema claro y oscuro, manteniendo `LiquidGlassBar` intacto.
- Separación estricta entre `LIQUID_GLASS`, `BLUR` y `SOLID`.
- Propagación de `CONTENT_FROST` y `FROSTED_CHROME` a `AlertDialog`, `BottomSheet`, `NewContactBottomSheet`, `PatataDesignStyleActivity`, `TopicsFragment` y submenús nativos (`AutoDeleteMessagesActivity`, `FiltersSetupActivity`, `SaveToGallerySettingsActivity`, `NotificationsSoundActivity`, `ProxyListActivity`, `PrivacyControlActivity`, `UniversalAdapter`).
- Selector inteligente de galerías (`PatataGalleryPicker`) con prioridad OEM y fallback a `ACTION_OPEN_DOCUMENT`.

### Estabilidad y correcciones
- Eliminada la solicitud automática de «Alertas en pantalla completa» en `DialogsActivity.onResume()` (conservando intacto `USE_FULL_SCREEN_INTENT` y VoIP).
- Corregidos títulos/flechas superpuestos en `ActionBar` / `ActionBarLayout` / `ContactsActivity`, declaraciones duplicadas de ciclo de vida en `ActionBarLayout` y protección `if (!inActionMode)`.

---

## [1.2.2] — 2026-12-10

- **Versión de PatataGram:** `1.2.2` (`PATATA_VERSION_CODE = 4`)
- **Creador:** `Ishigami` (`@ishigami98`) — *Created by Ishigami (@ishigami98)*
- **Proyecto base:** Telegram para Android `13.0.2` (`APP_VERSION_CODE = 7177`, `versionCode` `afat` = `71779`, `bundleAfat` = `71771`, commit base `68c6775ac`)
- **Identificador de paquete Release:** `org.telegram.messenger.patatagram`

### Novedades
- **Efecto global de nieve navideña (`PatataSnowOverlayView`):** nieve animada mediante `Canvas` superpuesta en toda la interfaz sin interceptar eventos táctiles ni cubrir las barras del sistema.
- Modos configurables desde **Ajustes → PatataGram → Apariencia → Nieve navideña**: **Automático**, **Siempre activada** y **Desactivada**.
- Periodo automático activo del **8 de diciembre de 2026** al **2 de enero de 2027** (inclusive) según la fecha local del dispositivo.
- Optimización de partículas (pool fijo sin asignaciones por frame) y gestión del ciclo de vida (pausa en segundo plano, pantalla apagada, ahorro de energía y animaciones reducidas).

### Mensajes eliminados
- Conservación íntegra del contenido original dentro del chat (texto, fotografías, vídeos, documentos, audio/notas de voz, stickers y GIFs disponibles).
- Compatibilidad con texto y contenido multimedia disponible reconstruido desde `patata_deleted_media/`.
- Nueva etiqueta visual compacta **`🗑️ Eliminado`** en rojo en la esquina inferior de la burbuja junto a la hora.
- Mejoras en la reconstrucción de mensajes multimedia (`createDeletedMessageObject` / `applyPatataDeletedState`).
- Conservación del sistema de **eliminación en dos etapas** (primera eliminación conserva el mensaje con su etiqueta; segunda eliminación solicita confirmación local para borrar definitivamente registro y archivos no compartidos).

### Correcciones
- Actualización segura de cabeceras de fecha en `ChatActivity.performPatataPermanentDelete` verificando `isDateObject` y `stableId` de la fecha correspondiente.
- Limpieza sincronizada de `messagesByDays`, `messagesByDaysSorted`, `filteredMessagesByDays` y `chatAdapter.filteredMessages`.
- Prevención de eliminación accidental de mensajes vecinos al retirar cabeceras de fecha huérfanas.
- Correcciones en la visualización y reciclado de celdas (`ChatMessageCell.measureTime`) para evitar duplicación de la etiqueta o recortes de ancho.

---

## [1.2.1] — 2026-11-27

- **Versión de PatataGram:** `1.2.1` (`PATATA_VERSION_CODE = 3`)
- **Creador:** `Ishigami` (`@ishigami98`) — *Created by Ishigami (@ishigami98)*
- **Proyecto base:** Telegram para Android `13.0.2` (`APP_VERSION_CODE = 7176`, `versionCode` `afat` = `71769`, commit base `68c6775ac`)
- **Identificador de paquete Release:** `org.telegram.messenger.patatagram`

### Cambios en identidad y versionado
- Actualización de la versión visible de Android (`versionName`) y de PatataGram a **`1.2.1`**, con incremento monotónico de `versionCode` (`71759` → `71769` en `afat`).
- Separación explícita entre la versión visible de PatataGram (`1.2.1`) y la versión base interna de Telegram (`13.0.2`) en `ConnectionsManager`, `BotWebViewContainer` y `SettingsActivity`.
- Incorporación de los créditos del creador (**Ishigami** / `@ishigami98`) en la sección *Acerca de PatataGram* (`PatataSettingsActivity`), con acceso directo al perfil de Telegram al pulsar `@ishigami98`.

---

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
