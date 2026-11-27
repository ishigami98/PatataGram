# PatataGram

**PatataGram** es un cliente Android independiente y de código abierto basado en **Telegram para Android (`13.0.2`)**, enfocado en la personalización visual, herramientas de privacidad, traducción integrada, historial local de mensajes eliminados y optimización de energía y red.

> [!IMPORTANT]
> PatataGram es un proyecto independiente y **no está afiliado, respaldado ni mantenido oficialmente por Telegram**. Consulta la sección [Aviso legal](#8-aviso-legal).

---

## 1. Identidad visual

PatataGram incorpora su propia identidad visual para diferenciarse claramente del cliente oficial:

- **Iconografía propia** adaptativa y monocromática (`ic_launcher_monochrome`, `icon_foreground`).
- **Temas integrados:**
  - **Twilight** (modo oscuro inspirado en tonos púrpura/medianoche).
  - **Cotton Candy** (modo claro en tonos rosados y lavanda).
- **Panel de ajustes nativo (`PatataSettingsActivity`)** organizado por tarjetas y subpáginas (*Apariencia*, *Traducción*, *Transcripción de voz*, *Privacidad*, *Batería y red*, *Acerca de*).

---

## 2. Características

Las funciones documentadas a continuación reflejan el estado real del código fuente en la versión `0.2.1-alpha`:

### Estables
- **Ajustes propios de PatataGram:** Pantalla dedicada accesible desde los ajustes, con persistencia centralizada en `PatataConfig`.
- **Temas Twilight y Cotton Candy:** Integrados mediante `.attheme` y sincronizados con el selector de modo oscuro/claro.
- **Traducción manual de mensajes:** Diálogo dedicado (`PatataTranslateAlert`) con selección de idioma de destino, proveedores configurables (`google_web` y `telegram_native`), modos de visualización (*solo traducción* o *traducción y texto original*) e indicador con bandera del idioma original detectado.
- **Traducción continua:** Barra de traducción automática en chats (`PatataContinuousTranslateController`).
- **Controlador de usuarios bloqueados:** Opción para ocultar mensajes de usuarios bloqueados en grupos (`PatataBlockedUsersController`).
- **Opciones de privacidad y reproducción:** Convertir notas de voz a música, permitir copia/reenvío en chats restringidos, habilitar capturas de pantalla y opciones de modo fantasma (*ocultar escribiendo*, *ocultar vistas en historias*, *ocultar estado en línea*).

### Experimentales / En validación
- **Personalización Material You:** Adaptación dinámica de colores en Android 12+ (`PatataMaterialYouHelper`). *Estado: experimental.*
- **Liquid Glass:** Desenfoque acelerado por GPU en interfaces compatibles en Android 12+ (`API 31+`). *Estado: experimental.*
- **Historial de mensajes eliminados y bóveda multimedia:** Registro local en SQLite (`PatataDeletedMessagesDatabase`), conservación física de archivos multimedia compatibles antes de su borrado por Telegram, visor dedicado (`PatataDeletedMessagesActivity`) y opción independiente *«Conservar en el chat si los elimino yo»*. *Estado: en validación (pendiente de pruebas finales en dispositivo tras los últimos ajustes).*
- **Transcripción de mensajes de voz:** Controlador `PatataVoiceTranscriptionController` con soporte nativo y decodificación local PCM 16k en `audio.c`. *Estado: experimental.*
- **Deep Sleep (Suspensión profunda):** Pausa servicios y conexiones en segundo plano mediante `PatataBackgroundManager` cuando la app abandona el primer plano. *Estado: experimental.*
- **Optimizador de transferencias:** Ajuste dinámico de conexiones y presupuesto de descarga/subida (`PatataTransferOptimizer`, `DownloadRequestBudget.h`). *Estado: experimental.*

---

## 3. Capturas de pantalla

*Próximamente se añadirán capturas de pantalla reales de la interfaz de PatataGram (temas Twilight / Cotton Candy, ajustes y traducción).*

---

## 4. Descargas

Las compilaciones oficiales de PatataGram se publicarán en la sección de GitHub Releases:

👉 **[Descargar desde GitHub Releases](https://github.com/ishigami98/PatataGram/releases)**

---

## 5. Instalación

1. Descarga el archivo `.apk` correspondiente a tu arquitectura (actualmente `arm64-v8a`) desde [GitHub Releases](https://github.com/ishigami98/PatataGram/releases).
2. En tu dispositivo Android, habilita la instalación de aplicaciones desde orígenes desconocidos para tu navegador o gestor de archivos.
3. Abre el `.apk` y sigue el asistente de instalación.

> [!WARNING]
> - **Firmas diferentes:** Si instalas un APK firmado con una clave distinta (por ejemplo, pasar de una compilación `Debug` a una `Release`, o de otro cliente con el mismo `applicationId`), Android impedirá actualizar encima y será necesario desinstalar primero la versión anterior.
> - **Instalación manual:** Verifica siempre el hash `SHA-256` indicado en cada Release antes de instalar el binario.

---

## 6. Compilación

### Requisitos del entorno
- **JDK:** Java 21 (con `coreLibraryDesugaring` 2.1.5).
- **Gradle:** `8.13` (incluido mediante `gradlew` / `gradlew.bat`).
- **Android Gradle Plugin (AGP):** `8.13.2` y **Kotlin Gradle Plugin:** `2.1.0`.
- **Android SDK:** `compileSdkVersion 36`, `targetSdkVersion 36`, `minSdkVersion 23`, `buildToolsVersion 36.0.0`.
- **Android NDK:** `27.2.12479018` y **CMake:** `3.22.1`.
- **Arquitectura objetivo (`afat`):** `arm64-v8a`.

### Configurar credenciales API localmente

PatataGram utiliza credenciales propias de [my.telegram.org](https://my.telegram.org) sin exponer el `API Hash` en el repositorio:

1. Crea o edita el archivo `local.properties` en la raíz del proyecto (este archivo está excluido por `.gitignore`).
2. Añade tus credenciales:
   ```properties
   PATATAGRAM_API_ID=37807022
   PATATAGRAM_API_HASH=tu_api_hash_privado
   ```
   *(También puedes definir `PATATAGRAM_API_ID` y `PATATAGRAM_API_HASH` como variables de entorno.)*
3. Durante `preBuild`, Gradle valida que `PATATAGRAM_API_HASH` esté presente y no use valores de ejemplo antes de generar `BuildConfig`.

### Comandos de compilación

Compilación de depuración (`AfatDebug`) en Windows PowerShell:

```powershell
.\gradlew.bat :TMessagesProj_App:assembleAfatDebug --console=plain
```

Para compilar la variante `Release` (`:TMessagesProj_App:assembleAfatRelease`), el script `TMessagesProj_App/build.gradle` exige además un keystore privado configurado en `signing/keystore.properties` (o variables de entorno `PATATA_STORE_FILE`, `PATATA_STORE_PASSWORD`, `PATATA_KEY_ALIAS`, `PATATA_KEY_PASSWORD`).

---

## 7. Créditos

- **Telegram Messenger** y **Nikolai Kudashov** por el código fuente original de [Telegram para Android](https://github.com/DrKLO/Telegram) (`13.0.2`).
- Autores y mantenedores de las bibliotecas de terceros listadas en [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
- **Modificaciones propias de PatataGram:** Implementadas bajo `org.telegram.messenger.patatagram`, `PatataSettingsActivity`, `PatataDeletedMessagesActivity`, `PatataTranslateAlert`, temas propios y recursos visuales del proyecto.

---

## 8. Aviso legal

PatataGram se distribuye bajo la licencia **GNU General Public License v2.0 o posterior (GPL-2.0-or-later)**; consulta [LICENSE](LICENSE) y [NOTICE.md](NOTICE.md) para más detalles.

PatataGram es un cliente no oficial e independiente. **No está afiliado, patrocinado ni respaldado por Telegram FZ-LLC / Telegram Messenger Inc.** El nombre «Telegram» y su logotipo oficial pertenecen a sus respectivos propietarios.
