<div align="center">

<img src="src/main/resources/assets/schempilot/icon.png" alt="SchemPilot Logo" width="96" />

# SchemPilot

**Smart Layer-by-Layer Schematic Builder & Autonomous A* Pathfinder for Minecraft Fabric 1.21.11**

[![Build Status](https://img.shields.io/github/actions/workflow/status/itz0cat/schempilot/build.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white&label=CI%20Build)](https://github.com/itz0cat/schempilot/actions/workflows/build.yml)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-62B47A?style=for-the-badge&logo=minecraft&logoColor=white)](https://fabricmc.net/)
[![Loader](https://img.shields.io/badge/Fabric-0.20.1-DBD0B4?style=for-the-badge)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![License](https://img.shields.io/badge/License-MIT-38BDF8?style=for-the-badge)](LICENSE)

</div>

---

## Preview

<div align="center">
  <img src="assets/preview.gif" alt="SchemPilot Workflow Preview" width="720" />
</div>

---

## Why SchemPilot?

Standard schematic builders often start placing blocks automatically the moment you load a schematic, or break when multiple schematics overlap nearby. **SchemPilot** replaces Baritone with a clean, purpose-built Fabric 1.21.11 mod featuring:

- **Zero Auto-Build on Load**: Loading a `.litematic` file (or opening one in Litematica) **never** starts building automatically. Building only begins when you run `#build` or press `B`.
- **2x2 Chunk Schematic Validation**: Scans the 2x2 chunk region (`32x32` blocks) around the player before building. If multiple schematics are detected, SchemPilot blocks the build and prompts you with clickable `[Load Single]` buttons to select **only one** schematic at a time.
- **Material Chest Prompt & Auto-Restock**: Prompts for your material chest coordinates (`#chest <x> <y> <z>` or `#chest here`) before starting. When your inventory runs out of a block, SchemPilot pathfinds to the chest, pulls the needed materials (plus upcoming blocks for the current layer), and returns to resume building.
- **Strict Layer-by-Layer Building**: Completes every block in `Y = minY` before advancing to `Y + 1`, preventing floating-block deadlocks and missed interiors.
- **Full Autonomous Pathfinding Suite**: Built-in 3D A* pathfinder with `#goto`, `#mine`, `#follow`, `#farm`, `#tunnel`, `#explore`, `#wp` (waypoints), `#pause`, `#resume`, and `#stop`.
- **Litematica Bridge + Native `.litematic` Parser**: Works both alongside Litematica (via safe runtime bridge) and standalone with `.litematic` files in `.minecraft/schematics/`.

---

## Workflow

```mermaid
flowchart TD
    A["Load Schematic (.litematic or Litematica)"] --> B["Idle (Auto-Build OFF)"]
    B -->|"User runs #build or presses B"| C["Scan 2x2 Chunk Area"]
    C -->|"0 schematics"| D["Prompt to load a schematic"]
    C -->|"> 1 schematics"| E["Block & Prompt: Select ONE schematic"]
    C -->|"1 schematic"| F{"Material Chest Set?"}
    F -->|"No"| G["Prompt: #chest x y z or #chest here"]
    F -->|"Yes"| H["Build Current Y Layer (minY -> maxY)"]
    H -->|"Out of Block"| I["Pathfind to Material Chest"]
    I --> J["Open Chest & Pull Layer Materials"]
    J --> K["Return to Build Site & Resume"]
    K --> H
    H -->|"Layer Complete"| L{"Next Y Layer?"}
    L -->|"Yes"| H
    L -->|"No"| M["Build Complete!"]
```

---

## Commands (`#` or `/sp`)

| Command | Description |
| :--- | :--- |
| `#build` | Scans 2x2 chunks, validates single schematic & chest coords, starts layer-by-layer build |
| `#chest <x> <y> <z>` | Sets the material restock chest coordinates |
| `#chest here` | Sets the material chest to the block you are looking at |
| `#schem scan` | Scans the 2x2 chunk area for schematics |
| `#schem list` | Lists `.litematic` files in `.minecraft/schematics/` |
| `#schem load <file>` | Loads a `.litematic` file at your position (does NOT auto-build) |
| `#schem select <n>` | Selects a single schematic when multiple are in range |
| `#goto <x> [y] <z>` | Pathfinds to target coordinates using 3D A* |
| `#mine <block>` | Scans nearby chunks and mines the specified block |
| `#follow <player>` | Follows a player within render distance |
| `#farm` | Auto-harvests and replants mature crops nearby |
| `#tunnel [w] [h]` | Mines a tunnel forward in your facing direction |
| `#explore` | Explores outward in expanding rings |
| `#wp <add\|goto\|list\|del>` | Manages saved waypoints |
| `#pause` / `#resume` / `#stop` | Controls active pilot execution |

### Keybinds
- `B` — Start / Toggle Schematic Build
- `P` — Pause / Resume Active Process
- `K` — Emergency Stop

---

## Installation

1. Install **Fabric Loader** (`>=0.19.0`) and **Fabric API** for **Minecraft 1.21.11**.
2. Download `schempilot-1.0.0-mc1.21.11.jar` from [Releases](https://github.com/itz0cat/schempilot/releases) or [GitHub Actions Artifacts](https://github.com/itz0cat/schempilot/actions).
3. Drop the `.jar` into your `.minecraft/mods/` folder.
4. *(Optional)* Works standalone with `.litematic` files in `.minecraft/schematics/` or alongside Litematica + MaLiLib.

---

## Building from Source

```bash
git clone https://github.com/itz0cat/schempilot.git
cd schempilot
./gradlew build
```

The compiled mod jar is output to `build/libs/schempilot-1.0.0-mc1.21.11.jar`.
