package com.comp2042;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class GameTest {
    private final Game game = new Game(20, 20, true, 'N');

    @Test
    void accumulatesDisplayedPoints() { // Checks scoring system, check displayed score
        assertEquals(0, game.getScorePoints());

        game.addPoints(5);
        game.addPoints(15);

        assertEquals(20, game.getScorePoints());
    }

    @Test
    void winsAfter398PickupsOnAnEmptyBoard() { // Check win condition for 2 cases, with or without obstacles enabled
        assertWinOnPickup(398);
    }

    @Test
    void subtractsOneRequiredPickupPerObstacle() {
        game.decMaxScore(10);

        assertWinOnPickup(388);
    }

    @Test
    void resetClearsBothScoresAndRestoresTheWinTarget() { // Check if new game resets and initialize all values correctly
        game.decMaxScore(10);
        recordPickups(3);
        game.addPoints(15);

        game.resetScore();

        assertEquals(0, game.getScorePoints());
        assertWinOnPickup(398);
    }

    private void assertWinOnPickup(int target) {
        for (int pickups = 0; pickups < target - 1; pickups++) {
            assertFalse(game.gameWon(), "Won early after " + pickups + " pickups");
            game.incScore();
        }
        assertFalse(game.gameWon(), "Won one pickup early");
        game.incScore();
        assertTrue(game.gameWon(), "Expected to win after " + target + " pickups");
    }

    private void recordPickups(int count) {
        for (int pickup = 0; pickup < count; pickup++) {
            game.incScore();
        }
    }
}
