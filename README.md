# CalendYear

App Android que pone como fondo de la **pantalla de bloqueo** un calendario del año completo (12 meses en una cuadrícula de 3 × 4), con el **día actual resaltado**. La imagen se regenera cada día poco después de medianoche.

## Cómo funciona

1. `YearCalendarRenderer` dibuja el calendario con `Canvas` a la resolución real de la pantalla. Deja libre la parte superior (≈30 %) para el reloj y la inferior (≈10 %) para los accesos directos de la pantalla de bloqueo.
2. `LockScreenWallpaper` pone la imagen solo en la pantalla de bloqueo con `WallpaperManager.setBitmap(…, FLAG_LOCK)`.
3. `DailyScheduler` programa una alarma inexacta (`setAndAllowWhileIdle`) unos segundos después de la próxima medianoche. No necesita el permiso de alarmas exactas; en reposo profundo puede retrasarse unos minutos.
4. `UpdateReceiver` regenera el fondo y reprograma la alarma. Se activa a medianoche, al reiniciar el móvil, al actualizar la app y cuando cambian la hora o la zona horaria.

## Opciones

- Tema claro u oscuro
- Semana que empieza en lunes o en domingo
- Atenuar los días pasados
- Color de resaltado
- Actualización automática diaria (si está desactivada, el fondo solo cambia al pulsar «Poner en la pantalla de bloqueo»)

Los nombres de meses y días salen del idioma del sistema.

## Descargar el APK

Cada push a `main` compila la app con GitHub Actions y publica el APK en la release **latest** del repositorio (Releases → latest → `CalendYear.apk`).

Para instalarlo, ábrelo en el móvil y permite «Instalar apps desconocidas» para la app desde la que lo abras. Es un APK de depuración, pensado para uso personal y no para Google Play.

## Requisitos

- Android 8.0 (API 26) o superior
- Android Studio, o el SDK de Android con la plataforma 35

## Compilar

```bash
./gradlew assembleDebug      # APK en app/build/outputs/apk/debug/
./gradlew testDebugUnitTest  # tests de la lógica de calendario y del dibujo
```

Los tests de dibujo (`YearCalendarRendererTest`) usan Robolectric con gráficos nativos. Generan imágenes de ejemplo en `app/build/calendar-previews/`. Robolectric descarga por su cuenta un runtime de Android. Si esa descarga falla (sin conexión o detrás de un proxy), puedes bajar antes los jars `android-all-instrumented` a una carpeta y pasarla con `-ProbolectricDepsDir=/ruta`.

## Limitaciones conocidas

- Sustituye el fondo de bloqueo actual del usuario.
- Algunas capas de fabricante (MIUI/HyperOS, ColorOS…) pueden imponer su propio fondo de bloqueo o carrusel. En ese caso hay que desactivarlo.
- Los fabricantes con ahorro de batería agresivo pueden retrasar o bloquear la alarma de medianoche. Excluir la app de la optimización de batería lo soluciona.
