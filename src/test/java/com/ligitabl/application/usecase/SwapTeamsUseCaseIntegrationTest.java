package com.ligitabl.application.usecase;

import com.ligitabl.domain.error.DomainError;
import com.ligitabl.domain.model.aggregate.UserPrediction;
import com.ligitabl.domain.model.valueobject.Round;
import com.ligitabl.domain.model.valueobject.TeamCode;
import com.ligitabl.domain.model.valueobject.UserId;
import com.ligitabl.domain.repository.PredictionRepository;
import io.vavr.control.Either;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DisplayName("SwapTeamsUseCase Integration Tests")
class SwapTeamsUseCaseIntegrationTest {

    @Autowired
    private SwapTeamsUseCase swapTeamsUseCase;
    
    @Autowired
    private PredictionRepository predictionRepository;
    
    private UserId testUserId;
    private Round testRound;

    @BeforeEach
    void setUp() {
        predictionRepository.resetDemo();
        testUserId = UserId.ofUnsafe("test-user-" + System.currentTimeMillis());
        testRound = Round.ofUnsafe(19);
    }

    @Test
    @DisplayName("Should successfully swap teams in initial prediction")
    void shouldSwapTeamsInInitialPrediction() {
        // Given - Repository creates initial prediction automatically
        TeamCode mci = TeamCode.ofUnsafe("MCI");
        TeamCode ars = TeamCode.ofUnsafe("ARS");
        
        SwapTeamsUseCase.Command command = new SwapTeamsUseCase.Command(
            testUserId, testRound, mci, ars);
        
        // When
        Either<DomainError, UserPrediction> result = swapTeamsUseCase.execute(command);
        
        // Then
        assertThat(result.isRight()).isTrue();
        
        UserPrediction updated = result.get();
        assertThat(updated.isInitialPrediction()).isFalse();
        
        // Verify swap persisted
        Either<DomainError, UserPrediction> fetched = 
            predictionRepository.findByUserAndRound(testUserId, testRound);
        assertThat(fetched.isRight()).isTrue();
        assertThat(fetched.get().isInitialPrediction()).isFalse();
    }

    @Test
    @DisplayName("Should enforce business rules across multiple swaps")
    void shouldEnforceBusinessRulesAcrossMultipleSwaps() {
        // Given
        TeamCode mci = TeamCode.ofUnsafe("MCI");
        TeamCode ars = TeamCode.ofUnsafe("ARS");
        TeamCode liv = TeamCode.ofUnsafe("LIV");
        
        // First swap (initial)
        SwapTeamsUseCase.Command firstSwap = new SwapTeamsUseCase.Command(
            testUserId, testRound, mci, ars);
        Either<DomainError, UserPrediction> firstResult = swapTeamsUseCase.execute(firstSwap);
        assertThat(firstResult.isRight()).isTrue();
        
        // Second swap (first post-initial, should work)
        SwapTeamsUseCase.Command secondSwap = new SwapTeamsUseCase.Command(
            testUserId, testRound, ars, liv);
        Either<DomainError, UserPrediction> secondResult = swapTeamsUseCase.execute(secondSwap);
        assertThat(secondResult.isRight()).isTrue();
        
        // Third swap (should fail due to cooldown)
        SwapTeamsUseCase.Command thirdSwap = new SwapTeamsUseCase.Command(
            testUserId, testRound, mci, liv);
        Either<DomainError, UserPrediction> thirdResult = swapTeamsUseCase.execute(thirdSwap);
        
        // Then
        assertThat(thirdResult.isLeft()).isTrue();
        assertThat(thirdResult.getLeft()).isInstanceOf(DomainError.SwapCooldownActive.class);
    }

    @Test
    @DisplayName("Should handle invalid team codes")
    void shouldHandleInvalidTeamCodes() {
        // Given
        TeamCode mci = TeamCode.ofUnsafe("MCI");
        TeamCode invalid = TeamCode.ofUnsafe("XXX");
        
        SwapTeamsUseCase.Command command = new SwapTeamsUseCase.Command(
            testUserId, testRound, mci, invalid);
        
        // When
        Either<DomainError, UserPrediction> result = swapTeamsUseCase.execute(command);
        
        // Then
        assertThat(result.isLeft()).isTrue();
        assertThat(result.getLeft()).isInstanceOf(DomainError.NotFoundError.class);
    }

    @Test
    @DisplayName("Should maintain prediction state across multiple operations")
    void shouldMaintainStateAcrossOperations() {
        // Given
        TeamCode mci = TeamCode.ofUnsafe("MCI");
        TeamCode ars = TeamCode.ofUnsafe("ARS");
        TeamCode liv = TeamCode.ofUnsafe("LIV");
        TeamCode avl = TeamCode.ofUnsafe("AVL");
        
        // Perform multiple swaps
        swapTeamsUseCase.execute(new SwapTeamsUseCase.Command(testUserId, testRound, mci, ars));
        swapTeamsUseCase.execute(new SwapTeamsUseCase.Command(testUserId, testRound, liv, avl));
        
        // When - Fetch final state
        Either<DomainError, UserPrediction> result = 
            predictionRepository.findByUserAndRound(testUserId, testRound);
        
        // Then
        assertThat(result.isRight()).isTrue();
        UserPrediction finalPrediction = result.get();
        assertThat(finalPrediction.getSwapCount()).isEqualTo(1); // Only second swap counts
        assertThat(finalPrediction.isInitialPrediction()).isFalse();
    }
}
