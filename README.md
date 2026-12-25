# Cinefin Mobile (Android)

Cliente **Android** (móvil y tablet) ligero, nocturno y táctil para servidores **Jellyfin**, derivado de **Cinefin TV** en un proyecto independiente.

## Características

- **Diseño adaptable**: barra inferior de navegación en móvil (`< 600 dp`) y `NavigationRail` lateral en tablet/horizontal, con soporte completo vertical y horizontal.
- **Inicio curatorial**: carrusel hero deslizable, *Ver más tarde*, *Seguir viendo*, *Próximos episodios*, *Joyas por descubrir*, *Efemérides*, filas de temporada, temporada de premios del año en curso, festival rotativo, *Colecciones*, *Añadidas recientemente* y series recientes.
- **Ficha completa**: puntuaciones IMDb / Rotten Tomatoes / FilmAffinity, hora estimada de fin, selector de versión, botones **Reproducir en español**, **Con subtítulos** y **Desde el inicio**, tráiler de YouTube integrado, pestañas de temporadas en series y filas inferiores ordenadas: **1. Afines → 2. Más del director → 3. En colecciones**.
- **Catálogo, ruleta y búsqueda**: filtros por década, duración (*Tengo 90 min*), país y género real del servidor.
- **Reproductor táctil (Media3 / ExoPlayer)**: toque para mostrar/ocultar controles, doble toque izquierda/derecha (`-15s` / `+30s`), barra de progreso interactiva, pista de audio/subtítulos, capítulos, velocidad (`0.75x–1.5x`), temporizador de apagado, realce nocturno de diálogos, salto de intro/resumen/créditos, cuenta atrás del siguiente episodio, diagnóstico, rotación manual y opción de reproductor externo **VLC**.
- **Salvapantallas limpio** y **cambio de idioma ES / EN en vivo**.

## Compilación

```bash
export JAVA_HOME=/home/borja/.local/jdks/jdk-17.0.21.1+2
export ANDROID_HOME=/home/borja/Android/Sdk
./gradlew assembleRelease
```

El APK optimizado se genera en `app/build/outputs/apk/release/app-release.apk`.

## Licencia

Distribuido bajo licencia **GNU General Public License v3.0 (GPL-3.0)** — consulta [LICENSE](./LICENSE).

Proyecto independiente, no afiliado con Jellyfin. Librerías de terceros (Apache License 2.0): Jetpack Compose, AndroidX Media3 / ExoPlayer, Retrofit, OkHttp, `kotlinx.serialization`, Coil.
