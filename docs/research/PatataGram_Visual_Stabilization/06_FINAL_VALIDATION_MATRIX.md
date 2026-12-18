# 06 — Matriz Final de Validación (Estabilización Visual y Galerías)

## 1. Matriz Visual (Pendiente de Validación Física)

| Escenario | Resultado esperado | Validación estática |
|---|---|---|
| Wallpaper activo, tema oscuro | Frosted Glass completo | Revisado |
| Wallpaper eliminado, tema oscuro | Material neutral oscuro sin superposición | Revisado |
| Wallpaper activo, tema claro | Frosted Glass claro | Revisado |
| Wallpaper eliminado, tema claro | Material neutral claro sin superposición | Revisado |
| Wallpaper A → B → eliminar → C | Actualización inmediata sin residuos | Revisado |
| Ajustes principales y submenús nativos | `CONTENT_FROST` coherente sin secciones sólidas inesperadas | Revisado |
| `RecyclerListView` / `SectionsScrollView` | Sin fondos duplicados ni superposición de títulos | Revisado |
| Samsung DeX | Dimensiones correctas (`MeasureSpec`) | Revisado |
| Modo Blur / Color sólido | Sin entrada accidental en Liquid Glass | Revisado |

## 2. Matriz de Galerías (Comportamiento Esperado por Código)

| Caso | Comportamiento implementado |
|---|---|
| Samsung Gallery instalada (`com.sec.android.gallery3d`) | Priorizada en Nivel 1 en dispositivos Samsung |
| Samsung Gallery ausente | Nivel 2 (otras galerías instaladas, p. ej. Google Photos) o Nivel 3 (`ACTION_OPEN_DOCUMENT`) |
| Xiaomi / OPPO / OnePlus / Huawei / vivo / Motorola | Priorizadas en Nivel 1 según `Build.MANUFACTURER` / `Build.BRAND` |
| Google Photos instalada (`com.google.android.apps.photos`) | Priorizada en Pixel o como Nivel 2 si falta la galería OEM |
| Ninguna galería compatible instalada | Fallback directo a `ACTION_OPEN_DOCUMENT` (`image/*`, `CATEGORY_OPENABLE`) |

> Nota: Las pruebas en dispositivos de fabricantes distintos al disponible (Galaxy S20 FE) se deducen estáticamente y no han sido ejecutadas físicamente.
