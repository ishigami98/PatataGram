# Checklist de lanzamiento manual — PatataGram 1.2.4

Este checklist resume los pasos pendientes para validar, compilar, publicar en Git y crear la GitHub Release de **PatataGram 1.2.4**.

---

## 1. Validación previa en compilación Debug manual
- [ ] Compilar manualmente la versión Debug:
  ```powershell
  .\gradlew.bat :TMessagesProj_App:assembleAfatDebug
  ```
- [ ] Probar en dispositivo físico:
  - [ ] Transiciones suaves al abrir/cerrar submenús (sin parpadeo sólido en el primer frame ni títulos superpuestos).
  - [ ] Gesto swipe-back completo y cancelado (la barra superior vuelve a mostrarse correctamente).
  - [ ] `Always Allow` / `Never Allow` desde `Forwarded Messages` sin texto fantasma y sin franjas oscuras en el `ActionBar` ni en las letras (`+`, `-`, `4`, `@`, `A`).
  - [ ] `Settings`: foto de perfil completa arriba sin recortes.
  - [ ] `ProfileActivity`: sin bloque oscuro inferior detrás de `LiquidGlassBar`.
  - [ ] `ChatAttachAlert` y `Join Requests`: área exterior superior 100% transparente sobre el chat real, panel inferior esmerilado, botón `Allow Access to Camera` esmerilado y buscador `Search join requests` integrado.
  - [ ] `New Contact`, `Send a Gift`, `Passkeys` (`Protect your account`) y `Birthday`: cristal esmerilado legible al abrir.
  - [ ] `QrActivity`: wallpaper global de fondo, panel inferior esmerilado y tarjeta QR blanca escaneable.
  - [ ] `Chat Automation`, `Stickers and Emoji`, `Web Browser`, `Personal channel`, `Browse Themes` (`Build my own theme`), `Calls`, `Invite Friends`, `Data Usage`, `Storage Usage`, `Telegram Premium` y `Telegram Stars`.
  - [ ] Tema Día **sin wallpaper personalizado** en Liquid Glass y Blur: las cabeceras azules y pantallas blancas conservan sus colores originales.
  - [ ] Modo Samsung DeX / ventana redimensionable: alineación correcta del backdrop en diálogos y BottomSheets.
  - [ ] Diálogo de actualización: esquinas redondeadas limpias, notas HTML bien formateadas y sin parpadeo en `PatataSettingsActivity` durante la descarga.
  - [ ] **Cuadros de diálogo (`AlertDialog`):** probar avisos y selectores (efecto de nieve navideña, proveedor de traducción, autodestrucción de mensajes y ruta de almacenamiento) en los modos **Liquid Glass**, **Blur** y **Color sólido**, comprobando que se muestren correctamente y sin fondos sólidos inesperados.
  - [ ] **Modo Color sólido:** comprobar que el diseño original sigue funcionando correctamente en fondos, botones, menús y diálogos.
  - [ ] **Cambio de tema en vivo:** abrir un chat, abrir el selector de archivos adjuntos (`ChatAttachAlert`), cambiar entre tema **Día** y **Noche**, y comprobar que el fondo y los elementos visuales se actualizan correctamente.

---

## 2. Compilación Release y verificación del APK
- [ ] Compilar manualmente el APK Release:
  ```powershell
  .\gradlew.bat :TMessagesProj_App:assembleAfatRelease
  ```
- [ ] Localizar `TMessagesProj_App/build/outputs/apk/afat/release/app.apk` y copiar/renombrar como **`PatataGram-1.2.4.apk`**.
- [ ] Verificar que `versionName = 1.2.4` y `versionCode = 71799` (`afat`) y que actualiza limpiamente sobre `1.2.3`.

---

## 3. Publicación en Git y GitHub Releases (cuando el mantenedor autorice)
- [ ] Confirmar exclusión de `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/soundstickers/` antes del commit.
- [ ] Hacer commit en `yulexgram-dev` y push a `origin/yulexgram-dev` (sin modificar `main`).
- [ ] Crear y publicar el tag anotado `v1.2.4`.
- [ ] Crear la GitHub Release sobre `v1.2.4` con el título **`PatataGram 1.2.4`** y el contenido de `docs/releases/PATATAGRAM_1.2.4_RELEASE_NOTES.md`.
- [ ] Adjuntar **`PatataGram-1.2.4.apk`** antes de pulsar *Publish release*.
- [ ] Probar en dispositivo con `1.2.3` instalada el flujo completo del actualizador in-app hacia `1.2.4` (detección, notas, descarga con progreso, verificación e instalación).
