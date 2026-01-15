package com.ligitabl.domain.model.aggregate;

import com.ligitabl.domain.error.DomainError;
import com.ligitabl.domain.model.entity.PredictionEntry;
import com.ligitabl.domain.model.valueobject.*;
import io.vavr.control.Either;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Aggregate root representing a user's complete prediction for a round.
 * Encapsulates all business rules around predictions and swaps.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class UserPrediction {
    private final UserId userId;
    private final Round round;
    private final List<PredictionEntry> entries;
    private final Instant lastModifiedAt;
    private final boolean isInitialPrediction;
    private final int swapCount;

    // Business rule constants
    private static final long SWAP_COOLDOWN_HOURS = 24;
    private static final int MAX_SWAPS_PER_PERIOD = 1;

    public static UserPrediction create(UserId userId, Round round, List<PredictionEntry> entries) {
        return new UserPrediction(userId, round, new ArrayList<>(entries),
                                 Instant.now(), true, 0);
    }

    /**
     * Swaps two teams in the prediction.
     * Applies business rules: cooldown, swap limits.
     */
    public Either<DomainError, UserPrediction> swapTeams(TeamCode teamA, TeamCode teamB) {
        // Check cooldown if not initial prediction
        if (!isInitialPrediction && !canSwapNow()) {
            Instant nextAvailable = lastModifiedAt.plus(SWAP_COOLDOWN_HOURS, ChronoUnit.HOURS);
            return Either.left(new DomainError.SwapCooldownActive(nextAvailable.toString()));
        }

        // Find team positions
        int indexA = findTeamIndex(teamA);
        int indexB = findTeamIndex(teamB);

        if (indexA == -1 || indexB == -1) {
            return Either.left(new DomainError.NotFoundError("Team",
                teamA + " or " + teamB));
        }

        // Create new entries list with swapped positions
        List<PredictionEntry> newEntries = new ArrayList<>(entries);
        PredictionEntry entryA = entries.get(indexA);
        PredictionEntry entryB = entries.get(indexB);

        newEntries.set(indexA, entryB.withPosition(entryA.getPosition()));
        newEntries.set(indexB, entryA.withPosition(entryB.getPosition()));

        // After initial prediction, increment swap count
        int newSwapCount = isInitialPrediction ? 0 : swapCount + 1;

        return Either.right(new UserPrediction(
            userId, round, newEntries, Instant.now(), false, newSwapCount
        ));
    }

    /**
     * Updates the entire prediction order.
     * Used for reordering multiple teams at once.
     */
    public Either<DomainError, UserPrediction> updateOrder(List<TeamCode> orderedTeamCodes) {
        if (orderedTeamCodes.size() != entries.size()) {
            return Either.left(new DomainError.ValidationError(
                "Ordered list must contain all teams"));
        }

        // Count how many positions changed
        int changedCount = 0;
        for (int i = 0; i < orderedTeamCodes.size(); i++) {
            TeamCode code = orderedTeamCodes.get(i);
            int currentIndex = findTeamIndex(code);
            if (currentIndex != i) {
                changedCount++;
            }
        }

        // Calculate swap count (2 teams = 1 swap)
        int swapsAttempted = (int) Math.ceil(changedCount / 2.0);

        // Business rule: after initial, only 1 swap allowed
        if (!isInitialPrediction && swapsAttempted > MAX_SWAPS_PER_PERIOD) {
            return Either.left(new DomainError.SwapLimitExceeded(
                swapsAttempted, MAX_SWAPS_PER_PERIOD));
        }

        // Check cooldown
        if (!isInitialPrediction && swapCount > 0 && !canSwapNow()) {
            Instant nextAvailable = lastModifiedAt.plus(SWAP_COOLDOWN_HOURS, ChronoUnit.HOURS);
            return Either.left(new DomainError.SwapCooldownActive(nextAvailable.toString()));
        }

        // Build new entries list
        List<PredictionEntry> newEntries = new ArrayList<>();
        for (int i = 0; i < orderedTeamCodes.size(); i++) {
            TeamCode code = orderedTeamCodes.get(i);
            PredictionEntry entry = entries.stream()
                .filter(e -> e.getTeamCode().equals(code))
                .findFirst()
                .orElse(null);

            if (entry == null) {
                return Either.left(new DomainError.ValidationError(
                    "Team not found in prediction: " + code));
            }

            Position newPos = Position.ofUnsafe(i + 1);
            newEntries.add(entry.withPosition(newPos));
        }

        int newSwapCount = isInitialPrediction ? 0 : swapCount + 1;

        return Either.right(new UserPrediction(
            userId, round, newEntries, Instant.now(), false, newSwapCount
        ));
    }

    /**
     * Calculates the total score for this prediction against actual standings.
     */
    public Either<DomainError, Score> calculateScore(List<StandingEntry> actualStandings) {
        int totalHits = 0;

        for (PredictionEntry entry : entries) {
            StandingEntry actual = actualStandings.stream()
                .filter(s -> s.teamCode().equals(entry.getTeamCode()))
                .findFirst()
                .orElse(null);

            if (actual == null) {
                return Either.left(new DomainError.ValidationError(
                    "Actual standing not found for team: " + entry.getTeamCode()));
            }

            totalHits += entry.calculateHit(actual.position());
        }

        return Score.fromHits(totalHits);
    }

    /**
     * Checks if a swap can be made right now based on cooldown.
     */
    public boolean canSwapNow() {
        if (isInitialPrediction || swapCount == 0) {
            return true; // Initial prediction or first swap after initial
        }

        Instant now = Instant.now();
        long hoursSinceLastSwap = ChronoUnit.HOURS.between(lastModifiedAt, now);
        return hoursSinceLastSwap >= SWAP_COOLDOWN_HOURS;
    }

    /**
     * Gets the time until next swap is available.
     */
    public long hoursUntilNextSwap() {
        if (canSwapNow()) {
            return 0;
        }
        Instant nextAvailable = lastModifiedAt.plus(SWAP_COOLDOWN_HOURS, ChronoUnit.HOURS);
        return ChronoUnit.HOURS.between(Instant.now(), nextAvailable);
    }

    private int findTeamIndex(TeamCode teamCode) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).getTeamCode().equals(teamCode)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Record representing an actual league standing entry for score calculation.
     */
    public record StandingEntry(TeamCode teamCode, Position position) {}
}
