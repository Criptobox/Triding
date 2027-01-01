# Guía de publicación y actualización en JiHu (GitLab)

Trading Intel está preparado para alojarse en **JiHu (`https://jihulab.com`)** o en cualquier instancia compatible con la API v4 de GitLab.

## 1. Subir el proyecto a JiHu

1. Crea un repositorio nuevo (público para que el comprobador sin token pueda consultar releases) en `https://jihulab.com`.
2. Exporta o sincroniza este proyecto y ejecuta en tu terminal:
   ```bash
   git init
   git add .
   git commit -m "Versión inicial Trading Intel 1.0.0"
   git remote add origin https://jihulab.com/TU_USUARIO/trading-intelligence.git
   git push -u origin main
   ```

## 2. Publicar una nueva versión para la app

1. Sube `versionCode` y `versionName` en `app/build.gradle.kts` (por ejemplo `versionCode = 2`, `versionName = "1.1.0"`).
2. Haz commit y crea un tag semántico:
   ```bash
   git tag v1.1.0
   git push origin main --tags
   ```
3. El pipeline incluido en `.gitlab-ci.yml` compilará el APK y publicará un **Release** en JiHu con el enlace al APK.

## 3. Comprobar actualizaciones desde la app

1. Abre **Ajustes → Actualizaciones desde JiHu**.
2. Introduce la URL de instancia (`https://jihulab.com`) y tu ruta `usuario/repositorio`.
3. Pulsa **Buscar actualización**.
4. Si existe un tag más reciente que la versión instalada, la app mostrará las notas de versión y el botón **Abrir descarga en JiHu**.

## Nota sobre instalación de APKs

Por defecto, la app cumple las políticas del **Google Play Creator Program**, que prohíben declarar `REQUEST_INSTALL_PACKAGES` o instalar APKs directamente desde dentro de la app. Por ello, **Abrir descarga en JiHu** abre la página oficial del release en el navegador externo. Si en el futuro decides distribuir únicamente por sideloading fuera de Play, puedes confirmar que deseas habilitar la descarga e instalación directa dentro de la app.
