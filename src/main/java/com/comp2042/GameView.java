package com.comp2042;

import java.awt.Point;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.scene.transform.Scale;

/** Renders the board, status panel, and in-game menus for a Snake round. */
public class GameView {
    /** Unscaled height of the score footer. */
    public static final double SCORE_HEIGHT = 40;
    /** Unscaled width of the power-up panel. */
    public static final double PANEL_WIDTH = 180;
    /** Unscaled gap between the board and power-up frames. */
    public static final double PANEL_GAP = 16;
    /** Unscaled thickness of one frame edge. */
    static final double FRAME_WIDTH = 9;
    /** Unscaled outer margin around the game layout. */
    static final double VIEWPORT_PADDING = 12;
    /** Player head sprite. */
    private static final Image imageHead = new Image("resources/views/res/snakehead.png");
    /** Player straight body sprite. */
    private static final Image imageBody = new Image("resources/views/res/snakebody.png");
    /** Player corner sprite. */
    private static final Image imageTurn = new Image("resources/views/res/snaketurnleft.png");
    /** Player tail sprite. */
    private static final Image imageTail = new Image("resources/views/res/snaketail.png");
    /** Ground color around a crater. */
    private static final Color CRATER_GROUND = Color.web("#49382f");
    /** Highlight color of a crater's rim. */
    private static final Color CRATER_RIM = Color.web("#9a7b63");
    /** Shadow color inside a crater. */
    private static final Color CRATER_HOLLOW = Color.web("#2a211e");

    /** Loads the Spring artwork on first use. */
    private static final class SpringBackground {
        /** Spring board artwork. */
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/spring.png", 1024, 1024, true, true);

        /** Keeps the Spring artwork holder non-instantiable from outside this class. */
        private SpringBackground() { }
    }

    /** Loads the Summer artwork on first use. */
    private static final class SummerBackground {
        /** Summer board artwork. */
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/summer.png", 1024, 1024, true, true);

        /** Keeps the Summer artwork holder non-instantiable from outside this class. */
        private SummerBackground() { }
    }

    /** Loads the Autumn artwork on first use. */
    private static final class AutumnBackground {
        /** Autumn board artwork. */
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/autumn.png", 1024, 1024, true, true);

        /** Keeps the Autumn artwork holder non-instantiable from outside this class. */
        private AutumnBackground() { }
    }

    /** Loads the Winter artwork on first use. */
    private static final class WinterBackground {
        /** Winter board artwork. */
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/winter.png", 1024, 1024, true, true);

        /** Keeps the Winter artwork holder non-instantiable from outside this class. */
        private WinterBackground() { }
    }

    /** Builds the Winter rival's blue sprites on first use. */
    private static final class RivalSprites {
        /** Rival head sprite. */
        private static final Image HEAD = recolor(imageHead);
        /** Rival straight body sprite. */
        private static final Image BODY = recolor(imageBody);
        /** Rival corner sprite. */
        private static final Image TURN = recolor(imageTurn);
        /** Rival tail sprite. */
        private static final Image TAIL = recolor(imageTail);

        /** Keeps the rival sprite holder non-instantiable from outside this class. */
        private RivalSprites() { }

