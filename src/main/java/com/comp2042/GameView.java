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

public class GameView {
    public static final double SCORE_HEIGHT = 40;
    public static final double PANEL_WIDTH = 180;
    public static final double PANEL_GAP = 16;
    static final double FRAME_WIDTH = 9;
    static final double VIEWPORT_PADDING = 12;
    private static final Image imageHead = new Image("resources/views/res/snakehead.png");
    private static final Image imageBody = new Image("resources/views/res/snakebody.png");
    private static final Image imageTurn = new Image("resources/views/res/snaketurnleft.png");
    private static final Image imageTail = new Image("resources/views/res/snaketail.png");
    private static final Color CRATER_GROUND = Color.web("#49382f");
    private static final Color CRATER_RIM = Color.web("#9a7b63");
    private static final Color CRATER_HOLLOW = Color.web("#2a211e");

    private static final class SpringBackground {
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/spring.png", 1024, 1024, true, true);
    }

    private static final class SummerBackground {
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/summer.png", 1024, 1024, true, true);
    }

    private static final class AutumnBackground {
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/autumn.png", 1024, 1024, true, true);
    }

    private static final class WinterBackground {
        private static final Image IMAGE = new Image(
                "resources/views/res/seasons/winter.png", 1024, 1024, true, true);
    }

    private static final class RivalSprites {
        private static final Image HEAD = recolor(imageHead);
        private static final Image BODY = recolor(imageBody);
        private static final Image TURN = recolor(imageTurn);
        private static final Image TAIL = recolor(imageTail);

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

    public Canvas gridCanvas;
    public GraphicsContext gc;
    public Label gameOverLabel;
    public Label gameWonLabel;
    public Label scoreLabel;

    private final Game game;
    private double renderScale = 1;
    private double viewportWidth = -1;
    private double viewportHeight = -1;
    private final int[][] turnArray;
    private Coin displayedCoin;
    private Snake displayedSnake;
    private Obstacle displayedObstacle;
    private PowerUpPickup displayedPickup;
    private Region boardFrame;
    private Region powerUpFrame;
    private PowerUpPanel powerUpPanel;
    private StackPane pauseMenu;
    private StackPane roundEndMenu;
    private Label classicTimer;
    private long classicElapsedSeconds;

    public GameView(Game game) {
        this.game = game;
        turnArray = new int[game.getWidth()][game.getHeight()];
    }

    static double preferredWidth(Game game) {
        return game.getWidth() * game.getMultiplier() + PANEL_GAP + PANEL_WIDTH
                + 4 * FRAME_WIDTH + 2 * VIEWPORT_PADDING;
    }

    static double preferredHeight(Game game) {
        return game.getHeight() * game.getMultiplier() + SCORE_HEIGHT + 2 * (FRAME_WIDTH + VIEWPORT_PADDING);
    }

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
            @Override
            protected void layoutChildren() {
                layoutBoard(getWidth(), getHeight());
            }
        };
        viewport.setPrefSize(preferredWidth(game), preferredHeight(game));
        viewport.setMinSize(0, 0);
        viewport.getStyleClass().add("jungle-game");
        viewport.getStylesheets().add(
                Main.class.getResource("/resources/views/styling.css").toExternalForm());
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

    private static Region createFrame(String id) {
        Region frame = new Region();
        frame.setId(id);
        frame.getStyleClass().add("wood-frame");
        frame.setMouseTransparent(true);
        return frame;
    }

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

    private void layoutFrame(Region frame, double left, double top, double width, double height) {
        frame.resizeRelocate(left, top, width, height);
        frame.getTransforms().setAll(new Scale(renderScale, renderScale));
    }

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

    void showPauseMenu(Runnable resume, Runnable quit) {
        Label title = new Label("Paused");
        title.setId("title");
        showMenuOverlay(pauseMenu, title, MainMenuButton.create("resume", "Resume", resume),
                MainMenuButton.create("quit", "Quit", quit));
    }

    void hidePauseMenu() {
        hideMenuOverlay(pauseMenu);
    }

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

