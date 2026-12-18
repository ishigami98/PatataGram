# 14 — Matriz de Validación de Fase 4

## 1. Matriz Principal

| Fondo | Tema | Resultado esperado | Tipo de validación |
|---|---|---|---|
| Wallpaper | Claro | Cristal esmerilado con fondo visible | Prueba física |
| Wallpaper | Oscuro | Cristal esmerilado con profundidad | Prueba física |
| Fondo sólido | Claro | Cristal esmerilado blanco visible sobre fondo gris claro | Prueba física |
| Fondo sólido | Oscuro | Cristal esmerilado elevado sin parecer rectángulo transparente ni línea blanca | Prueba física |
| Cambio wallpaper → sólido | Claro | Actualización inmediata sin reiniciar | Prueba física |
| Cambio wallpaper → sólido | Oscuro | Actualización inmediata sin reiniciar | Prueba física |
| Cambio sólido → wallpaper | Claro | Actualización inmediata sin reiniciar | Prueba física |
| Cambio sólido → wallpaper | Oscuro | Actualización inmediata sin reiniciar | Prueba física |

## 2. Casos Adicionales y Estado de Verificación

### Validación Estática Realizada
- Verificación de integridad de `LiquidGlassBar`, `LiquidGlassLayer`, `LiquidGlassShaders`, `LiquidGlassSpring`, `LiquidGlassRimHighlight` y `LiquidGlassTabWrapper` sin cambios.
- Revisión de limpieza de listeners (`OnAttachStateChangeListener` en `PatataSectionGlassHelper`, `RecyclerListView`, `propagateGlobalWallpaperIfEligible`) y reciclado seguro de bitmaps en `PatataHomeWallpaperManager`.
- `git diff --check` sin errores de formato ni conflictos.

### Casos Pendientes de Prueba Física en Dispositivo
- Navegación de 3+ niveles de subsecciones (Ajustes → Privacidad y seguridad → Dispositivos / Código / Autodestrucción; Ajustes → Datos y almacenamiento → Uso de almacenamiento; Ajustes → Notificaciones → Chats privados/grupos).
- Abrir y cerrar diálogos (`AlertDialog`) y hojas inferiores (`BottomSheet`) durante cambios de wallpaper y de tema.
- Abrir `PatataWallpaperEditorActivity`, reemplazar wallpaper y eliminar wallpaper desde `PatataSettingsActivity` comprobando actualización inmediata al retroceder y al hacer scroll.
