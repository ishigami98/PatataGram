# 12 — Known Limitations

1. **Pendiente de compilación y pruebas físicas en dispositivo:**
   - La compilación Gradle y la verificación visual/táctil en Galaxy S20 FE y Galaxy Tab S10 FE quedan pendientes de ejecución manual por el usuario.
2. **Menús `ActionBarMenuItem` sin `subMenuFactory`:**
   - Los menús de tres puntos en pantallas que no pasan `BlurredBackgroundDrawableViewFactory` al `ActionBarMenuItem` continúan usando `popup_fixed_alert4` por carecer de fuente `blur3` vinculada.
3. **Legibilidad de celdas en `DialogsActivity` con fondo personalizado:**
   - Se añadió oscurecimiento configurable (`0%–80%`, por defecto `25%`) para proteger la legibilidad de nombres y mensajes sobre imágenes claras; puede ajustarse desde Patata Settings según la imagen elegida.
