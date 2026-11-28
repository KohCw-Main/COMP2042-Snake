package com.comp2042;

import java.awt.Point;
import java.util.HashSet;

import org.junit.jupiter.api.Test;

import static com.comp2042.WinterChallenge.MoveResult.*;
import static org.junit.jupiter.api.Assertions.*;

class WinterChallengeTest {
    private final Obstacle obstacles = new Obstacle(8, 8);
    private final Snake player = new Snake(8, 8, false, obstacles, Game.UNLIMITED_SNAKE_LENGTH);
    private final WinterChallenge winter = new WinterChallenge(8, 8);

    @Test
    void rivalSpawnsAwayFromThePlayerAndReturnsIndependentPositions() {
        obstacles.getObstacles().add(new Point(0, 0));

        assertTrue(winter.activate(player, obstacles));

        var occupied = new HashSet<>(player.getBody());
        occupied.add(player.getHead());
        occupied.addAll(obstacles.getObstacles());
        var rival = winter.getOccupiedCells();
        assertEquals(Game.UNLIMITED_SNAKE_LENGTH, rival.size());
        assertEquals(rival.size(), new HashSet<>(rival).size());
        assertTrue(rival.stream().noneMatch(occupied::contains));
        assertTrue(winter.getHead().distance(player.getHead()) >= 4);
        Point originalHead = winter.getHead();
        rival.getLast().setLocation(100, 100);
        winter.getHead().setLocation(100, 100);
        assertEquals(originalHead, winter.getHead());
    }

    @Test
    void rivalReachesTheCoinAroundAWallWithoutGrowingBeyondThePlayerLength() {
        assertTrue(winter.activate(player, obstacles));
        Point coin = new Point(3, 0);
        assertEquals(MOVED, winter.move(coin, player, obstacles));
        assertEquals(new Point(1, 0), winter.getHead());
        obstacles.getObstacles().add(new Point(2, 0));

        for (int move = 0; move < 3; move++) {
            assertEquals(MOVED, winter.move(coin, player, obstacles));
            assertFalse(obstacles.getObstacles().contains(winter.getHead()));
        }
        assertEquals(COLLECTED_COIN, winter.move(coin, player, obstacles));
        assertEquals(coin, winter.getHead());
        assertEquals(1, winter.getRivalCoins());
        assertEquals(Game.UNLIMITED_SNAKE_LENGTH, winter.getOccupiedCells().size());
    }

    @Test
    void rivalTakesAnAlternateRouteWhenThePlayerStandsInTheWay() {
        advanceRivalToTopRow();
        movePlayerToTopRow();

        assertEquals(MOVED, winter.move(new Point(3, 0), player, obstacles));
        assertEquals(new Point(1, 1), winter.getHead());
    }

    @Test
    void hittingThePlayerReportsCollisionWithoutOverlappingThem() {
        advanceRivalToTopRow();
        movePlayerToTopRow();
        obstacles.getObstacles().add(new Point(1, 1));
        var rivalBefore = winter.getOccupiedCells();

        assertEquals(HIT_PLAYER, winter.move(new Point(3, 0), player, obstacles));
        assertEquals(rivalBefore, winter.getOccupiedCells());
        assertEquals(0, winter.getRivalCoins());
    }

    @Test
    void raceEndsOnlyAtTheRequiredLeadAndStartsFreshEachWinter() {
        assertTrue(winter.activate(player, obstacles));
        assertEquals(COLLECTED_COIN, winter.move(new Point(1, 0), player, obstacles));
        assertFalse(winter.hasLost());
        for (int coin = 0; coin < WinterChallenge.WINNING_LEAD; coin++) {
            winter.recordPlayerCoin();
        }
        assertFalse(winter.isComplete());
        winter.recordPlayerCoin();
        assertTrue(winter.isComplete());
        assertFalse(winter.isActive());

        winter.reset();
        assertEquals(0, winter.getPlayerCoins());
        assertEquals(0, winter.getRivalCoins());
        assertFalse(winter.isComplete());
        assertFalse(winter.hasLost());
        assertTrue(winter.getOccupiedCells().isEmpty());
        assertTrue(winter.activate(player, obstacles));
        winter.recordPlayerCoin();
        assertEquals(COLLECTED_COIN, winter.move(new Point(1, 0), player, obstacles));
        assertEquals(COLLECTED_COIN, winter.move(new Point(2, 0), player, obstacles));
        assertFalse(winter.hasLost());
        assertEquals(COLLECTED_COIN, winter.move(new Point(3, 0), player, obstacles));
        assertTrue(winter.hasLost());
        assertFalse(winter.isActive());
    }

    private void advanceRivalToTopRow() {
        assertTrue(winter.activate(player, obstacles));
        assertEquals(MOVED, winter.move(new Point(3, 0), player, obstacles));
        assertEquals(new Point(1, 0), winter.getHead());
    }

    private void movePlayerToTopRow() {
        for (char direction : new char[]{'L', 'L', 'U', 'U', 'U', 'U'}) {
            assertTrue(player.tryMove(direction, null));
            player.ateCoin(new Point(-1, -1));
        }
        assertEquals(new Point(2, 0), player.getHead());
    }
}
