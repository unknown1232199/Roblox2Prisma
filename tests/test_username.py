import pytest

from app.roblox.client import RobloxClient


@pytest.mark.parametrize(
    ("username", "expected"),
    [
        ("Builderman", "Builderman"),
        ("  Player_123  ", "Player_123"),
    ],
)
def test_validate_username_accepts_valid_names(username: str, expected: str) -> None:
    assert RobloxClient.validate_username(username) == expected


@pytest.mark.parametrize("username", ["", "   ", "name with spaces", "bad/name", "x" * 21])
def test_validate_username_rejects_invalid_names(username: str) -> None:
    with pytest.raises(ValueError):
        RobloxClient.validate_username(username)
