package com.ligitabl.infrastructure.repository;

import com.ligitabl.domain.error.DomainError;
import com.ligitabl.domain.model.aggregate.UserPrediction;
import com.ligitabl.domain.model.entity.PredictionEntry;
import com.ligitabl.domain.model.valueobject.*;
import com.ligitabl.domain.repository.PredictionRepository;
import io.vavr.control.Either;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of PredictionRepository.
 * For demo/testing purposes.
 */
@Repository
public class InMemoryPredictionRepository implements PredictionRepository {
    
    // Storage: Map of "userId:round" -> UserPrediction
    private final Map<String, UserPrediction> storage = new ConcurrentHashMap<>();
    
    // Initial data
    private static final List<TeamData> INITIAL_TEAMS = List.of(
        new TeamData("MCI", "Manchester City", "/images/crests/mci.png"),
        new TeamData("ARS", "Arsenal", "/images/crests/ars.png"),
        new TeamData("LIV", "Liverpool", "/images/crests/liv.png"),
        new TeamData("AVL", "Aston Villa", "/images/crests/avl.png"),
        new TeamData("TOT", "Tottenham", "/images/crests/tot.png"),
        new TeamData("CHE", "Chelsea", "/images/crests/che.png"),
        new TeamData("NEW", "Newcastle", "/images/crests/new.png"),
        new TeamData("MUN", "Man United", "/images/crests/mun.png"),
        new TeamData("WHU", "West Ham", "/images/crests/whu.png"),
        new TeamData("BHA", "Brighton", "/images/crests/bha.png"),
        new TeamData("WOL", "Wolves", "/images/crests/wol.png"),
        new TeamData("FUL", "Fulham", "/images/crests/ful.png"),
        new TeamData("BOU", "Bournemouth", "/images/crests/bou.png"),
        new TeamData("CRY", "Crystal Palace", "/images/crests/cry.png"),
        new TeamData("BRE", "Brentford", "/images/crests/bre.png"),
        new TeamData("EVE", "Everton", "/images/crests/eve.png"),
        new TeamData("NFO", "Nottingham Forest", "/images/crests/nfo.png"),
        new TeamData("LEE", "Leeds United", "/images/crests/lee.png"),
        new TeamData("BUR", "Burnley", "/images/crests/bur.png"),
        new TeamData("SUN", "Sunderland", "/images/crests/sun.png")
    );
    
    @Override
    public Either<DomainError, UserPrediction> findByUserAndRound(UserId userId, Round round) {
        String key = makeKey(userId, round);
        UserPrediction prediction = storage.get(key);
        
        if (prediction == null) {
            // Create initial prediction if not exists
            prediction = createInitialPrediction(userId, round);
            storage.put(key, prediction);
        }
        
        return Either.right(prediction);
    }
    
    @Override
    public Either<DomainError, UserPrediction> save(UserPrediction prediction) {
        String key = makeKey(prediction.getUserId(), prediction.getRound());
        storage.put(key, prediction);
        return Either.right(prediction);
    }
    
    @Override
    public boolean exists(UserId userId, Round round) {
        return storage.containsKey(makeKey(userId, round));
    }
    
    @Override
    public void resetDemo() {
        storage.clear();
    }
    
    private String makeKey(UserId userId, Round round) {
        return userId.getValue() + ":" + round.getValue();
    }
    
    private UserPrediction createInitialPrediction(UserId userId, Round round) {
        List<PredictionEntry> entries = new ArrayList<>();
        int position = 1;
        
        for (TeamData team : INITIAL_TEAMS) {
            TeamCode code = TeamCode.ofUnsafe(team.code);
            Position pos = Position.ofUnsafe(position++);
            entries.add(PredictionEntry.create(pos, code, team.name, team.crestUrl));
        }
        
        return UserPrediction.create(userId, round, entries);
    }
    
    private record TeamData(String code, String name, String crestUrl) {}
}
