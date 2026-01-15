package com.ligitabl.domain.model.aggregate;

import com.ligitabl.domain.error.DomainError;
import com.ligitabl.domain.model.entity.PredictionEntry;
import com.ligitabl.domain.model.valueobject.*;
import io.vavr.control.Either;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserPrediction Aggregate Tests")
class UserPredictionTest {

    private UserId userId;
    private Round round;
    private List<PredictionEntry> testEntries;

    @BeforeEach
    void setUp() {
        userId = UserId.ofUnsafe("test-user");
        round = Round.ofUnsafe(19);
        
        testEntries = List.of(
            PredictionEntry.create(Position.ofUnsafe(1), TeamCode.ofUnsafe("MCI"), "Man City", "/mci.png"),
            PredictionEntry.create(Position.ofUnsafe(2), TeamCode.ofUnsafe("ARS"), "Arsenal", "/ars.png"),
            PredictionEntry.create(Position.ofUnsafe(3), TeamCode.ofUnsafe("LIV"), "Liverpool", "/liv.png")
        );
    }

    @Test
    @DisplayName("Should create initial prediction")
    void shouldCreateInitialPrediction() {
        // When
        UserPrediction prediction = UserPrediction.create(userId, round, testEntries);
        
        // Then
        assertThat(prediction.getUserId()).isEqualTo(userId);
        assertThat(prediction.getRound()).isEqualTo(round);
        assertThat(prediction.getEntries()).hasSize(3);
        assertThat(prediction.isInitialPrediction()).isTrue();
        assertThat(prediction.getSwapCount()).isEqualTo(0);
        assertThat(prediction.canSwapNow()).isTrue();
    }

