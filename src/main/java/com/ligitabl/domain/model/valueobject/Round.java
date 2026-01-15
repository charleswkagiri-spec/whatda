package com.ligitabl.domain.model.valueobject;

import com.ligitabl.domain.error.DomainError;
import io.vavr.control.Either;
import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * Value object representing a gameweek round (1-38).
 */
@Getter
@EqualsAndHashCode
public final class Round implements Comparable<Round> {
    private static final int MIN_ROUND = 1;
    private static final int MAX_ROUND = 38;
    
    private final int value;
    
    private Round(int value) {
        this.value = value;
    }
    
    public static Either<DomainError, Round> of(int value) {
        if (value < MIN_ROUND || value > MAX_ROUND) {
            return Either.left(new DomainError.ValidationError(
                String.format("Round must be between %d and %d: %d", 
                    MIN_ROUND, MAX_ROUND, value)));
        }
        return Either.right(new Round(value));
    }
    
    public static Round ofUnsafe(int value) {
        return new Round(value);
    }
    
    public Either<DomainError, Round> next() {
        return of(value + 1);
    }
    
    public Either<DomainError, Round> previous() {
        return of(value - 1);
    }
    
    public boolean isBefore(Round other) {
        return this.value < other.value;
    }
    
    public boolean isAfter(Round other) {
        return this.value > other.value;
    }
    
    @Override
    public int compareTo(Round other) {
        return Integer.compare(this.value, other.value);
    }
    
    @Override
    public String toString() {
        return "GW" + value;
    }
}
