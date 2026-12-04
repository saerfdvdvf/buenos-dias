# Política de privacidad / Privacy policy — Buenos días

Última actualización / Last updated: 2026-12-04

---

## Español

**Resumen: «Buenos días» no recoge ningún dato. Nada sale de tu móvil.**

### Qué datos recogemos
Ninguno. La app no tiene permiso de acceso a internet (`INTERNET` se elimina explícitamente del
manifiesto y el CI falla si alguna vez aparece). No hay cuentas, anuncios, analíticas, informes de
errores externos, Firebase, SDK de rastreo ni identificadores del dispositivo. No enviamos, vendemos
ni compartimos nada con nadie, porque no recibimos nada.

### Qué se guarda en tu móvil
Solo lo necesario para que la app funcione, en su almacenamiento privado (otras apps no pueden leerlo):

- Tus alarmas y perfiles (hora, días, etiqueta, reto, sonido…).
- Tus ajustes (por ejemplo, si el parpadeo está activado).
- Tu historial de despertares: hora programada, hora a la que sonó, tiempo hasta resolver el reto,
  intentos fallidos, nivel máximo de escalada y si pasaste la comprobación de despierto. Con esto se
  calculan las estadísticas y la racha.
- Si usas el reto de foto: la **foto de referencia** de cada alarma.

Las fotos que haces para parar la alarma se comparan **en memoria** con la de referencia y se
descartan al momento: nunca se escriben en disco. Ninguna foto se guarda en tu galería.

El contenido del **código QR o de barras** que registres para el reto de código se guarda solo en la
app, junto a la alarma.

La copia de seguridad automática de Android está **desactivada** para esta app, así que nada se
copia a la nube ni se transfiere a otro dispositivo.

### Archivos que exportas, voz, widget
- **Exportar alarmas** y **exportar el historial (CSV)** solo ocurre cuando lo pides. El archivo se
  guarda donde tú elijas con el selector de Android; desde ese momento lo controlas tú. Si lo guardas
  en una carpeta sincronizada con una nube, ese proveedor tendrá una copia según sus propias
  condiciones. **Importar** solo lee el archivo que eliges.
- El **reto de audio** usa el motor de texto a voz instalado en tu móvil para leer dígitos al azar.
  No se pronuncia ni se envía ningún dato personal.
- El **widget** y el **mosaico de ajustes rápidos** solo muestran la hora de la próxima alarma.

### Permisos y para qué se usan
| Permiso | Uso |
|---|---|
| Notificaciones | Mostrar la alarma, la comprobación de despierto y el aviso de batería baja |
| Alarmas exactas (`USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM` en Android 12) | Que la alarma suene en el minuto exacto |
| Pantalla completa (`USE_FULL_SCREEN_INTENT`) | Mostrar la alarma sobre la pantalla de bloqueo |
| Servicio en primer plano, bloqueo de activación, vibración | Mantener la alarma sonando y vibrando |
| Inicio del sistema (`RECEIVE_BOOT_COMPLETED`) | Volver a programar las alarmas tras reiniciar |
| Cámara (opcional) | Solo los retos de foto y de código QR / de barras; las imágenes se analizan en memoria |

La exención de optimización de batería (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) solo sirve para
mostrar el diálogo del sistema que permite a la alarma funcionar en segundo plano.

### Cómo borrar tus datos
- **Ajustes → Borrar todos mis datos**: cancela las alarmas y elimina alarmas, perfiles,
  estadísticas, ajustes y fotos.
- En cada alarma: **Eliminar la foto de referencia**.
- En Estadísticas: **Borrar todas las estadísticas**.
- Desinstalar la app elimina todos sus datos.

