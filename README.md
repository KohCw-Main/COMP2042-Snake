## 1. GitHub

[COMP2042-Snake repository](https://github.com/KohCw-Main/COMP2042-Snake)

## 2. Compilation Instructions

### Requirements

- Install JDK 23 or newer. This project uses JavaFX 25.0.1, which requires at least JDK 23. [JavaFX requirements](https://openjfx.io/highlights/25/)
- Use a desktop session to run the game and the JavaFX tests.
- Connect to the internet for the first build. The Maven wrapper downloads Maven and the dependencies declared in `pom.xml`, including JavaFX and JUnit.

### Build and run on Windows

1. Open PowerShell in the project folder containing `pom.xml` and `mvnw.cmd`.
2. Check that Maven is using the correct JDK.

   ```powershell
   .\mvnw.cmd -version
   ```

3. Compile the game and copy its resources to `target/classes`.

   ```powershell
   .\mvnw.cmd compile
   ```

4. Launch the game using the JavaFX Maven plugin.

   ```powershell
   .\mvnw.cmd javafx:run
   ```

5. To run the JUnit suite or build the JAR, use the commands below. The `package` command runs the tests before creating `target/snake-javafx.jar`.

   ```powershell
   .\mvnw.cmd test
   .\mvnw.cmd package
   ```

On macOS or Linux, use `sh ./mvnw` in place of `.\mvnw.cmd`.

## 3. Implemented and Working Properly

### Gameplay extensions

- **Classic difficulty levels.** Game mode that preserves the original properties of the snake game. Easy lets the snake wrap around the border. In Normal and Hard, reaching 150 points spawns a silver coin. Collecting it adds walls, and Hard also introduces falling meteors. All three difficulties are won by filling every playable cell.
  
- **Unlimited mode.** Unlimited game mode cycles through the four seasons, Spring, Summer, Autumn and Winter. Each season have its own gimmick, goal and bonus buff. Completing the goal moves you to the next season and cycles infinitely. In unlimited, snake size is fixed and will not grow upon collecting coins.

  | Season | Objective |
  | --- | --- |
  | Spring | Collect 15 coins. The first coin starts a five-second countdown, and each subsequent coin refreshes it. |
  | Summer | Complete 200 successful moves while navigating a maze. A preview marks where the walls will appear. |
  | Autumn | Survive 30 seconds of falling meteors and leaves. Meteors leave craters that block movement for two seconds. |
  | Winter | Spawns rival snake NPC that fights for the same coin. Get four coins ahead of the rival snake to advance. Falling two coins behind ends the run. Player coins award double points. |

- **Power-ups.** Added power-ups to aid with gameplay. Power-ups can be toggled on or off from main menu.

Shield - Protects you from one hit. Maximum one stack at a time.

Wrap - Enables edge wrapping for 10 seconds. Collecting it again refreshes the timer.

Slow - Halves movement speed for 15 seconds.  Collecting it again refreshes the timer.

Break - Gain the ability to break wall blocks for 5 seconds. Collecting it again refreshes the timer.

Score Booster - Comes in variants of 1.1x/1.5x/2.0x and lasts for 30 seconds. Collect the same or a stronger booster to refresh the timer.

- **Pause and result screens.** Esc opens a pause menu in both modes. Players can resume or quit to the mode menu. The result screen offers a new game or a return to the menu. It displays the final score after a loss and the elapsed play time after a Classic win.
  
- **Guides and leaderboard.** A `?` button opens a scrollable guide from each mode menu. The Unlimited leaderboard saves the ten highest scores locally and reloads them when opened.
  
- **Graphics and sound.** Game supports flexible window size. The board now scales with the window, and F11 toggles full screen. Seasonal backgrounds and wood frames distinguish the board and menus. Added full bgm to main menu, classic mode and unlimited mode. Each difficulty in classic have their respective bgm, and unlimited mode bgm differs for each season. Music loops, continues during pause, and crossfades over 600 ms when the phase switches to a different track.

### Maintenance improvements and bugs fixed

### Bug Fixes

- **Direction bug** Prevent reversing from Up to Down. The Down Arrow check now rejects input while the snake is moving Up.
- **Rainbow coin not spawning** Rainbow coin branch was unreachable and rainbow coins will never spawn due to duplicate roll as gold coin.
- **Prevent duplicate and off-board obstacles** Obstacles could spawn on same cell of out of bounds.
- **Scoring error** Scores needed to win do not reset if a new game was started using Tab.
- **Visual bug for snake body when turning** Updated the tail renderer to recognize adjacent body segments across opposite board edges.

### Maintenance Improvements

- **Safer wall placement.** Tracing Classic wall generation through to coin spawning showed that random walls could cut off a coin or leave a cell with only one exit. `Obstacle` now rejects those layouts. `BoardConnectivity` shares the grid traversal with `SummerLayouts` and uses a boolean grid for wall lookups.
- **Leaderboard recovery.** `MainMenuController` displays a fallback date when a saved timestamp cannot be formatted, keeping that score and the other entries visible.
- **Regression coverage.** JUnit tests check movement and collisions, Classic win conditions, seasonal progression, power-up timing, menu navigation, and score persistence. A fresh test build passed all 220 tests with zero failures or skips.

## 4. Implemented but Not Working Properly

No unresolved gameplay defects were identified during final verification. All 220 JUnit tests passed.
The game compiled and launched successfully using the JavaFX Maven plugin.

## 5. Features Not Implemented

- **Smooth animation between grid cells.** Snake movement is based on cells, which means that the faster the snake movement speed, the smoother the gameplay and vice versa. I tried animating the snake between cells, especially at Summer’s slower speed to improve FPS when slowed. During playtesting, the controls felt less responsive and the snake briefly rendered incorrectly after turns and collisions. Since implementing the idea might be too complicated and out of my knowledge, I kept grid-based movement so the displayed position updates on the same step as movement and collision checks.
