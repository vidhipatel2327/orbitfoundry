package com.orbitfoundry.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Vector2DTest {

    private static final double EPSILON = 1e-9;

    @Test
    void addCombinesVectorComponents() {
        Vector2D first = new Vector2D(3.0, 4.0);
        Vector2D second = new Vector2D(2.0, -1.0);

        Vector2D result = first.add(second);

        assertEquals(5.0, result.getX(), EPSILON);
        assertEquals(3.0, result.getY(), EPSILON);
    }

    @Test
    void subtractCalculatesComponentDifference() {
        Vector2D first = new Vector2D(5.0, 7.0);
        Vector2D second = new Vector2D(2.0, 3.0);

        Vector2D result = first.subtract(second);

        assertEquals(3.0, result.getX(), EPSILON);
        assertEquals(4.0, result.getY(), EPSILON);
    }

    @Test
    void multiplyScalesBothComponents() {
        Vector2D vector = new Vector2D(3.0, -4.0);

        Vector2D result = vector.multiply(2.0);

        assertEquals(6.0, result.getX(), EPSILON);
        assertEquals(-8.0, result.getY(), EPSILON);
    }

    @Test
    void divideScalesBothComponents() {
        Vector2D vector = new Vector2D(10.0, 20.0);

        Vector2D result = vector.divide(2.0);

        assertEquals(5.0, result.getX(), EPSILON);
        assertEquals(10.0, result.getY(), EPSILON);
    }

    @Test
    void divideByZeroThrowsException() {
        Vector2D vector = new Vector2D(10.0, 20.0);

        assertThrows(
                IllegalArgumentException.class,
                () -> vector.divide(0.0)
        );
    }

    @Test
    void magnitudeUsesPythagoreanTheorem() {
        Vector2D vector = new Vector2D(3.0, 4.0);

        assertEquals(5.0, vector.magnitude(), EPSILON);
    }

    @Test
    void normalizeProducesUnitVector() {
        Vector2D vector = new Vector2D(3.0, 4.0);

        Vector2D normalized = vector.normalize();

        assertEquals(0.6, normalized.getX(), EPSILON);
        assertEquals(0.8, normalized.getY(), EPSILON);
        assertEquals(1.0, normalized.magnitude(), EPSILON);
    }

    @Test
    void normalizeZeroVectorReturnsZeroVector() {
        Vector2D vector = new Vector2D(0.0, 0.0);

        Vector2D normalized = vector.normalize();

        assertEquals(0.0, normalized.getX(), EPSILON);
        assertEquals(0.0, normalized.getY(), EPSILON);
    }

    @Test
    void distanceToCalculatesDistanceBetweenVectors() {
        Vector2D first = new Vector2D(1.0, 2.0);
        Vector2D second = new Vector2D(4.0, 6.0);

        assertEquals(5.0, first.distanceTo(second), EPSILON);
    }

    @Test
    void operationsDoNotModifyOriginalVector() {
        Vector2D original = new Vector2D(3.0, 4.0);

        original.add(new Vector2D(10.0, 20.0));
        original.multiply(5.0);

        assertEquals(3.0, original.getX(), EPSILON);
        assertEquals(4.0, original.getY(), EPSILON);
    }
}