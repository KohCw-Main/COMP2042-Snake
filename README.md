# COMP2042-Snake

## 1. GitHub

[COMP2042-Snake repository](https://github.com/KohCw-Main/COMP2042-Snake)

## 2. Compilation Instructions

### Requirements

- Install JDK 23 or newer. This project uses JavaFX 25.0.1, which requires at least JDK 23. [JavaFX requirements](https://openjfx.io/highlights/25/)
- Use a desktop session to run the game and the JavaFX tests.
- Connect to the internet for the first build. The Maven wrapper downloads Maven and the dependencies declared in `pom.xml`, including JavaFX and JUnit.

### Build and run on Windows

1. Open PowerShell in the project folder containing `pom.xml` and `mvnw.cmd`.
2. Set `JAVA_HOME` to the JDK installation folder and check that Maven is using it.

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

5. Run the JUnit suite.

   ```powershell
   .\mvnw.cmd test
   ```

6. To build the JAR, run the Maven packaging command. The project is configured to run the tests and write the JAR to `target/snake-javafx.jar`. See section 4 for the packaging verification status.

   ```powershell
   .\mvnw.cmd package
   ```

On macOS or Linux, use `sh ./mvnw` in place of `.\mvnw.cmd`.

## 3. Implemented and Working Properly

### Gameplay extensions

- **Classic difficulty levels.** Easy lets the snake wrap around the edges. In Normal and Hard, reaching 150 points spawns a silver coin. Collecting it adds walls, and Hard also introduces falling meteors. Fill every playable cell to win on any difficulty.

- **Unlimited mode.** Spring, Summer, Autumn, and Winter each have a different challenge. Completing Winter starts a new Spring and carries the score forward. The snake normally has four segments and drops to three in Autumn. Collecting coins awards points without growing the snake.

  | Season | Objective |
  | --- | --- |
  | Spring | Collect 15 coins. The first coin starts a five-second countdown, and each subsequent coin refreshes it. |
  | Summer | Complete 200 successful moves while navigating a maze. A preview marks where the walls will appear. |
  | Autumn | Survive 30 seconds of falling meteors and leaves. Meteors leave craters that block movement for two seconds. |
  | Winter | Race a rival snake for the shared coin. Get four coins ahead of the rival snake to advance. Falling two coins behind ends the run. Player coins award double points. |

- **Power-ups.** Players can toggle power-ups in the main menu. The sidebar shows active effects.

  | Power-up | Effects |
  | --- | --- |
  | Shield | Protects you from one hit. Maximum one stack at a time.
  | Wrap | Enables edge wrapping for 10 seconds. Collecting it again refreshes the timer. |
  | Slow | Halves movement speed for 15 seconds. Collecting it again refreshes the timer. |
  | Break | Breaks wall blocks on contact for five seconds. Collecting it again refreshes the timer. |
  | Score Booster | Comes in variants of 1.1x/1.5x/2.0x and lasts for 30 seconds. Collect the same or a stronger booster to refresh the timer. |

- **Pause and result screens.** Esc opens a pause menu in both modes. Players can resume or quit to the mode menu. The result screen offers a new game or a return to the menu. It displays the final score after a loss and the elapsed play time after a Classic win.

- **Guides and leaderboard.** A `?` button opens a scrollable guide from each mode menu. The Unlimited leaderboard saves the ten highest scores locally and reloads them when opened.

- **Graphics and sound.** The board scales with the window, and F11 toggles full screen. Seasonal backgrounds and wood frames distinguish the board and menus. The main menu has its own track. Classic shares an opening track across all three difficulties, then switches to a track specific to the difficulty in phase two. Unlimited shares one track across Spring and Summer and another across Autumn and Winter. Music loops, continues during pause, and crossfades over 600 ms when the track changes.

### Maintenance improvements

#### Bug fixes

- **Direction reversal.** `GameController.java` now rejects Down input while the snake is moving up, preventing an immediate reversal into its body.
- **Unreachable Rainbow Coin.** The original spawn branch reused the Gold Coin’s random roll. The final pickup system in `PowerUpPickup.java` and `PowerUpType.java` supersedes the legacy coin. Scoring coins and power-up effects are handled separately.
- **Duplicate or off-board walls.** `Obstacle.java` builds walls from distinct, free, in-bounds cells.
- **Win target on restart.** Restarting with Tab now restores Classic’s win target through `Game.resetScore()`, so walls from a previous round do not affect the new target.
- **Tail orientation after wrapping.** `GameView.java` recognizes when neighboring segments lie on opposite edges and draws the tail facing the correct direction.

#### Stability and design

- **Safer wall placement.** Tracing Classic wall generation through to coin spawning showed that random walls could cut off a coin or leave a cell with only one exit. `Obstacle` now rejects those layouts. `BoardConnectivity` shares the grid traversal with `SummerLayouts` and uses a boolean grid for wall lookups.
- **Leaderboard recovery.** `MainMenuController` displays a fallback date when a saved timestamp cannot be formatted, keeping that score and the other entries visible.
- **Single responsibility.** Moved sprite rendering into `GameView` so `Snake` can focus on grid movement and collisions. Each Unlimited challenge tracks its own objective. Rendering and rule changes can be tested independently.
- **Testable dependencies.** `GameController` accepts a clock and a score-saving callback. Tests can advance time deterministically and capture scores in memory.

### Verification

A fresh JUnit build passed **220 tests across 36 test classes**, with zero failures, errors, or skips. Run the suite with the command in section 2. Maven writes the reports to `target/surefire-reports/`.

| Scenario | Test class | Expected result |
| --- | --- | --- |
| Classic Normal and Hard reach 150 points and collect the silver coin | `ClassicBalanceTest` | The silver coin appears at 150 points. Walls appear only after it is collected, and meteors activate in Hard. |
| A wall candidate would leave a corner coin with one exit | `ObstacleTest` | The placement is rejected, and Normal and Hard retain their standard wall counts in the standard-board tests. |
| The player reaches the required Winter lead with a 1.5x score booster active | `LateSeasonControllerTest` | Winter doubles the coin’s base value before the booster is applied, taking the score from 30 to 45. The next Spring starts with that score. |
| A saved score has a date outside the display formatter’s range | `LeaderboardMenuTest` | The score remains ranked, displays a fallback date, and other scores still appear. |

## 4. Implemented but Not Working Properly

- **Gameplay.** Final verification found no unresolved gameplay defects.
- **Standalone JAR.** Compilation and launch through the JavaFX Maven plugin were verified. Standalone JAR packaging remains unverified because the test environment could not download the Maven packaging plugin.

## 5. Features Not Implemented

- **Smooth animation between grid cells.** I tried interpolating the snake between cells to make the steps look smoother at Summer’s slower speed. During playtesting, controls felt less responsive and the snake briefly rendered incorrectly after turns and collisions. I kept grid-based movement so the displayed position updates on the same step as movement and collision checks.

## 6. New Java Classes

### Application code

The following 17 Java types were added under `src/main/java/com/comp2042/`. Each type is in a `.java` file with the same name.

| Class or enum | Purpose |
| --- | --- |
| `GameMode` | Defines Classic and Unlimited so the menus and game logic can select the appropriate rules. |
| `Season` | Defines Spring, Summer, Autumn, and Winter for the recurring Unlimited cycle. |
| `SpringChallenge` | Tracks coins collected and handles the countdown that refreshes after each coin. |
| `SummerChallenge` | Tracks successful moves and manages the maze preview before the walls appear. |
| `SummerLayouts` | Loads Summer maze layouts from resources and validates their routes. This keeps maze designs editable separately from gameplay code. |
| `AutumnChallenge` | Schedules meteor and leaf barrages, manages temporary craters, and tracks the survival timer. |
| `WinterChallenge` | Controls the rival snake, finds routes to the shared coin, and tracks the coin lead that determines whether the player advances or loses. |
| `MeteorChallenge` | Manages the warning, impact, and cooldown for a falling hazard. Classic Hard and Unlimited Autumn reuse this timing logic. |
| `BoardConnectivity` | Checks whether open cells connect and, when required, whether each cell has at least two exits. Classic wall placement and Summer maze validation share this logic. |
| `PowerUpType` | Defines pickup types, score multipliers, and spawn probabilities by mode or season. |
| `PowerUpPickup` | Selects a power-up and places it in a free cell away from the coin, snake, walls, and reserved cells. |
| `PowerUpState` | Tracks active effects, their timers, shield consumption, and the rules for refreshing score boosters. |
| `PowerUpPanel` | Displays active effects, countdowns, and objective progress next to the board. |
| `MainMenuButton` | Builds consistently styled buttons for menus and overlays. |
| `ModeGuide` | Loads the rules for each mode from a text resource and displays them in a scrollable overlay. |
| `LeaderboardStore` | Saves and loads the ten highest Unlimited scores and ranks them across sessions. |
| `BackgroundMusic` | Selects and loops tracks, keeps playback running when phases share a track, and crossfades when the track changes. |

### Test code

I added 36 JUnit test classes and the `FxTestSupport` helper under `src/test/java/com/comp2042/`. The helper starts JavaFX and runs UI test actions on the JavaFX application thread.

| Coverage | Test classes |
| --- | --- |
| Core movement, collisions, and board state | `GameTest`, `SnakeTest`, `SnakeShieldTest`, `SnakeMeteorTest`, `ObstacleTest`, `GameControllerTest` |
| Classic difficulty and mode rules | `ClassicBalanceTest`, `GameModeTest`, `GameModeRoundTest`, `MeteorChallengeTest`, `MeteorControllerTest` |
| Spring and Summer objectives, controllers, and views | `SpringChallengeTest`, `SpringControllerTest`, `SpringViewTest`, `SummerChallengeTest`, `SummerControllerTest`, `SummerLayoutsTest`, `SummerViewTest` |
| Autumn barrages and the Winter rival | `AutumnChallengeTest`, `WinterChallengeTest`, `LateSeasonControllerTest`, `LateSeasonViewTest` |
| Power-up spawning, activation, and timing | `PowerUpSpawnTest`, `PowerUpControllerTest`, `PowerUpStateTest`, `PowerUpExtensionTest` |
| Menu navigation, mode guides, pause, and round results | `MainMenuControllerTest`, `GameModeMenuTest`, `PauseControllerTest`, `PauseMenuNavigationTest`, `RoundEndMenuTest` |
| Unlimited scoring and leaderboard persistence | `UnlimitedScoreTest`, `LeaderboardStoreTest`, `LeaderboardMenuTest` |
| Rendering and window resizing | `RenderingRegressionTest`, `GameViewResizeTest` |

## 7. Modified Java Classes

The following classes were modified from the starter code. All are located in `src/main/java/com/comp2042/`.

| Class | Changes and rationale |
| --- | --- |
| `Game.java` | Separated the coin count used for Classic gamemode’s win condition from the points shown to the player. Adding or breaking walls now adjusts the win target to match the number of playable cells, and restarting restores the original target. The class also manages difficulty settings and Unlimited phase progression. |
| `Snake.java` | Consolidated collision checks so all four directions follow the same rules, including checking the destination after wrapping. A blocked move restores the previous position and direction. Added Shield, Break, seasonal hazards, and mode-specific lengths. Moved sprite handling into `GameView` so movement and collisions can be tested independently of JavaFX rendering. |
| `Obstacle.java` | Replaced repeated random placement attempts with a shuffled list of free, in-bounds cells. This prevents duplicate walls and keeps existing pickups clear. Classic wall generation now also rejects layouts that disconnect open cells or leave a cell with only one exit. |
| `Coin.java` | Replaced the random retry loop with selection from a bounded list of available cells. Coins avoid the snake, walls, power-ups, and reserved seasonal cells. If no cell is available, placement reports the error immediately. The red coin image is loaded once and reused. |
| `SilverCoin.java` | Added support for reserving the current power-up’s cell when placing the silver coin and reused a single image across instances. `GameController` now uses this coin as the one-time trigger for phase two in Classic Normal and Hard. |
| `GameController.java` | Fixed the direction check that allowed reversing from Up to Down, and made input state specific to each round. Added timer cleanup when a round or window closes. The controller also coordinates power-ups, seasonal transitions, pause and result screens, and saving an Unlimited score once per run. |
| `GameView.java` | Moved sprite ownership into the view and draws cached images directly on the canvas using rotation transforms, avoiding a new image snapshot for each segment on every redraw. Fixed wrapped tail orientation and stale turn markers. Added responsive board layout, seasonal artwork, hazard indicators, and the power-up sidebar. |
| `MainMenuController.java` | Replaced the single start flow with mode and difficulty selection, a power-up toggle, per-mode guides, and the Unlimited leaderboard. Quitting a round returns to its mode menu. A saved score with a timestamp outside the display formatter’s supported range now displays a fallback date so the board remains usable. |
| `ViewManager.java` | Replaced the FXML menu loader with the menu built by `MainMenuController`. Set minimum sizes for the resizable menu and game windows, and connected window and round transitions to the soundtrack. |
| `Main.java` | Added a JavaFX shutdown hook that closes the soundtrack through `ViewManager`, releasing media resources when the application exits. |

The starter classes `BlueCoin.java`, `GoldCoin.java`, and `RainbowCoin.java` were removed when power-ups became separate pickups. This lets coins handle scoring and progression while the power-up classes handle effects and their timers.

## 8. Unexpected Problems

- **Slow rendering as the snake grew.** The original renderer created a rotated image snapshot for each snake segment on every redraw. I changed `GameView.java` to draw cached sprites directly onto the canvas using rotation transforms, removing a per-segment snapshot from the render loop. `RenderingRegressionTest.java` checks that sprite orientation is preserved.

- **Coins could become unreachable in Classic.** Random wall placement could isolate an open cell or leave it with only one exit. A coin could then spawn where the player could not reach it or continue after collecting it. I added a connectivity check in `Obstacle.java` to reject those wall placements. `ObstacleTest.java` reproduces the corner case and checks that the standard wall counts are retained.

- **Uneven soundtrack volume.** JavaFX’s `MediaPlayer` volume ranges from 0 to 1. I adjusted the source audio levels before importing the tracks so the volume could be balanced within that range.

- **A round timer could keep running after the window closed.** I added cleanup to the window’s hidden event in `GameController.java` so closing a round stops its movement and phase timers. `GameControllerTest.java` verifies that the timer stops when the window closes.

- **Winter tests used an old balance value after an incremental build.** After changing the winning lead from two coins to four, Maven reused compiled tests that still contained the old constant. Rebuilding the test classes resolved the mismatch.

