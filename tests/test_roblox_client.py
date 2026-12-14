import json
import unittest

import httpx

from app.roblox.client import RobloxAPIError, RobloxClient


class RobloxClientTests(unittest.IsolatedAsyncioTestCase):
    async def test_username_lookup_uses_post_json_body(self):
        def handler(request: httpx.Request) -> httpx.Response:
            self.assertEqual(request.method, "POST")
            self.assertEqual(str(request.url), "https://users.roblox.com/v1/usernames/users")
            self.assertEqual(
                json.loads(request.content),
                {"usernames": ["Builderman"], "excludeBannedUsers": True},
            )
            return httpx.Response(
                200,
                json={
                    "data": [
                        {
                            "id": 156,
                            "name": "Builderman",
                            "displayName": "Builderman",
                        }
                    ]
                },
            )

        client = RobloxClient(transport=httpx.MockTransport(handler))
        user = await client.resolve_username("Builderman")
        self.assertEqual(user.id, 156)
        self.assertEqual(user.name, "Builderman")

    async def test_avatar_uses_v4_endpoint(self):
        def handler(request: httpx.Request) -> httpx.Response:
            self.assertEqual(request.method, "GET")
            self.assertEqual(
                str(request.url),
                "https://avatar.roblox.com/v4/avatar/users/156",
            )
            return httpx.Response(
                200,
                json={
                    "playerAvatarType": "R15",
                    "assets": [{"id": 123, "name": "Classic Shirt"}],
                },
            )

        client = RobloxClient(transport=httpx.MockTransport(handler))
        avatar = await client.get_avatar_metadata(156)
        self.assertEqual(avatar.player_avatar_type, "R15")
        self.assertEqual(len(avatar.assets), 1)

    async def test_rate_limit_is_not_reported_as_generic_gateway_error(self):
        def handler(request: httpx.Request) -> httpx.Response:
            return httpx.Response(429, json={"errors": []})

        client = RobloxClient(transport=httpx.MockTransport(handler))
        with self.assertRaises(RobloxAPIError) as raised:
            await client.resolve_username("Builderman")
        self.assertEqual(raised.exception.status_code, 429)


if __name__ == "__main__":
    unittest.main()