    @Test
    @DisplayName("Should swap teams in initial prediction")
    void shouldSwapTeamsInInitialPrediction() {
        // Given
        UserPrediction prediction = UserPrediction.create(userId, round, testEntries);
        TeamCode mci = TeamCode.ofUnsafe("MCI");
        TeamCode liv = TeamCode.ofUnsafe("LIV");
        
        // When
        Either<DomainError, UserPrediction> result = prediction.swapTeams(mci, liv);
        
        // Then
        assertThat(result.isRight()).isTrue();
        
        UserPrediction updated = result.get();
        assertThat(updated.isInitialPrediction()).isFalse();
        assertThat(updated.getSwapCount()).isEqualTo(0); // First swap doesn't count
        
        // Verify positions swapped
        PredictionEntry mciEntry = findEntry(updated, mci);
        PredictionEntry livEntry = findEntry(updated, liv);
        assertThat(mciEntry.getPosition().getValue()).isEqualTo(3);
        assertThat(livEntry.getPosition().getValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should reject swap when team not found")
    void shouldRejectSwapWhenTeamNotFound() {
        // Given
        UserPrediction prediction = UserPrediction.create(userId, round, testEntries);
        TeamCode mci = TeamCode.ofUnsafe("MCI");
        TeamCode invalid = TeamCode.ofUnsafe("XXX");
        
        // When
        Either<DomainError, UserPrediction> result = prediction.swapTeams(mci, invalid);
        
        // Then
        assertThat(result.isLeft()).isTrue();
        assertThat(result.getLeft()).isInstanceOf(DomainError.NotFoundError.class);
    }

    @Test
    @DisplayName("Should allow first swap after initial prediction without cooldown")
    void shouldAllowFirstSwapWithoutCooldown() {
        // Given
        UserPrediction prediction = UserPrediction.create(userId, round, testEntries);
        
        // Make initial swap
        Either<DomainError, UserPrediction> firstSwap = prediction.swapTeams(
            TeamCode.ofUnsafe("MCI"), TeamCode.ofUnsafe("ARS"));
        assertThat(firstSwap.isRight()).isTrue();
        
        UserPrediction afterFirst = firstSwap.get();
        assertThat(afterFirst.canSwapNow()).isTrue(); // Can make first swap immediately
        
        // When - Make second swap immediately
        Either<DomainError, UserPrediction> secondSwap = afterFirst.swapTeams(
            TeamCode.ofUnsafe("ARS"), TeamCode.ofUnsafe("LIV"));
        
        // Then
        assertThat(secondSwap.isRight()).isTrue();
        UserPrediction afterSecond = secondSwap.get();
        assertThat(afterSecond.getSwapCount()).isEqualTo(1);
        assertThat(afterSecond.canSwapNow()).isFalse(); // Now cooldown applies
    }

    @Test
    @DisplayName("Should enforce cooldown after first post-initial swap")
    void shouldEnforceCooldownAfterFirstSwap() {
        // Given
        UserPrediction prediction = UserPrediction.create(userId, round, testEntries);
        
        // Complete initial + first swap
        UserPrediction afterInitial = prediction.swapTeams(
            TeamCode.ofUnsafe("MCI"), TeamCode.ofUnsafe("ARS")).get();
        UserPrediction afterFirst = afterInitial.swapTeams(
            TeamCode.ofUnsafe("ARS"), TeamCode.ofUnsafe("LIV")).get();
        
        // When - Try to swap again immediately (should fail due to cooldown)
        Either<DomainError, UserPrediction> result = afterFirst.swapTeams(
            TeamCode.ofUnsafe("MCI"), TeamCode.ofUnsafe("LIV"));
        
        // Then
        assertThat(result.isLeft()).isTrue();
        assertThat(result.getLeft()).isInstanceOf(DomainError.SwapCooldownActive.class);
        assertThat(afterFirst.hoursUntilNextSwap()).isGreaterThan(0);
    }

    @Test
    @DisplayName("Should update entire prediction order")
    void shouldUpdateEntirePredictionOrder() {
        // Given
        UserPrediction prediction = UserPrediction.create(userId, round, testEntries);
        List<TeamCode> newOrder = List.of(
            TeamCode.ofUnsafe("LIV"),  // Was 3rd, now 1st
            TeamCode.ofUnsafe("MCI"),  // Was 1st, now 2nd
            TeamCode.ofUnsafe("ARS")   // Was 2nd, now 3rd
        );
        
        // When
        Either<DomainError, UserPrediction> result = prediction.updateOrder(newOrder);
        
        // Then
        assertThat(result.isRight()).isTrue();
        
        UserPrediction updated = result.get();
        PredictionEntry livEntry = findEntry(updated, TeamCode.ofUnsafe("LIV"));
        PredictionEntry mciEntry = findEntry(updated, TeamCode.ofUnsafe("MCI"));
        PredictionEntry arsEntry = findEntry(updated, TeamCode.ofUnsafe("ARS"));
        
        assertThat(livEntry.getPosition().getValue()).isEqualTo(1);
        assertThat(mciEntry.getPosition().getValue()).isEqualTo(2);
        assertThat(arsEntry.getPosition().getValue()).isEqualTo(3);
    }

    @Test
    @DisplayName("Should reject order update when too many swaps")
    void shouldRejectOrderUpdateWhenTooManySwaps() {
        // Given
        UserPrediction prediction = UserPrediction.create(userId, round, testEntries);
        
        // Complete initial prediction
        UserPrediction afterInitial = prediction.swapTeams(
            TeamCode.ofUnsafe("MCI"), TeamCode.ofUnsafe("ARS")).get();
        
        // Try to make 2 swaps at once (should fail)
        List<TeamCode> tooManySwaps = List.of(
            TeamCode.ofUnsafe("LIV"),  // 3 -> 1 (1 swap)
            TeamCode.ofUnsafe("ARS"),  // 1 -> 2 (partial)
            TeamCode.ofUnsafe("MCI")   // 2 -> 3 (1 swap) = 2 total swaps
        );
        
        // When
        Either<DomainError, UserPrediction> result = afterInitial.updateOrder(tooManySwaps);
        
        // Then
        assertThat(result.isLeft()).isTrue();
        assertThat(result.getLeft()).isInstanceOf(DomainError.SwapLimitExceeded.class);
    }

    @Test
    @DisplayName("Should calculate score correctly")
    void shouldCalculateScore() {
        // Given
        UserPrediction prediction = UserPrediction.create(userId, round, testEntries);
        
        List<UserPrediction.StandingEntry> actualStandings = List.of(
            new UserPrediction.StandingEntry(TeamCode.ofUnsafe("MCI"), Position.ofUnsafe(1)), // Perfect
            new UserPrediction.StandingEntry(TeamCode.ofUnsafe("ARS"), Position.ofUnsafe(3)), // Off by 1
            new UserPrediction.StandingEntry(TeamCode.ofUnsafe("LIV"), Position.ofUnsafe(2))  // Off by 1
        );
        
        // When
        Either<DomainError, Score> result = prediction.calculateScore(actualStandings);
        
        // Then
        assertThat(result.isRight()).isTrue();
        // Total hits: 0 + 1 + 1 = 2
        // Score: 200 - 2 = 198
        assertThat(result.get().getValue()).isEqualTo(198);
    }

    @Test
    @DisplayName("Should reject score calculation when team not in standings")
    void shouldRejectScoreCalculationWhenTeamNotInStandings() {
        // Given
        UserPrediction prediction = UserPrediction.create(userId, round, testEntries);
        
        List<UserPrediction.StandingEntry> incompleteStandings = List.of(
            new UserPrediction.StandingEntry(TeamCode.ofUnsafe("MCI"), Position.ofUnsafe(1)),
            new UserPrediction.StandingEntry(TeamCode.ofUnsafe("ARS"), Position.ofUnsafe(2))
            // Missing LIV
        );
        
        // When
        Either<DomainError, Score> result = prediction.calculateScore(incompleteStandings);
        
        // Then
        assertThat(result.isLeft()).isTrue();
        assertThat(result.getLeft()).isInstanceOf(DomainError.ValidationError.class);
    }

    private PredictionEntry findEntry(UserPrediction prediction, TeamCode teamCode) {
        return prediction.getEntries().stream()
            .filter(e -> e.getTeamCode().equals(teamCode))
            .findFirst()
            .orElseThrow();
    }
}
