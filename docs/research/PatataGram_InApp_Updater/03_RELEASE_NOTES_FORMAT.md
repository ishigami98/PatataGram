# 03 — Formato de Notas de Lanzamiento (GitHub Releases)

## 1. Compatibilidad con Releases Existentes

- Fuente: `https://api.github.com/repos/ishigami98/PatataGram/releases/latest`.
- Releases antiguas sin imagen promocional o sin `digest`/`commitSha` continúan funcionando exactamente igual; `promoImageView` permanece `View.GONE` sin reservar espacio vacío.

## 2. Elementos Admitidos en `PatataReleaseNotesParser`

- Encabezados (`#`, `##`, `###`).
- Listas con `- ` y `* `.
- Negritas (`**texto**`), código en línea (`` `código` ``) y bloques de código (```` ``` ````).
- Enlaces Markdown `[etiqueta](https://...)` y URLs `https://` / `http://` (con acortamiento legible para `/commit/` y `/actions/runs/`), abiertos mediante `Browser.openUrl(...)`.
- Imagen promocional opcional: primer asset `.png`/`.jpg`/`.jpeg`/`.webp` de dominio GitHub confiable o primera imagen Markdown `![alt](https://...)` en el cuerpo del release.
- Sin ejecución de HTML ni esquemas de URI arbitrarios.
