package com.ligitabl.domain.model.valueobject;

import com.ligitabl.domain.error.DomainError;
import io.vavr.control.Either;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.UUID;

/**
 * Value object representing a user identifier.
 */
@Getter
@EqualsAndHashCode
public final class UserId {
    private final String value;
    
    private UserId(String value) {
        this.value = value;
    }
    
    public static Either<DomainError, UserId> of(String value) {
        if (value == null || value.isBlank()) {
            return Either.left(new DomainError.ValidationError("User ID cannot be empty"));
        }
        return Either.right(new UserId(value.trim()));
    }
    
    public static UserId ofUnsafe(String value) {
        return new UserId(value);
    }
    
    public static UserId generate() {
        return new UserId(UUID.randomUUID().toString());
    }
    
    @Override
    public String toString() {
        return value;
    }
}
