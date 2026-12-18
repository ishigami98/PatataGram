# 08 — Fase 2: Integración Global de Superficies, Insets y Consistencia de Materiales

**Rama:** `yulexgram-dev`  
**Base:** Telegram Android 13.0.2  
**Fecha:** 2026-12-17

---

## 1. Problemas encontrados e intervenidos

1. **Cabecera de Contactos (`ContactsActivity`):** `contentView` conservaba `Theme.key_windowBackgroundGray` y no fijaba `actionBar.setOccupyStatusBar(true)`, manteniendo un bloque opaco detrás del título «Contactos».
2. **Distribución vertical (insets) y materiales en Ajustes nativos de Telegram:**
   - Varias pantallas (`NotificationsSettingsActivity`, `DataSettingsActivity`, `FiltersSetupActivity`, `SessionsActivity`, `LiteModeSettingsActivity`, `LanguageSelectActivity`, `PremiumPreviewFragment`) usaban `listView.setSections()` sólido y `actionBar.setAdaptiveBackground(listView)` opaco sin wallpaper global.
   - `UniversalFragment`, `ThemeActivity` y `PrivacySettingsActivity` dependían de valores iniciales de `statusBarHeight` en `createView()`, pudiendo ocultar o desplazar los primeros elementos al cambiar de orientación, multiwindow o insets.
3. **Sección Help en Ajustes y Perfil:** Seguían visibles «Help», «Ask a Question», «Telegram FAQ» y «Telegram Features» junto a «Privacy Policy».
4. **Compartir (`ShareAlert`) y Añadir contacto (`NewContactBottomSheet`):** `ShareAlert` dibujaba `sheet_shadow_round` opaco en `containerView.onDraw(...)`.
5. **Barras del Chat (`ChatActivity`) y Panel de emojis (`EmojiView`):** Tras la Fase 1, la barra superior, el mensaje fijado y el composer habían heredado los nuevos perfiles `FROSTED_CHROME` / `FLOATING_CONTROL` en lugar de su Liquid Glass original.

---

## 2. Solución arquitectónica reutilizable

