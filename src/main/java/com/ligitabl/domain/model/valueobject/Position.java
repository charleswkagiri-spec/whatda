package com.ligitabl.domain.model.valueobject;

import com.ligitabl.domain.error.DomainError;
import io.vavr.control.Either;
import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * Value object representing a league position (1-20).
 */
@Getter
@EqualsAndHashCode
public final class Position implements Comparable<Position> {
    private static final int MIN_POSITION = 1;
    private static final int MAX_POSITION = 20;
    
    private final int value;
    
    private Position(int value) {
        this.value = value;
    }
    
    public static Either<DomainError, Position> of(int value) {
        if (value < MIN_POSITION || value > MAX_POSITION) {
            return Either.left(new DomainError.ValidationError(
                String.format("Position must be between %d and %d: %d", 
                    MIN_POSITION, MAX_POSITION, value)));
        }
        return Either.right(new Position(value));
    }
    
    public static Position ofUnsafe(int value) {
        return new Position(value);
    }
    
    /**
     * Calculates the absolute difference between two positions.
     */
    public int distanceTo(Position other) {
        return Math.abs(this.value - other.value);
    }
    
    /**
     * Returns the next position (closer to 1st place).
     */
    public Either<DomainError, Position> moveUp() {
        return of(value - 1);
    }
    
    /**
     * Returns the previous position (further from 1st place).
     */
    public Either<DomainError, Position> moveDown() {
        return of(value + 1);
    }
    
    @Override
    public int compareTo(Position other) {
        return Integer.compare(this.value, other.value);
    }
    
    @Override
    public String toString() {
        return String.valueOf(value);
    }
}
