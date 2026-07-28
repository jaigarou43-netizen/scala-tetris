# Tetris Low-Level Design (LLD)

## 1. Overview
This document outlines the Low-Level Design of the Tetris clone implemented in Scala 3 using the Lanterna library for terminal-based UI. The application follows an immutable state pattern for the game logic, coupled with a multi-threaded architecture to handle asynchronous user input and automatic game ticks.

## 2. Architecture & Concurrency Model

The application uses two primary threads running concurrently:
1. **Game Loop Thread (Main Thread)**: Responsible for ticking the game forward (e.g., automatically moving the piece down every 500ms) and redrawing the screen.
2. **Input Thread (Daemon Thread)**: Blocks on reading user keystrokes from the terminal. When a valid key is pressed, it translates the input into a game action.

### Thread Safety
Because the `GameState` is shared between these two threads, synchronization is strictly required to prevent race conditions (e.g., pieces continuing to fall after locking):
- **`@volatile var state`**: The game state reference in `Main.scala` is marked as volatile to ensure changes made in one thread are immediately visible to the other.
- **`lock.synchronized`**: A dedicated lock object is used whenever the `state` is read and replaced. This ensures atomic updates to the game state, meaning one thread cannot overwrite the state changes calculated by the other thread.

## 3. Core Components

### 3.1. `Tetromino.scala` (Data Models)

This file defines the basic building blocks of the game's geometry.

* **`Point(x: Int, y: Int)`**: A simple case class representing a 2D coordinate. Includes a `+` operator for vector addition (used for translating blocks).
* **`enum Shape`**: Enumerates the 7 classic Tetris shapes: `I`, `J`, `L`, `O`, `S`, `T`, `Z`.
* **`class Tetromino(shape: Shape, blocks: List[Point], color: TextColor)`**:
    * Represents a falling piece.
    * `blocks`: A list of relative `Point` offsets from the piece's central pivot point at `(0,0)`.
    * `rotateRight` / `rotateLeft`: Returns a *new* `Tetromino` instance with rotated block coordinates using standard 2D rotation math (e.g., `(x, y) -> (-y, x)`). The `O` shape is explicitly exempt from rotation.
* **`object Tetromino`**: A companion object acting as a factory. `Tetromino.random()` randomly selects a shape and generates its initial block configuration and corresponding color.

### 3.2. `GameState.scala` (Game Logic)

This file contains the core rules of Tetris. It is designed as an **immutable case class**. Every action returns a completely new instance of `GameState` rather than mutating the existing one.

* **Fields**:
    * `board: Vector[Vector[Option[TextColor]]]` : A 2D grid (20 rows x 10 columns). `None` represents an empty cell, while `Some(color)` represents a locked block.
    * `currentPiece: Tetromino`: The piece currently being controlled by the player.
    * `piecePos: Point`: The absolute coordinate of the `currentPiece`'s center on the board.
    * `score: Int`: The player's current score.
    * `gameOver: Boolean`: Flag indicating if the game has ended.

* **Methods**:
    * `isCollision(piece: Tetromino, pos: Point): Boolean`: Calculates the absolute positions of all blocks in the given piece at the proposed position. Returns `true` if any block goes out of bounds (left, right, bottom) or overlaps with an existing locked block on the `board`.
    * `moveLeft()`, `moveRight()`, `moveDown()`: Calculates the new position. If the game is over, it ignores the input. If `isCollision` is false, it returns a copied `GameState` with the new position. If moving down causes a collision, it triggers `lockPiece()`.
    * `rotate()`: Requests a rotated `Tetromino`. Applies it and returns a new state if there is no collision.
    * `hardDrop()`: Continuously increments the piece's Y position until a collision is detected, then immediately locks the piece at the lowest valid position.
    * `lockPiece()`: 
        1. Iterates through the current piece's blocks and writes their colors into a new `board` grid.
        2. Checks if the piece locked out of bounds above the screen (Y < 0), triggering `gameOver = true` if so.
        3. Calls `clearLines()`.
        4. Spawns a new random `currentPiece` at the top of the board.
        5. Checks if the newly spawned piece immediately collides; if so, sets `gameOver = true`.
    * `clearLines(b: Vector[...])`: Filters out completely filled rows, creates an equivalent number of new empty rows, and prepends them to the top of the board, shifting everything down. Returns the new board and lines cleared for scoring.

### 3.3. `Main.scala` (Entry Point & UI)

Connects the pure game logic to the Lanterna terminal UI and drives the game loop.

* **Initialization**: Sets up the `TerminalScreen`, hides the cursor, and initializes the `state` and `running` flags.
* **`drawBlock()` & `draw()`**: 
    * `drawBlock`: Helper to render a 2x1 character block (`"  "`) in the terminal with a background color. Characters are twice as tall as they are wide in most terminals, so this creates a perfect square visual.
    * `draw`: Clears the screen, draws the borders, iterates over the `board` to draw locked blocks, iterates over `currentPiece.blocks` to draw the active falling piece, and displays the score and "GAME OVER" prompt when applicable.
* **Input Thread**: 
    * Uses `screen.readInput()` to block until a key is pressed.
    * Maps arrow keys to state updates (`moveLeft`, `moveRight`, `rotate`, `moveDown`) and the Enter key to `hardDrop`.
    * Safely acquires the `lock` before applying the state transformations.
* **Game Loop**: 
    * Runs continuously while `running` is true.
    * Tracks `lastTick`. If 500ms have elapsed and the game is not over, it acquires the `lock` and advances the game by calling `state = state.moveDown()`.
    * Sleeps for 10ms at the end of each iteration to prevent high CPU utilization.

## 4. Design Decisions & Trade-offs
* **Immutability vs. Performance**: The `GameState` heavily utilizes immutable structures like Scala's `Vector`. While updating an immutable `Vector` requires copying paths in its internal tree structure (creating slight overhead compared to directly mutating a 2D Array), it vastly simplifies reasoning about the state and prevents elusive bugs in a multi-threaded context. Given the small board size (10x20), this performance cost is completely negligible.
* **Pure Functions**: Pushing all game logic into pure functions inside `GameState` makes testing trivial. Game mechanics can be verified without needing a running UI or dealing with timing delays.
