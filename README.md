# Buenos días

[![Build APK](https://github.com/saerfdvdvf/buenos-dias/actions/workflows/build.yml/badge.svg)](https://github.com/saerfdvdvf/buenos-dias/actions/workflows/build.yml)
[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-red.svg)](LICENSE)

*(antes llamada DespiertaYa; el identificador interno del paquete sigue siendo `com.despiertaya.app`)*

Despertador para Android que **no se puede apagar medio dormido**: no hay posponer ni botón de
parar. La alarma solo se detiene cuando superas un reto (matemáticas, una foto de un sitio de tu
casa o ambos), y unos minutos después comprueba que sigues despierto.

Kotlin + Jetpack Compose · minSdk 26 · target/compileSdk 37 (Android 17) · sin internet · MIT.

**Proyecto de código abierto** bajo licencia [MIT](LICENSE): puedes usarlo, estudiarlo, modificarlo y
redistribuirlo. Las contribuciones son bienvenidas: lee [CONTRIBUTING.md](CONTRIBUTING.md).

---

## Descargar el APK

El APK lo compila GitHub Actions en cada push a `main` y en cada pull request, y también se puede
lanzar a mano (**Actions → Build APK → Run workflow**).

1. Entra en la pestaña [**Actions**](https://github.com/saerfdvdvf/buenos-dias/actions/workflows/build.yml)
   del repositorio, con tu cuenta de GitHub iniciada (GitHub solo deja descargar artefactos con sesión).
2. Abre la última ejecución en verde de **Build APK**.
3. Abajo, en **Artifacts**, descarga **BuenosDias-debug-apk** (es un `.zip`).
4. Descomprímelo: dentro está `app-debug.apk`.

Los artefactos caducan a los 90 días; si ha caducado, lanza otra ejecución.

## Instalarlo

1. Copia `app-debug.apk` al móvil (o descárgalo directamente desde el móvil).
2. Ábrelo. Android pedirá permitir **instalar apps de origen desconocido** para la app con la que lo
   abres (navegador o gestor de archivos): actívalo y vuelve atrás.
3. Pulsa **Instalar**.

Todas las builds se firman con la misma clave de depuración (se conserva en la caché de Actions),
así que una versión nueva se instala **encima** de la anterior sin perder datos. Si algún día la
caché expira y cambia la clave, Android dirá que el paquete es incompatible: desinstala y vuelve a
instalar.

## Permisos que hay que conceder

El tutorial inicial los pide uno a uno y **Ajustes → Revisión** muestra cada uno en verde o rojo,
con un botón que abre el ajuste del sistema correspondiente.

| Permiso | Para qué | Obligatorio |
|---|---|---|
| Notificaciones | Mostrar la alarma, la comprobación de despierto y el aviso de batería | Sí |
| Alarmas exactas | Sonar en el minuto exacto (en Android 13+ se concede solo) | Sí |
| Alarmas a pantalla completa (Android 14+) | Mostrar la alarma sobre la pantalla de bloqueo | Sí |
| Sin optimización de batería | Que el sistema no retrase ni cierre la alarma | Muy recomendado |
| Cámara | Solo para el reto de foto | Opcional |

## Qué hace

- **Alarmas y perfiles**: hora, días (o una sola vez), etiqueta, perfil, reto, dificultad, sonido,
  escalada, saltar festivos y comprobación de despierto. Los perfiles (p. ej. «Clase», «Finde») son
  chips de filtro y se pueden encender/apagar enteros. Desactivar o borrar alarmas es siempre libre.
- **Fiabilidad**: `AlarmManager.setAlarmClock()` (exacto y resistente a Doze); se reprograma tras
  reiniciar, actualizar la app, cambiar la hora o la zona horaria. Si el móvil se reinicia de noche
  (p. ej. por una actualización) y sigue bloqueado, las alarmas suenan igualmente desde una copia en
  almacenamiento protegido del dispositivo (con reto de matemáticas). Si dos alarmas coinciden, la
  segunda suena justo después de resolver la primera. Suena desde un servicio en primer
  plano con pantalla completa sobre la pantalla de bloqueo; si cierras la pantalla, sigue sonando e
  intenta volver.
- **Festivos nacionales de España** calculados sin internet, incluido Viernes Santo (algoritmo de
  Pascua). La lista está en un único fichero:
  `app/src/main/java/com/despiertaya/app/alarm/holiday/SpanishHolidays.kt`.
- **Sonidos generados en código** (sirena, pitidos agudos, chirrido) o un audio tuyo en bucle, en el
  canal de **alarma** (ignora el modo silencio y No molestar), a volumen máximo forzado por altavoz.
- **Escalada**: cada minuto sin resolver, sonido más rápido y agudo, vibración más densa y parpadeo
  más rápido, siempre por debajo del límite seguro.
- **Retos**: matemáticas (fácil / media / difícil / brutal, nº de operaciones configurable; un fallo
  genera otra operación), foto del mismo sitio que la referencia (comparación en el móvil con hash
  perceptual + histograma de color + control de detalle, exigencia ajustable) o ambos seguidos.
- **¿Sigues despierto?**: a los X minutos (5 por defecto) hay que pulsar un botón en 60 segundos o la
  alarma vuelve a sonar con el reto.
- **Racha y castigo**: la racha cuenta los días parados a la primera; si fallas la comprobación, la
  racha vuelve a 0 y la siguiente alarma real será un nivel más difícil (y muestra «Más difícil
  mañana»).
- **Estadísticas** (tiempo medio, mejor/peor día, rachas, gráfico semanal dibujado con Canvas) y
  **resumen** al despertar.
- **Aviso de batería baja** por la tarde si queda menos del 20 % y hay una alarma en las próximas 12 h.
- **Alarma de prueba**: suena a los 10 segundos por el mismo camino que una real; no cuenta en las
  estadísticas.

## Limitaciones (honestas)

- **Si el móvil está apagado, la alarma no puede sonar.** Si se queda sin batería, tampoco.
- **Xiaomi, Huawei, Honor, Oppo, Vivo, OnePlus, Samsung…** tienen ahorros de batería propios que
  pueden matar la app. Hay que desactivarlos a mano para «Buenos días» (inicio automático, «sin
  restricciones», no optimizar). Ver <https://dontkillmyapp.com>.
- **Solo festivos nacionales**: no se incluyen los autonómicos ni los locales.
- Si estás usando el móvil desbloqueado y sales de la pantalla de alarma, Android 10+ no deja a las
  apps volver a abrirse solas: la alarma sigue sonando y aparece una notificación persistente para
  volver; al bloquear o apagar la pantalla, vuelve a pantalla completa.
- La comparación de fotos es heurística: con poca luz o un encuadre muy distinto puede pedir repetir.
  Si la cámara falla o falta la foto de referencia, el reto pasa a ser de matemáticas, y tras 5 fotos
  fallidas aparece «No puedo llegar al sitio» (matemáticas más difíciles), para que la alarma
  **siempre** se pueda parar.
- La comprobación de despierto es una notificación: si las notificaciones están bloqueadas, se omite
  (la pantalla Revisión lo muestra en rojo).
- Tras un reinicio sin desbloquear, la alarma suena solo con matemáticas y sin registrar estadísticas
  hasta el primer desbloqueo.
- Las comprobaciones de despierto pendientes no sobreviven a un reinicio del móvil.
- El APK es de **depuración**. Para publicarlo en Google Play haría falta una build *release*
  firmada con tu propia clave.
- No se ha probado en un dispositivo físico desde este entorno; está verificado con compilación en
  CI y tests unitarios.

---

## Arquitectura

Un módulo `:app`, paquetes por responsabilidad:

| Paquete | Contenido |
|---|---|
| `alarm` | Programación (`AlarmScheduler`), cálculo del próximo disparo, festivos, escalada, servicio que suena, sonido, vibración, volumen, comprobación de despierto, batería, receptores |
| `challenge` | Generador matemático, reglas del reto/castigo, comparación de fotos, almacén de fotos |
| `stats` | Racha y estadísticas (lógica pura) |
| `data` | Room (alarmas, perfiles, registros), DataStore (ajustes), repositorios, borrado total |
| `ui` | Tema, navegación y pantallas Compose |

La lógica pura no tiene dependencias de Android y está cubierta con tests JUnit (98 tests):
generador matemático por dificultad, próximo disparo (días, una vez, horario de verano, cambio de
zona, festivos y Viernes Santo de 2008 a 2038), festivos, escalada (incluido el límite de parpadeo),
días de repetición, generador de tonos, reglas del reto y castigo, comparador de fotos, racha,
estadísticas, aviso de batería y la copia de seguridad de arranque.

Versiones: Gradle 9.6.1 (wrapper incluido), AGP 9.4.1 (Kotlin integrado), Kotlin 2.4.21,
KSP 2.3.12, Compose BOM 2026.09.00, Room 2.8.5, CameraX 1.6.2, DataStore 1.3.0, AboutLibraries 15.3.0.

## Cumplimiento legal (UE y EE. UU.)

| Requisito | Cómo se cumple |
|---|---|
| **RGPD art. 25 – privacidad desde el diseño** | No se recoge ningún dato. Sin permiso `INTERNET` (se elimina del manifiesto y el CI falla si aparece). Sin analíticas, anuncios, Firebase, informes de errores externos ni identificadores del dispositivo. |
| **RGPD – minimización y supresión** | Solo se guarda lo imprescindible, en almacenamiento privado. «Borrar todos mis datos», borrar foto de referencia y borrar estadísticas. |
| **Directiva ePrivacy** | No se lee ni escribe nada en el dispositivo con fines de rastreo; todo lo guardado es estrictamente necesario para la función pedida. |
| **Fotos** | Foto de referencia solo en `filesDir` privado; nunca en la galería. Las fotos de intento se procesan en memoria y se descartan. Copia de seguridad desactivada (`allowBackup=false` + `dataExtractionRules`). |
| **CCPA/CPRA** | No se vende ni comparte ningún dato. |
| **COPPA** | No se recoge ningún dato, tampoco de menores. |
| **Aviso de privacidad** | Pantalla «Privacidad» en la app y [`PRIVACY.md`](PRIVACY.md) en español e inglés. |
| **Accesibilidad (EAA / EN 301 549 / WCAG 2.1 AA, ADA / Sección 508)** | Contraste ≥ 4,5:1 en texto y ≥ 3:1 en controles (ver tabla), `contentDescription` en iconos y botones, títulos marcados para TalkBack, textos en `sp` con autoajuste de los relojes y pantallas desplazables, objetivos táctiles ≥ 48 dp, estado de los chips con icono (no solo color). |
| **Epilepsia fotosensible (WCAG 2.3.1)** | Parpadeo de 1 Hz que sube como máximo a 2 Hz (límite de 3 destellos/s), con test unitario; ajuste para desactivarlo; se desactiva si el sistema tiene las animaciones quitadas; aviso la primera vez. |
| **Límite de tiempo (WCAG 2.2.1)** | La comprobación de 60 s es esencial para la función y se puede desactivar o retrasar por alarma. |
| **Protección auditiva** | El volumen máximo forzado solo se aplica al altavoz; con auriculares (cable, USB, Bluetooth, audífonos) se limita al 50 % y se avisa en pantalla. |
| **No bloquear el dispositivo** | No usa administrador de dispositivo, no impide apagar el móvil ni las llamadas de emergencia. Lo de «no se puede cerrar» afecta solo a su propia pantalla de alarma. |
| **Políticas de Google Play** | `USE_EXACT_ALARM` (para apps de despertador), `USE_FULL_SCREEN_INTENT` para alarmas, servicio en primer plano `systemExempted` (el tipo previsto para alarmas), `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` para mostrar el diálogo directo de batería (si se publicara en Play habría que justificarlo o volver a la lista del sistema). |
| **Licencias** | Solo dependencias Apache-2.0 / MIT / BSD: el build **falla** si aparece otra (AboutLibraries en modo estricto). Pantalla «Licencias de código abierto» generada automáticamente. Sin sonidos, imágenes, fuentes ni iconos de terceros: sonidos sintetizados, iconos vectoriales propios, fuente del sistema. Nombre, icono y diseño originales. |
| **Licencia del proyecto** | [MIT](LICENSE). |

### Contraste (WCAG 1.4.3 / 1.4.11)

| Elemento | Primer plano | Fondo | Ratio | Mínimo |
|---|---|---|---|---|
| Texto | #F2F2F3 | #0E0E10 | 17,24:1 | 4,5:1 ✅ |
| Texto secundario | #B4B4BB | #18181B | 8,59:1 | 4,5:1 ✅ |
| Acento rojo (texto) | #FF5252 | #0E0E10 | 6,04:1 | 4,5:1 ✅ |
| Acento rojo sobre tarjeta clara | #FF5252 | #232327 | 4,91:1 | 4,5:1 ✅ |
| Texto oscuro sobre botón rojo | #140000 | #FF5252 | 6,39:1 | 4,5:1 ✅ |
| Chip seleccionado | #FF5252 | #3D2124 | 4,57:1 | 4,5:1 ✅ |
| Panel de la alarma | #FFFFFF | #111113 | 18,86:1 | 4,5:1 ✅ |
| Borde de controles / interruptor apagado | #75757E | #18181B | 3,88:1 | 3:1 ✅ |
| Texto secundario en alarma desactivada (72 %) | — | #18181B | 4,83:1 | 4,5:1 ✅ |

## Seguridad

- Componentes exportados: solo el lanzador y el receptor de eventos del sistema (solo acciones
  protegidas). Todos los `PendingIntent` son inmutables.
- Nombres de fichero de fotos generados por la app y validados contra *path traversal*.
- CI con `permissions: contents: read`, actions fijadas por SHA, validación del wrapper de Gradle,
  comprobación de que el APK no pide `INTERNET` y escaneo de vulnerabilidades conocidas (OSV) de
  todas las dependencias de runtime.

## Skills usadas durante el desarrollo

| Skill | Qué aportó / encontró |
|---|---|
| `superpowers:brainstorming` | Clasificó el trabajo como arquitectónico y produjo el spec `docs/superpowers/specs/2026-10-27-despiertaya-design.md` con las decisiones y supuestos. |
| `superpowers:writing-plans` | Plan por etapas `docs/superpowers/plans/2026-10-27-despiertaya.md`, con interfaces y una sección de «Review Focus». |
| `superpowers:executing-plans` | Ejecución etapa a etapa con un registro de decisiones (p. ej. adelantar el generador matemático para no dejar un botón provisional de «parar»). |
| `superpowers:test-driven-development` | Toda la lógica pura con test primero (98 tests). Detectó, por ejemplo, que el histograma de color fallaba con un 30 % menos de luz (0,548 < 0,58) y se rehízo relativo al brillo. |
| `superpowers:systematic-debugging` | Build fallida en la etapa 3: causa raíz leída del log (`ProcessCameraProvider.awaitInstance` no existe en CameraX 1.6.2), un único arreglo. |
| `securitymaxxing:secure-coding` | Aplicado al escribir: `PendingIntent` inmutables, componentes no exportados, validación de rutas de fichero, sin red. |
| `engineering:code-review` | Revisión de la etapa 2: corrigió que una alarma de una sola vez dejara de sonar si Android reiniciaba el proceso, que no se pudiera llegar al reto con notificaciones bloqueadas y un re-envío de la notificación a pantalla completa al resolver. |
| `design:design-critique` | Chips seleccionados poco visibles en oscuro y estado solo por color → check + tinte rojo suave; exceso de rojo en Ajustes → iconos neutros. |
| `design:accessibility-review` | Contraste calculado con script: el gris de bordes (#3A3A40, 1,57:1) no cumplía 3:1 → #75757E; alarmas desactivadas al 55 % bajaban de 4,5:1 → 72 %; la cuenta atrás anunciaba cada segundo a TalkBack → eliminado. |
| `securitymaxxing:secrets` | Sin secretos en el árbol ni en el historial completo de la rama. |
| `securitymaxxing:deps` | Sin auditor de Gradle disponible localmente (OSV bloqueado en este entorno) → escaneo OSV añadido al CI; actions fijadas por SHA; puerta de licencias permisivas. |
| `securitymaxxing:ship-check` | Veredicto SHIP para uso personal; para Play haría falta build *release* firmada. |
| `securitymaxxing:deps` (OSV en CI) | 215 dependencias de runtime revisadas: un aviso en Guava 33.3.1 (GHSA-xxph-c9ww-hj94, deserialización Java; no alcanzable en esta app) → forzada la 33.7.2. |
| `superpowers:requesting-code-review` | Revisión final independiente de toda la rama. Corregido: `setSilent(true)` podía impedir la pantalla completa en Android 13+; alarmas que coinciden ahora se encolan; comprobación de despierto por sesión (no un hueco global) y sin bucle con notificaciones bloqueadas; alarmas tras reinicio sin desbloquear; salida «No puedo llegar al sitio» en el reto de foto; además foco de audio, recuperación si falla el audio, limpieza en `onDestroy` y `Mutex` al reprogramar. |
| `superpowers:verification-before-completion` | Nada se dio por terminado sin build verde en Actions, tests en verde y la lista del enunciado comprobada. |

Skills pedidas que **no estaban instaladas**: `frontend-design` (la revisión de diseño se hizo con
`design:design-critique` y `design:accessibility-review`).

## Contribuir

- Abre un *issue* para fallos o ideas, o un *pull request* con tu cambio (detalles en
  [CONTRIBUTING.md](CONTRIBUTING.md)).
- Para fallos de seguridad, lee [SECURITY.md](SECURITY.md) antes de publicar nada.
- Reglas del proyecto que todo cambio debe respetar: sin permiso de internet ni rastreo, solo
  dependencias con licencia permisiva, textos en inglés y español, y accesibilidad WCAG 2.1 AA.

## Licencia

[MIT](LICENSE).
