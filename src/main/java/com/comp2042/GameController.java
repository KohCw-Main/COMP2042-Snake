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

public class GameController {
    private enum RoundMenu { NONE, PAUSE, RESULT, LEAVING }

    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private Snake snek;
    private Coin coin;
    private GameView gameView;
    private Game game;
    private Stage stage;
    private Obstacle obstacle;

    private KeyCode key = KeyCode.LEFT;
    private boolean keyPressed = false;

    private final Random random;
    private final DoubleConsumer scoreRecorder;
    private final Consumer<Game> phaseChanged;
    private final Runnable returnToMenu;
    private final LongSupplier nanoTime;
    private RoundMenu roundMenu = RoundMenu.NONE;
    private boolean phaseClockRunning;
    private boolean updatingPhaseClock;
    private long lastPhaseNanos;
    private long classicElapsedNanos;
    private double rivalMoveProgress;
    private boolean roundStarted;
    private boolean scoreRecorded;
    private PowerUpPickup pickup;
    private boolean obstaclesIntroduced;
    private boolean classicSilverSpawned;

    public GameController(Snake snek, Coin coin, Game game, GameView gameView, Obstacle obstacle, Stage stage) {
        this(snek, coin, game, gameView, obstacle, stage, new Random());
    }

    public GameController(Snake snek, Coin coin, Game game, GameView gameView,
                          Obstacle obstacle, Stage stage, DoubleConsumer scoreRecorder) {
        this(snek, coin, game, gameView, obstacle, stage, new Random(), scoreRecorder);
    }

    public GameController(Snake snek, Coin coin, Game game, GameView gameView,
                          Obstacle obstacle, Stage stage, DoubleConsumer scoreRecorder,
                          Consumer<Game> phaseChanged) {
        this(snek, coin, game, gameView, obstacle, stage, scoreRecorder, phaseChanged, () -> { });
    }

    public GameController(Snake snek, Coin coin, Game game, GameView gameView,
                          Obstacle obstacle, Stage stage, DoubleConsumer scoreRecorder,
                          Consumer<Game> phaseChanged, Runnable returnToMenu) {
        this(snek, coin, game, gameView, obstacle, stage, new Random(), scoreRecorder,
                System::nanoTime, phaseChanged, returnToMenu);
    }

    GameController(Snake snek, Coin coin, Game game, GameView gameView,
                   Obstacle obstacle, Stage stage, Random random) {
        this(snek, coin, game, gameView, obstacle, stage, random, score -> { });
    }

    GameController(Snake snek, Coin coin, Game game, GameView gameView,
                   Obstacle obstacle, Stage stage, Random random, DoubleConsumer scoreRecorder) {
        this(snek, coin, game, gameView, obstacle, stage, random, scoreRecorder, System::nanoTime);
    }

    GameController(Snake snek, Coin coin, Game game, GameView gameView,
                   Obstacle obstacle, Stage stage, Random random, DoubleConsumer scoreRecorder,
                   LongSupplier nanoTime) {
        this(snek, coin, game, gameView, obstacle, stage, random, scoreRecorder, nanoTime, state -> { });
    }

    GameController(Snake snek, Coin coin, Game game, GameView gameView,
                   Obstacle obstacle, Stage stage, Random random, DoubleConsumer scoreRecorder,
                   LongSupplier nanoTime, Consumer<Game> phaseChanged) {
        this(snek, coin, game, gameView, obstacle, stage, random, scoreRecorder,
                nanoTime, phaseChanged, () -> { });
    }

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

    private final Timeline animation = new Timeline(
            new KeyFrame(Duration.seconds(1), event -> tick()));

    private final Timeline phaseClock = new Timeline(
            new KeyFrame(Duration.millis(50), event -> updatePhaseClock()));

    /** Advances the Classic timer or Unlimited phase from real gameplay time. */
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

    private long elapsedSinceClockUpdate() {
        long now = nanoTime.getAsLong();
        long elapsed = Math.max(0, now - lastPhaseNanos);
        lastPhaseNanos = now;
        return elapsed;
    }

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

    /** Advances the rival at its own rate, with the same Slow Time effect as the player. */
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

    private void handlePhaseHit() {
        snek.takeHit(game.getPowerUps());
        if (!showRoundEndIfNeeded()) {
            pauseAfterShieldHit();
        }
    }

    private void endPhaseRun() {
        snek.die();
        showRoundEndIfNeeded();
    }

    /** Materializes the complete, announced formation once its three-second warning ends. */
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

    /** A shield must leave a way out if the snake was inside a thick maze wall. */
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

    private void startSummer() {
        if (game.getSeason() == Season.SUMMER && !game.getSummer().isActive()) {
            SummerLayouts.Layout layout = SummerLayouts.choose(game.getWidth(), game.getHeight(), random);
            game.getSummer().activate(layout.name(), layout.cells());
            lastPhaseNanos = nanoTime.getAsLong();
        }
    }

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

    private void redrawBoard() {
        gameView.setPowerUpPickup(pickup);
        gameView.drawGrid(coin, snek, obstacle, gameView.gc, false, 0);
    }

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

    private void finishRound() {
        if (game.getMode() == GameMode.UNLIMITED && !scoreRecorded
                && (roundStarted || snek.getDead() || game.getScorePoints() > 0)) {
            scoreRecorded = true;
            scoreRecorder.accept(game.getScorePoints());
        }
    }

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

    private void newGameFromResult() {
        if (roundMenu == RoundMenu.RESULT) {
            reset();
        }
    }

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

    private void notifyPhaseChanged() {
        if (stage == null || stage.isShowing()) {
            phaseChanged.accept(game);
        }
    }

    public void startRound() {
        if (game.getMode() == GameMode.UNLIMITED && game.getSeason() != Season.SPRING) {
            startSeason();
            newCoin();
        }
        introduceObstacles();
        gameView.drawGrid(coin, snek, obstacle, gameView.gc, false, 0);
    }

    private void introduceObstacles() {
        if (!obstaclesIntroduced && game.areObstaclesEnabled()) {
            int before = obstacle.getObstacles().size();
            int amount = game.getMode() == GameMode.CLASSIC ? game.getClassicObstacleCount() : 12;
            obstacle.newObstacles(snek, coin, amount, pickup == null ? null : pickup.getPos());
            game.decMaxScore(obstacle.getObstacles().size() - before);
            obstaclesIntroduced = true;
            if (game.getMode() == GameMode.CLASSIC && game.getMeteors().isEnabled()) {
                // Begin the first warning alongside the one-time obstacle wave.
                game.getMeteors().advance(game.getMeteors().getRemainingSeconds(), obstacle);
            }
        }
    }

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

    private void spawnPowerUp() {
        if (game.isPowerUp() && pickup == null && !game.gameWon()) {
            pickup = PowerUpPickup.spawn(game, snek, coin, obstacle, random);
        }
    }
}
