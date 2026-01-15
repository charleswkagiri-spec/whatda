package com.ligitabl.application.usecase;

import com.ligitabl.domain.error.DomainError;
import com.ligitabl.domain.model.aggregate.UserPrediction;
import com.ligitabl.domain.model.valueobject.Round;
import com.ligitabl.domain.model.valueobject.UserId;
import com.ligitabl.domain.repository.PredictionRepository;
import io.vavr.control.Either;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Use case: Get user's prediction for a specific round.
 * Following clean architecture principles.
 */
@Service
@RequiredArgsConstructor
public class GetMyPredictionUseCase {
    
    private final PredictionRepository predictionRepository;
    
    /**
     * Executes the use case.
     * Returns Either a DomainError or the UserPrediction.
     */
    public Either<DomainError, UserPrediction> execute(UserId userId, Round round) {
        return predictionRepository.findByUserAndRound(userId, round);
    }
}
