# PatataGram 1.2.3 — Update System Preview

> **Versión:** `1.2.3` (`PATATA_VERSION_CODE = 5`, `APP_VERSION_CODE = 7178`, `afat = 71789`, `bundleAfat = 71781`)  
> **Base:** Telegram Android `13.0.2`  
> **Tipo de lanzamiento:** *Update System Preview* (lanzamiento de preparación para validar el sistema de actualizaciones in-app y consolidar la nueva experiencia visual).

---

## Resumen

**PatataGram 1.2.3 — Update System Preview** introduce el nuevo sistema de actualizaciones integrado en la aplicación, consolida la arquitectura **Liquid Glass** con 4 perfiles ópticos diferenciados, añade el **Selector Inteligente de Galerías**, incorpora soporte adaptativo para **Samsung DeX / ventanas de escritorio** y corrige múltiples problemas visuales y de navegación reportados en dispositivo físico.

Esta versión sirve además como línea base para validar el flujo completo de actualización dentro de la aplicación hacia futuras versiones (`1.2.4+`).

---

## Implementado en 1.2.3

### 1. Sistema de actualizaciones in-app (Preview)
- Nuevo flujo modal flotante con material **Frosted Glass** (`PatataUpdateDialog`) para consultar novedades, descargar el APK con progreso en tiempo real, cancelar la descarga e iniciar la instalación nativa de Android mediante `FileProvider`.
- Parser de notas de versión enriquecidas (`PatataReleaseNotesParser`) con soporte de encabezados, listas, texto destacado e imágenes promocionales.
- Descarga segura y verificada (`PatataUpdateManager`) con:
  - Comprobación de tamaño, cabecera ZIP/APK y validación de firma/paquete antes de instalar.
  - Protección contra concurrencia, manejo seguro de cancelación y limpieza de archivos temporales.
  - Verificación de permiso `REQUEST_INSTALL_PACKAGES` en Android 8+.
- Acceso directo desde **Ajustes → PatataGram → Buscar actualizaciones** y comprobación automática no intrusiva al iniciar (`LaunchActivity`).

### 2. Sistema Liquid Glass unificado y fondos globales
- Arquitectura **Liquid Glass** independiente con 4 perfiles ópticos (`FOCAL_LENS`, `FLOATING_CONTROL`, `FROSTED_CHROME`, `CONTENT_FROST`), manteniendo intacta la barra flotante `LiquidGlassBar`.
- Aislamiento estricto entre estilos visuales (**Liquid Glass**, **Blur** y **Color sólido**) configurables con vista previa en vivo (`PatataDesignStyleActivity`).
- Fondo de pantalla global con editor integrado (`PatataWallpaperEditorActivity`) y movimiento por paralaje (`PatataWallpaperMotionHelper`).
- Propagación coherente del fondo y superficies translúcidas en Chats, Perfil, Contactos, Ajustes, submenús nativos, menús emergentes, diálogos y hojas inferiores.
- Materiales alternativos en modo sin fondo personalizado para evitar superficies oscuras sólidas o tintes lavados.

### 3. Selector Inteligente de Galerías
- Nuevo `PatataGalleryPicker` con catálogo de galerías OEM (Samsung, Xiaomi/MIUI/HyperOS, Google Photos, OnePlus, Motorola, OPPO, Realme, Vivo, Huawei, etc.), declaraciones `<queries>` en `AndroidManifest.xml` y respaldo automático mediante `ACTION_OPEN_DOCUMENT`.

### 4. Controles de la lista de chats y Ajustes reorganizados
- Controles independientes en **Ajustes → PatataGram** para:
  - **Ocultar historias** (solo en la lista principal, respetando Archivados).
  - **Ocultar chats archivados**.
- Reorganización de los ajustes de PatataGram en categorías claras y coherentes.
- Recuperación del selector rápido de perfiles desde la pestaña Perfil y soporte adaptativo para **Samsung DeX** y ventanas de escritorio.

### 5. Correcciones de estabilidad, UX y regresiones
- Eliminación del crash crítico `IllegalStateException: Recording currently in progress` evitando capturas reentrantes de `RenderNode`.
- Corrección de títulos, flechas e iconos superpuestos en `ActionBar` durante transiciones y al cambiar/eliminar el fondo global, respetando `inActionMode` en `ActionBarLayout`.
- Eliminación de la redirección automática no deseada a **«Alertas en pantalla completa»** (`USE_FULL_SCREEN_INTENT`) al iniciar o actualizar en Android 14+.
- Corrección de franjas oscuras sólidas, divisores y superficies incompletas en submenús de Privacidad, Datos, Carpetas, Contactos y Perfil.

---

## Verificado estáticamente

- Coherencia de metadatos de versión en `gradle.properties` (`APP_VERSION_CODE=7178`, `PATATA_VERSION_NAME=1.2.3`) y `PatataConfig.java` (`PATATA_VERSION_NAME="1.2.3"`, `PATATA_VERSION_CODE=5`).
- Identificadores de paquete intactos (`org.telegram.messenger.patatagram`, `.debug`, `.web`).
- Auditoría técnica completa del actualizador in-app y corrección de hallazgos P1 y P2 (`docs/research/PatataGram_InApp_Updater/`).
- Auditoría de regresión visual y de transiciones (`ActionBarLayout`, `DialogsActivity`, `PatataSectionGlassHelper`).
- Verificación de `git diff --check` sin errores de formato ni conflictos.
- Exclusión estricta de código experimental no publicado (`soundstickers/`), keystores, credenciales y binarios.

---

## Pendiente de prueba en dispositivo físico

> **Importante:** En esta preparación no se ha ejecutado compilación Gradle ni pruebas automatizadas en dispositivo. Antes de publicar el Release en GitHub, valida manualmente:

1. Compilación manual de `:TMessagesProj_App:assembleAfatRelease` y generación de `PatataGram-1.2.3.apk`.
2. Instalación limpia y actualización sobre `1.2.2` en dispositivo físico (Android 14/15/16).
3. Verificación visual de Liquid Glass, Blur y Color sólido en Chats, Perfil, Contactos, Ajustes y submenús.
4. Verificación del Selector Inteligente de Galerías en el editor de fondo global.
5. Verificación de que no aparezca la redirección automática a «Alertas en pantalla completa» al abrir la app tras actualizar.
6. Verificación de la apertura del diálogo del actualizador in-app desde Ajustes.
7. **Prueba end-to-end del actualizador in-app entre dos versiones instaladas:** solo podrá completarse una vez publicado `1.2.3` con su APK adjunto y al lanzar posteriormente una versión superior (p. ej. `1.2.4`).

---

## Instalación manual

1. Descarga **`PatataGram-1.2.3.apk`** desde los archivos adjuntos de esta GitHub Release.
2. Habilita la instalación desde orígenes desconocidos si Android lo solicita.
3. Instala el APK encima de tu instalación actual de PatataGram (mismo paquete `org.telegram.messenger.patatagram`, sin perder chats ni sesión).

---

*Basado en Telegram Android 13.0.2 (GPL-2.0-only).*