### Tus derechos (RGPD, LOPDGDD, CCPA/CPRA, COPPA)
Como no recogemos ni tratamos datos personales fuera de tu dispositivo, nadie actúa como responsable
del tratamiento de tus datos y no hay datos en ningún servidor que consultar, rectificar, exportar o
suprimir (RGPD y Ley Orgánica 3/2018, LOPDGDD). Igualmente, siempre puedes reclamar ante la Agencia
Española de Protección de Datos (aepd.es) o la autoridad de tu país. No vendemos ni compartimos datos
(CCPA/CPRA y demás leyes estatales de EE. UU.). No recogemos datos de menores (COPPA).

### Contacto
Proyecto de software libre sin actividad comercial. Dudas o problemas: abre una incidencia en el
repositorio (sin incluir datos personales). Vulnerabilidades: ver `SECURITY.md`.

### Cambios
Si esta política cambia, se actualizará la fecha de arriba y el cambio quedará en el historial del
repositorio.

---

## English

**Summary: “Buenos días” collects no data. Nothing leaves your phone.**

### What we collect
Nothing. The app has no internet permission (`INTERNET` is explicitly removed from the manifest and
CI fails if it ever appears). There are no accounts, ads, analytics, external crash reporting,
Firebase, tracking SDKs or device identifiers. We do not send, sell or share anything with anyone,
because we never receive anything.

### What is stored on your phone
Only what the app needs to work, in its private storage (other apps cannot read it):

- Your alarms and profiles (time, days, label, challenge, sound…).
- Your settings (for example, whether flashing is on).
- Your wake-up history: scheduled time, time it rang, time to solve the challenge, wrong attempts,
  maximum escalation level and whether you passed the awake check. Statistics and the streak are
  computed from it.
- If you use the photo challenge: the **reference photo** of each alarm.

Photos taken to stop the alarm are compared **in memory** with the reference and discarded
immediately: they are never written to disk. No photo is ever saved to your gallery.

The content of the **QR code or barcode** you register for the code challenge is stored only in the
app, next to the alarm.

Android auto backup is **disabled** for this app, so nothing is copied to the cloud or transferred
to another device.

### Files you export, speech, widget
- **Export alarms** and **export history (CSV)** only happen when you ask. The file is saved where
  you choose with the Android picker; from then on you control it. If you save it to a folder synced
  with a cloud, that provider will have a copy under its own terms. **Import** only reads the file you
  pick.
- The **audio challenge** uses the text-to-speech engine installed on your phone to read random
  digits. No personal data is spoken or sent.
- The **widget** and the **Quick Settings tile** only show the time of the next alarm.

### Permissions and what they are for
| Permission | Use |
|---|---|
| Notifications | Show the alarm, the awake check and the low battery reminder |
| Exact alarms (`USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM` on Android 12) | Ring at the exact minute |
| Full screen (`USE_FULL_SCREEN_INTENT`) | Show the alarm over the lock screen |
| Foreground service, wake lock, vibration | Keep the alarm ringing and vibrating |
| Boot completed | Re-schedule alarms after a restart |
| Camera (optional) | Only the photo and QR / barcode challenges; images are analysed in memory |

The battery optimisation exemption (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) is only used to show the
system dialog that lets the alarm run in the background.

### How to delete your data
- **Settings → Delete all my data**: cancels alarms and deletes alarms, profiles, statistics,
  settings and photos.
- In each alarm: **Delete reference photo**.
- In Statistics: **Delete all statistics**.
- Uninstalling the app deletes all its data.

### Your rights (GDPR, Spanish LOPDGDD, CCPA/CPRA, COPPA)
Because no personal data is collected or processed outside your device, nobody acts as a controller
of your data and there is no data on any server to access, correct, export or erase (GDPR and Spanish
Organic Law 3/2018). You can still always complain to your data protection authority (in Spain, the
AEPD, aepd.es). We do not sell or share data (CCPA/CPRA and other US state privacy laws). We do not
collect data from children (COPPA).

### Contact
Free software project with no commercial activity. Questions or problems: open an issue in the
repository (without personal data). Vulnerabilities: see `SECURITY.md`.

### Changes
If this policy changes, the date above is updated and the change stays in the repository history.
