# Warp Cubes

**A Minecraft mod for NeoForge 1.21.1**

<sub>Inspired by Once Human.</sub>

Summon your friends from across the world. Use a Warp Cube, and players nearby or far away can join you with one click.

## Features

- **Three tiers of Warp Cubes** (stack size: 16), available in their own **Warp Cubes** creative tab.
- **One-click chat invitations**: Right-click a cube to send `<player> is summoning you to [x y z] [Teleport]` with a random invitation ID only to eligible players in range (spectators are excluded).
- **No wasted cubes**: If no other eligible players are in range, no invitation is sent, no cooldown is applied, and the cube is not consumed.
- **Delayed consumption**: The cube is consumed only upon the **first successful teleport** (in Creative mode it is never consumed). The summoner must still have a matching cube in their inventory or offhand when the first player accepts.
- **Server-side validation**: Every `/warpcube_tp <id>` click checks invitation validity, expiration, player limit, duplicate use, self-teleport, summoner online status, and range against the summoner's current position.
- **Safe landing checks**: Searches near the summoner for a spot with a sturdy ground block, two passable blocks above, no lava, water, fire, magma, or powder snow, and inside the world border. If no safe spot is found, the teleport is cancelled and the cube is not consumed.
- **Instant teleportation with vanilla effects**: Teleports players immediately to the summoner's current safe position with portal particles and enderman teleport sounds at both origin and destination.
- **Cooldown & replacement**: Creating a new invitation replaces your previous active invitation. Using a cube applies a 5-second cooldown across all tiers.
- **Localization**: Includes translations for 40+ languages (including English, Polish, German, French, Spanish, Portuguese, Italian, Russian, Ukrainian, Chinese, Japanese, Korean, Arabic, and more).

## Tiers

| Item | Item ID | Range | Max Players | Cross-Dimension |
| :--- | :--- | :--- | :--- | :--- |
| **Warp Cube (Tier I)** | `warpcubes:warp_cube_t1` | 1000 blocks (horizontal) | 3 | No |
| **Warp Cube (Tier II)** | `warpcubes:warp_cube_t2` | Entire dimension | 10 | No |
| **Warp Cube (Tier III)** | `warpcubes:warp_cube_t3` | All dimensions | 10 | Yes |

## Crafting Recipes

All recipes are shaped 3×3 crafting recipes.

### Warp Cube (Tier I)

| | | |
| :---: | :---: | :---: |
| Iron Ingot | Redstone | Iron Ingot |
| Redstone | Amethyst Shard | Redstone |
| Iron Ingot | Redstone | Iron Ingot |

### Warp Cube (Tier II)

| | | |
| :---: | :---: | :---: |
| Gold Ingot | Redstone | Gold Ingot |
| Quartz | Ender Pearl | Quartz |
| Gold Ingot | Redstone | Gold Ingot |

### Warp Cube (Tier III)

| | | |
| :---: | :---: | :---: |
| Diamond | Quartz | Diamond |
| Quartz | Ender Pearl | Quartz |
| Diamond | Quartz | Diamond |

## Installation

**Requirements:** Minecraft **1.21.1**, NeoForge **21.1.269**, Java **21**.

The mod must be installed on **both the client and the dedicated server**.

### From source

```bash
./gradlew clean build
```

The built JAR will be located at `build/libs/warpcubes-1.1.0.jar`.

### Client & Server

1. Place `warpcubes-1.1.0.jar` into the `mods/` directory of your Minecraft **client**.
2. Place `warpcubes-1.1.0.jar` into the `mods/` directory of your NeoForge **dedicated server**.
3. Restart both client and server.

## Configuration

Settings are generated at `config/warpcubes-common.toml`:

| Key | Default | Range | Description |
| :--- | :--- | :--- | :--- |
| `t1Radius` | `1000` | `1` – `30000000` | Horizontal radius (in blocks) for Warp Cube (Tier I). |
| `t1MaxPlayers` | `3` | `1` – `1000` | Maximum players per Tier I invitation. |
| `t2MaxPlayers` | `10` | `1` – `1000` | Maximum players per Tier II invitation. |
| `t3MaxPlayers` | `10` | `1` – `1000` | Maximum players per Tier III invitation. |
| `inviteExpirationSeconds` | `60` | `5` – `3600` | Invitation lifetime in seconds. |

## License

All Rights Reserved. See [LICENSE](LICENSE) for details.
