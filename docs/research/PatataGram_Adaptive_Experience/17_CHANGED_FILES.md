# 17 — Changed Files

## 1. Clases nuevas creadas
1. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataUpdateInfo.java`
2. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataUpdateManager.java`
3. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/ui/PatataAdaptiveLayoutHelper.java`

## 2. Archivos modificados
1. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataConfig.java` — Preferencias ópticas de lupa (`magnification`, `magnification_radius`, `curvature`, `optical_thickness`, `edge_distortion`).
2. `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/PatataGlassConfig.java` — Getters ópticos para perfil `FULL` / `FROST` / `TINT`.
3. `TMessagesProj/src/main/res/raw/liquid_glass_shader.agsl` — Modelo óptico de domo convexo central + refracción de Snell en bordes + dispersión proporcional.
4. `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/LiquidGlassEffect.java` — Sobrecarga `update(...)` de 25 parámetros y dirty-tracking de uniformes de lupa.
5. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java` — Parámetros dinámicos de lupa óptica conectados a `lensPressProgress` y `lensVelocityNorm`.
6. `TMessagesProj/src/main/java/org/telegram/ui/Components/glass/GlassTabsView.java` — Parámetros dinámicos de lupa óptica conectados a `pressProgress` y `velocityNorm`.
7. `TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java` — Eliminación de menús long-press en pestañas y guardas de borde/barra en `canScrollInternal`.
8. `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` — Corrección de `canParentTabsSlide` para permitir deslizamiento horizontal entre secciones principales.
9. `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java` — Sección `SCREEN_UPDATES`, integración con `PatataUpdateManager` y actualización de presets de intensidad con lupa.
10. `TMessagesProj/src/main/res/values/strings.xml` y `TMessagesProj/src/main/res/values-es/strings.xml` — Cadenas EN/ES del actualizador.
11. `TMessagesProj/src/main/java/org/telegram/messenger/AndroidUtilities.java` — Seguimiento de `currentWindowWidthDp` y `isTabletForce()` adaptativo.
12. `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java` — Uso de `PatataAdaptiveLayoutHelper.shouldUseTwoColumnSplit` y refresco en `onMultiWindowModeChanged`.
