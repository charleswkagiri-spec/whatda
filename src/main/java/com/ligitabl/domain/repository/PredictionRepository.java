package com.ligitabl.domain.repository;

import com.ligitabl.domain.error.DomainError;
import com.ligitabl.domain.model.aggregate.UserPrediction;
import com.ligitabl.domain.model.valueobject.Round;
import com.ligitabl.domain.model.valueobject.UserId;
import io.vavr.control.Either;

/**
 * Repository interface for UserPrediction aggregate.
 * This is a port in hexagonal architecture.
 */
public interface PredictionRepository {
    
    /**
     * Finds a user's prediction for a specific round.
     */
    Either<DomainError, UserPrediction> findByUserAndRound(UserId userId, Round round);
    
    /**
     * Saves a user prediction.
     */
    Either<DomainError, UserPrediction> save(UserPrediction prediction);
    
    /**
     * Checks if a prediction exists for user and round.
     */
    boolean exists(UserId userId, Round round);
    
    /**
     * Resets the demo state (for demo purposes only).
     */
    void resetDemo();
}
