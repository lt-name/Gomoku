<div align="center">
  <img src="docs/images/hero.jpg" alt="Gomoku plugin preview" width="100%">
  <h1>Gomoku</h1>
  <p>A Gomoku mini-game plugin for Nukkit-MOT: native custom-entity chessboard, three AI difficulty levels, Chinese/English localization, and ready-to-use admin forms.</p>
</div>

[中文](docs/README_zh.md) | **English**

## About

Gomoku is a Gomoku (Five in a Row) mini-game plugin running on the [Nukkit-MOT](https://github.com/MemoriesOfTime/Nukkit-MOT) server. The board, black and white stones, stone baskets, and placement indicator are all built with Bedrock custom-entity models rather than simple particles or block assemblies. Players play directly on the board in the world, supporting both PvP and three levels of PvE.

## Features

- **PvP**: Two players take turns placing stones on the same board; Black moves first.
- **PvE**: The player plays Black and can choose from Easy, Medium, and Hard AI.
- **Immersive controls**: Right-click a stone in a basket to pick it up; the stone follows your view across board intersections, and right-clicking again places it.
- **Native entity models**: Custom entities implement the board, black/white stones, stone baskets, and placement indicator, with name tags showing the current player and game result.
- **Rich match feedback**: Placement highlight, winning-stone markers, board status hints, victory/defeat titles, and automatic reset.
- **Admin form**: Sneak and right-click the board to open the settings UI for resetting the board, switching game modes, and adjusting AI difficulty.
- **Chinese/English localization**: Automatically switches between Chinese and English based on the player's client language; other languages fall back to Chinese.

## Quick Start

### Requirements

- **Server**: [Nukkit-MOT](https://github.com/MemoriesOfTime/Nukkit-MOT) (`api: Nukkit-MOT`, must support custom entities)
- **Dependency**: `MemoriesOfTime-GameCore` (required for form UIs)

### Installation

1. Place the compiled `Gomoku-<version>.jar` into the server's `plugins/` directory.
2. Restart the server.

### Placing the First Board

Join the game as an OP and run the following command where you want the board to be:

```text
/gomokuadmin PlaceChessboard
```

The board and the black/white stone baskets will be spawned at your current position. Right-click a stone in a basket to start playing.

## Gameplay

### Placing Stones

1. **Pick up a stone**: Right-click the visible stone in the basket of the side whose turn it is (Black moves first).
   - Each player can control only one stone at a time and cannot manipulate stones of the opponent's color.
   - If a stone of that color is already controlled by another player, you are prompted to wait for the next game.
2. **Choose an intersection**: Move your view; the stone aligns with the board plane and snaps to the nearest empty intersection, while a placement marker is shown on the board.
3. **Confirm placement**: Right-click the stone again to place it; nothing happens if the target intersection is already occupied.

### Rules

- The board is **15 × 15**; the first side to connect **five or more stones** in any direction wins.
- On a win, the stones in the winning line are shrunk as markers, and the result is shown on both the board name tag and the player's title bar.
- The board resets automatically about 8 seconds after a game ends; a player who disconnects or moves more than 20 blocks away from the board loses and the board resets.
- In PvE mode the player plays Black, no stones are spawned in the white basket, and the AI moves automatically after a short random delay.
- Text shown on the board uses the client language of the Black player (the human player in PvE mode).

### Board Settings

Sneak and right-click the board, or have an admin run `/gomokuadmin ConfigChessboard` within 2 blocks, to open the settings form:

- **Reset board**: Clear the current game and stones.
- **PvP**: Switch to two-player mode and reset the board.
- **PvE**: Choose an AI difficulty, save, and enter PvE mode.

## AI Difficulty

| ID | Name | Characteristics |
| --- | --- | --- |
| `easy` | Easy | Scores shapes around nearby empty points with weighted offense/defense and a bit of randomness; suited to beginners. |
| `medium` | Medium | Uses a shape evaluation table to score offense/defense for candidate points, prioritizing making fives, blocking fives, and open fours. |
| `hard` | Hard | Builds on shape evaluation with rush-four / forced-reply search and Alpha-Beta search (transposition table, move ordering, node budget); strongest play. |

AI type IDs are stored in board data; Chinese names saved by older versions are migrated automatically to stable IDs. Adding a new AI only requires registering it in `Main#registerAI` and adding `gomoku.ai.<id>` to the language files.

## Commands and Permissions

Main command: `/gomokuadmin`; permission node: `gomoku.admin`. Every subcommand also requires the executor to have OP.

| Command | Description | Restrictions |
| --- | --- | --- |
| `/gomokuadmin PlaceChessboard` | Spawn a board with black/white stone baskets at the current position | OP, in-game |
| `/gomokuadmin ConfigChessboard` | Open the settings form for the nearest board within 2 blocks | OP, in-game |
| `/gomokuadmin ClearChessboard` | Remove all board entities within 5 blocks | OP, in-game |
