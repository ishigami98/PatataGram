<!-- Espacio reservado para el logo de PatataGram: añade tu imagen cuando esté lista -->
<!-- <p align="center"><img src="docs/screenshots/10-app-icon.png" alt="Logo de PatataGram" width="120" /></p> -->

# PatataGram

**PatataGram** es un cliente Android independiente y de código abierto basado en **Telegram para Android (`13.0.2`)**, enfocado en la personalización visual, traducción integrada, historial local de mensajes eliminados, herramientas de privacidad y control de energía.

- **Versión actual de PatataGram:** `1.2.3` (*Update System Preview*)
- **Creador:** `Ishigami` (`@ishigami98`)
- **Estado del proyecto:** En desarrollo activo (versión `1.2.3 — Update System Preview` preparada en código fuente, pendiente de compilación `Release` y publicación manual en GitHub Releases)
- **Proyecto base:** Telegram para Android `13.0.2` (`versionCode` base `7178`, `afat` `71789`, `bundleAfat` `71781`)
- **Identificador de paquete (Release):** `org.telegram.messenger.patatagram`
- **Repositorio oficial:** <https://github.com/ishigami98/PatataGram>
- **Historial de cambios:** [CHANGELOG.md](CHANGELOG.md)

> [!IMPORTANT]
> PatataGram es un cliente independiente y **no está afiliado, respaldado, patrocinado ni aprobado por Telegram FZ-LLC / Telegram Messenger Inc.**

---

## Características implementadas

- **Ajustes propios de PatataGram (`PatataSettingsActivity`):** Panel nativo por tarjetas dividido en categorías (*Apariencia*, *Traducción*, *Transcripción de voz*, *Privacidad*, *Batería y red*, *Acerca de*).
- **Personalización y temas (Twilight y Cotton Candy):** Paletas oscura y clara integradas mediante `.attheme` e iconografía propia.
- **Efecto global de nieve navideña (`PatataSnowOverlayView`):** Animación de nieve superpuesta por toda la interfaz con modos *Automático* (8 de diciembre de 2026 al 2 de enero de 2027), *Siempre activada* y *Desactivada*, con pausa automática en segundo plano, ahorro de energía y movimiento reducido.
- **Traducción manual y continua:** Diálogo `PatataTranslateAlert` y barra continua `PatataContinuousTranslateController` con selección de idioma, proveedor configurable (`google_web` / `telegram_native`), **modos de visualización** (*solo traducción* o *traducción + original*) y bandera del idioma original detectado.
- **Historial de mensajes eliminados en dos etapas y conservación multimedia:** Base de datos SQLite local (`PatataDeletedMessagesDatabase`), conservación física de archivos multimedia compatibles en `patata_deleted_media/`, visor dedicado (`PatataDeletedMessagesActivity`), conservación del contenido original en el chat con etiqueta compacta `🗑️ Eliminado`, eliminación local permanente en segunda etapa con confirmación y protección de archivos compartidos.
- **Controlador de usuarios bloqueados (`PatataBlockedUsersController`):** Opción para ocultar mensajes de usuarios bloqueados en grupos.
- **Liquid Glass y estilos visuales (`PatataLiquidGlassEngine` / `PatataDesignStyleActivity`):** Sistema de cuatro perfiles ópticos adaptativos (`FOCAL_LENS`, `FLOATING_CONTROL`, `FROSTED_CHROME`, `CONTENT_FROST`) con aislamiento entre los modos **Liquid Glass**, **Blur** y **Color sólido**, soporte de fondo global con editor (`PatataWallpaperEditorActivity`) y selector inteligente de galerías OEM (`PatataGalleryPicker`).
- **Actualizador integrado in-app (`PatataUpdateManager` / `PatataUpdateDialog`):** Consulta GitHub Releases, muestra notas Markdown seguras con imágenes promocionales opcionales en un diálogo Frosted Glass, descarga con barra de progreso y cancelación segura, verifica HTTPS, tamaño, SHA-256, `packageName`, `minSdk`, anti-downgrade y certificado de firma, e invoca el instalador nativo mediante `FileProvider` *(funcionalidad en vista previa; pendiente de prueba física de extremo a extremo entre dos versiones instaladas)*.
- **Opciones de privacidad y reproducción:** Convertir notas de voz a música, permitir copia/reenvío, habilitar capturas de pantalla, ocultar historias/chats archivados independientemente y opciones de modo fantasma (*ocultar escribiendo*, *ocultar vistas en historias*, *ocultar estado en línea*).

