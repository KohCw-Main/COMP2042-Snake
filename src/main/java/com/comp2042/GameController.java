package com.comp2042;

import java.util.Random;
import java.util.HashSet;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Set;
import java.awt.Point;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.LongSupplier;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

/** Coordinates movement, timing, input, and the round lifecycle on the JavaFX application thread. */
public class GameController {
    /** Identifies which round controls can accept input. */
    private enum RoundMenu {
        /** Gameplay controls are available. */
        NONE,
        /** The pause menu is open. */
        PAUSE,
        /** The win or loss menu is open. */
        RESULT,
        /** The controller has begun leaving or the window has closed. */
        LEAVING
    }

    /** Number of nanoseconds in a second. */
    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    /** Current player snake, replaced when restarting. */
    private Snake snek;
    /** Coin currently available on the board. */
    private Coin coin;
    /** View used to draw the board and show round controls. */
    private GameView gameView;
    /** State and rules shared by the controller and view. */
    private Game game;
    /** Game window, or null when no stage is supplied. */
    private Stage stage;
    /** Live set of solid walls on the board. */
    private Obstacle obstacle;

    /** Direction selected for the next movement tick. */
    private KeyCode key = KeyCode.LEFT;
    /** Whether a turn has already been accepted for the current tick. */
    private boolean keyPressed = false;

    /** Random source for pickup rolls and Summer layout selection. */
    private final Random random;
    /** Callback that saves an eligible Unlimited score. */
    private final DoubleConsumer scoreRecorder;
    /** Callback that receives the new game phase after transitions and resets. */
    private final Consumer<Game> phaseChanged;
    /** Callback that restores the mode submenu before the game stage closes. */
    private final Runnable returnToMenu;
    /** Monotonic clock supplying nanoseconds. */
    private final LongSupplier nanoTime;
    /** Current menu or terminal navigation state. */
    private RoundMenu roundMenu = RoundMenu.NONE;
    /** Whether the clock is tracking an active gameplay interval. */
    private boolean phaseClockRunning;
    /** Guard against nested clock updates when timers stop during an update. */
    private boolean updatingPhaseClock;
    /** Last sampled monotonic clock reading. */
    private long lastPhaseNanos;
    /** Elapsed active gameplay time accumulated in Classic. */
    private long classicElapsedNanos;
    /** Accumulated Winter rival movement in grid-cell steps. */
    private double rivalMoveProgress;
    /** Whether the player has used an arrow key to begin play. */
    private boolean roundStarted;
    /** Whether this Unlimited run already submitted a score. */
    private boolean scoreRecorded;
    /** Current pickup, or null while none is present. */
    private PowerUpPickup pickup;
    /** Whether Classic's phase-two walls have already been placed. */
    private boolean obstaclesIntroduced;
    /** Whether the current Classic round has already offered a silver coin. */
    private boolean classicSilverSpawned;

    /**
     * Creates a controller with default timing and randomization.
     *
     * @param snek starting player snake
     * @param coin starting coin
     * @param game game state and rules
     * @param gameView view that renders the game
     * @param obstacle the shared solid obstacles
     * @param stage game window, or {@code null} when no window is attached
     */
    public GameController(Snake snek, Coin coin, Game game, GameView gameView, Obstacle obstacle, Stage stage) {
        this(snek, coin, game, gameView, obstacle, stage, new Random());
    }

    /**
     * Creates a controller with Unlimited score recording.
     *
     * @param snek starting player snake
     * @param coin starting coin
     * @param game game state and rules
     * @param gameView view that renders the game
     * @param obstacle the shared solid obstacles
     * @param stage game window, or {@code null} when no window is attached
     * @param scoreRecorder callback for completed Unlimited run scores
     */
    public GameController(Snake snek, Coin coin, Game game, GameView gameView,
                          Obstacle obstacle, Stage stage, DoubleConsumer scoreRecorder) {
        this(snek, coin, game, gameView, obstacle, stage, new Random(), scoreRecorder);
    }

