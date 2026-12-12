# CalendYear

App Android que pone como fondo de la **pantalla de bloqueo** un calendario del año completo (12 meses en una cuadrícula de 3 × 4), con el **día actual resaltado**. La imagen se regenera cada día poco después de medianoche.

<p align="center">
  <img src="docs/images/estaciones-tarjetas.png" width="360" alt="Calendario anual con el fondo de cada mes tintado según la estación y el 10 de diciembre resaltado">
</p>

## Cómo funciona

1. `YearCalendarRenderer` dibuja el calendario con `Canvas` a la resolución real de la pantalla. Deja libre la parte superior (≈30 %) para el reloj y la inferior (≈10 %) para los accesos directos de la pantalla de bloqueo.
2. `LockScreenWallpaper` pone la imagen solo en la pantalla de bloqueo con `WallpaperManager.setBitmap(…, FLAG_LOCK)`.
3. `DailyScheduler` programa una alarma inexacta (`setAndAllowWhileIdle`) unos segundos después de la próxima medianoche. No necesita el permiso de alarmas exactas; en reposo profundo puede retrasarse unos minutos.
4. `UpdateReceiver` regenera el fondo y reprograma la alarma. Se activa a medianoche, al reiniciar el móvil, al actualizar la app y cuando cambian la hora o la zona horaria.

## Opciones

<img src="docs/images/ajustes.png" align="right" width="230" alt="Pantalla de ajustes de la app">

- Tema claro u oscuro
- Semana que empieza en lunes o en domingo
- Atenuar los días pasados
- Color de resaltado
- Estaciones, con tres opciones:
  - **Sin estaciones**
  - **Casilla de cada día tintada**: cada día lleva un fondo con el color de su estación.
  - **Fondo de cada mes tintado**: cada mes va en una tarjeta tintada. Si la estación cambia a mitad de mes, la tarjeta se parte en escalera siguiendo las semanas.
- Hemisferio sur (invierte las estaciones)
- Actualización automática diaria, activada por defecto (si se desactiva, el fondo solo cambia al pulsar «Poner en la pantalla de bloqueo»)

<br clear="right">

| Tema oscuro | Tema claro |
| :---: | :---: |
| <img src="docs/images/calendario-oscuro.png" width="300" alt="Tema oscuro"> | <img src="docs/images/calendario-claro.png" width="300" alt="Tema claro con resaltado azul"> |

### Idioma

La app está en castellano, catalán e inglés. Por defecto usa el idioma del sistema, pero en los ajustes se puede elegir otro a mano. El idioma elegido se aplica a la pantalla de ajustes, a los nombres de meses y días del calendario y a la leyenda de las estaciones.

- Usa las APIs de idioma por app de AndroidX (`AppCompatDelegate.setApplicationLocales`). En Android 13 o superior la elección también aparece en *Ajustes del sistema → Apps → CalendYear → Idioma*.
- El fondo que se genera a medianoche lee el idioma guardado en los ajustes de la app, así que no depende del estado de AppCompat.

### Estaciones

Las estaciones empiezan el día real de cada equinoccio y solsticio. La app los calcula sin conexión con el algoritmo de Jean Meeus (*Astronomical Algorithms*, cap. 27), con un error de alrededor de un minuto. Luego los pasa a la zona horaria del móvil para saber en qué día cae cada uno. Debajo del calendario aparece una leyenda con el color y la fecha de inicio de cada estación.

En la opción «Fondo de cada mes tintado», fíjate en junio, septiembre y diciembre: la tarjeta cambia de color justo el día en que empieza la nueva estación.

| Casilla de cada día tintada | Fondo de cada mes tintado | En inglés |
| :---: | :---: | :---: |
| <img src="docs/images/estaciones-casillas.png" width="260" alt="Cada día con una casilla del color de su estación"> | <img src="docs/images/estaciones-tarjetas.png" width="260" alt="Cada mes en una tarjeta tintada, partida en escalera donde cambia la estación"> | <img src="docs/images/estaciones-tarjetas-ingles.png" width="260" alt="Calendario con estaciones en inglés"> |

## Descargar el APK

En [Releases](https://github.com/cefaloide/calendyear/releases) hay dos tipos de release:

- **`vX.Y`** (por ejemplo `v1.1`): una por versión, con su APK `CalendYear-X.Y.apk` y la lista de cambios. No se modifican, así que sirven de historial.
- **`latest`**: siempre la última compilación de `main`, con el APK `CalendYear.apk`. Se vuelve a crear en cada push, aunque no cambie la versión.

Para instalarlo, ábrelo en el móvil y permite «Instalar apps desconocidas» para la app desde la que lo abras. Es un APK de depuración, pensado para uso personal y no para Google Play.

La versión instalada aparece al final de la pantalla de ajustes, por ejemplo «Versión 1.1 (2)».

## Publicar una versión nueva

1. En `app/build.gradle.kts`, sube `versionName` (por ejemplo de `1.1` a `1.2`) y `versionCode` (siempre +1; Android lo usa para saber que es una actualización).
2. Fusiona el cambio en `main`.
3. GitHub Actions compila la app y crea la release `v1.2` con su APK y las notas generadas a partir de los pull requests. Si `v1.2` ya existía, no la toca y solo actualiza `latest`.

## Requisitos

- Android 8.0 (API 26) o superior
- Android Studio, o el SDK de Android con la plataforma 35

## Compilar

```bash
./gradlew assembleDebug      # APK en app/build/outputs/apk/debug/
./gradlew testDebugUnitTest  # tests de la lógica de calendario y del dibujo
```

Los tests de dibujo (`YearCalendarRendererTest` y `MainActivityTest`) usan Robolectric con gráficos nativos. Generan imágenes de ejemplo en `app/build/calendar-previews/`. Las imágenes de este README (`docs/images/`) salen de ahí, recortadas y comprimidas. Robolectric descarga por su cuenta un runtime de Android. Si esa descarga falla (sin conexión o detrás de un proxy), puedes bajar antes los jars `android-all-instrumented` a una carpeta y pasarla con `-ProbolectricDepsDir=/ruta`.

## Limitaciones conocidas

- Sustituye el fondo de bloqueo actual del usuario.
- Algunas capas de fabricante (MIUI/HyperOS, ColorOS…) pueden imponer su propio fondo de bloqueo o carrusel. En ese caso hay que desactivarlo.
- Los fabricantes con ahorro de batería agresivo pueden retrasar o bloquear la alarma de medianoche. Excluir la app de la optimización de batería lo soluciona.
