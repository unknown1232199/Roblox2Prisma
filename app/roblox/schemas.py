from pydantic import BaseModel, ConfigDict, Field


class RobloxUser(BaseModel):
    model_config = ConfigDict(extra="ignore")

    id: int
    name: str
    display_name: str = Field(alias="displayName")


class AvatarMetadata(BaseModel):
    model_config = ConfigDict(extra="allow")

    player_avatar_type: str | None = Field(default=None, alias="playerAvatarType")
    scales: dict[str, float] | None = None
    body_colors: dict[str, str] | None = Field(default=None, alias="bodyColors")
    assets: list[dict] = Field(default_factory=list)
    default_shirt_applied: bool | None = Field(default=None, alias="defaultShirtApplied")
    default_pants_applied: bool | None = Field(default=None, alias="defaultPantsApplied")
