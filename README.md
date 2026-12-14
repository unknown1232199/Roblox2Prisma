# Roblox2Prisma

Convert Roblox avatars and 3D models into rigged, animation-ready assets for Prisma3D.

Roblox2Prisma includes a FastAPI backend foundation, a browser UI prototype and a native Android application built with Kotlin and Jetpack Compose.

## Native Android app

The Android app currently provides:

- Native navigation for Home, Library, Rig Testing Lab and Settings.
- Roblox username lookup through the configured FastAPI service.
- Persistent local library for saved avatar metadata and imported model-file references.
- Android document picker for GLB, glTF and FBX files.
- Native Filament 3D viewport for GLB/glTF with orbit and pinch-zoom gestures.
- Local metadata diagnostics that clearly distinguish known information from unavailable skeleton/mesh data.
- API configuration status and local-library management.

GLB/glTF files are loaded from their persisted Android document URI into the native Filament viewport. FBX files remain registered and can be opened in an external app, but are not parsed by the integrated viewer. This milestone does not yet convert models or export modified geometry. The Rig Lab currently diagnoses the available Roblox avatar metadata only. These limitations are shown in the app rather than presenting placeholder results as real conversions.

## Current milestone

- [x] FastAPI service and Roblox username resolution.
- [x] Public avatar metadata endpoint.
- [x] Responsive Spanish-first browser UI prototype.
- [x] Native Android app shell and navigation.
- [x] Native Roblox lookup screen.
- [x] Persistent offline library for avatar metadata and model references.
- [x] Native file selection for GLB, glTF and FBX.
- [x] Metadata-based rig diagnostics with explicit unsupported-data reporting.
- [x] Android debug APK workflow and CI.
- [ ] Actual avatar mesh retrieval and permission-aware asset pipeline.
- [x] Native GLB/glTF 3D viewport with touch orbit and zoom.
- [ ] FBX parsing and native viewport support.
- [ ] Automated skeleton analysis, rig validation and safe repair.
- [ ] Real conversion pipeline and Prisma3D import/export compatibility tests.
- [ ] Signed release APK and in-app update flow.

## Build the Android app

The Android project uses Kotlin, Jetpack Compose, Java 21 and Android SDK 36.

Set the API URL when building:

```bash
gradle --no-daemon assembleDebug -PROBLOX2PRISMA_API_BASE_URL="https://your-api.example/"
```

The value must be an HTTPS base URL ending in `/`. GitHub Actions reads the repository variable `ROBLOX2PRISMA_API_BASE_URL`. If it is unset, local library features still work, while Roblox lookup explains that the backend has not been configured.

The Android workflow uploads a debug APK as a GitHub Actions artifact. Release signing and update delivery are separate work and are not enabled yet.

## Deploy the backend

A production Dockerfile and Render Blueprint are included. Follow [the backend deployment guide](docs/backend-deployment.md) to publish the FastAPI service, verify `/api/health`, and configure the Android build variable `ROBLOX2PRISMA_API_BASE_URL` in GitHub Actions. The API must be deployed and its HTTPS URL added to the repository variable before Roblox lookup works in a newly built APK.

## Run the backend locally

Requires Python 3.11 or newer.

```bash
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --reload
```

Open [http://127.0.0.1:8000](http://127.0.0.1:8000). API documentation is available at [http://127.0.0.1:8000/docs](http://127.0.0.1:8000/docs).

## API

- `GET /api/health` — service status and version.
- `GET /api/roblox/users/resolve?username=...` — resolve a username to a Roblox user.
- `GET /api/roblox/users/{user_id}/avatar` — retrieve public avatar metadata.

## Important compatibility note

A Roblox username lookup does **not** provide the original rig from every experience. A public avatar preview is not equivalent to the source character model, and it may not expose Motor6D joints, custom bones, skin weights, facial controls or animation data. The converter must report what data was actually retrieved and must not silently invent a rig.

Roblox's documented glTF export supports meshes, textures, rigging/skinning, vertex colors and dynamic-head FACS data in supported workflows, but has documented limitations including animation export and certain layered accessories. Export permissions also apply. See the [Roblox Creator documentation](https://create.roblox.com/docs/art/modeling/gltf-export).

Prisma3D format support must be validated against real imports. FBX and glTF/GLB are candidate targets, not a promise that every feature is preserved by every Prisma3D version.

## Browser prototype

The files under `web/` remain a browser design prototype. They are not embedded in the native Android app.

## Responsible use

Only process avatars and models you have permission to use. Respect Roblox's terms, asset permissions, creator rights and Prisma3D's supported import formats. Do not use this project to bypass private asset access or experience permissions.


## Android updates

See [Android release and in-app update setup](docs/android-updates.md) for signing-key setup, GitHub Releases publishing, and the in-app update prompt.