    private static void showMenuOverlay(StackPane overlay, Node heading, Button primary, Button secondary) {
        VBox card = new VBox(heading, primary, secondary);
        card.getStyleClass().addAll("game-menu-card", "wood-frame");
        card.setAlignment(Pos.CENTER);
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        overlay.getChildren().setAll(card);
        overlay.setVisible(true);
        primary.requestFocus();
    }

    private static void hideMenuOverlay(StackPane overlay) {
        overlay.setVisible(false);
        overlay.getChildren().clear();
        overlay.getParent().requestFocus();
    }

    public void showShieldBlocked(boolean blocked) {
        powerUpPanel.setShieldBlocked(blocked);
    }

    public void setPowerUpPickup(PowerUpPickup pickup) {
        displayedPickup = pickup;
    }

    /** Updates countdown and effect labels without redrawing the game board. */
    public void refreshStatus() {
        powerUpPanel.update();
    }

    public void scaleToFullscreen(boolean fullScreen, Stage stage, Obstacle obstacle, Snake snek, Coin coin) {
        stage.setFullScreen(fullScreen);
    }

    public void drawGrid(Coin coin, Snake snek, Obstacle obstacle, GraphicsContext gc, boolean a, int b) {
        displayedCoin = coin;
        displayedSnake = snek;
        displayedObstacle = obstacle;
        renderBoard();
    }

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

    /** Marks the entire blocked cell so its edge stays apparent beneath an existing pickup. */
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

    /** Marks future walls below sprites; pending cells remain marked until safe to place. */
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

    private void drawFallingMeteor(double x, double y, double cell) {
        gc.setFill(Color.web("#ff9b29"));
        gc.fillRect(x + cell * 0.4, y - cell, cell * 0.2, cell);
        gc.setFill(Color.web("#72503d"));
        gc.fillOval(x + cell * 0.22, y - cell * 0.28, cell * 0.56, cell * 0.56);
        gc.setFill(Color.web("#bc865a"));
        gc.fillRect(x + cell * 0.32, y - cell * 0.15, cell * 0.18, cell * 0.18);
    }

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

    private void drawHead(Snake snek) {
        drawSprite(imageHead, snek.getHead(), snek.getSnakeDir());
    }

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

    private void drawSprite(Image image, Point point, int angle) {
        double cellSize = game.getMultiplier() * renderScale;
        gc.save();
        gc.translate((point.x + 0.5) * cellSize, (point.y + 0.5) * cellSize);
        gc.rotate(angle);
        gc.drawImage(image, -cellSize / 2, -cellSize / 2, cellSize, cellSize);
        gc.restore();
    }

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

    public void clearTurnAt(Point position) {
        turnArray[position.x][position.y] = 0;
    }

    public void resetTurns() {
        for (int[] column : turnArray) {
            Arrays.fill(column, 0);
        }
    }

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

    public void gameOver(Snake snek) {
        boolean timedOut = game.getMode() == GameMode.UNLIMITED
                && game.getSeason() == Season.SPRING && game.getSpring().isExpired();
        boolean rivalWon = game.getMode() == GameMode.UNLIMITED
                && game.getSeason() == Season.WINTER && game.getWinter().hasLost();
        gameOverLabel.setText(timedOut ? "TIME UP" : rivalWon ? "RIVAL WINS" : "GAME OVER");
        gameOverLabel.setVisible(snek.getDead() || timedOut || rivalWon);
        hideRoundEndMenuIfCleared();
    }

    public void gameWon() {
        gameWonLabel.setVisible(game.gameWon());
        hideRoundEndMenuIfCleared();
    }

    private void hideRoundEndMenuIfCleared() {
        if (roundEndMenu.isVisible() && !gameOverLabel.isVisible() && !gameWonLabel.isVisible()) {
            hideMenuOverlay(roundEndMenu);
        }
    }

    public void updateScoreLabel() {
        scoreLabel.setText("Score: " + game.getScoreText());
    }

    void updateClassicTimer(long elapsedSeconds) {
        classicElapsedSeconds = elapsedSeconds;
        if (classicTimer != null) {
            classicTimer.setText("Time: " + formatTime(elapsedSeconds));
        }
    }

    private static String formatTime(long elapsedSeconds) {
        return String.format(Locale.ROOT, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60);
    }

}
