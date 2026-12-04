# Translating Buenos días

Thank you for helping! The app is available in English (default), Spanish, Catalan, Galician and Basque.
Catalan, Galician and Basque were written from the Spanish text and **need review by native speakers**:
corrections are very welcome.

## Fix or improve an existing language

1. Open `app/src/main/res/values-XX/strings.xml` (`ca`, `gl`, `eu`, `es`).
2. Change only the text between the tags, never the `name="..."` attribute.
3. Open a pull request, or an issue with the [translation template](../.github/ISSUE_TEMPLATE/translation.yml)
   if you do not use Git.

## Add a new language

1. Copy `app/src/main/res/values/strings.xml` (English, the reference) to
   `app/src/main/res/values-XX/strings.xml`, where `XX` is the
   [ISO 639-1 code](https://en.wikipedia.org/wiki/List_of_ISO_639-1_codes) (`fr`, `pt`, `it`, …).
2. Delete the lines marked `translatable="false"` (the app name stays «Buenos días»).
3. Translate every `<string>` and every `<item>` inside `<plurals>`. Use the plural categories your
   language needs (`one`, `few`, `many`, `other`…; see the
   [CLDR plural rules](https://www.unicode.org/cldr/charts/latest/supplemental/language_plural_rules.html)).
4. Add the code to `localeFilters` in `app/build.gradle.kts`.
5. Optional: add `fastlane/metadata/android/<locale>/` with the store texts.

## Rules

- Keep placeholders exactly: `%1$s`, `%2$d`… may move inside the sentence but must all stay.
  `%%` is a literal percent sign.
- Write apostrophes as `’` (typographic) or `\'`. A plain `'` breaks the build.
- Keep it short and friendly; buttons should fit on a small phone. Use the informal "you" if your
  language has one.
- Safety texts (photosensitivity warning, hearing protection, privacy) must keep their meaning exactly.
- Do not machine-translate without reviewing: someone half asleep has to understand it.

## Check before sending

CI builds the app on every pull request and fails if a placeholder is missing or a quote is wrong.
If you have Android Studio, switch the phone language (or the app language in Android 13+ settings)
and look at every screen once.
