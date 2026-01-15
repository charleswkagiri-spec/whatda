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

import java.util.List;

/**
 * Use case: Update entire prediction order (for drag-and-drop scenarios).
 * Validates swap limits and business rules.
 */
@Service
@RequiredArgsConstructor
public class UpdatePredictionOrderUseCase {
    
    private final PredictionRepository predictionRepository;
    
    public record Command(UserId userId, Round round, List<TeamCode> orderedTeamCodes) {}
    
    /**
     * Railway-oriented execution.
     */
    public Either<DomainError, UserPrediction> execute(Command command) {
        return predictionRepository
            .findByUserAndRound(command.userId, command.round)
            .flatMap(prediction -> prediction.updateOrder(command.orderedTeamCodes))
            .flatMap(predictionRepository::save);
    }
}
