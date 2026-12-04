# Open Clock

[![Build APK](https://github.com/saerfdvdvf/buenos-dias/actions/workflows/build.yml/badge.svg)](https://github.com/saerfdvdvf/buenos-dias/actions/workflows/build.yml)
[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-red.svg)](LICENSE)

*(antes «Buenos días» y DespiertaYa; el identificador interno del paquete sigue siendo `com.despiertaya.app`, así que se actualiza encima de las versiones anteriores)*

Despertador para Android que **no se puede apagar medio dormido**: no hay posponer ni botón de
parar. La alarma solo se detiene cuando superas un reto (matemáticas, una foto de un sitio de tu
casa, un código QR / de barras o un reto de audio accesible), y unos minutos después comprueba que
sigues despierto.

Idiomas: español, inglés, catalán, gallego y euskera ([ayuda a traducir](docs/TRANSLATING.md)).

<p>
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/1_alarms.png" width="200" alt="Lista de alarmas">
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/2_editor.png" width="200" alt="Editor de alarma">
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/3_ringing.png" width="200" alt="Alarma sonando con el reto de matemáticas">
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/4_stats.png" width="200" alt="Estadísticas con el calendario del mes">
</p>

Kotlin + Jetpack Compose · minSdk 26 · target/compileSdk 37 (Android 17) · sin internet · MIT.

**Proyecto de código abierto** bajo licencia [MIT](LICENSE): puedes usarlo, estudiarlo, modificarlo y
redistribuirlo. Las contribuciones son bienvenidas: lee [CONTRIBUTING.md](CONTRIBUTING.md).

---

## Descargar el APK

**Versión estable firmada**: en [Releases](https://github.com/saerfdvdvf/buenos-dias/releases) está el
APK de cada versión con su suma SHA-256 (ver [docs/RELEASING.md](docs/RELEASING.md)). Próximamente
también en F-Droid.

**Versión de desarrollo**: el APK de depuración lo compila GitHub Actions en cada push a `main` y en cada pull request, y también se puede
lanzar a mano (**Actions → Build APK → Run workflow**).

1. Entra en la pestaña [**Actions**](https://github.com/saerfdvdvf/buenos-dias/actions/workflows/build.yml)
   del repositorio, con tu cuenta de GitHub iniciada (GitHub solo deja descargar artefactos con sesión).
2. Abre la última ejecución en verde de **Build APK**.
3. Abajo, en **Artifacts**, descarga **OpenClock-debug-apk** (es un `.zip`).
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
| Cámara | Solo para los retos de foto y QR / código de barras | Opcional |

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
- **Festivos de España** calculados sin internet: nacionales (incluido Viernes Santo, algoritmo de
  Pascua), los de tu **comunidad autónoma** (Ajustes → Festivos, incluidos Jueves Santo y Lunes de
  Pascua donde toca) y tus **festivos locales** (se repiten cada año). Ficheros:
  `alarm/holiday/SpanishHolidays.kt` y `alarm/holiday/RegionalHolidays.kt`.
- **Llamadas**: si entra o estás en una llamada, la alarma se pausa (sonido, vibración y volumen) y
  sigue al colgar (máximo 30 min de pausa, por seguridad). Tu volumen original se guarda en disco y
  se recupera aunque el sistema reinicie la app a mitad de la alarma.
- **Color a tu gusto** (Ajustes → Apariencia): la hora, los números, los botones y los destacados
  usan el color que elijas (11 colores o cualquier tono con el deslizador). Si eliges un color muy
  oscuro se aclara lo justo para mantener el contraste mínimo de 4,5:1.
- **Widget** con la próxima alarma y **mosaico de ajustes rápidos** (solo informan y abren la app;
  no permiten apagar alarmas).
- **Exportar / importar** alarmas y perfiles a un archivo JSON que eliges tú (Ajustes). Las alarmas de
  foto y QR se importan como matemáticas hasta que vuelvas a registrar foto o código.
- **Sonidos generados en código** (sirena, pitidos agudos, chirrido) o un audio tuyo en bucle, en el
  canal de **alarma** (ignora el modo silencio y No molestar), a volumen máximo forzado por altavoz.
- **Escalada**: cada minuto sin resolver, sonido más rápido y agudo, vibración más densa y parpadeo
  más rápido, siempre por debajo del límite seguro.
- **Retos**: matemáticas (fácil / media / difícil / brutal, nº de operaciones configurable; un fallo
  genera otra operación), foto del mismo sitio que la referencia (comparación en el móvil con hash
  perceptual + histograma de color + control de detalle, exigencia ajustable), ambos seguidos,
  **QR / código de barras** (registras cualquier código, p. ej. una pegatina o el de tu champú; se lee
  con ZXing en el móvil) o **audio**: el móvil dice dígitos en voz alta y los escribes. El reto de
  audio está pensado para personas ciegas o con baja visión y **sustituye automáticamente** a los
  retos con cámara cuando TalkBack está activado.
- **¿Sigues despierto?**: a los X minutos (5 por defecto) hay que pulsar un botón en 60 segundos o la
  alarma vuelve a sonar con el reto.
- **Racha y castigo**: la racha cuenta los días parados a la primera; si fallas la comprobación, la
  racha vuelve a 0 y la siguiente alarma real será un nivel más difícil (y muestra «Más difícil
  mañana»).
- **Estadísticas** (tiempo medio, mejor/peor día, rachas, gráfico semanal, **calendario del mes**
  coloreado por día y **exportación del historial a CSV**) y
  **resumen** al despertar.
- **Aviso de batería baja** por la tarde si queda menos del 20 % y hay una alarma en las próximas 12 h.
- **Alarma de prueba**: suena a los 10 segundos por el mismo camino que una real; no cuenta en las
  estadísticas.

## Limitaciones (honestas)

- **Si el móvil está apagado, la alarma no puede sonar.** Si se queda sin batería, tampoco.
- **Xiaomi, Huawei, Honor, Oppo, Vivo, OnePlus, Samsung…** tienen ahorros de batería propios que
  pueden matar la app. Hay que desactivarlos a mano para «Open Clock» (inicio automático, «sin
  restricciones», no optimizar). Ver <https://dontkillmyapp.com>.
- Los festivos autonómicos siguen el calendario habitual de cada comunidad; si un año tu comunidad
  traslada un festivo, añádelo como festivo local.
- La pausa por llamada detecta el modo de audio del sistema (sin pedir permiso de teléfono); algunas
  apps de VoIP también lo activan.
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
- Las firmas del APK de depuración (Actions), del de Releases y del de F-Droid son distintas: para
  pasar de uno a otro hay que desinstalar (exporta antes tus alarmas).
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

## Cumplimiento legal (España, UE y EE. UU.)

| Requisito | Cómo se cumple |
|---|---|
| **RGPD art. 25 – privacidad desde el diseño** | No se recoge ningún dato. Sin permiso `INTERNET` (se elimina del manifiesto y el CI falla si aparece). Sin analíticas, anuncios, Firebase, informes de errores externos ni identificadores del dispositivo. |
| **RGPD – minimización y supresión** | Solo se guarda lo imprescindible, en almacenamiento privado. «Borrar todos mis datos», borrar foto de referencia y borrar estadísticas. |
| **Directiva ePrivacy** | No se lee ni escribe nada en el dispositivo con fines de rastreo; todo lo guardado es estrictamente necesario para la función pedida. |
| **Fotos** | Foto de referencia solo en `filesDir` privado; nunca en la galería. Las fotos de intento se procesan en memoria y se descartan. Copia de seguridad desactivada (`allowBackup=false` + `dataExtractionRules`). |
| **España: LOPDGDD (LO 3/2018)** | Complementa el RGPD; al no haber tratamiento fuera del móvil no hay responsable del tratamiento ni registro de actividades. La política recuerda el derecho a reclamar ante la AEPD. |
| **España: LSSI-CE (Ley 34/2002)** | Proyecto sin actividad económica (gratis, sin anuncios ni ventas); aun así se identifica el proyecto y un canal de contacto (incidencias del repositorio). Art. 22.2 (almacenamiento en el terminal): solo lo estrictamente necesario para la función, sin rastreo. |
| **Exportar / importar y CSV** | Solo a petición del usuario y al sitio que elige con el selector del sistema (Storage Access Framework, sin permiso de almacenamiento). La importación valida el archivo (tamaño máx. 1 MB, máx. 500 alarmas, valores fuera de rango descartados). La política explica que, si el destino se sincroniza con una nube, ese proveedor tiene copia. |
| **Reto QR y de audio** | El contenido del código se guarda solo en la base de datos privada y se borra con «Borrar todos mis datos». Las imágenes de la cámara se analizan en memoria. La voz usa el motor TTS del sistema y solo lee dígitos aleatorios. |
| **Widget y mosaico** | Solo muestran la hora de la próxima alarma; se vacían al borrar todos los datos. |
| **CCPA/CPRA y leyes estatales de EE. UU. (VCDPA, CPA, CTDPA…)** | No se vende ni comparte ningún dato. |
| **CalOPPA** | Política de privacidad pública, con fecha de actualización y forma de comunicar cambios ([`PRIVACY.md`](PRIVACY.md)). |
| **FTC Act §5 (afirmaciones veraces)** | Lo que se promete se comprueba en CI: sin permiso de red (el build y la release fallan si aparece) y escaneo de vulnerabilidades. Los textos dicen que los archivos exportados salen del control de la app. |
| **COPPA** | No se recoge ningún dato, tampoco de menores. |
| **Aviso de privacidad** | Pantalla «Privacidad» en la app y [`PRIVACY.md`](PRIVACY.md) en español e inglés. |
| **Accesibilidad (EAA / EN 301 549 / WCAG 2.1 AA, ADA / Sección 508)** | Contraste ≥ 4,5:1 en texto y ≥ 3:1 en controles (ver tabla), `contentDescription` en iconos y botones, títulos marcados para TalkBack, textos en `sp` con autoajuste de los relojes y pantallas desplazables, objetivos táctiles ≥ 48 dp, estado de los chips con icono (no solo color). |
| **Epilepsia fotosensible (WCAG 2.3.1)** | Parpadeo de 1 Hz que sube como máximo a 2 Hz (límite de 3 destellos/s), con test unitario; ajuste para desactivarlo; se desactiva si el sistema tiene las animaciones quitadas; aviso la primera vez. |
| **Límite de tiempo (WCAG 2.2.1)** | La comprobación de 60 s es esencial para la función y se puede desactivar o retrasar por alarma. |
| **Protección auditiva** | El volumen máximo forzado solo se aplica al altavoz; con auriculares (cable, USB, Bluetooth, audífonos) se limita al 50 % y se avisa en pantalla. |
| **No bloquear el dispositivo** | No usa administrador de dispositivo, no impide apagar el móvil ni las llamadas de emergencia. Lo de «no se puede cerrar» afecta solo a su propia pantalla de alarma. |
| **Políticas de Google Play** | `USE_EXACT_ALARM` (para apps de despertador), `USE_FULL_SCREEN_INTENT` para alarmas, servicio en primer plano `systemExempted` (el tipo previsto para alarmas), `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` para mostrar el diálogo directo de batería (si se publicara en Play habría que justificarlo o volver a la lista del sistema). |
| **Licencias** | Solo dependencias Apache-2.0 / MIT / BSD: el build **falla** si aparece otra (AboutLibraries en modo estricto). Pantalla «Licencias de código abierto» generada automáticamente. Sin sonidos, imágenes, fuentes ni iconos de terceros: sonidos sintetizados, iconos vectoriales propios, fuente del sistema. Nombre, icono y diseño originales. |
| **Licencia del proyecto** | [MIT](LICENSE), con exclusión de garantía. Nuevas dependencias: ZXing core y kotlinx-serialization (Apache-2.0); Robolectric y Roborazzi solo en tests. |
| **Responsabilidad por productos (Directiva UE 2024/2853) y Ciberresiliencia (Reglamento UE 2024/2847)** | Ambas excluyen el software libre suministrado fuera de una actividad comercial. Aun así hay política de vulnerabilidades ([`SECURITY.md`](SECURITY.md)), Dependabot, escaneo OSV y acciones fijadas por SHA. |
| **Contenidos digitales (Directiva 2019/770, TRLGDCU)** | No aplica: no hay precio ni se entregan datos personales a cambio. |
| **Accesibilidad en España (Ley 11/2023, transposición de la EAA)** | No obliga a una app gratuita sin actividad comercial, pero se sigue EN 301 549 / WCAG 2.1 AA y ahora hay un reto de audio para personas ciegas. |
| **No es un producto sanitario (Reglamento UE 2017/745, FDA)** | No diagnostica ni trata trastornos del sueño. No debe usarse como única alarma para algo crítico (medicación, turnos de seguridad). |
| **Marca «Open Clock»** | Nombre genérico, logo y diseño originales. Antes de un uso comercial conviene buscar el nombre en EUIPO/OEPM (UE/España) y USPTO (EE. UU.) por si alguien lo tiene registrado para apps. |
| **Idiomas** | Interfaz en castellano, inglés, catalán, gallego y euskera; idioma elegible por app en Android 13+. |
| **Exportación (EE. UU., EAR §734.3(b)(3))** | Código fuente publicado y sin criptografía propia: no sujeto a control de exportación. |
| **Firma de versiones** | La clave de firma vive solo en los secretos del repositorio, nunca en el código (ver [`docs/RELEASING.md`](docs/RELEASING.md)). |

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
| Color de acento elegido por el usuario | cualquiera | #232327 | ≥ 4,5:1 (se aclara si hace falta; test `AccentColorsTest`) | 4,5:1 ✅ |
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
| Versión 1.1 (`superpowers:test-driven-development`, `superpowers:systematic-debugging`) | Lógica pura con test primero: festivos autonómicos/locales, exportación (el test de versión futura destapó que kotlinx no serializaba los valores por defecto → `encodeDefaults`), CSV, calendario, QR y audio; tests Robolectric de volumen persistente, llamadas y widget. |
| `superpowers:verification-before-completion` | Nada se dio por terminado sin build verde en Actions, tests en verde y la lista del enunciado comprobada. |

Skills pedidas que **no estaban instaladas**: `frontend-design` (la revisión de diseño se hizo con
`design:design-critique` y `design:accessibility-review`).

## Contribuir

- Abre un *issue* para fallos o ideas, o un *pull request* con tu cambio (detalles en
  [CONTRIBUTING.md](CONTRIBUTING.md)).
- Para fallos de seguridad, lee [SECURITY.md](SECURITY.md) antes de publicar nada.
- Reglas del proyecto que todo cambio debe respetar: sin permiso de internet ni rastreo, solo
  dependencias con licencia permisiva, textos nuevos en inglés y español (y, si puedes, en catalán, gallego y euskera; ver [docs/TRANSLATING.md](docs/TRANSLATING.md)), y accesibilidad WCAG 2.1 AA.

## Licencia

[MIT](LICENSE).
