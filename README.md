# The Unwritten

The Unwritten is a Fabric 1.21.1 psychological-horror mod built around one rule: the world may change only while nobody is looking.

This repository contains the first playable vertical slice. It observes each player, learns a rough building palette and base location, escalates across nights, produces reversible out-of-view world changes, inserts personalized notes into storage, plays mismatched footsteps, spawns the non-attacking Surveyor, and provides an instant camera whose clues accelerate the haunting.

## Implemented progression

- **Normality** — rare doubled footsteps.
- **Recognition** — false doors and notes quoting remembered chat.
- **Intrusion** — extinguished or rotated torches, sealed passages, and Surveyor sightings.
- **Replacement** — more frequent and confident intrusions.
- **The Choice** — progression threshold reserved for the underground archive and endings milestone.

Progress is saved per world in `the_unwritten/observations.json`. Configuration is generated at `config/the-unwritten.json`.

## Safety rules

- All transient block edits are recorded and restored after a configurable duration.
- A changed block is restored only if it still matches the state placed by the mod, so player edits are never overwritten.
- Visibility is checked against every player in the dimension, even though the initial balance target is single-player.
- Inventory intrusions only use empty slots and never remove an item.
- No natural Surveyor spawning or direct attacks occur.

## Commands

- `/unwritten status [player]`
- `/unwritten trigger <footsteps|false_door|tunnel_seal|lights_out|chest_note|surveyor>`
- `/unwritten setstage <normality|recognition|intrusion|replacement|the_choice>`
- `/unwritten reset`

Administrative commands require permission level 2. The local player's status is always available.

## Build and test

Minecraft 1.21.1 requires JDK 21.

```powershell
./gradlew test build
```

The distributable jar is written to `build/libs/`. Use `./gradlew runClient` for a development client.

Placeholder textures and original synthesized placeholder sounds can be regenerated with:

```powershell
./tools/generate_placeholder_assets.ps1 -FfmpegPath C:/path/to/ffmpeg.exe
```

## Next milestones

1. Camera photograph screen and stored image metadata.
2. Player-skin Surveyor variants and unobserved fake-player animation.
3. Palette-aware copied rooms and impossible-space pocket structures.
4. Pet/villager replacement behavior.
5. The underground observation archive, dialogue system, memory dimension, and three endings.
