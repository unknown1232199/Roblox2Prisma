# Android releases and in-app updates

Roblox2Prisma checks the GitHub Releases API when opened (at most once every six hours). If a newer stable release contains an APK, the app offers **Actualizar ahora** or **Más tarde**. The APK is downloaded with Android DownloadManager and installed through the Android package installer. Android always asks the user to confirm the installation; the app does not silently install updates.

## One-time signing setup

Android only accepts an in-place update when the new APK has the same application ID and is signed with the same signing certificate as the installed APK. The application ID is currently `com.unknown.roblox2prisma`; do not change it after publishing.

Create one release keystore and keep it private. Never commit the keystore or its passwords. Add these GitHub Actions repository secrets:

- `ANDROID_KEYSTORE_BASE64`: base64-encoded contents of the release keystore.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: signing key alias.
- `ANDROID_KEY_PASSWORD`: key password.

The release workflow runs when a tag matching `v*` is pushed. It builds a signed APK and attaches `Roblox2Prisma-release.apk` to the GitHub Release. Future releases must use the same keystore and a higher `versionCode`.

## Important migration note

The earlier CI debug APKs are signed with a temporary GitHub Actions debug key. That key is not persisted between hosted runners. A signed release cannot update an installation signed with a different key. If the current debug APK is already installed, the first migration to the permanent release key may require one uninstall/reinstall. After the permanent signed release is installed, subsequent updates work in place and preserve app data. Do not uninstall during ordinary updates.

## Versioning

Before each release, increase both `versionCode` and `versionName` in `app/build.gradle.kts`, commit the change, then push a matching tag such as `v0.2.0`. The tag is used for the release label; the installed app version comes from Gradle.

## Open-source implementation references

The updater flow was implemented natively for this app, using Android's DownloadManager, FileProvider and package installer APIs. The design was informed by:

- [lwtor/github-updater-android](https://github.com/lwtor/github-updater-android) (Apache-2.0): GitHub Releases lookup, APK asset selection, resumable downloads and FileProvider installation.
- [alltechdev/APK-MultiUpdate](https://github.com/alltechdev/APK-MultiUpdate): examples of GitHub release discovery and APK installation strategies.

No third-party updater source code is copied into this project.
