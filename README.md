# Roblox2Prisma

Convert Roblox avatars and 3D models into rigged, animation-ready assets for Prisma3D.

Roblox2Prisma is being developed as a browser-based tool with a Python backend. The first milestone establishes a reliable Roblox identity/avatar data layer; rig reconstruction and Prisma3D export will be added as separately testable pipeline stages.

## Planned capabilities

- Resolve Roblox usernames and user IDs.
- Retrieve avatar metadata and inspect the avatar's 3D representation where Roblox makes it available.
- Import supported Roblox model files (planned: `.rbxm` and `.rbxmx`).
- Reconstruct R6, R15 and supported custom rigs.
- Preserve or generate bone hierarchies, skin weights, accessories, materials and textures.
- Build facial animation controls for eyes, blinking, mouth shapes and expressions.
- Export and validate formats supported by the target Prisma3D version.

## Important compatibility note

A Roblox username lookup does **not** provide the original rig from every experience. A public avatar preview is not equivalent to the source character model, and it may not expose Motor6D joints, custom bones, skin weights, facial controls or animation data. The converter must report what data was actually retrieved and must not silently invent a rig.

Prisma3D format support also needs validation against real imports. FBX and glTF/GLB are candidate export targets, not a promise that every feature is preserved by every Prisma3D version.

## Development status

**Milestone 1: Roblox API foundation**

- [x] Repository structure and API foundation
- [x] Username-to-user-ID resolution
- [x] Avatar metadata retrieval
- [ ] 3D avatar payload inspection and asset extraction
- [ ] R6/R15 rig reconstruction
- [ ] Facial rig and expression conversion
- [ ] Prisma3D export compatibility tests
- [ ] Browser-based model preview and workflow

## Run locally

Requires Python 3.11 or newer.

```bash
python -m venv .venv
# Windows: .venv\\Scripts\\activate
# macOS/Linux:
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --reload
```

Open [http://127.0.0.1:8000/docs](http://127.0.0.1:8000/docs) for the API documentation.

## API

- `GET /api/health` — service status.
- `GET /api/roblox/users/resolve?username=...` — resolve a username to a Roblox user.
- `GET /api/roblox/users/{user_id}/avatar` — retrieve avatar metadata.

## Project structure

```text
app/
  main.py
  roblox/
    client.py
    schemas.py
tests/
  test_username.py
.github/
  workflows/
    ci.yml
```

## Responsible use

Only process avatars and models you have permission to use. Respect Roblox's terms, asset permissions, creator rights and Prisma3D's supported import formats. Do not use this project to bypass private asset access or experience permissions.

## License

MIT. See [LICENSE](LICENSE).
