package com.orbitfoundry.visualization;

import com.orbitfoundry.math.Vector2D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrajectoryTest {

    @Test
    void newTrajectoryStartsEmpty() {
        Trajectory trajectory = new Trajectory(100);

        assertEquals(0, trajectory.size());
        assertEquals(100, trajectory.getMaximumPoints());
    }

    @Test
    void pointsCanBeAdded() {
        Trajectory trajectory = new Trajectory(10);

        trajectory.addPoint(new Vector2D(1.0, 2.0));
        trajectory.addPoint(new Vector2D(3.0, 4.0));

        assertEquals(2, trajectory.size());
    }

    @Test
    void trajectoryNeverExceedsMaximumCapacity() {
        Trajectory trajectory = new Trajectory(3);

        trajectory.addPoint(new Vector2D(1.0, 0.0));
        trajectory.addPoint(new Vector2D(2.0, 0.0));
        trajectory.addPoint(new Vector2D(3.0, 0.0));
        trajectory.addPoint(new Vector2D(4.0, 0.0));

        assertEquals(3, trajectory.size());
    }

    @Test
    void oldestPointIsDiscardedWhenCapacityIsReached() {
        Trajectory trajectory = new Trajectory(3);

        trajectory.addPoint(new Vector2D(1.0, 0.0));
        trajectory.addPoint(new Vector2D(2.0, 0.0));
        trajectory.addPoint(new Vector2D(3.0, 0.0));
        trajectory.addPoint(new Vector2D(4.0, 0.0));

        Vector2D firstRemaining =
                trajectory.getPoints().iterator().next();

        assertEquals(2.0, firstRemaining.getX(), 1e-9);
    }

    @Test
    void clearRemovesAllPoints() {
        Trajectory trajectory = new Trajectory(10);

        trajectory.addPoint(new Vector2D(1.0, 2.0));
        trajectory.addPoint(new Vector2D(3.0, 4.0));

        trajectory.clear();

        assertEquals(0, trajectory.size());
    }

    @Test
    void invalidCapacityIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Trajectory(1)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Trajectory(0)
        );
    }

    @Test
    void nullPointIsRejected() {
        Trajectory trajectory = new Trajectory(10);

        assertThrows(
                IllegalArgumentException.class,
                () -> trajectory.addPoint(null)
        );
    }
}