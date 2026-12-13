# Roblox2Prisma

Convert Roblox avatars and 3D models into rigged, animation-ready assets for Prisma3D.

Roblox2Prisma currently includes a FastAPI foundation and a responsive browser UI mockup. The mockup is a real frontend shell, but its 3D viewer, conversion engine, rig analysis and export pipeline are not implemented yet.

## Current milestone

- [x] FastAPI service and Roblox username resolution.
- [x] Public avatar metadata endpoint.
- [x] Responsive Spanish-first UI mockup.
- [x] Navigation for Home, Library, Rig Testing Lab and Settings.
- [x] Live username lookup connected to the existing API.
- [x] Explicit demo-only state for the placeholder viewer and rig tests.
- [ ] Avatar mesh retrieval and permission-aware asset pipeline.
- [ ] Real 3D viewer and model conversion.
- [ ] Automated rig analysis and safe repair.
- [ ] Prisma3D import/export compatibility tests.
- [ ] Android application packaging and update flow.

## Run locally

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

## UI mockup status

The current viewer uses a CSS character placeholder. The Rig Testing Lab runs an illustrative UI simulation only. Neither feature validates or converts an actual 3D model yet.

## Responsible use

Only process avatars and models you have permission to use. Respect Roblox's terms, asset permissions, creator rights and Prisma3D's supported import formats. Do not use this project to bypass private asset access or experience permissions.
