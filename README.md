# Mando Pro

Proyecto Android (Kotlin) de un control táctil flotante tipo "Panda Gamepad Pro",
pensado para juegos sandbox (Minecraft, GTA mobile, etc.) que ya tienen controles
táctiles propios en pantalla.

## Cómo funciona

1. **Overlay** (`OverlayControllerService`): dibuja tu joystick y botones
   flotando sobre cualquier app, usando permiso de "Mostrar sobre otras apps".
2. **Inyección de toques** (`InputInjectionAccessibilityService`): cuando tocás
   el overlay, este servicio de Accesibilidad despacha un toque real en las
   coordenadas del control original del juego (que queda tapado debajo de tu overlay).
3. **Perfiles por juego** (`ControlProfile` / `ProfileStore`): cada juego guarda
   dónde caen sus botones reales, para que el toque llegue al lugar correcto.
   Se calibra arrastrando en la pantalla de "Editar control".

## Compilar

Necesitás [Android Studio](https://developer.android.com/studio) (Hedgehog o más nuevo).

1. Abrí esta carpeta como proyecto en Android Studio.
2. Dejá que sincronice Gradle (usa AGP 8.5 / Kotlin 1.9.24 / compileSdk 34).
3. Conectá tu celular (modo desarrollador + depuración USB) o usá un emulador.
4. Run ▶ — instala el APK directamente en tu dispositivo.

También podés generar el APK sin cable:
`./gradlew assembleDebug` → el archivo queda en
`app/build/outputs/apk/debug/app-debug.apk`, que podés pasarte por
WhatsApp/Drive e instalar manualmente (activando "Orígenes desconocidos").

## Primer uso

1. Abrí la app → activá "Permiso de superposición".
2. Activá "Servicio de accesibilidad" (te manda a Ajustes de Android, buscá
   "Mando Pro" en la lista y activalo).
3. Elegí el juego de la lista.
4. Tocá **"Editar control"**: vas a ver tu joystick y botones sobre una pantalla
   semi-transparente. Abrí el juego en segundo plano (o mirá una captura) y
   arrastrá cada elemento hasta que coincida con el botón real del juego.
5. Tocá **"Iniciar overlay"**: se abre el juego y tu control queda flotando encima.

## Qué SÍ hace sin root

- Funciona con cualquier juego que **ya tenga** controles táctiles en pantalla
  (prácticamente todos los sandbox/acción mobile, incluido Minecraft PE y los
  GTA de Android).
- No necesita root ni Shizuku.

## Qué NO hace (limitación real, no es un bug a arreglar)

- **No emula un gamepad USB/Bluetooth real** (eso es lo que hace Panda Gamepad
  Pro en su modo "nativo"). Eso requiere escribir eventos a `/dev/uinput`, que
  en Android solo es posible con **root**. Sin eso, Android no puede hacerle
  creer a un juego o emulador que hay un joystick físico conectado.
- Por lo mismo, no sirve para emuladores de consola que *esperan* un gamepad
  real (PPSSPP, Dolphin, etc. configurados para "Controller") — para esos,
  la ruta honesta es un control Bluetooth físico, mucho más preciso.
- El arrastre continuo del joystick usa gestos de Accesibilidad
  (`dispatchGesture`), que tienen algo más de latencia que un toque directo.
  Es usable, pero no es cero-delay.

## Extender a modo root (opcional, no incluido)

Si tu dispositivo tiene root, el camino real para emulación de gamepad nativo es:
1. Compilar un binario que escriba a `/dev/uinput` creando un dispositivo
   `EV_ABS`/`EV_KEY` tipo joystick (hay librerías C para esto).
2. Ejecutarlo vía `Runtime.exec("su -c ...")` desde la app.
3. Mapear tu UI a esos ejes/botones en vez de a `dispatchGesture`.

Es un módulo aparte considerable (NDK + permisos de root) — avisame si querés
que te arme ese módulo específico y seguimos desde acá.
