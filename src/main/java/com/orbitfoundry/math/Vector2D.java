package com.orbitfoundry.math;

/**
 * Represents an immutable two-dimensional vector.
 *
 * Vector2D is used throughout OrbitFoundry to represent quantities such as
 * position, velocity, acceleration, and force.
 */
public final class Vector2D {

    private final double x;
    private final double y;

    /**
     * Creates a vector with the given x and y components.
     *
     * @param x the x component
     * @param y the y component
     */
    public Vector2D(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /**
     * Returns the result of adding another vector to this vector.
     */
    public Vector2D add(Vector2D other) {
        return new Vector2D(
                x + other.x,
                y + other.y
        );
    }

    /**
     * Returns the result of subtracting another vector from this vector.
     */
    public Vector2D subtract(Vector2D other) {
        return new Vector2D(
                x - other.x,
                y - other.y
        );
    }

    /**
     * Multiplies both components by a scalar value.
     */
    public Vector2D multiply(double scalar) {
        return new Vector2D(
                x * scalar,
                y * scalar
        );
    }

    /**
     * Divides both components by a scalar value.
     *
     * @throws IllegalArgumentException if scalar is zero
     */
    public Vector2D divide(double scalar) {
        if (scalar == 0.0) {
            throw new IllegalArgumentException("Cannot divide a vector by zero.");
        }

        return new Vector2D(
                x / scalar,
                y / scalar
        );
    }

    /**
     * Returns the magnitude (length) of this vector.
     */
    public double magnitude() {
        return Math.sqrt(x * x + y * y);
    }

    /**
     * Returns a vector with the same direction and a magnitude of 1.
     */
    public Vector2D normalize() {
        double magnitude = magnitude();

        if (magnitude == 0.0) {
            return new Vector2D(0.0, 0.0);
        }

        return divide(magnitude);
    }

    /**
     * Calculates the distance between this vector and another vector.
     */
    public double distanceTo(Vector2D other) {
        return subtract(other).magnitude();
    }

    @Override
    public String toString() {
        return String.format("Vector2D{x=%.6f, y=%.6f}", x, y);
    }
}