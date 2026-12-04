# Contribuir a Buenos días / Contributing

¡Gracias por querer mejorar Buenos días! / Thanks for helping improve Buenos días!
*(English summary below.)*

## Cómo contribuir

1. **Fallos e ideas:** abre un *issue* explicando qué pasa, en qué móvil y versión de Android, y
   cómo reproducirlo.
2. **Cambios:** haz un *fork*, crea una rama, haz tu cambio y abre un *pull request* contra `main`.
   GitHub Actions compila el APK y ejecuta los tests de tu pull request automáticamente.
3. **Seguridad:** no publiques fallos de seguridad en un *issue*; sigue [SECURITY.md](SECURITY.md).

## Compilar

- **Sin Android Studio:** basta con abrir el pull request (o lanzar *Actions → Build APK → Run
  workflow* en tu fork) y descargar el artefacto.
- **En local:** JDK 17 o superior y el Android SDK (plataforma 37). Luego:

  ```bash
  ./gradlew testDebugUnitTest assembleDebug
  ```

  El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Reglas del proyecto

Todo cambio debe respetar lo que hace única a esta app:

- **Privacidad:** nada de permiso `INTERNET`, analíticas, anuncios, rastreo, Firebase ni
  identificadores del dispositivo. El CI falla si el APK pide acceso a la red.
- **Licencias:** solo dependencias Apache-2.0, MIT o BSD (el build falla con otras). Nada de
  sonidos, imágenes, fuentes o iconos de terceros.
- **Idiomas:** ningún texto visible en el código; cada cadena va en `values/strings.xml` (inglés)
  y en `values-es/strings.xml` (español); si puedes, también en `values-ca`, `values-gl` y `values-eu`
  (si no, el CI no falla: Android usa el inglés). Guía: [docs/TRANSLATING.md](docs/TRANSLATING.md).
- **Accesibilidad (WCAG 2.1 AA):** contraste ≥ 4,5:1, `contentDescription` en iconos y botones,
  objetivos táctiles ≥ 48 dp, y el parpadeo nunca por encima de 2 destellos por segundo.
- **Nunca atrapar al usuario:** la alarma siempre debe poder pararse (por eso el reto de foto pasa a
  matemáticas si la cámara falla).
- **Código:** Kotlin con el estilo oficial; código, comentarios y mensajes de commit en inglés.
- **Tests:** la lógica pura (sin Android) va con tests JUnit en `app/src/test`. Si arreglas un
  fallo, añade el test que lo reproduce.

---

## English summary

- Report bugs and ideas in an issue; send changes as a pull request against `main`. CI builds the
  APK and runs the unit tests for every pull request.
- Report security problems privately as described in [SECURITY.md](SECURITY.md).
- Build locally with `./gradlew testDebugUnitTest assembleDebug` (JDK 17+, Android SDK platform 37).
- Project rules: no network permission or tracking, permissive licences only (Apache-2.0/MIT/BSD),
  every user-facing string in both `values/` (English) and `values-es/` (Spanish) (Catalan, Galician
  and Basque welcome, see docs/TRANSLATING.md), WCAG 2.1 AA,
  flashing never above 2 flashes per second, the alarm must always be stoppable, code and commits
  in English, and JUnit tests for pure logic.

By contributing you agree that your contribution is licensed under the [MIT License](LICENSE).