    /**
     * Creates a controller with callbacks for score and phase updates.
     *
     * @param snek starting player snake
     * @param coin starting coin
     * @param game game state and rules
     * @param gameView view that renders the game
     * @param obstacle the shared solid obstacles
     * @param stage game window, or {@code null} when no window is attached
     * @param scoreRecorder callback for completed Unlimited run scores
     * @param phaseChanged callback receiving the game after phase changes and resets
     */
    public GameController(Snake snek, Coin coin, Game game, GameView gameView,
                          Obstacle obstacle, Stage stage, DoubleConsumer scoreRecorder,
                          Consumer<Game> phaseChanged) {
        this(snek, coin, game, gameView, obstacle, stage, scoreRecorder, phaseChanged, () -> { });
    }

    /**
     * Creates a controller with default timing and application callbacks.
     *
     * @param snek starting player snake
     * @param coin starting coin
     * @param game game state and rules
     * @param gameView view that renders the game
     * @param obstacle the shared solid obstacles
     * @param stage game window, or {@code null} when no window is attached
     * @param scoreRecorder callback for completed Unlimited run scores
     * @param phaseChanged callback receiving the game after phase changes and resets
     * @param returnToMenu callback that restores the mode submenu when quitting
     */
    public GameController(Snake snek, Coin coin, Game game, GameView gameView,
                          Obstacle obstacle, Stage stage, DoubleConsumer scoreRecorder,
                          Consumer<Game> phaseChanged, Runnable returnToMenu) {
        this(snek, coin, game, gameView, obstacle, stage, new Random(), scoreRecorder,
                System::nanoTime, phaseChanged, returnToMenu);
    }

    /**
     * Creates a controller with a supplied random source.
     *
     * @param snek starting player snake
     * @param coin starting coin
     * @param game game state and rules
     * @param gameView view that renders the game
     * @param obstacle the shared solid obstacles
     * @param stage game window, or {@code null} when no window is attached
     * @param random random source for pickups and Summer layout selection
     */
    GameController(Snake snek, Coin coin, Game game, GameView gameView,
                   Obstacle obstacle, Stage stage, Random random) {
        this(snek, coin, game, gameView, obstacle, stage, random, score -> { });
    }

    /**
     * Creates a controller with a supplied random source and score callback.
     *
     * @param snek starting player snake
     * @param coin starting coin
     * @param game game state and rules
     * @param gameView view that renders the game
     * @param obstacle the shared solid obstacles
     * @param stage game window, or {@code null} when no window is attached
     * @param random random source for pickups and Summer layout selection
     * @param scoreRecorder callback for completed Unlimited run scores
     */
    GameController(Snake snek, Coin coin, Game game, GameView gameView,
                   Obstacle obstacle, Stage stage, Random random, DoubleConsumer scoreRecorder) {
        this(snek, coin, game, gameView, obstacle, stage, random, scoreRecorder, System::nanoTime);
    }

    /**
     * Creates a controller with a supplied clock for deterministic timing.
     *
     * @param snek starting player snake
     * @param coin starting coin
     * @param game game state and rules
     * @param gameView view that renders the game
     * @param obstacle the shared solid obstacles
     * @param stage game window, or {@code null} when no window is attached
     * @param random random source for pickups and Summer layout selection
     * @param scoreRecorder callback for completed Unlimited run scores
     * @param nanoTime monotonic gameplay clock supplying nanoseconds
     */
    GameController(Snake snek, Coin coin, Game game, GameView gameView,
                   Obstacle obstacle, Stage stage, Random random, DoubleConsumer scoreRecorder,
                   LongSupplier nanoTime) {
        this(snek, coin, game, gameView, obstacle, stage, random, scoreRecorder, nanoTime, state -> { });
    }

    /**
     * Creates a controller with a supplied clock and phase callback.
     *
     * @param snek starting player snake
     * @param coin starting coin
     * @param game game state and rules
     * @param gameView view that renders the game
     * @param obstacle the shared solid obstacles
     * @param stage game window, or {@code null} when no window is attached
     * @param random random source for pickups and Summer layout selection
     * @param scoreRecorder callback for completed Unlimited run scores
     * @param nanoTime monotonic gameplay clock supplying nanoseconds
     * @param phaseChanged callback receiving the game after phase changes and resets
     */
    GameController(Snake snek, Coin coin, Game game, GameView gameView,
                   Obstacle obstacle, Stage stage, Random random, DoubleConsumer scoreRecorder,
                   LongSupplier nanoTime, Consumer<Game> phaseChanged) {
        this(snek, coin, game, gameView, obstacle, stage, random, scoreRecorder,
                nanoTime, phaseChanged, () -> { });
    }