En [PatataSectionGlassHelper.java](file:///C:/Users/GRLL/Desktop/YulexGram/TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataSectionGlassHelper.java) se añadió `attachToSettingsScreen(...)`, que centraliza en un único helper:
- Fondo global continuo mediante `PatataHomeWallpaperManager.getInstance().createDrawable(...)` (con fallback `Theme.key_windowBackgroundGray` sin wallpaper).
- `ActionBar` transparente integrado en `rootContainer` (`setAddToContainer(false)`, `setOccupyStatusBar(true)`, `setCastShadows(false)`).
- Sincronización dinámica de `listView` padding mediante `actionBar.addOnLayoutChangeListener(...)` y `ViewCompat.setOnApplyWindowInsetsListener(...)` usando `WindowInsetsCompat.Type.systemBars()`.
- Secciones agrupadas con `SurfacePreset.SETTINGS_PANEL` (`CONTENT_FROST` + `frostedBlurMode`).

La misma sincronización dinámica de insets (`OnLayoutChangeListener` + `OnApplyWindowInsetsListener`) se aplicó en `UniversalFragment`, `ThemeActivity` y `PrivacySettingsActivity`.

---

## 3. Pantallas intervenidas y asignación de materiales

| Pantalla / Superficie | Estado / Cambio realizado | Material aplicado |
| :--- | :--- | :--- |
| `ContactsActivity` (cabecera) | `contentView` transparente con wallpaper activo, `setOccupyStatusBar(true)`, sin `adaptiveBackground` bajo wallpaper/Liquid Glass | `FROSTED_CHROME` / transparente continuo |
| `PatataSettingsActivity` / `UniversalFragment` | Sincronización dinámica de insets y tarjetas `SETTINGS_PANEL` | `CONTENT_FROST` (`frostedBlurMode`) |
| `NotificationsSettingsActivity` | Migrada a `PatataSectionGlassHelper.attachToSettingsScreen(...)` | `CONTENT_FROST` |
| `DataSettingsActivity` | Migrada a `PatataSectionGlassHelper.attachToSettingsScreen(...)` | `CONTENT_FROST` |
| `FiltersSetupActivity` | Migrada a `PatataSectionGlassHelper.attachToSettingsScreen(...)` | `CONTENT_FROST` |
| `SessionsActivity` | Migrada a `PatataSectionGlassHelper.attachToSettingsScreen(...)` | `CONTENT_FROST` |
| `LiteModeSettingsActivity` | Migrada a `PatataSectionGlassHelper.attachToSettingsScreen(...)` | `CONTENT_FROST` |
| `LanguageSelectActivity` | Migrada a `PatataSectionGlassHelper.attachToSettingsScreen(...)` | `CONTENT_FROST` |
| `PremiumPreviewFragment` | Secciones `listView.setSections(...)` migradas a `PatataSectionGlassHelper` conservando su cabecera propia | `CONTENT_FROST` |
| `ThemeActivity` / `PrivacySettingsActivity` | Insets dinámicos + `SETTINGS_PANEL` (ya iniciados en Fase 1) | `CONTENT_FROST` |
| `ShareAlert` | Fondo `PatataLiquidGlassDrawable` capturando `fragment.getFragmentView()` desde su ventana `Dialog` independiente | `CONTENT_FROST` (`BOTTOM_SHEET`) |
| `NewContactBottomSheet` | Ya integrado en ventana `Dialog` independiente | `CONTENT_FROST` (`BOTTOM_SHEET`) |
| `ChatActivity` (barra superior `ActionBar`, `topPanelLayout`, composer `chatInputViewsContainer`) | Asignado `SurfacePreset.NAVIGATION` explícito | `FOCAL_LENS` (Liquid Glass original restaurado) |
| `EmojiView` y contenedor bajo teclado | `underKeyboardBackgroundDrawable` con `SurfacePreset.EMOJI_PANEL` (`SPEC_EMOJI_HEAVY_FROST`: blur `24dp`, tint `0.46/0.52`, rim `0.08`, lens `0dp`); botones con `POPUP_MENU` | `CONTENT_FROST` (Heavy Frost) / `FROSTED_CHROME` |

---

## 4. Eliminación de la sección Help y conservación de Privacy Policy

- **Eliminado en `SettingsActivity.java`:** Cabecera `SettingsHelp`, `AskAQuestion` (`17`), `TelegramFAQ` (`18`) y `TelegramFeatures` (`23`).
- **Eliminado en `ProfileActivity.java`:** `helpHeaderRow`, `questionRow`, `faqRow` y resultados de búsqueda `402` (`AskAQuestion`) y `403` (`TelegramFAQ`).
- **Conservado:** `PrivacyPolicy` (`19` en `SettingsActivity`, `policyRow` y resultado `404` en `ProfileActivity`).

---

## 5. Seguridad `RenderNode` y pendientes

- **Sin capturas reentrantes:** `ShareAlert` y `NewContactBottomSheet` operan en ventanas `Dialog` separadas respecto a `parentFragment.getFragmentView()`, y `LiquidGlassBackdrop` mantiene la guarda `isDescendantOf(...)`.
- **`LiquidGlassBar` intacta:** No se modificó `LiquidGlassBar.java`, `LiquidGlassLayer.java`, `LiquidGlassShaders.java`, `LiquidGlassSpring.java`, `LiquidGlassRimHighlight.java` ni `LiquidGlassTabWrapper.java`.
- **Pendiente de prueba física:** Validación visual en dispositivo (Samsung Galaxy S20 FE, Android 16) de contraste sobre temas claro/oscuro sin wallpaper, comportamiento en multiwindow/DeX y fluidez al abrir `ShareAlert` y `EmojiView`.