## Características en desarrollo / experimentales

> [!NOTE]
> Las siguientes funciones están implementadas en el código fuente y continúan sujetas a pruebas en distintos dispositivos y versiones de Android:

- **Material You:** Adaptación dinámica de colores en Android 12+ (`PatataMaterialYouHelper`).
- **Liquid Glass:** Desenfoque acelerado por GPU en paneles compatibles en Android 12+ (`API 31+`).
- **Transcripción de mensajes de voz (`PatataVoiceTranscriptionController`):** Integración con transcripción nativa y decodificación local PCM 16k en `audio.c`.
- **Deep Sleep (`PatataBackgroundManager`):** Suspensión profunda opcional de servicios y conexiones MTProto en segundo plano.
- **Optimizaciones de transferencia (`PatataTransferOptimizer`):** Ajuste dinámico de conexiones y presupuesto de descarga/subida.

---

## Galería de capturas

Capturas reales de **PatataGram** (compilación `Release`):

### Personalización e interfaz principal

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/01-modo-claro.jpg" alt="PatataGram en modo claro Cotton Candy" width="280" />
      <br />
      <strong>Modo Claro — Cotton Candy</strong><br />
      <sub>Pantalla de Ajustes con tarjeta de PatataGram y barra inferior Liquid Glass.</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/02-modo-oscuro.jpg" alt="PatataGram en modo oscuro Twilight" width="280" />
      <br />
      <strong>Modo Oscuro — Twilight</strong><br />
      <sub>Pantalla de Ajustes con tema oscuro Twilight y barra inferior Liquid Glass.</sub>
    </td>
  </tr>
</table>

*(Más capturas de traducción, historial de mensajes eliminados y herramientas adicionales se añadirán próximamente en [`docs/screenshots/`](docs/screenshots/README.md).)*

---

## Novedades de la versión 1.2.3 — Update System Preview

- **Actualizador integrado in-app (Vista previa):** diálogo modal Frosted Glass (`PatataUpdateDialog`), notas de versión Markdown seguras (`PatataReleaseNotesParser`), descarga con progreso real y cancelación segura, validación de redirecciones HTTPS/SHA-256/firma y apertura del instalador oficial de Android mediante `FileProvider`.
- **Liquid Glass unificado y estabilización visual:** perfiles ópticos adaptativos (`FOCAL_LENS`, `FLOATING_CONTROL`, `FROSTED_CHROME`, `CONTENT_FROST`), material esmerilado neutro sin wallpaper en tema claro y oscuro, propagación a diálogos (`AlertDialog`), `BottomSheet`, `ActionBar` y submenús nativos, y separación estricta entre Liquid Glass, Blur y Color sólido.
- **Editor de fondo global y selector inteligente de galerías (`PatataGalleryPicker`):** prioriza la galería nativa del fabricante (Samsung Gallery, Xiaomi Gallery, OPPO/OnePlus/Huawei/vivo/Motorola/Google Photos) con fallback automático a Files (`ACTION_OPEN_DOCUMENT`).
- **Estabilidad y UX:** eliminada la solicitud automática de «Alertas en pantalla completa» al abrir/actualizar en Android 14+ (conservando intactas las llamadas entrantes VoIP), corregidos títulos superpuestos de `ActionBar` y franjas sólidas en submenús de Privacidad, Carpetas, Autodestrucción y Almacenamiento.

> [!NOTE]
> Esta versión tiene carácter de **vista previa** para el sistema de actualizaciones in-app. Su flujo completo entre dos versiones instaladas queda pendiente de validación física una vez publicada la Release `1.2.3` y una versión posterior.

---

## Requisitos de Android y arquitecturas soportadas

- **Android mínimo (`minSdkVersion`):** Android 6.0 (API 23)
- **SDK objetivo (`targetSdkVersion` / `compileSdkVersion`):** Android 16 (API 36)
- **Arquitectura configurada actualmente (`afat`):** `arm64-v8a` *(el sabor `bundleAfat` declara `armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64` en `TMessagesProj_App/build.gradle`, mientras `TMessagesProj/build.gradle` filtra actualmente `arm64-v8a`)*

---

## Instalación manual (GitHub Releases)

Actualmente el APK `Release` de la versión `1.2.3` está **pendiente de publicación manual** en <https://github.com/ishigami98/PatataGram/releases>. Cuando el desarrollador publique el lanzamiento:

