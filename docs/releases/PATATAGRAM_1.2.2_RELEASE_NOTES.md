# PatataGram 1.2.2 — Christmas Update ❄️

Nueva actualización de **PatataGram** basada en **Telegram para Android `13.0.2`**, centrada en la ambientación estacional navideña y en el perfeccionamiento visual y funcional del sistema de mensajes eliminados en dos etapas.

- **Versión:** `1.2.2` (`versionCode` `afat`: `71779` | `bundleAfat`: `71771`)
- **Base Telegram:** Telegram Android `13.0.2`
- **Paquete Release:** `org.telegram.messenger.patatagram`
- **Creador:** Ishigami (`@ishigami98`)

---

## ✨ Novedades

- **Efecto global de nieve navideña:**
  - Animación fluida de nieve mediante `Canvas` dibujada sobre toda la interfaz de la aplicación sin interceptar eventos táctiles ni cubrir las barras del sistema.
  - Tres modos configurables desde **Ajustes → PatataGram → Apariencia → Nieve navideña**: **Automático**, **Siempre activada** y **Desactivada**.
  - **Periodo automático:** activo del **8 de diciembre de 2026** al **2 de enero de 2027** (inclusive) según la fecha local del dispositivo.
  - **Optimización y ciclo de vida:** pool fijo de partículas sin asignaciones por frame, pausa automática en segundo plano, con pantalla apagada, ahorro de energía o animaciones reducidas del sistema.

---

## 🚀 Mejoras

- **Mensajes eliminados con contenido original conservado:**
  - Los mensajes conservados mantienen su contenido y tipo original dentro de la conversación (texto, fotografías, vídeos, documentos, audio/notas de voz, stickers, GIFs y otros adjuntos disponibles).
  - Nueva etiqueta visual compacta y discreta **`🗑️ Eliminado`** en rojo en la esquina inferior de la burbuja junto a la hora.
  - Mejoras en la reconstrucción de mensajes multimedia desde el almacenamiento local conservado (`patata_deleted_media/`).
  - Mantenimiento del **sistema de eliminación en dos etapas**: la primera eliminación conserva el mensaje con su etiqueta; la segunda eliminación solicita confirmación local antes de eliminar definitivamente el registro y sus archivos multimedia no compartidos.

---

## 🛠️ Correcciones

- **Actualización segura de cabeceras de fecha:** al eliminar definitivamente un mensaje en segunda etapa, la cabecera del día solo se retira tras verificar su identidad (`isDateObject` y `stableId`), evitando eliminar mensajes vecinos por error.
- **Limpieza de listas filtradas:** sincronización correcta de `messagesByDays`, `messagesByDaysSorted`, `filteredMessagesByDays` y `chatAdapter.filteredMessages`.
- **Visualización y reciclado de celdas:** correcciones en `ChatMessageCell` para garantizar que la etiqueta `🗑️ Eliminado` se mida y recicle sin duplicaciones ni recortes al desplazarse por el chat.

---

## 📱 Compatibilidad y actualización desde 1.2.1

- **Android mínimo:** Android 6.0 (API 23)
- **SDK objetivo:** Android 16 (API 36)
- **Arquitectura (`afat`):** `arm64-v8a`
- **Actualización desde PatataGram 1.2.1:** Esta compilación conserva exactamente el mismo identificador de paquete Release (`org.telegram.messenger.patatagram`), la misma configuración de firma privada (`signingConfigs.release`) y un `versionCode` superior (`71769` → `71779`), por lo que puedes instalar el APK encima de **PatataGram 1.2.1** sin desinstalar ni perder tus datos.

---

## 📦 Cómo adjuntar / instalar el APK Release

- **Ruta esperada del APK tras compilar manualmente:**
  `TMessagesProj_App/build/outputs/apk/afat/release/app.apk`
- Para publicar el lanzamiento en GitHub Releases, sube manualmente el archivo `.apk` firmado junto con estas notas.
