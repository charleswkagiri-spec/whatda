package com.ligitabl.infrastructure.repository;

import com.ligitabl.domain.error.DomainError;
import com.ligitabl.domain.model.aggregate.UserPrediction;
import com.ligitabl.domain.model.valueobject.Round;
import com.ligitabl.domain.model.valueobject.TeamCode;
import com.ligitabl.domain.model.valueobject.UserId;
import io.vavr.control.Either;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("InMemoryPredictionRepository Tests")
class InMemoryPredictionRepositoryTest {

    private InMemoryPredictionRepository repository;
    private UserId testUserId;
    private Round testRound;

    @BeforeEach
    void setUp() {
        repository = new InMemoryPredictionRepository();
        testUserId = UserId.ofUnsafe("test-user");
        testRound = Round.ofUnsafe(19);
    }

    @Test
    @DisplayName("Should create initial prediction on first access")
    void shouldCreateInitialPredictionOnFirstAccess() {
        // When
        Either<DomainError, UserPrediction> result = 
            repository.findByUserAndRound(testUserId, testRound);
        
        // Then
        assertThat(result.isRight()).isTrue();
        
        UserPrediction prediction = result.get();
        assertThat(prediction.getUserId()).isEqualTo(testUserId);
        assertThat(prediction.getRound()).isEqualTo(testRound);
        assertThat(prediction.getEntries()).hasSize(20); // All 20 teams
        assertThat(prediction.isInitialPrediction()).isTrue();
    }

    @Test
    @DisplayName("Should save and retrieve prediction")
    void shouldSaveAndRetrievePrediction() {
        // Given
        Either<DomainError, UserPrediction> initialResult = 
            repository.findByUserAndRound(testUserId, testRound);
        UserPrediction initial = initialResult.get();
        
        // Modify prediction
        Either<DomainError, UserPrediction> swappedResult = 
            initial.swapTeams(TeamCode.ofUnsafe("MCI"), TeamCode.ofUnsafe("ARS"));
        UserPrediction modified = swappedResult.get();
        
        // When
        Either<DomainError, UserPrediction> saveResult = repository.save(modified);
        
        // Then
        assertThat(saveResult.isRight()).isTrue();
        
        // Verify persistence
        Either<DomainError, UserPrediction> fetchResult = 
            repository.findByUserAndRound(testUserId, testRound);
        assertThat(fetchResult.isRight()).isTrue();
        
        UserPrediction fetched = fetchResult.get();
        assertThat(fetched.isInitialPrediction()).isFalse();
        assertThat(fetched.getSwapCount()).isEqualTo(0); // First swap
    }

    @Test
    @DisplayName("Should isolate predictions by user and round")
    void shouldIsolatePredictionsByUserAndRound() {
        // Given
        UserId user1 = UserId.ofUnsafe("user1");
        UserId user2 = UserId.ofUnsafe("user2");
        Round round1 = Round.ofUnsafe(18);
        Round round2 = Round.ofUnsafe(19);
        
        // Create predictions for different users and rounds
        Either<DomainError, UserPrediction> pred1 = repository.findByUserAndRound(user1, round1);
        Either<DomainError, UserPrediction> pred2 = repository.findByUserAndRound(user1, round2);
        Either<DomainError, UserPrediction> pred3 = repository.findByUserAndRound(user2, round1);
        
        // Modify pred1
        UserPrediction modified1 = pred1.get()
            .swapTeams(TeamCode.ofUnsafe("MCI"), TeamCode.ofUnsafe("ARS")).get();
        repository.save(modified1);
        
        // When - Fetch all again
        Either<DomainError, UserPrediction> fetched1 = repository.findByUserAndRound(user1, round1);
        Either<DomainError, UserPrediction> fetched2 = repository.findByUserAndRound(user1, round2);
        Either<DomainError, UserPrediction> fetched3 = repository.findByUserAndRound(user2, round1);
        
        // Then
        assertThat(fetched1.get().isInitialPrediction()).isFalse(); // Modified
        assertThat(fetched2.get().isInitialPrediction()).isTrue();  // Unchanged
        assertThat(fetched3.get().isInitialPrediction()).isTrue();  // Unchanged
    }

    @Test
    @DisplayName("Should check existence correctly")
    void shouldCheckExistence() {
        // Given
        UserId existingUser = UserId.ofUnsafe("existing");
        UserId newUser = UserId.ofUnsafe("new");
        Round round = Round.ofUnsafe(19);
        
        // Create prediction for existingUser
        repository.findByUserAndRound(existingUser, round);
        
        // When/Then
        assertThat(repository.exists(existingUser, round)).isTrue();
        assertThat(repository.exists(newUser, round)).isFalse();
    }

    @Test
    @DisplayName("Should reset demo state")
    void shouldResetDemoState() {
        // Given
        repository.findByUserAndRound(testUserId, testRound);
        assertThat(repository.exists(testUserId, testRound)).isTrue();
        
        // When
        repository.resetDemo();
        
        // Then
        assertThat(repository.exists(testUserId, testRound)).isFalse();
        
        // Should create fresh prediction again
        Either<DomainError, UserPrediction> result = 
            repository.findByUserAndRound(testUserId, testRound);
        assertThat(result.isRight()).isTrue();
        assertThat(result.get().isInitialPrediction()).isTrue();
    }

    @Test
    @DisplayName("Should maintain team data correctly")
    void shouldMaintainTeamDataCorrectly() {
        // When
        Either<DomainError, UserPrediction> result = 
            repository.findByUserAndRound(testUserId, testRound);
        
        // Then
        UserPrediction prediction = result.get();
        
        // Verify all teams present with correct data
        assertThat(prediction.getEntries())
            .hasSize(20)
            .allMatch(entry -> entry.getTeamCode() != null)
            .allMatch(entry -> entry.getTeamName() != null && !entry.getTeamName().isBlank())
            .allMatch(entry -> entry.getCrestUrl() != null);
        
        // Verify specific teams
        var mciEntry = prediction.getEntries().stream()
            .filter(e -> e.getTeamCode().getValue().equals("MCI"))
            .findFirst();
        
        assertThat(mciEntry).isPresent();
        assertThat(mciEntry.get().getTeamName()).isEqualTo("Manchester City");
        assertThat(mciEntry.get().getPosition().getValue()).isEqualTo(1);
    }
}
