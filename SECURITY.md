# Seguridad / Security policy

## Informar de una vulnerabilidad

Por favor, **no abras un *issue* público** para un fallo de seguridad. Usa el aviso privado de
GitHub: pestaña **Security → Report a vulnerability** de este repositorio. Indica qué versión o
commit, cómo reproducirlo y qué impacto tiene.

Buenos días funciona sin conexión y no recoge datos, así que los fallos más relevantes suelen ser:
componentes de Android expuestos a otras apps, acceso a los datos privados de la app (alarmas,
estadísticas, foto de referencia) o formas de que la alarma no suene o no se pueda parar.

## Reporting a vulnerability

Please **do not open a public issue** for security problems. Use GitHub's private reporting:
**Security → Report a vulnerability** in this repository, with the affected version or commit,
steps to reproduce and the impact.

The app is fully offline and collects no data, so the most relevant issues are Android components
exposed to other apps, access to the app's private data (alarms, statistics, reference photo), or
ways to make the alarm fail to ring or impossible to stop.

## Versiones soportadas / Supported versions

Solo se corrige la última versión de `main`. / Only the latest `main` is supported.
