package nangorblast.model.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PositionTest {

    @Test
    void moveFollowsDirection() {
        Position p = new Position(3, 3);
        assertEquals(new Position(3, 2), p.move(Direction.UP));
        assertEquals(new Position(3, 4), p.move(Direction.DOWN));
        assertEquals(new Position(2, 3), p.move(Direction.LEFT));
        assertEquals(new Position(5, 3), p.move(Direction.RIGHT, 2));
    }

    @Test
    void manhattanDistance() {
        assertEquals(5, new Position(1, 1).manhattanDistance(new Position(4, 3)));
    }
}
