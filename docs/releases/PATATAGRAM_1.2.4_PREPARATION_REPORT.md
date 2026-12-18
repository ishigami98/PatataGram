# Informe de preparación — PatataGram 1.2.4

**Fecha:** 2026-12-18  
**Proyecto:** PatataGram (base Telegram Android `13.0.2`)  
**Repositorio local:** `C:\Users\GRLL\Desktop\YulexGram`  
**Rama:** `yulexgram-dev` (`HEAD` en `8e80de48f` / `v1.2.3`; `main` sin modificar)

---

## 1. Valores de versión actualizados

| Archivo | Parámetro | Anterior (`1.2.3`) | Nuevo (`1.2.4`) |
| :--- | :--- | :---: | :---: |
| `gradle.properties` | `APP_VERSION_CODE` | `7178` | `7179` |
| `gradle.properties` | `APP_VERSION_NAME` | `13.0.2` | `13.0.2` |
| `gradle.properties` | `PATATA_VERSION_NAME` | `1.2.3` | `1.2.4` |
| `PatataConfig.java` | `PATATA_VERSION_NAME` | `"1.2.3"` | `"1.2.4"` |
| `PatataConfig.java` | `PATATA_VERSION_CODE` | `5` | `6` |
| `TMessagesProj_App/build.gradle` (derivado) | `afat` `versionCode` | `71789` | `71799` |
| `TMessagesProj_App/build.gradle` (derivado) | `bundleAfat` `versionCode` | `71781` | `71791` |

Identificadores de aplicación intactos: `org.telegram.messenger.patatagram`, `.debug`, `.web`.

---

## 2. Bloques funcionales y correcciones acumuladas tras `v1.2.3`

1. **Fondo global alineado y respeto de colores originales:** `createScreenAlignedDrawable()` en `PatataHomeWallpaperManager` con precedencia correcta de `fallbackColorKey` / `fallbackBgColor` cuando no hay wallpaper personalizado, y alineación continua entre `ActionBar` y `fragmentView`.
2. **Activación completa de cristal esmerilado en modos Liquid Glass y Blur:** corrección en `PatataSectionGlassHelper`, `RecyclerListView` (`ensurePatataDefaultSectionHelper` idempotente) y `UniversalAdapter`.
3. **Ventanas modales y BottomSheets:**
   - Corrección del backdrop exterior transparente en `BottomSheet`, `ChatAttachAlert` y `UsersAlertBase` (*Join Requests*).
   - Cristal esmerilado legible en `AlertDialog`, `BottomSheet` (`New Contact`, `Birthday`, `Passkeys`), `BottomSheetWithRecyclerListView`, `UserSelectorBottomSheet` (*Send a Gift*) y botón *Allow Access to Camera* en `ChatAttachAlertPhotoLayout`.
   - Limpieza completa (`unbindCrossWindowFrostedBackdrop`), `fallbackBg` dinámico en `ChatAttachAlert` y coordenadas relativas a `rootView` para Samsung DeX / multiventana.
4. **Pantallas internas cubiertas:** `QrActivity` (tarjeta QR blanca preservada), `PatataDesignStyleActivity`, `ChatbotsActivity`, `StickersActivity`, `WebBrowserSettings`, `UserInfoActivity` (*Personal channel*), `DefaultThemesPreviewCell` (*Browse Themes*), `ThemesHorizontalListCell` (*Build my own theme*), `CacheControlActivity`, `CachedMediaLayout`, `DataUsage2Activity`, `PremiumPreviewFragment`, `GradientHeaderActivity` (*Telegram Stars*), `CallLogActivity`, `InviteContactsActivity`, `GroupCreateActivity`, `GroupCreateSectionCell` y `GraySectionCell`.
5. **Transiciones, navegación y perfil:** propagación en frame 0 en `ActionBarLayout`, restauración simétrica de `ActionBar` en swipe-back / `closeLastFragment` / `bringToFront`, corrección del recorte del avatar en `SettingsActivity` y fondo continuo inferior en `ProfileActivity`.
6. **Actualizador integrado:** esquinas limpias en `PatataUpdateDialog`, renderizado seguro de HTML en `PatataReleaseNotesParser` y eliminación del parpadeo en `PatataSettingsActivity` durante descargas.

---

## 3. Exclusiones y elementos pendientes de validación

- **Excluido (experimental, sin seguimiento):** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/soundstickers/` (0 referencias desde el resto del proyecto).
- **Componentes protegidos intactos:** `LiquidGlassBar.java`, `LiquidGlassLayer.java`, `LiquidGlassShaders.java`, `LiquidGlassSpring.java`, `LiquidGlassRimHighlight.java`.
- **Pendiente de validación manual en dispositivo físico:**
  - Compilación Debug/Release manual de los cambios posteriores a la última prueba (transiciones en frame 0, botón de cámara en `ChatAttachAlert`, tarjetas en modo Blur, buscadores de `Join Requests` / `Invite Friends`, `ActionBar` de `Calls` y `Build my own theme`).
  - Prueba en Samsung DeX / multiventana y en tema Día sin wallpaper personalizado.
  - Prueba end-to-end del actualizador in-app desde `1.2.3` hacia `1.2.4` tras publicar ambos APKs.
