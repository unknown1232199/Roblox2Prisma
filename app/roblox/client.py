from __future__ import annotations

import asyncio
import re
from typing import Any

import httpx

from app.roblox.schemas import AvatarMetadata, RobloxUser


class RobloxAPIError(RuntimeError):
    """Raised when Roblox returns an unusable response."""

    def __init__(self, message: str, status_code: int = 502) -> None:
        super().__init__(message)
        self.status_code = status_code


class RobloxClient:
    USERS_URL = "https://users.roblox.com/v1"
    AVATAR_URL = "https://avatar.roblox.com/v4"

    def __init__(
        self,
        timeout: float = 20.0,
        transport: httpx.AsyncBaseTransport | None = None,
    ) -> None:
        self._timeout = timeout
        self._transport = transport

    @staticmethod
    def validate_username(username: str) -> str:
        value = username.strip()
        if not value:
            raise ValueError("Username cannot be empty.")
        if len(value) > 20 or not re.fullmatch(r"[A-Za-z0-9_]+", value):
            raise ValueError("Username contains unsupported characters.")
        return value

    async def _request_json(
        self,
        method: str,
        url: str,
        *,
        params: dict[str, Any] | None = None,
        json: dict[str, Any] | None = None,
    ) -> Any:
        headers = {
            "User-Agent": "Roblox2Prisma/0.2 (+https://github.com/unknown1232199/Roblox2Prisma)",
            "Accept": "application/json",
        }
        last_error: Exception | None = None

        for attempt in range(2):
            try:
                async with httpx.AsyncClient(
                    timeout=self._timeout,
                    headers=headers,
                    follow_redirects=True,
                    transport=self._transport,
                ) as client:
                    response = await client.request(
                        method, url, params=params, json=json
                    )
                    if response.status_code == 404:
                        raise RobloxAPIError("Roblox resource was not found.", 404)
                    if response.status_code == 429:
                        raise RobloxAPIError(
                            "Roblox is rate-limiting requests. Wait a moment and retry.",
                            429,
                        )
                    if response.status_code >= 500:
                        raise RobloxAPIError(
                            f"Roblox is temporarily unavailable (HTTP {response.status_code}).",
                            503,
                        )
                    response.raise_for_status()
                    try:
                        return response.json()
                    except ValueError as exc:
                        raise RobloxAPIError(
                            "Roblox returned an invalid JSON response.", 502
                        ) from exc
            except RobloxAPIError:
                raise
            except httpx.TimeoutException as exc:
                last_error = exc
                if attempt == 0:
                    await asyncio.sleep(0.35)
                    continue
                raise RobloxAPIError(
                    "Roblox did not respond before the request timed out.", 504
                ) from exc
            except httpx.HTTPStatusError as exc:
                raise RobloxAPIError(
                    f"Roblox rejected the request (HTTP {exc.response.status_code}).",
                    502,
                ) from exc
            except httpx.HTTPError as exc:
                last_error = exc
                if attempt == 0:
                    await asyncio.sleep(0.35)
                    continue
                raise RobloxAPIError(
                    "Could not connect to Roblox. Check the backend network and retry.",
                    503,
                ) from exc

        raise RobloxAPIError("Roblox request failed.", 503) from last_error

    async def resolve_username(self, username: str) -> RobloxUser:
        clean_name = self.validate_username(username)
        payload = await self._request_json(
            "POST",
            f"{self.USERS_URL}/usernames/users",
            json={
                "usernames": [clean_name],
                "excludeBannedUsers": True,
            },
        )
        matches = payload.get("data", []) if isinstance(payload, dict) else []
        if not matches:
            raise RobloxAPIError(
                f"No Roblox user was found for '{clean_name}'.", 404
            )
        return RobloxUser.model_validate(matches[0])

    async def get_avatar_metadata(self, user_id: int) -> AvatarMetadata:
        if user_id <= 0:
            raise ValueError("user_id must be a positive integer.")
        payload = await self._request_json(
            "GET",
            f"{self.AVATAR_URL}/avatar/users/{user_id}",
        )
        return AvatarMetadata.model_validate(payload)
