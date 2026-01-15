package com.ligitabl.domain.error;

import lombok.Getter;

/**
 * Base domain error for railway-oriented programming.
 * All domain errors extend this class.
 */
@Getter
public abstract class DomainError {
    private final String code;
    private final String message;
    
    protected DomainError(String code, String message) {
        this.code = code;
        this.message = message;
    }
    
    @Override
    public String toString() {
        return String.format("[%s] %s", code, message);
    }
    
    // Specific error types
    public static class NotFoundError extends DomainError {
        public NotFoundError(String entityType, String identifier) {
            super("NOT_FOUND", String.format("%s not found: %s", entityType, identifier));
        }
    }
    
    public static class ValidationError extends DomainError {
        public ValidationError(String message) {
            super("VALIDATION_ERROR", message);
        }
    }
    
    public static class BusinessRuleViolation extends DomainError {
        public BusinessRuleViolation(String message) {
            super("BUSINESS_RULE_VIOLATION", message);
        }
    }
    
    public static class SwapCooldownActive extends DomainError {
        public SwapCooldownActive(String nextAvailableTime) {
            super("SWAP_COOLDOWN_ACTIVE", 
                  String.format("Cannot swap yet. Next swap available at: %s", nextAvailableTime));
        }
    }
    
    public static class SwapLimitExceeded extends DomainError {
        public SwapLimitExceeded(int attempted, int allowed) {
            super("SWAP_LIMIT_EXCEEDED",
                  String.format("Too many swaps. Attempted: %d, Allowed: %d", attempted, allowed));
        }
    }
    
    public static class RoundClosedError extends DomainError {
        public RoundClosedError(int round) {
            super("ROUND_CLOSED", String.format("Round %d is closed for modifications", round));
        }
    }
}
