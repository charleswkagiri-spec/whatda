package com.ligitabl.domain.model.valueobject;

import com.ligitabl.domain.error.DomainError;
import io.vavr.control.Either;
import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * Value object representing a prediction score.
 */
@Getter
@EqualsAndHashCode
public final class Score {
    private static final int MAX_SCORE = 200;
    private static final int MIN_SCORE = 0;
    
    private final int value;
    
    private Score(int value) {
        this.value = value;
    }
    
    public static Either<DomainError, Score> of(int value) {
        if (value < MIN_SCORE || value > MAX_SCORE) {
            return Either.left(new DomainError.ValidationError(
                String.format("Score must be between %d and %d: %d", 
                    MIN_SCORE, MAX_SCORE, value)));
        }
        return Either.right(new Score(value));
    }
    
    public static Score ofUnsafe(int value) {
        return new Score(value);
    }
    
    /**
     * Calculates score from hits (errors).
     * Score = MAX_SCORE - totalHits
     */
    public static Either<DomainError, Score> fromHits(int totalHits) {
        if (totalHits < 0) {
            return Either.left(new DomainError.ValidationError(
                "Total hits cannot be negative: " + totalHits));
        }
        return of(MAX_SCORE - totalHits);
    }
    
    /**
     * Adds points to this score.
     */
    public Either<DomainError, Score> add(int points) {
        return of(value + points);
    }
    
    @Override
    public String toString() {
        return String.valueOf(value);
    }
}