    /**
     * Connects game state, timers, and callbacks. The timers start when play begins.
     *
     * @param snek starting player snake
     * @param coin starting coin
     * @param game game state and rules
     * @param gameView view that renders the game
     * @param obstacle the shared solid obstacles
     * @param stage game window, or {@code null} when no window is attached
     * @param random random source for pickups and Summer layout selection
     * @param scoreRecorder callback for completed Unlimited run scores
     * @param nanoTime monotonic gameplay clock supplying nanoseconds
     * @param phaseChanged callback receiving the game after phase changes and resets
     * @param returnToMenu callback that restores the mode submenu when quitting
     */
    GameController(Snake snek, Coin coin, Game game, GameView gameView,
                   Obstacle obstacle, Stage stage, Random random, DoubleConsumer scoreRecorder,
                   LongSupplier nanoTime, Consumer<Game> phaseChanged, Runnable returnToMenu) {
        this.random = random;
        this.scoreRecorder = scoreRecorder;
        this.phaseChanged = phaseChanged;
        this.returnToMenu = returnToMenu;
        this.nanoTime = nanoTime;
        this.snek = snek;
        this.coin = coin;
        this.gameView = gameView;
        this.game = game;
        this.stage = stage;

        this.obstacle = obstacle;
        if (stage != null) { // Checks if controller have a game window and registers a callback with the game window.
            stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> {
                roundMenu = RoundMenu.LEAVING;
                animation.stop();
                finishRound();
            });
        }
        animation.setCycleCount(Animation.INDEFINITE);
        animation.setRate(game.getSpeed());
        phaseClock.setCycleCount(Animation.INDEFINITE);
        animation.statusProperty().addListener((property, previous, status) -> {
            if (status == Animation.Status.RUNNING) {
                lastPhaseNanos = nanoTime.getAsLong();
                phaseClockRunning = true;
                phaseClock.playFromStart();
            } else {
                updatePhaseClock();
                phaseClockRunning = false;
                phaseClock.stop();
            }
        });
        gameView.setPowerUpPickup(pickup);
    }

    /** Movement timeline whose rate reflects the rules and active Slow effect. */
    private final Timeline animation = new Timeline(
            new KeyFrame(Duration.seconds(1), event -> tick()));

    /** Independent 50-millisecond polling timeline for elapsed-time objectives and clocks. */
    private final Timeline phaseClock = new Timeline(
            new KeyFrame(Duration.millis(50), event -> updatePhaseClock()));

    /**
     * Advances the Classic timer or Unlimited phase using active gameplay time.
     *
     * @return whether an Unlimited phase event interrupts the current movement tick
     */
    private boolean updatePhaseClock() {
        if (!phaseClockRunning || updatingPhaseClock) {
            return false;
        }
        updatingPhaseClock = true;
        try {
            if (game.getMode() == GameMode.CLASSIC) {
                long previousSeconds = classicElapsedNanos / NANOS_PER_SECOND;
                classicElapsedNanos += elapsedSinceClockUpdate();
                long elapsedSeconds = classicElapsedNanos / NANOS_PER_SECOND;
                if (elapsedSeconds != previousSeconds) {
                    gameView.updateClassicTimer(elapsedSeconds);
                }
                return false;
            }
            if (snek.getDead()) {
                return false;
            }
            double seconds = (double) elapsedSinceClockUpdate() / NANOS_PER_SECOND;
            PowerUpState effects = game.getPowerUps();
            double slowSeconds = effects.getSlowSeconds();
            effects.advance(seconds);
            animation.setRate(game.getSpeed() * effects.getSpeedFactor());
            switch (game.getSeason()) {
                case SPRING -> {
                    game.getSpring().advance(seconds, slowSeconds);
                    if (game.getSpring().isExpired()) {
                        endPhaseRun();
                        return true;
                    }
                }
                case SUMMER -> {
                    game.getSummer().advance(seconds);
                    if (placeSummerWalls()) {
                        return true;
                    }
                }
                case AUTUMN -> {
                    return advanceAutumn(seconds);
                }
                case WINTER -> {
                    if (moveWinterRival(seconds, slowSeconds)) {
                        return true;
                    }
                }
            }
            gameView.refreshStatus();
            return false;
        } finally {
            updatingPhaseClock = false;
        }
    }

    /**
     * Reads the monotonic clock and advances the sampling point.
     *
     * @return nonnegative elapsed nanoseconds since the previous reading
     */
    private long elapsedSinceClockUpdate() {
        long now = nanoTime.getAsLong();
        long elapsed = Math.max(0, now - lastPhaseNanos);
        lastPhaseNanos = now;
        return elapsed;
    }

    /**
     * Advances the barrages, handles impacts, and checks the survival goal.
     *
     * @param seconds elapsed active gameplay time in seconds
     * @return whether a hit occurred or Autumn completed
     */
    private boolean advanceAutumn(double seconds) {
        AutumnChallenge autumn = game.getAutumn();
        boolean hit = autumn.advance(seconds, obstacle, snek.getHead());
        if (hit) {
            handlePhaseHit();
            if (snek.getDead()) {
                return true;
            }
        }
        boolean complete = autumn.isComplete();
        if (complete) {
            enterNextPhase();
        }
        redrawBoard();
        return hit || complete;
    }

    /**
     * Advances the Winter rival with the same Slow Time effect as the player.
     *
     * @param seconds elapsed active gameplay time in seconds
     * @param slowSeconds seconds of Slow Time remaining at the start of the interval
     * @return whether a collision or the rival's win interrupted play
     */
    private boolean moveWinterRival(double seconds, double slowSeconds) {
        WinterChallenge winter = game.getWinter();
        if (!winter.isActive()) {
            return false;
        }
        double effectiveSeconds = seconds - Math.min(seconds, slowSeconds) * 0.5;
        rivalMoveProgress += effectiveSeconds * WinterChallenge.MOVES_PER_SECOND;
        if (rivalMoveProgress < 1) {
            return false;
        }
        while (rivalMoveProgress >= 1) {
            rivalMoveProgress--;
            switch (winter.move(coin.getPos(), snek, obstacle)) {
                case HIT_PLAYER -> {
                    // On resume the player gets a move before the rival can retry the collision.
                    rivalMoveProgress = -1;
                    handlePhaseHit();
                    return true;
                }
                case COLLECTED_COIN -> {
                    if (winter.hasLost()) {
                        endPhaseRun();
                        return true;
                    }
                    newCoin();
                }
                case BLOCKED -> rivalMoveProgress %= 1;
                case MOVED -> { }
            }
        }
        redrawBoard();
        return false;
    }

    /** Applies a seasonal hazard hit and either uses Shield or presents the result. */
    private void handlePhaseHit() {
        snek.takeHit(game.getPowerUps());
        if (!showRoundEndIfNeeded()) {
            pauseAfterShieldHit();
        }
    }

    /** Ends an Unlimited run when its objective fails and presents the result. */
    private void endPhaseRun() {
        snek.die();
        showRoundEndIfNeeded();
    }

    /**
     * Places the announced formation when its three-second warning ends.
     *
     * @return whether a newly placed wall hit the snake
     */
    private boolean placeSummerWalls() {
        if (game.getMode() != GameMode.UNLIMITED || game.getSeason() != Season.SUMMER
                || !game.getSummer().isActive() || game.getSummer().isPreviewing()
                || snek.getDead()) {
            return false;
        }
        var walls = game.getSummer().getPendingCells();
        if (walls.isEmpty()) {
            return false;
        }
        for (Point wall : walls) {
            if (!obstacle.getObstacles().contains(wall)) {
                obstacle.getObstacles().add(new Point(wall));
            }
        }
        // Retire the whole plan before applying protection, so destroyed walls stay gone.
        game.getSummer().markPlaced(walls);
        var occupied = new HashSet<>(snek.getBody());
        occupied.add(snek.getHead());
        boolean overlapping = walls.stream().anyMatch(occupied::contains);
        boolean hit = overlapping && !game.getPowerUps().hasBreak();
        if (hit) {
            handlePhaseHit();
            if (snek.getDead()) {
                return true;
            }
        }
        if (overlapping) {
            var originalWalls = new HashSet<>(obstacle.getObstacles());
            obstacle.getObstacles().removeIf(occupied::contains);
            if (hit) {
                clearShieldEscapeRoute(originalWalls);
            }
        }
        redrawBoard();
        return hit;
    }

    /**
     * Clears a route out of a Summer formation if a shielded hit would trap the head.
     *
     * @param originalWalls wall cells before the protected snake's cells were cleared
     */
    private void clearShieldEscapeRoute(Set<Point> originalWalls) {
        if (SummerLayouts.isConnected(game.getWidth(), game.getHeight(), obstacle.getObstacles())) {
            return;
        }
        var queue = new ArrayDeque<Point>();
        var previous = new HashMap<Point, Point>();
        Point head = snek.getHead();
        queue.add(head);
        previous.put(head, null);
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            Point cell = queue.removeFirst();
            if (!originalWalls.contains(cell)) {
                for (Point path = cell; path != null; path = previous.get(path)) {
                    obstacle.getObstacles().remove(path);
                }
                return;
            }
            for (int[] direction : directions) {
                Point next = new Point(cell.x + direction[0], cell.y + direction[1]);
                if (next.x >= 0 && next.x < game.getWidth() && next.y >= 0
                        && next.y < game.getHeight() && !previous.containsKey(next)) {
                    previous.put(next, cell);
                    queue.addLast(next);
                }
            }
        }
    }

    /** Selects the Summer layout and starts its preview once on phase entry. */
    private void startSummer() {
        if (game.getSeason() == Season.SUMMER && !game.getSummer().isActive()) {
            SummerLayouts.Layout layout = SummerLayouts.choose(game.getWidth(), game.getHeight(), random);
            game.getSummer().activate(layout.name(), layout.cells());
            lastPhaseNanos = nanoTime.getAsLong();
        }
    }

    /** Clears transient board state, sets up the next season, and notifies the application. */
    private void enterNextPhase() {
        obstacle.reset();
        pickup = null;
        game.beginNextPhase();
        startSeason();
        lastPhaseNanos = nanoTime.getAsLong();
        animation.setRate(game.getSpeed());
        snek.ignoreBorders(false);
        gameView.showShieldBlocked(false);
        newCoin();
        notifyPhaseChanged();
    }

    /** Applies the season's length limit and activates Summer's maze or Winter's rival. */
    private void startSeason() {
        snek.adjustPhaseLength(game.getMaxSnakeLength());
        switch (game.getSeason()) {
            case SUMMER -> startSummer();
            case WINTER -> {
                if (!game.getWinter().isActive()) {
                    game.getWinter().activate(snek, obstacle);
                    rivalMoveProgress = 0;
                }
            }
            case SPRING, AUTUMN -> { }
        }
    }

    /** Stops movement and restores the last successful direction so the player can turn. */
    private void pauseAfterShieldHit() {
        animation.stop();
        key = switch (snek.getSnakeDir()) {
            case 0 -> KeyCode.UP;
            case 90 -> KeyCode.RIGHT;
            case 180 -> KeyCode.DOWN;
            default -> KeyCode.LEFT;
        };
        keyPressed = false;
        gameView.clearTurnAt(snek.getHead());
        gameView.showShieldBlocked(true);
    }

    /** Processes one movement step, collision checks, collection, and phase progress. */
    private void tick() {
        if (roundMenu != RoundMenu.NONE || showRoundEndIfNeeded()) {
            return;
        }

        PowerUpState effects = game.getPowerUps();
        double elapsed = 1.0 / animation.getRate();
        if (game.getMode() == GameMode.UNLIMITED) {
            if (updatePhaseClock() || snek.getDead()) {
                return;
            }
        } else {
            effects.advance(elapsed);
        }
        MeteorChallenge meteors = game.getMeteors();
        MeteorChallenge.Phase previousMeteorPhase = meteors.getPhase();
        meteors.advance(elapsed, obstacle);
        animation.setRate(game.getSpeed() * effects.getSpeedFactor());
        snek.ignoreBorders(effects.hasWrap());
        char direction = switch (key) {
            case UP -> 'U';
            case DOWN -> 'D';
            case RIGHT -> 'R';
            default -> 'L';
        };
        boolean shieldReady = effects.hasShield();
        boolean summerMove = game.getMode() == GameMode.UNLIMITED
                && game.getSeason() == Season.SUMMER && game.getSummer().isActive();
        int obstaclesBeforeMove = obstacle.getObstacles().size();
        boolean moved;
        boolean impactStarted = previousMeteorPhase == MeteorChallenge.Phase.WARNING
                && meteors.getPhase() == MeteorChallenge.Phase.IMPACT;
        if (impactStarted && meteors.isDangerous(snek.getHead())) {
            snek.takeHit(effects);
            moved = false;
        } else {
            moved = snek.tryMove(direction, effects, this::isDangerous);
        }
        game.incMaxScore(obstaclesBeforeMove - obstacle.getObstacles().size());
        if (!moved && !snek.getDead() && shieldReady) {
            pauseAfterShieldHit();
        }
        if (moved) {
            // Discard stale turns as cells are re-entered, keeping the tail's turn for regrowth.
            gameView.clearTurnAt(snek.getHead());
            boolean collected = snek.ateCoin(coin.getPos(), game.getMaxSnakeLength());
            if (collected) {
                collectCoin();
                game.incScore();
            }
            if (summerMove) {
                game.getSummer().recordMove();
            }
            if (game.getMode() == GameMode.UNLIMITED && game.isPhaseComplete()) {
                enterNextPhase();
            } else if (collected) {
                introduceObstacles();
                if (!game.gameWon()) {
                    newCoin();
                    spawnPowerUp();
                }
            }
            if (pickup != null && snek.getHead().equals(pickup.getPos())) {
                effects.activate(pickup.getType());
                pickup = null;
            }
        }

        animation.setRate(game.getSpeed() * effects.getSpeedFactor());
        keyPressed = false;
        placeSummerWalls();
        if (!showRoundEndIfNeeded()) {
            redrawBoard();
            gameView.updateScoreLabel();
        }
    }

    /**
     * Checks for a mode-specific hazard on a cell.
     *
     * @param cell grid location the snake is trying to enter
     * @return whether a meteor, an Autumn hazard, or the rival makes the cell dangerous
     */
    private boolean isDangerous(Point cell) {
        if (game.getMode() == GameMode.CLASSIC) {
            return game.getMeteors().isDangerous(cell);
        }
        return switch (game.getSeason()) {
            case AUTUMN -> game.getAutumn().isDangerous(cell);
            case WINTER -> game.getWinter().occupies(cell);
            case SPRING, SUMMER -> false;
        };
    }

    /** Redraws the board with the current entities and pickup. */
    private void redrawBoard() {
        gameView.setPowerUpPickup(pickup);
        gameView.drawGrid(coin, snek, obstacle, gameView.gc, false, 0);
    }

    /**
     * Finalizes a win or loss and opens the result menu once.
     *
     * @return whether the round has reached a terminal result
     */
    private boolean showRoundEndIfNeeded() {
        if (!snek.getDead() && !game.gameWon()) {
            return false;
        }
        if (roundMenu == RoundMenu.RESULT || roundMenu == RoundMenu.LEAVING) {
            return true;
        }
        if (roundMenu == RoundMenu.PAUSE) {
            gameView.hidePauseMenu();
        }
        roundMenu = RoundMenu.RESULT;
        animation.stop();
        finishRound();
        redrawBoard();
        gameView.gameWon();
        gameView.gameOver(snek);
        gameView.updateScoreLabel();
        gameView.showRoundEndMenu(this::newGameFromResult, this::quitToMenu);
        return true;
    }

    /** Submits an eligible Unlimited run to the score callback at most once. */
    private void finishRound() {
        if (game.getMode() == GameMode.UNLIMITED && !scoreRecorded
                && (roundStarted || snek.getDead() || game.getScorePoints() > 0)) {
            scoreRecorded = true;
            scoreRecorder.accept(game.getScorePoints());
        }
    }

    /**
     * Routes keyboard input to gameplay, window controls, or the open menu.
     *
     * @param event JavaFX key press to handle
     */
    public void handle(KeyEvent event) {
        if (event.getCode() == KeyCode.ESCAPE) {
            event.consume();
            if (roundMenu == RoundMenu.LEAVING || showRoundEndIfNeeded()) {
                return;
            }
            if (roundMenu == RoundMenu.PAUSE) {
                resumeFromPauseMenu();
            } else {
                animation.pause();
                // Pausing accounts for elapsed play time, which can finish a phase or the run.
                if (roundMenu == RoundMenu.NONE) {
                    roundMenu = RoundMenu.PAUSE;
                    gameView.showPauseMenu(this::resumeFromPauseMenu, this::quitToMenu);
                }
            }
            return;
        }

        if (event.getCode() == KeyCode.F11) {
            if (stage != null) {
                stage.setFullScreen(!stage.isFullScreen());
            }
            return;
        }

        if (roundMenu != RoundMenu.NONE) {
            return;
        }

        if (event.getCode().isArrowKey() && !snek.getDead() && !game.gameWon()) {
            roundStarted = true;
            gameView.showShieldBlocked(false);
            animation.play();
        }

        if (valKey(event.getCode()) && !keyPressed) {
            KeyCode previousKey = key;
            key = event.getCode();
            keyPressed = true;
            gameView.turnDir(snek, previousKey, key);
        }

        if (event.getCode().equals(KeyCode.P)) {
            animation.stop();
        }

        if (event.getCode().equals(KeyCode.TAB)) {
            reset();
            gameView.scoreLabel.setText("Score: " + game.getScoreText());
        }

        if (event.getCode().equals(KeyCode.PLUS)) {
            gameView.scaleToFullscreen(true, stage, obstacle, snek, coin);
        }

        if (event.getCode().equals(KeyCode.MINUS)) {
            gameView.scaleToFullscreen(false, stage, obstacle, snek, coin);
        }
    }

    /** Dismisses Pause and resumes movement if it was paused by the menu. */
    private void resumeFromPauseMenu() {
        if (roundMenu != RoundMenu.PAUSE) {
            return;
        }
        roundMenu = RoundMenu.NONE;
        gameView.hidePauseMenu();
        if (animation.getStatus() == Animation.Status.PAUSED) {
            animation.play();
        }
    }

    /** Prepares a fresh round with the same settings from the result menu. */
    private void newGameFromResult() {
        if (roundMenu == RoundMenu.RESULT) {
            reset();
        }
    }

    /** Finalizes the round, restores the previous mode menu, and closes the game window. */
    private void quitToMenu() {
        if (roundMenu != RoundMenu.PAUSE && roundMenu != RoundMenu.RESULT) {
            return;
        }
        if (roundMenu == RoundMenu.PAUSE) {
            gameView.hidePauseMenu();
        }
        roundMenu = RoundMenu.LEAVING;
        animation.stop();
        finishRound();
        returnToMenu.run();
        if (stage != null) {
            stage.close();
        }
    }

    /**
     * Checks whether the requested direction avoids reversing the snake.
     *
     * @param key pressed key to validate
     * @return whether the key is an arrow that can be accepted
     */
    private boolean valKey(KeyCode key) {
        if (!key.isArrowKey()) return false;
        else {
            if (key.equals(KeyCode.LEFT)) if (!this.key.equals(KeyCode.RIGHT)) return true;
            if (key.equals(KeyCode.RIGHT)) if (!this.key.equals(KeyCode.LEFT)) return true;
            if (key.equals(KeyCode.DOWN)) return !this.key.equals(KeyCode.UP); // Fixed the Down-arrow validation in GameController.valKey by checking whether the current direction is UP. Verified all 16 combinations of current direction and arrow input.
            if (key.equals(KeyCode.UP)) return !this.key.equals(KeyCode.DOWN);
            return false;
        }
    }

    /** Resets the board, clocks, and score after finalizing the previous round. */
    private void reset() {

        animation.jumpTo(Duration.ZERO);
        animation.stop();
        finishRound();

        roundMenu = RoundMenu.NONE;
        obstacle.reset(); //Reset obstacles to default empty state before coins are spawned.
        snek = game.createSnake(obstacle);
        coin = new Coin(game.getWidth(), game.getHeight(), snek, obstacle);

        key = KeyCode.LEFT;
        keyPressed = false;
        game.resetScore();
        if (game.getMode() == GameMode.CLASSIC) {
            classicElapsedNanos = 0;
            gameView.updateClassicTimer(0);
        }
        animation.setRate(game.getSpeed());
        roundStarted = false;
        scoreRecorded = false;
        rivalMoveProgress = 0;
        pickup = null;
        obstaclesIntroduced = false;
        classicSilverSpawned = false;
        introduceObstacles();
        gameView.setPowerUpPickup(pickup);
        gameView.showShieldBlocked(false);
        gameView.resetTurns(); // Calls method in GameView to clear corner markers.

        gameView.gameWon();
        gameView.gameOver(snek);
        gameView.updateScoreLabel();

        gameView.drawGrid(coin, snek, obstacle, gameView.gc, false, 0);
        notifyPhaseChanged();
    }

    /** Publishes the updated phase when the game has a visible window or no window. */
    private void notifyPhaseChanged() {
        if (stage == null || stage.isShowing()) {
            phaseChanged.accept(game);
        }
    }

    /** Initializes the active phase, places any due obstacles, and draws the starting board. */
    public void startRound() {
        if (game.getMode() == GameMode.UNLIMITED && game.getSeason() != Season.SPRING) {
            startSeason();
            newCoin();
        }
        introduceObstacles();
        gameView.drawGrid(coin, snek, obstacle, gameView.gc, false, 0);
    }

    /** Places Classic walls once at phase two and starts the first Hard meteor warning. */
    private void introduceObstacles() {
        if (!obstaclesIntroduced && game.areObstaclesEnabled()) {
            int before = obstacle.getObstacles().size();
            obstacle.newConnectedObstacles(snek, coin, game.getClassicObstacleCount(),
                    pickup == null ? null : pickup.getPos());
            game.decMaxScore(obstacle.getObstacles().size() - before);
            obstaclesIntroduced = true;
            if (game.getMeteors().isEnabled()) {
                // Begin the first warning alongside the one-time obstacle wave.
                game.getMeteors().advance(game.getMeteors().getRemainingSeconds(), obstacle);
            }
        }
    }

    /** Awards the current coin's points and applies any Classic or seasonal progress. */
    private void collectCoin() {
        if (game.getMode() == GameMode.CLASSIC) {
            boolean alreadyInPhaseTwo = game.isClassicPhaseTwo();
            if (coin instanceof SilverCoin) {
                game.activateClassicHazards();
                introduceObstacles();
            }
            game.addPoints(coin.getPoints());
            if (!alreadyInPhaseTwo && game.isClassicPhaseTwo()) {
                notifyPhaseChanged();
            }
            return;
        }
        game.addPoints(coin.getPoints() * (game.getSeason() == Season.WINTER ? 2 : 1));
        switch (game.getSeason()) {
            case SPRING -> {
                game.getSpring().collectCoin();
                lastPhaseNanos = nanoTime.getAsLong();
            }
            case WINTER -> game.getWinter().recordPlayerCoin();
            case SUMMER, AUTUMN -> { }
        }
    }

    /**
     * Spawns the appropriate coin while respecting occupied and reserved cells.
     *
     * @throws IllegalStateException if no cell is available for a scoring coin
     */
    private void newCoin() {
        int freeCells = game.getWidth() * game.getHeight()
                - snek.getBody().size() - 1 - obstacle.getObstacles().size();
        if (freeCells <= 1) {
            pickup = null;
        }
        var reserved = pickup == null ? null : pickup.getPos();
        if (game.getMode() == GameMode.CLASSIC) {
            if (!classicSilverSpawned && game.isClassicSilverDue()) {
                coin = new SilverCoin(game.getWidth(), game.getHeight(), snek, obstacle, reserved);
                classicSilverSpawned = true;
            } else {
                coin = new Coin(game.getWidth(), game.getHeight(), snek, obstacle, reserved);
            }
        } else {
            coin = new Coin(game.getWidth(), game.getHeight(), snek, obstacle, reserved, game.getReservedCells());
        }
    }

    /** Rolls for a pickup when enabled, the round continues, and no pickup exists. */
    private void spawnPowerUp() {
        if (game.isPowerUp() && pickup == null && !game.gameWon()) {
            pickup = PowerUpPickup.spawn(game, snek, coin, obstacle, random);
        }
    }
}
