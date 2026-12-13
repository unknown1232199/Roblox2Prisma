from pathlib import Path

from fastapi import FastAPI, HTTPException, Query
from fastapi.staticfiles import StaticFiles

from app.roblox.client import RobloxAPIError, RobloxClient
from app.roblox.schemas import AvatarMetadata, RobloxUser

app = FastAPI(
    title="Roblox2Prisma API",
    description="Roblox avatar discovery and conversion pipeline.",
    version="0.2.0",
)
roblox = RobloxClient()


@app.get("/api/health")
async def health() -> dict[str, str]:
    return {"status": "ok", "service": "Roblox2Prisma", "version": "0.2.0"}


@app.get("/api/roblox/users/resolve", response_model=RobloxUser)
async def resolve_user(username: str = Query(min_length=1, max_length=20)) -> RobloxUser:
    try:
        return await roblox.resolve_username(username)
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    except RobloxAPIError as exc:
        status_code = 404 if str(exc).startswith("No Roblox user was found") else 502
        raise HTTPException(status_code=status_code, detail=str(exc)) from exc


@app.get("/api/roblox/users/{user_id}/avatar", response_model=AvatarMetadata)
async def get_avatar(user_id: int) -> AvatarMetadata:
    try:
        return await roblox.get_avatar_metadata(user_id)
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    except RobloxAPIError as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc


# Keep the static app mounted last so it cannot shadow API routes.
WEB_DIR = Path(__file__).resolve().parent.parent / "web"
app.mount("/", StaticFiles(directory=WEB_DIR, html=True), name="web")
