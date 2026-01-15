package com.ligitabl.domain.model.valueobject;

import com.ligitabl.domain.error.DomainError;
import io.vavr.control.Either;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.regex.Pattern;

/**
 * Value object representing a team code (e.g., "MCI", "ARS").
 * Immutable and self-validating.
 */
@Getter
@EqualsAndHashCode
public final class TeamCode {
    private static final Pattern VALID_CODE_PATTERN = Pattern.compile("^[A-Z]{3}$");
    
    private final String value;
    
    private TeamCode(String value) {
        this.value = value;
    }
    
    /**
     * Creates a TeamCode with validation.
     * @return Either a ValidationError or a valid TeamCode
     */
    public static Either<DomainError, TeamCode> of(String value) {
        if (value == null || value.isBlank()) {
            return Either.left(new DomainError.ValidationError("Team code cannot be empty"));
        }
        
        String normalized = value.trim().toUpperCase();
        
        if (!VALID_CODE_PATTERN.matcher(normalized).matches()) {
            return Either.left(new DomainError.ValidationError(
                "Team code must be exactly 3 uppercase letters: " + value));
        }
        
        return Either.right(new TeamCode(normalized));
    }
    
    /**
     * Unsafe creation for known-valid codes (e.g., from database).
     * Use sparingly.
     */
    public static TeamCode ofUnsafe(String value) {
        return new TeamCode(value);
    }
    
    @Override
    public String toString() {
        return value;
    }
}
