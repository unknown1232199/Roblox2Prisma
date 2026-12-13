from __future__ import annotations

import re
from typing import Any

import httpx

from app.roblox.schemas import AvatarMetadata, RobloxUser


class RobloxAPIError(RuntimeError):
    """Raised when Roblox returns an unusable response."""


class RobloxClient:
    USERS_URL = "https://users.roblox.com/v1"
    AVATAR_URL = "https://avatar.roblox.com/v1"

    def __init__(self, timeout: float = 15.0) -> None:
        self._timeout = timeout

    @staticmethod
    def validate_username(username: str) -> str:
        value = username.strip()
        if not value:
            raise ValueError("Username cannot be empty.")
        if len(value) > 20 or not re.fullmatch(r"[A-Za-z0-9_]+", value):
            raise ValueError("Username contains unsupported characters.")
        return value

    async def _get_json(self, url: str, *, params: dict[str, Any] | None = None) -> Any:
        headers = {"User-Agent": "Roblox2Prisma/0.1 (avatar conversion research)"}
        try:
            async with httpx.AsyncClient(timeout=self._timeout, headers=headers) as client:
                response = await client.get(url, params=params)
                response.raise_for_status()
                return response.json()
        except httpx.HTTPStatusError as exc:
            if exc.response.status_code == 404:
                raise RobloxAPIError("Roblox resource was not found.") from exc
            if exc.response.status_code == 429:
                raise RobloxAPIError("Roblox rate limit reached. Please retry later.") from exc
            raise RobloxAPIError(
                f"Roblox API returned HTTP {exc.response.status_code}."
            ) from exc
        except (httpx.HTTPError, ValueError) as exc:
            raise RobloxAPIError("Could not retrieve valid data from Roblox.") from exc

    async def resolve_username(self, username: str) -> RobloxUser:
        clean_name = self.validate_username(username)
        payload = await self._get_json(
            f"{self.USERS_URL}/usernames/users",
            params={"usernames": [clean_name], "excludeBannedUsers": "true"},
        )
        matches = payload.get("data", [])
        if not matches:
            raise RobloxAPIError(f"No Roblox user was found for '{clean_name}'.")
        return RobloxUser.model_validate(matches[0])

    async def get_avatar_metadata(self, user_id: int) -> AvatarMetadata:
        if user_id <= 0:
            raise ValueError("user_id must be a positive integer.")
        payload = await self._get_json(f"{self.AVATAR_URL}/users/{user_id}/avatar")
        return AvatarMetadata.model_validate(payload)
