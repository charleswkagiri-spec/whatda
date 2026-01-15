package com.ligitabl.domain.model.entity;

import com.ligitabl.domain.model.valueobject.Position;
import com.ligitabl.domain.model.valueobject.TeamCode;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Entity representing a single team entry in a prediction.
 * Part of the UserPrediction aggregate.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PredictionEntry {
    private Position position;
    private final TeamCode teamCode;
    private final String teamName;
    private final String crestUrl;
    
    public static PredictionEntry create(Position position, TeamCode teamCode, 
                                        String teamName, String crestUrl) {
        return new PredictionEntry(position, teamCode, teamName, crestUrl);
    }
    
    /**
     * Updates the position of this entry.
     * Returns a new instance (immutable update).
     */
    public PredictionEntry withPosition(Position newPosition) {
        return new PredictionEntry(newPosition, teamCode, teamName, crestUrl);
    }
    
    /**
     * Calculates the "hit" (error) compared to actual position.
     * @param actualPosition The actual league position
     * @return The absolute difference
     */
    public int calculateHit(Position actualPosition) {
        return position.distanceTo(actualPosition);
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PredictionEntry that)) return false;
        return teamCode.equals(that.teamCode);
    }
    
    @Override
    public int hashCode() {
        return teamCode.hashCode();
    }
}
