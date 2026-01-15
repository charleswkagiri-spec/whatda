package com.ligitabl.application.usecase;

import com.ligitabl.domain.error.DomainError;
import com.ligitabl.domain.model.aggregate.UserPrediction;
import com.ligitabl.domain.model.valueobject.Round;
import com.ligitabl.domain.model.valueobject.TeamCode;
import com.ligitabl.domain.model.valueobject.UserId;
import com.ligitabl.domain.repository.PredictionRepository;
import io.vavr.control.Either;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Use case: Swap two teams in user's prediction.
 * Railway-oriented programming with Either monad.
 */
@Service
@RequiredArgsConstructor
public class SwapTeamsUseCase {
    
    private final PredictionRepository predictionRepository;
    
    public record Command(UserId userId, Round round, TeamCode teamA, TeamCode teamB) {}
    
    /**
     * Executes the swap operation.
     * Chain of operations using flatMap (railway-oriented).
     */
    public Either<DomainError, UserPrediction> execute(Command command) {
        return predictionRepository
            .findByUserAndRound(command.userId, command.round)
            .flatMap(prediction -> prediction.swapTeams(command.teamA, command.teamB))
            .flatMap(predictionRepository::save);
    }
}
