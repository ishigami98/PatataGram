# PatataGram — Ocultar Historias en la Lista de Chats

**Proyecto:** PatataGram (base Telegram Android `13.0.2`)  
**Rama:** `yulexgram-dev`

---

## 1. Archivos modificados

- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataConfig.java`
- `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java`
- `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`
- `TMessagesProj/src/main/res/values/strings.xml`
- `TMessagesProj/src/main/res/values-es/strings.xml`

---

## 2. Cómo funciona la preferencia

- En `PatataConfig.java` se añadió la clave `KEY_HIDE_STORIES = "patata_hide_stories"` almacenada en `SharedPreferences("patatagram_config")`, con caché en memoria (`cachedHideStories` / `hideStoriesLoaded`) y valor predeterminado `false` (desactivado).
- Se accede mediante `PatataConfig.isHideStoriesEnabled()` y `PatataConfig.setHideStoriesEnabled(boolean enabled)`.
- En `PatataSettingsActivity.java` (sección **Ajustes → PatataGram → Apariencia**), se añadió el interruptor `ITEM_HIDE_STORIES` justo debajo de *Nieve navideña* usando los recursos `R.string.PatataHideStoriesTitle` y `R.string.PatataHideStoriesDesc`.

---

## 3. Componente que controla la visibilidad

- La sección horizontal superior de historias en la lista de chats es `DialogStoriesCell` dentro de `DialogsActivity.java`.
- Su visibilidad, altura (`dp(DialogStoriesCell.HEIGHT_IN_DP)`), desplazamiento (`scrollYOffset`), animación y gesto de despliegue se gobiernan centralmente en `DialogsActivity.updateStoriesVisibility(boolean animated)` (`L12745+`) mediante las variables `onlySelfStories`, `hasOnlySlefStories`, `newVisibility`, `dialogStoriesCellVisible` y `hasStories`.
- Cuando `PatataConfig.isHideStoriesEnabled()` es `true`, `updateStoriesVisibility(...)` fuerza `onlySelfStories = false` y `newVisibility = false`, ocultando `dialogStoriesCell` (`View.GONE`) y eliminando por completo su altura reservada en el layout sin dejar huecos vacíos ni permitir que el gesto hacia abajo la despliegue.

---

## 4. Aplicación en tiempo real

- Al pulsar el interruptor en `PatataSettingsActivity`, además de persistir la preferencia, se publica `NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.storiesUpdated)`.
- `DialogsActivity` ya observa `NotificationCenter.storiesUpdated` (`L2938`, `L10851`), ejecutando `updateStoriesVisibility(wasDrawn)` y `updateVisibleRows(0)`.
- Adicionalmente, `DialogsActivity.onResume()` (`L7021-7024`) invoca `updateStoriesVisibility(false)` para garantizar la sincronización inmediata al volver desde Ajustes o cambiar entre pestañas/pantallas.

---

## 5. Consideraciones de compatibilidad

- **Sin impacto en Stories internas:** `StoriesController`, la recepción/sincronización, notificaciones y visualización de historias en perfiles, grupos o canales permanecen intactos.
- **Historias nuevas entrantes:** al llegar `NotificationCenter.storiesUpdated`, `updateStoriesVisibility` vuelve a evaluar `PatataConfig.isHideStoriesEnabled()`, manteniendo oculta la barra.
- **Sin listeners duplicados:** se reutilizó el observador ya existente de `NotificationCenter.storiesUpdated` en `DialogsActivity`.

---

## 6. Verificaciones realizadas

- Inspección estática de `DialogsActivity.java`, `PatataConfig.java`, `PatataSettingsActivity.java` y recursos `strings.xml` / `values-es/strings.xml`.
- Verificación de `git diff --stat` confirmando que no se modificaron versiones, `applicationId`, credenciales, firma ni `soundstickers/`.
- **Pendiente de compilación y prueba física:** no se ejecutó Gradle (`.\gradlew.bat :TMessagesProj_App:assembleAfatRelease` / `assembleAfatDebug`).