        /**
         * Turns green pixels blue while preserving transparency and other colors.
         *
         * @param sprite player sprite to recolor
         * @return a new image for the rival snake
         */
        private static Image recolor(Image sprite) {
            int width = (int) sprite.getWidth();
            int height = (int) sprite.getHeight();
            var result = new WritableImage(width, height);
            var source = sprite.getPixelReader();
            var destination = result.getPixelWriter();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    Color pixel = source.getColor(x, y);
                    if (pixel.getGreen() > pixel.getRed() && pixel.getGreen() > pixel.getBlue()) {
                        double shade = pixel.getGreen();
                        pixel = new Color(0.08 + shade * 0.17, 0.16 + shade * 0.43,
                                0.32 + shade * 0.65, pixel.getOpacity());
                    }
                    destination.setColor(x, y, pixel);
                }
            }
            return result;
        }
    }

    /** Canvas on which the board is drawn. */
    public Canvas gridCanvas;
    /** Drawing context for the board canvas. */
    public GraphicsContext gc;
    /** Heading for the loss result. */
    public Label gameOverLabel;
    /** Heading for the victory result. */
    public Label gameWonLabel;
    /** Score displayed below the board. */
    public Label scoreLabel;

    /** Game model that supplies visual state. */
    private final Game game;
    /** Scale applied to the unscaled layout. */
    private double renderScale = 1;
    /** Width of the most recently laid out viewport. */
    private double viewportWidth = -1;
    /** Height of the most recently laid out viewport. */
    private double viewportHeight = -1;
    /** Sprite rotation codes for corner cells. */
    private final int[][] turnArray;
    /** Coin shown on the board. */
    private Coin displayedCoin;
    /** Player snake shown on the board. */
    private Snake displayedSnake;
    /** Walls shown on the board. */
    private Obstacle displayedObstacle;
    /** Power-up pickup shown on the board, if present. */
    private PowerUpPickup displayedPickup;
    /** Wood frame behind the board and score footer. */
    private Region boardFrame;
    /** Wood frame behind the power-up panel. */
    private Region powerUpFrame;
    /** Sidebar for round objectives and power-up status. */
    private PowerUpPanel powerUpPanel;
    /** Overlay containing the pause menu. */
    private StackPane pauseMenu;
    /** Overlay containing the round result and actions. */
    private StackPane roundEndMenu;
    /** Elapsed gameplay time shown in Classic mode. */
    private Label classicTimer;
    /** Elapsed gameplay seconds reported by the controller. */
    private long classicElapsedSeconds;

    /**
     * Creates a view for the supplied game model.
     *
     * @param game game whose board and status to display
     */
    public GameView(Game game) {
        this.game = game;
        turnArray = new int[game.getWidth()][game.getHeight()];
    }

    /**
     * Calculates the unscaled game scene width.
     *
     * @param game game defining the board size
     * @return width including the panel, frames, and margins
     */
    static double preferredWidth(Game game) {
        return game.getWidth() * game.getMultiplier() + PANEL_GAP + PANEL_WIDTH
                + 4 * FRAME_WIDTH + 2 * VIEWPORT_PADDING;
    }

    /**
     * Calculates the unscaled game scene height.
     *
     * @param game game defining the board size
     * @return height including the footer, frame, and margins
     */
    static double preferredHeight(Game game) {
        return game.getHeight() * game.getMultiplier() + SCORE_HEIGHT + 2 * (FRAME_WIDTH + VIEWPORT_PADDING);
    }

    /**
     * Installs the board, status panel, and overlays in a scene.
     *
     * @param scene scene whose root will host the game
     * @param snek initial player snake
     * @param coin initial scoring coin
     */
    public void makeScene(Scene scene, Snake snek, Coin coin) {
        displayedSnake = snek;
        displayedCoin = coin;
        viewportWidth = -1;
        viewportHeight = -1;
        gridCanvas = new Canvas();
        gc = gridCanvas.getGraphicsContext2D();
        gc.setImageSmoothing(false);

        gameOverLabel = new Label("GAME OVER");
        gameOverLabel.setId("gameOverLabel");
        gameOverLabel.getStyleClass().add("game-menu-title");
        gameOverLabel.setVisible(false);
        gameWonLabel = new Label("YOU WON!");
        gameWonLabel.setId("gameWonLabel");
        gameWonLabel.getStyleClass().add("game-menu-title");
        gameWonLabel.setVisible(false);
        scoreLabel = new Label("Score: " + game.getScoreText());
        scoreLabel.setId("scoreLabel");
        boardFrame = createFrame("boardFrame");
        powerUpFrame = createFrame("powerUpFrame");
        powerUpPanel = new PowerUpPanel(game);
        pauseMenu = createMenuOverlay("pauseMenu");
        roundEndMenu = createMenuOverlay("roundEndMenu");

        Pane viewport = new Pane() {
            /** {@inheritDoc} */
            @Override
            protected void layoutChildren() {
                layoutBoard(getWidth(), getHeight());
            }
        };
        viewport.setPrefSize(preferredWidth(game), preferredHeight(game));
        viewport.setMinSize(0, 0);
        viewport.getStyleClass().add("jungle-game");
        viewport.getStylesheets().add(Main.gameStylesheet());
        viewport.getChildren().addAll(boardFrame, powerUpFrame, gridCanvas, scoreLabel, powerUpPanel);
        if (game.getMode() == GameMode.CLASSIC) {
            classicTimer = new Label("Time: " + formatTime(classicElapsedSeconds));
            classicTimer.setId("classicTimer");
            classicTimer.setAlignment(Pos.CENTER);
            viewport.getChildren().add(classicTimer);
        }
        viewport.getChildren().addAll(pauseMenu, roundEndMenu);
        for (Node child : viewport.getChildren()) {
            child.setManaged(false);
        }
        scoreLabel.setAlignment(Pos.CENTER);
        scene.setRoot(viewport);
        layoutBoard(scene.getWidth(), scene.getHeight());
    }

    /**
     * Creates a decorative wood frame that ignores mouse input.
     *
     * @param id node identifier for the frame
     * @return the configured frame
     */
    private static Region createFrame(String id) {
        Region frame = new Region();
        frame.setId(id);
        frame.getStyleClass().add("wood-frame");
        frame.setMouseTransparent(true);
        return frame;
    }

    /**
     * Centers and scales the game layout to fit the viewport.
     *
     * @param width available width in pixels
     * @param height available height in pixels
     */
    private void layoutBoard(double width, double height) {
        if (width <= 0 || height <= 0) {
            return;
        }

        if (width == viewportWidth && height == viewportHeight) {
            return;
        }
        viewportWidth = width;
        viewportHeight = height;

        // Calculates board's original pixel width and height, reserves space for score and stores the aspect ratio.
        double logicalWidth = game.getWidth() * game.getMultiplier();
        double logicalHeight = game.getHeight() * game.getMultiplier();
        double preferredWidth = preferredWidth(game);
        double preferredHeight = preferredHeight(game);
        renderScale = Math.min(width / preferredWidth, height / preferredHeight);
        double boardWidth = logicalWidth * renderScale;
        double boardHeight = logicalHeight * renderScale;
        double scoreHeight = SCORE_HEIGHT * renderScale;
        double frameWidth = FRAME_WIDTH * renderScale;
        double padding = VIEWPORT_PADDING * renderScale;
        double frameLeft = (width - preferredWidth * renderScale) / 2 + padding;
        double frameTop = (height - preferredHeight * renderScale) / 2 + padding;
        double left = frameLeft + frameWidth;
        double top = frameTop + frameWidth;
        double panelLeft = left + boardWidth + (PANEL_GAP + 2 * FRAME_WIDTH) * renderScale;

        double contentHeight = logicalHeight + SCORE_HEIGHT;
        double frameHeight = contentHeight + 2 * FRAME_WIDTH;
        layoutFrame(boardFrame, frameLeft, frameTop, logicalWidth + 2 * FRAME_WIDTH, frameHeight);
        layoutFrame(powerUpFrame, panelLeft - frameWidth, frameTop, PANEL_WIDTH + 2 * FRAME_WIDTH, frameHeight);

        // When enlarged or minimized, redraw the game board and reposition it.
        gridCanvas.setWidth(boardWidth);
        gridCanvas.setHeight(boardHeight);
        gridCanvas.relocate(left, top);
        scoreLabel.setStyle("-fx-font-size: " + 20 * renderScale + "px;");
        double footerTop = top + boardHeight;
        double scoreWidth = classicTimer == null ? boardWidth : boardWidth / 2;
        scoreLabel.resizeRelocate(left, footerTop, scoreWidth, scoreHeight);
        if (classicTimer != null) {
            classicTimer.setStyle(scoreLabel.getStyle());
            classicTimer.resizeRelocate(left + scoreWidth, footerTop, scoreWidth, scoreHeight);
        }
        powerUpPanel.resize(PANEL_WIDTH, contentHeight);
        powerUpPanel.getTransforms().setAll(new Scale(renderScale, renderScale));
        powerUpPanel.setLayoutX(panelLeft);
        powerUpPanel.setLayoutY(top);
        powerUpPanel.layout();
        pauseMenu.resizeRelocate(0, 0, width, height);
        roundEndMenu.resizeRelocate(0, 0, width, height);
        renderBoard();
    }

    /**
     * Positions a frame and scales its styling with the board.
     *
     * @param frame frame to lay out
     * @param left horizontal location in scene pixels
     * @param top vertical location in scene pixels
     * @param width unscaled frame width
     * @param height unscaled frame height
     */
    private void layoutFrame(Region frame, double left, double top, double width, double height) {
        frame.resizeRelocate(left, top, width, height);
        frame.getTransforms().setAll(new Scale(renderScale, renderScale));
    }

    /**
     * Creates an initially hidden overlay that supports Enter on its buttons.
     *
     * @param id node identifier for the overlay
     * @return the configured overlay
     */
    private static StackPane createMenuOverlay(String id) {
        StackPane overlay = new StackPane();
        overlay.setId(id);
        overlay.getStyleClass().add("game-menu-overlay");
        overlay.setVisible(false);
        overlay.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER && event.getTarget() instanceof Button button) {
                event.consume();
                button.fire();
            }
        });
        return overlay;
    }

    /**
     * Shows the pause menu and focuses Resume.
     *
     * @param resume action that returns to the current round
     * @param quit action that leaves the round
     */
    void showPauseMenu(Runnable resume, Runnable quit) {
        Label title = new Label("Paused");
        title.setId("title");
        showMenuOverlay(pauseMenu, title, MainMenuButton.create("resume", "Resume", resume),
                MainMenuButton.create("quit", "Quit", quit));
    }

    /** Hides the pause menu and returns focus to the game. */
    void hidePauseMenu() {
        hideMenuOverlay(pauseMenu);
    }

    /**
     * Shows the current round result and its restart and quit actions.
     *
     * @param newGame action that starts a fresh round
     * @param quit action that leaves the game
     */
    void showRoundEndMenu(Runnable newGame, Runnable quit) {
        boolean won = gameWonLabel.isVisible();
        Label result = won ? gameWonLabel : gameOverLabel;
        if (result.isVisible() && !roundEndMenu.isVisible()) {
            Label detail = new Label(won ? "Time taken: " + formatTime(classicElapsedSeconds)
                    : "Score: " + game.getScoreText());
            detail.setId("roundResultDetail");
            VBox heading = new VBox(6, result, detail);
            heading.setAlignment(Pos.CENTER);
            showMenuOverlay(roundEndMenu, heading, MainMenuButton.create("newGame", "New game", newGame),
                    MainMenuButton.create("quit", "Quit", quit));
        }
    }

    /**
     * Populates the overlay with a centered card and focuses its primary action.
     *
     * @param overlay overlay to display
     * @param heading heading content for the card
     * @param primary first action button
     * @param secondary second action button
     */
    private static void showMenuOverlay(StackPane overlay, Node heading, Button primary, Button secondary) {
        VBox card = new VBox(heading, primary, secondary);
        card.getStyleClass().addAll("game-menu-card", "wood-frame");
        card.setAlignment(Pos.CENTER);
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        overlay.getChildren().setAll(card);
        overlay.setVisible(true);
        primary.requestFocus();
    }

    /**
     * Removes an overlay's content and returns focus to its parent.
     *
     * @param overlay overlay to hide
     */
    private static void hideMenuOverlay(StackPane overlay) {
        overlay.setVisible(false);
        overlay.getChildren().clear();
        overlay.getParent().requestFocus();
    }

    /**
     * Updates the message shown after Shield absorbs a collision.
     *
     * @param blocked whether the shielded collision stopped movement
     */
    public void showShieldBlocked(boolean blocked) {
        powerUpPanel.setShieldBlocked(blocked);
    }

    /**
     * Sets the power-up to show on the next redraw.
     *
     * @param pickup pickup to display, or {@code null} to clear it
     */
    public void setPowerUpPickup(PowerUpPickup pickup) {
        displayedPickup = pickup;
    }

    /** Updates countdown and effect labels without redrawing the game board. */
    public void refreshStatus() {
        powerUpPanel.update();
    }

    /**
     * Toggles full-screen mode. The view lays out the board when the scene changes size.
     *
     * @param fullScreen whether the stage should be full screen
     * @param stage game window to update
     * @param obstacle current walls, retained for callers of this method
     * @param snek current snake, retained for callers of this method
     * @param coin current coin, retained for callers of this method
     */
    public void scaleToFullscreen(boolean fullScreen, Stage stage, Obstacle obstacle, Snake snek, Coin coin) {
        stage.setFullScreen(fullScreen);
    }

    /**
     * Stores the current game entities and redraws the board.
     *
     * @param coin current scoring coin
     * @param snek current player snake
     * @param obstacle current walls
     * @param gc drawing context argument retained for callers; the view uses its own
     * @param a unused flag retained for callers
     * @param b unused value retained for callers
     */
    public void drawGrid(Coin coin, Snake snek, Obstacle obstacle, GraphicsContext gc, boolean a, int b) {
        displayedCoin = coin;
        displayedSnake = snek;
        displayedObstacle = obstacle;
        renderBoard();
    }

    /** Draws the current board layers and updates the status panel. */
    private void renderBoard() {
        drawBackground();
        double cellSize = game.getMultiplier() * renderScale;
        drawSummerPreview(cellSize);
        boolean autumn = game.getMode() == GameMode.UNLIMITED && game.getSeason() == Season.AUTUMN;
        if (autumn) {
            for (Point crater : game.getAutumn().getCraterCells()) {
                drawCrater(crater, cellSize);
            }
        }
        Point coinPosition = displayedCoin.getPos();
        gc.drawImage(displayedCoin.getImage(), coinPosition.x * cellSize, coinPosition.y * cellSize,
                cellSize - 3 * renderScale, cellSize - 3 * renderScale);

        drawPowerUp(cellSize);
        powerUpPanel.update();

        List<Point> body = displayedSnake.getBody();
        for (int index = 0; index < body.size(); index++) {
            drawBody(displayedSnake, body, index);
        }
        drawHead(displayedSnake);
        if (game.getMode() == GameMode.UNLIMITED && game.getSeason() == Season.WINTER) {
            drawRival(game.getWinter());
        }

        if (displayedObstacle != null) {
            gc.setFill(displayedObstacle.getColor());
            for (Point point : displayedObstacle.getObstacles()) {
                gc.fillRect(point.x * cellSize, point.y * cellSize, cellSize, cellSize);
            }
        }
        if (autumn) {
            for (MeteorChallenge meteor : game.getAutumn().getMeteors()) {
                drawBarrage(meteor, false);
            }
            for (MeteorChallenge leaf : game.getAutumn().getLeaves()) {
                drawBarrage(leaf, true);
            }
        } else {
            drawBarrage(game.getMeteors(), false);
        }
    }

    /**
     * Marks the entire blocked cell so its edge stays apparent beneath an existing pickup.
     *
     * @param position grid cell containing the crater
     * @param cell scaled size of one cell in pixels
     */
    private void drawCrater(Point position, double cell) {
        double x = position.x * cell;
        double y = position.y * cell;
        gc.setFill(CRATER_GROUND);
        gc.fillRect(x, y, cell, cell);
        gc.setFill(CRATER_RIM);
        gc.fillPolygon(new double[]{x + .28 * cell, x + .68 * cell, x + .90 * cell, x + .90 * cell,
                        x + .68 * cell, x + .30 * cell, x + .10 * cell, x + .10 * cell},
                new double[]{y + .13 * cell, y + .13 * cell, y + .30 * cell, y + .62 * cell,
                        y + .82 * cell, y + .82 * cell, y + .62 * cell, y + .32 * cell}, 8);
        gc.fillRect(x + .16 * cell, y + .83 * cell, .10 * cell, .10 * cell);
        gc.fillRect(x + .83 * cell, y + .74 * cell, .09 * cell, .09 * cell);
        gc.setFill(CRATER_HOLLOW);
        gc.fillOval(x + .24 * cell, y + .28 * cell, .52 * cell, .40 * cell);
    }

    /** Draws the board artwork for the current season or Classic difficulty. */
    private void drawBackground() {
        gc.setFill(game.getColor());
        double width = gridCanvas.getWidth();
        double height = gridCanvas.getHeight();
        gc.fillRect(0, 0, width, height);
        Season artwork = game.getMode() == GameMode.UNLIMITED ? game.getSeason()
                : switch (game.getDifficulty()) {
                    case 'E' -> Season.SPRING;
                    case 'H' -> Season.WINTER;
                    default -> Season.AUTUMN;
                };
        Image background = switch (artwork) {
            case SPRING -> SpringBackground.IMAGE;
            case SUMMER -> SummerBackground.IMAGE;
            case AUTUMN -> AutumnBackground.IMAGE;
            case WINTER -> WinterBackground.IMAGE;
        };
        gc.drawImage(background, 0, 0, width, height);
    }

    /**
     * Draws the current pickup and any score multiplier label.
     *
     * @param cellSize scaled size of one cell in pixels
     */
    private void drawPowerUp(double cellSize) {
        if (displayedPickup != null) {
            Image icon = powerUpPanel.imageFor(displayedPickup.getType());
            Point position = displayedPickup.getPos();
            double iconScale = cellSize / Math.max(icon.getWidth(), icon.getHeight());
            double iconWidth = icon.getWidth() * iconScale;
            double iconHeight = icon.getHeight() * iconScale;
            gc.drawImage(icon, position.x * cellSize + (cellSize - iconWidth) / 2,
                    position.y * cellSize + (cellSize - iconHeight) / 2, iconWidth, iconHeight);
            double scoreFactor = displayedPickup.getType().getScoreMultiplier();
            if (scoreFactor > 1) {
                gc.setFill(Color.web("#19271e"));
                gc.fillRect(position.x * cellSize, (position.y + 0.55) * cellSize,
                        cellSize, cellSize * 0.45);
                gc.setFill(Color.WHITE);
                gc.setFont(javafx.scene.text.Font.font("SF Pixelate", cellSize * 0.36));
                gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
                gc.fillText(String.format(java.util.Locale.ROOT, "%.1fx", scoreFactor),
                        (position.x + 0.5) * cellSize, (position.y + 0.93) * cellSize);
            }
        }
    }

    /**
     * Marks future walls below sprites while their cells are pending.
     *
     * @param cellSize scaled size of one cell in pixels
     */
    private void drawSummerPreview(double cellSize) {
        if (game.getMode() != GameMode.UNLIMITED || game.getSeason() != Season.SUMMER) {
            return;
        }
        gc.save();
        gc.setFill(Color.color(0.72, 0.74, 0.76, 0.35));
        gc.setStroke(Color.web("#a5a9ad"));
        gc.setLineWidth(Math.max(1, renderScale));
        gc.setLineDashes(3 * renderScale, 2 * renderScale);
        for (Point cell : game.getSummer().getPendingCells()) {
            double x = cell.x * cellSize;
            double y = cell.y * cellSize;
            gc.fillRect(x, y, cellSize, cellSize);
            gc.strokeRect(x + renderScale, y + renderScale,
                    cellSize - 2 * renderScale, cellSize - 2 * renderScale);
        }
        gc.restore();
    }
    /**
     * Draws a landing warning, falling projectile, or impact for a barrage.
     *
     * @param barrage hazard and its current phase
     * @param leaf whether to use leaf visuals instead of meteor visuals
     */
    private void drawBarrage(MeteorChallenge barrage, boolean leaf) {
        Point target = barrage.getTarget();
        if (!barrage.isEnabled() || target == null) {
            return;
        }

        double cell = game.getMultiplier() * renderScale;
        double x = target.x * cell;
        double y = target.y * cell;
        gc.save();
        if (barrage.getPhase() == MeteorChallenge.Phase.WARNING) {
            gc.setFill(leaf ? Color.color(0.63, 0.16, 0.33, 0.28) : Color.color(1, 0.65, 0, 0.3));
            gc.fillRect(x, y, cell, cell);
            gc.setStroke(Color.web(leaf ? "#93294a" : "#b96b09"));
            gc.setLineWidth(Math.max(1, 1.5 * renderScale));
            gc.setLineDashes(3 * renderScale, 2 * renderScale);
            gc.strokeRect(x + renderScale, y + renderScale,
                    cell - 2 * renderScale, cell - 2 * renderScale);
            if (leaf) {
                drawLeaf(x + cell / 2, y + cell / 2, cell * 0.52, 45, Color.web("#a83b57"));
            } else {
                gc.setFill(Color.web("#a04b00"));
                gc.setFont(javafx.scene.text.Font.font("SF Pixelate", cell * 0.7));
                gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
                gc.fillText("!", x + cell / 2, y + cell * 0.8);
            }
            // Leave time for the marker before the projectile appears, even with shorter warnings.
            double fallSeconds = Math.min(0.8, barrage.getWarningSeconds() * 0.8);
            if (barrage.getRemainingSeconds() <= fallSeconds) {
                double fallProgress = 1 - barrage.getRemainingSeconds() / fallSeconds;
                double fallY = y + cell / 2 - (1 - fallProgress) * cell * 4;
                if (leaf) {
                    drawLeaf(x + cell / 2, fallY, cell * 0.74, 115 + 130 * fallProgress,
                            Color.web("#c64246"));
                } else {
                    drawFallingMeteor(x, fallY, cell);
                }
            }
        } else if (barrage.getPhase() == MeteorChallenge.Phase.IMPACT) {
            if (leaf) {
                gc.setFill(Color.web("#9a3152"));
                gc.fillRect(x, y, cell, cell);
                drawLeaf(x + cell / 2, y + cell / 2, cell * 0.85, 38, Color.web("#ffd27f"));
            } else {
                gc.setFill(Color.web("#f26124"));
                gc.fillRect(x, y, cell, cell);
                gc.setFill(Color.web("#ffc740"));
                gc.fillOval(x + cell * 0.1, y + cell * 0.1, cell * 0.8, cell * 0.8);
                gc.setFill(Color.web("#fff3ab"));
                gc.fillRect(x + cell * 0.3, y + cell * 0.3, cell * 0.4, cell * 0.4);
            }
        }
        gc.restore();
    }

    /**
     * Draws a falling rock and its trail.
     *
     * @param x left edge of the target cell in pixels
     * @param y vertical center of the falling rock in pixels
     * @param cell scaled size of one cell in pixels
     */
    private void drawFallingMeteor(double x, double y, double cell) {
        gc.setFill(Color.web("#ff9b29"));
        gc.fillRect(x + cell * 0.4, y - cell, cell * 0.2, cell);
        gc.setFill(Color.web("#72503d"));
        gc.fillOval(x + cell * 0.22, y - cell * 0.28, cell * 0.56, cell * 0.56);
        gc.setFill(Color.web("#bc865a"));
        gc.fillRect(x + cell * 0.32, y - cell * 0.15, cell * 0.18, cell * 0.18);
    }

    /**
     * Draws a leaf marker or projectile around the supplied center.
     *
     * @param x horizontal center in pixels
     * @param y vertical center in pixels
     * @param size leaf size in pixels
     * @param rotation clockwise rotation in degrees
     * @param color leaf fill color
     */
    private void drawLeaf(double x, double y, double size, double rotation, Color color) {
        gc.save();
        gc.translate(x, y);
        gc.rotate(rotation);
        gc.scale(size, size);
        gc.setFill(color);
        gc.fillPolygon(new double[]{0, .22, .33, .22, 0, -.22, -.33, -.22},
                new double[]{-.5, -.25, .01, .23, .38, .23, .01, -.25}, 8);
        gc.setStroke(Color.web("#73352d"));
        gc.setLineWidth(.075);
        gc.setLineDashes();
        gc.strokeLine(0, -.30, 0, .48);
        gc.restore();
    }

    /**
     * Draws the Winter rival with its own colors and segment rotations.
     *
     * @param winter Winter state containing the rival's position and direction
     */
    private void drawRival(WinterChallenge winter) {
        Point head = winter.getHead();
        if (head == null) {
            return;
        }
        List<Point> body = winter.getBody();
        for (int index = 0; index < body.size(); index++) {
            Point segment = body.get(index);
            Point next = index + 1 < body.size() ? body.get(index + 1) : head;
            if (index == 0) {
                drawSprite(RivalSprites.TAIL, segment, tailRotation(segment, next));
                continue;
            }
            Point previous = body.get(index - 1);
            if (previous.x == next.x || previous.y == next.y) {
                drawSprite(RivalSprites.BODY, segment, previous.x == next.x ? 0 : 270);
            } else {
                int horizontal = previous.y == segment.y ? previous.x : next.x;
                int vertical = previous.x == segment.x ? previous.y : next.y;
                int rotation = horizontal < segment.x ? 0 : 270;
                if (vertical < segment.y) {
                    rotation = horizontal < segment.x ? 90 : 180;
                }
                drawSprite(RivalSprites.TURN, segment, rotation);
            }
        }
        drawSprite(RivalSprites.HEAD, head, winter.getSnakeDir());
    }

    /**
     * Draws the player's head using its current direction.
     *
     * @param snek player snake whose head to draw
     */
    private void drawHead(Snake snek) {
        drawSprite(imageHead, snek.getHead(), snek.getSnakeDir());
    }

    /**
     * Draws the appropriate sprite for one player body segment.
     *
     * @param snek player snake supplying the head direction
     * @param body body cells ordered from tail to neck
     * @param index index of the segment to draw
     */
    private void drawBody(Snake snek, List<Point> body, int index) {
        Point point = body.get(index);
        if (body.size() <= 1) {
            drawSprite(imageTail, point, snek.getSnakeDir());
        } else if (index == 0) {
            drawSprite(imageTail, point, tailRotation(point, body.get(1)));
        } else if (turnArray[point.x][point.y] != 0) {
            drawSprite(imageTurn, point, 90 * turnArray[point.x][point.y]);
        } else {
            int angle = point.y == body.get(index - 1).y ? 270 : 0;
            drawSprite(imageBody, point, angle);
        }
    }

    /**
     * Draws a cell-sized sprite rotated about the cell center.
     *
     * @param image sprite to draw
     * @param point grid cell where the sprite belongs
     * @param angle clockwise rotation in degrees
     */
    private void drawSprite(Image image, Point point, int angle) {
        double cellSize = game.getMultiplier() * renderScale;
        gc.save();
        gc.translate((point.x + 0.5) * cellSize, (point.y + 0.5) * cellSize);
        gc.rotate(angle);
        gc.drawImage(image, -cellSize / 2, -cellSize / 2, cellSize, cellSize);
        gc.restore();
    }

    /**
     * Orients the tail toward its neighboring segment, including across a wrapped edge.
     *
     * @param tail grid cell of the tail
     * @param next grid cell of the segment ahead of the tail
     * @return clockwise rotation in degrees
     */
    private int tailRotation(Point tail, Point next) {
        if (tail.x == next.x) { //Check if two cells are same column (aka a vertical connection)
            int rowDifference = next.y - tail.y; // Check for vertical direction difference
            boolean pointsUp = rowDifference == -1 || rowDifference == game.getHeight() - 1;
            return pointsUp ? 0 : 180; // If either of these conditions are true, the snake is pointing up, otherwise it is pointing down
        }

        int columnDifference = next.x - tail.x; // Check for horizontal direction difference
        boolean pointsLeft = columnDifference == -1 || columnDifference == game.getWidth() - 1;
        return pointsLeft ? 270 : 90; // If either of these conditions are true, the snake is pointing left, otherwise it is pointing right
    }

    /**
     * Clears a recorded corner at the supplied cell.
     *
     * @param position grid cell whose rotation should be cleared
     */
    public void clearTurnAt(Point position) {
        turnArray[position.x][position.y] = 0;
    }

    /** Clears the saved corner rotations for a new round. */
    public void resetTurns() {
        for (int[] column : turnArray) {
            Arrays.fill(column, 0);
        }
    }

    /**
     * Records the corner sprite rotation at the player's head when steering changes.
     *
     * @param snek player snake whose current head cell marks the corner
     * @param previousKey previous direction key
     * @param key new direction key
     */
    public void turnDir(Snake snek, KeyCode previousKey, KeyCode key) {
        if ((previousKey == KeyCode.LEFT && key == KeyCode.UP) || (previousKey == KeyCode.DOWN && key == KeyCode.RIGHT)) {
            turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 2;
        } else if ((previousKey == KeyCode.LEFT && key == KeyCode.DOWN) || (previousKey == KeyCode.UP && key == KeyCode.RIGHT)) {
            turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 3;
        } else if ((previousKey == KeyCode.RIGHT && key == KeyCode.UP) || (previousKey == KeyCode.DOWN && key == KeyCode.LEFT)) {
            turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 1;
        } else if ((previousKey == KeyCode.UP && key == KeyCode.LEFT) || (previousKey == KeyCode.RIGHT && key == KeyCode.DOWN)) {
            turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 4;
        } else turnArray[(int) snek.getHead().getX()][(int) snek.getHead().getY()] = 0;
    }

    /**
     * Updates the loss heading for a collision, timeout, or rival victory.
     *
     * @param snek player snake whose death state is checked
     */
    public void gameOver(Snake snek) {
        boolean timedOut = game.getMode() == GameMode.UNLIMITED
                && game.getSeason() == Season.SPRING && game.getSpring().isExpired();
        boolean rivalWon = game.getMode() == GameMode.UNLIMITED
                && game.getSeason() == Season.WINTER && game.getWinter().hasLost();
        gameOverLabel.setText(timedOut ? "TIME UP" : rivalWon ? "RIVAL WINS" : "GAME OVER");
        gameOverLabel.setVisible(snek.getDead() || timedOut || rivalWon);
        hideRoundEndMenuIfCleared();
    }

    /** Updates the victory heading from the game model. */
    public void gameWon() {
        gameWonLabel.setVisible(game.gameWon());
        hideRoundEndMenuIfCleared();
    }

    /** Hides the result overlay when neither result heading is active. */
    private void hideRoundEndMenuIfCleared() {
        if (roundEndMenu.isVisible() && !gameOverLabel.isVisible() && !gameWonLabel.isVisible()) {
            hideMenuOverlay(roundEndMenu);
        }
    }

    /** Refreshes the score displayed below the board. */
    public void updateScoreLabel() {
        scoreLabel.setText("Score: " + game.getScoreText());
    }

    /**
     * Stores the elapsed time and updates the Classic timer if visible.
     *
     * @param elapsedSeconds whole seconds of active gameplay
     */
    void updateClassicTimer(long elapsedSeconds) {
        classicElapsedSeconds = elapsedSeconds;
        if (classicTimer != null) {
            classicTimer.setText("Time: " + formatTime(elapsedSeconds));
        }
    }

    /**
     * Formats elapsed gameplay time in minutes and seconds.
     *
     * @param elapsedSeconds whole seconds of active gameplay
     * @return formatted time with at least two digits for each field
     */
    private static String formatTime(long elapsedSeconds) {
        return String.format(Locale.ROOT, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60);
    }

}