1. Abre la sección **Releases** del repositorio oficial: <https://github.com/ishigami98/PatataGram/releases>.
2. Descarga el `.apk` firmado de la versión correspondiente (`PatataGram-1.2.3.apk`, `arm64-v8a`).
3. Habilita la instalación desde orígenes desconocidos para tu navegador o gestor de archivos.
4. Abre el `.apk` y completa la instalación (si actualizas desde `1.2.2` Release oficial de PatataGram, se instala directamente encima conservando tus datos).

> [!WARNING]
> - El paquete de Release es `org.telegram.messenger.patatagram` y el de Debug es `org.telegram.messenger.patatagram.debug`.
> - Si instalaste previamente una compilación con el paquete antiguo (`org.telegram.messenger.beta`) o con otra firma, Android la tratará como una aplicación distinta; deberás realizar una instalación limpia.

---

## Compilación para desarrolladores

### Entorno del proyecto
- **JDK:** Java 21 (`coreLibraryDesugaring` `2.1.5`)
- **Gradle:** `8.13` (`gradlew` / `gradlew.bat`)
- **Android Gradle Plugin (AGP):** `8.13.2`
- **Kotlin Gradle Plugin:** `2.1.0`
- **Android SDK:** `36` (`buildToolsVersion '36.0.0'`)
- **Android NDK:** `27.2.12479018` y **CMake:** `3.22.1`

### 1. Clonar con submódulos
```bash
git clone --recursive https://github.com/ishigami98/PatataGram.git
```

### 2. Configurar credenciales API localmente
PatataGram no almacena el `API Hash` en el repositorio. Añade tus credenciales de [my.telegram.org](https://my.telegram.org) en `local.properties` (excluido por `.gitignore`):

```properties
PATATAGRAM_API_ID=37807022
PATATAGRAM_API_HASH=tu_api_hash_privado
```

*(Si falta `PATATAGRAM_API_HASH`, la tarea `validatePatataApiCredentials` detendrá la compilación en `preBuild`.)*

### 3. Compilar variante Debug o Release
En Windows PowerShell:

```powershell
# Variante Debug
.\gradlew.bat :TMessagesProj_App:assembleAfatDebug --console=plain

# Variante Release (requiere keystore privado en signing/keystore.properties o variables PATATA_*)
.\gradlew.bat :TMessagesProj_App:assembleAfatRelease --console=plain
```

Para notificaciones push FCM propias, sustituye los archivos `google-services.json` de ejemplo por los de tu proyecto Firebase para `org.telegram.messenger.patatagram`.

---

## Estructura del proyecto

- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/` — Lógica propia de PatataGram (configuración, traducción, mensajes eliminados, transcripción, batería, red, temas y bloqueo).
- `TMessagesProj/src/main/java/org/telegram/ui/` — Pantallas de PatataGram (`PatataSettingsActivity`, `PatataDeletedMessagesActivity`, `Components/PatataTranslateAlert`).
- `TMessagesProj/src/main/assets/` — Temas `twilight.attheme` y `cotton_candy.attheme`.
- `TMessagesProj_App/` — Módulo de aplicación APK (`applicationId`, variantes y firma).
- `docs/screenshots/` — Capturas reales de PatataGram.

---

## Créditos y licencias

- **Creado por:** `Ishigami` (`@ishigami98`) — *Created by Ishigami (@ishigami98)*.
- **Proyecto base:** [Telegram para Android](https://github.com/DrKLO/Telegram) (`13.0.2`), © Nikolai Kudashov y colaboradores de Telegram.
- **Licencia principal:** **GNU General Public License v2.0 o posterior (`GPL-2.0-or-later`)**, conservando íntegro el texto original en [LICENSE](LICENSE) y las atribuciones en [NOTICE.md](NOTICE.md).
- **Dependencias de terceros:** Detalladas en [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

## Reportar errores

Consulta [CONTRIBUTING.md](CONTRIBUTING.md) para reportar fallos en [Issues](https://github.com/ishigami98/PatataGram/issues) y [SECURITY.md](SECURITY.md) para reportes de seguridad. Recuerda **no incluir** números telefónicos, `API Hash` ni credenciales en ningún reporte.

## Aviso legal

PatataGram es un proyecto independiente desarrollado sin ánimo de lucro sobre el código fuente público de Telegram. **No está afiliado, respaldado ni mantenido por Telegram.** «Telegram» y su logotipo oficial pertenecen a sus respectivos propietarios.
