# Releasing

## One-time: the signing key

Releases are signed with a key that lives **only** in the repository secrets. It is never committed.
If it is lost, existing installs cannot be updated, so keep an offline backup (for example on a USB
stick in a drawer, plus the password in a password manager).

1. On your computer (needs a JDK):

   ```bash
   keytool -genkeypair -keystore openclock-release.jks -storetype PKCS12 -alias openclock \
     -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=Open Clock contributors"
   ```

2. Encode it: `base64 -w0 openclock-release.jks > keystore.txt` (macOS: `base64 -i openclock-release.jks -o keystore.txt`).
3. GitHub → repository → Settings → Secrets and variables → Actions → New repository secret:

   | Secret | Value |
   |---|---|
   | `RELEASE_KEYSTORE_BASE64` | contents of `keystore.txt` |
   | `RELEASE_KEYSTORE_PASSWORD` | the password you chose |
   | `RELEASE_KEY_ALIAS` | `openclock` |
   | `RELEASE_KEY_PASSWORD` | the same password (PKCS12 uses one password) |

4. Delete `keystore.txt`; keep the `.jks` backup offline.

## Every release

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (and `es-ES`), max. 500 characters.
3. Merge to `main`, then either push a tag (`git tag v1.1.0 && git push origin v1.1.0`) or, on GitHub, Releases → Draft a new release → new tag `v1.1.0` on `main` → Publish.
4. The **Release** workflow checks the tag matches `versionName`, runs the tests, builds the signed
   APK, verifies the signature and that there is no network permission, and publishes the APK and its
   SHA-256 on GitHub Releases with the changelog as notes.

## Screenshots

Actions → Build APK → Run workflow → tick *screenshots*. The real screens are rendered with sample
data (Robolectric + Roborazzi) and committed to that branch under `fastlane/metadata/android/`
(only that manual job has write access). Review them in the commit before merging.

## F-Droid

The repository is ready for F-Droid: free licence, no proprietary dependencies, no network, no
encrypted dependency metadata (`dependenciesInfo` disabled), store texts in `fastlane/`.

1. The repository must be **public**.
2. Fork <https://gitlab.com/fdroid/fdroiddata>, add `metadata/com.despiertaya.app.yml`:

   ```yaml
   Categories:
     - Clock
   License: MIT
   SourceCode: https://github.com/saerfdvdvf/open-clock
   IssueTracker: https://github.com/saerfdvdvf/open-clock/issues

   AutoName: Open Clock

   RepoType: git
   Repo: https://github.com/saerfdvdvf/open-clock.git

   Builds:
     - versionName: 1.1.0
       versionCode: 2
       commit: v1.1.0
       subdir: app
       gradle:
         - yes

   AutoUpdateMode: Version
   UpdateCheckMode: Tags
   CurrentVersion: 1.1.0
   CurrentVersionCode: 2
   ```

3. Open a merge request and answer the reviewers. F-Droid builds and signs the app itself (its
   signature differs from the GitHub one, so users cannot switch between both without reinstalling).
