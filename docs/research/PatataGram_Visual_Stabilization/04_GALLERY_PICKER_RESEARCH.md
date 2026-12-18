# 04 — Investigación del Selector Inteligente de Galerías

## 1. Catálogo de Paquetes Candidatos

- **Samsung:** `com.sec.android.gallery3d`
- **Xiaomi / Redmi / POCO:** `com.miui.gallery`
- **OPPO / ColorOS:** `com.coloros.gallery3d`, `com.oppo.gallery3d`
- **OnePlus:** `com.oneplus.gallery`
- **Huawei:** `com.huawei.photos`
- **vivo:** `com.vivo.gallery`
- **Motorola:** `com.motorola.gallery`, `com.motorola.MotGallery2`, `com.motorola.blurgallery`
- **Sony:** `com.sonyericsson.album`, `com.sonyericsson.gallery`
- **HTC:** `com.htc.album`
- **Google / Pixel:** `com.google.android.apps.photos`

## 2. Estrategia de Prioridad y Visibilidad (Android 11+)

1. **Nivel 1:** Priorizar paquete(s) correspondientes a `Build.MANUFACTURER` / `Build.BRAND`.
2. **Nivel 2:** Probar el resto de galerías candidatas instaladas (incluida Google Photos).
3. **Nivel 3 (Fallback):** `Intent.ACTION_OPEN_DOCUMENT` con `CATEGORY_OPENABLE` y `image/*` para abrir el selector de archivos del sistema (Files).

Para cumplir las restricciones de visibilidad de paquetes en Android 11+ sin solicitar `QUERY_ALL_PACKAGES`, se declaran únicamente los 14 paquetes candidatos dentro de `<queries>` en `AndroidManifest.xml`.
