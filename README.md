# Trading Intel — Android + PWA (SIMULACIÓN)

Aplicación educativa de inteligencia de mercados multiagente y simulación de operaciones (**Paper Trading**). No ejecuta órdenes reales ni gestiona dinero real.

## Estructura del repositorio

- `app/`: Aplicación nativa Android (Kotlin + Jetpack Compose + Material 3 + Room + DataStore).
- `web-pwa/`: Versión web instalable (**PWA**) lista para **GitHub Pages**.
- `.github/workflows/android-and-pwa.yml`: Compila el APK en GitHub Actions, crea Releases en tags `v*.*.*` y despliega la PWA automáticamente.
- `.gitlab-ci.yml` y `docs/JIHU_GUIDE.md`: Compatibilidad con **JiHu (GitLab CN)** y comprobador de actualizaciones integrado en la app.

## Cómo subir y publicar en GitHub

1. Desde AI Studio pulsa el botón de **GitHub** (o sube este repositorio con `git push origin main`).
2. En GitHub, asegúrate de que el repositorio sea **Público** (o tener GitHub Pro) y ve a **Settings → Pages → Build and deployment → Source: GitHub Actions**.
3. En **Settings → Actions → General → Workflow permissions**, selecciona **Read and write permissions**.
4. Cada push a `main` publicará automáticamente la **PWA** en:
   `https://<tu-usuario>.github.io/<tu-repositorio>/`
5. Para publicar una nueva versión del **APK**:
   ```bash
   git tag v1.0.1
   git push origin v1.0.1
   ```
   El workflow compilará el APK y lo adjuntará a **GitHub Releases**.

## Dos vías de instalación

1. **Como aplicación nativa Android (APK):**
   Descarga el APK desde **GitHub Releases** o desde el enlace de **Actualizaciones desde JiHu** en la pantalla **Ajustes**. (La app abre la descarga en el navegador externo para cumplir con políticas de distribución sin usar permisos de instalación silenciosa).
2. **Como PWA (sin tienda):**
   Abre la URL de GitHub Pages en Chrome/Edge/Safari y pulsa **Instalar** o **Añadir a pantalla de inicio**.

## Notas importantes

- **Logos e identidad:** Los emblemas de acciones, ETF, criptomonedas y proyectos de Radar se dibujan localmente como vectores offline en Compose (`AssetLogos.kt`) sin depender de servidores externos.
- **Análisis de IA:** Como la configuración de Firebase no se activó en este entorno, el Consejo de Agentes (`N → A → M → E → Coordinador`) ejecuta una demostración local secuencial con etiquetas claras.
- **Alertas push locales:** Utiliza `NotificationManager` con permiso contextual `POST_NOTIFICATIONS` en Android 13+.
