package com.ligitabl.domain.model.valueobject;

import com.ligitabl.domain.error.DomainError;
import io.vavr.control.Either;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TeamCode Value Object Tests")
class TeamCodeTest {

    @Test
    @DisplayName("Should create valid TeamCode")
    void shouldCreateValidTeamCode() {
        // When
        Either<DomainError, TeamCode> result = TeamCode.of("MCI");
        
        // Then
        assertThat(result.isRight()).isTrue();
        assertThat(result.get().getValue()).isEqualTo("MCI");
    }

    @Test
    @DisplayName("Should normalize lowercase to uppercase")
    void shouldNormalizeToUppercase() {
        // When
        Either<DomainError, TeamCode> result = TeamCode.of("mci");
        
        // Then
        assertThat(result.isRight()).isTrue();
        assertThat(result.get().getValue()).isEqualTo("MCI");
    }

    @Test
    @DisplayName("Should trim whitespace")
    void shouldTrimWhitespace() {
        // When
        Either<DomainError, TeamCode> result = TeamCode.of("  ARS  ");
        
        // Then
        assertThat(result.isRight()).isTrue();
        assertThat(result.get().getValue()).isEqualTo("ARS");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "AB", "ABCD", "A1C", "12C"})
    @DisplayName("Should reject invalid team codes")
    void shouldRejectInvalidCodes(String invalid) {
        // When
        Either<DomainError, TeamCode> result = TeamCode.of(invalid);
        
        // Then
        assertThat(result.isLeft()).isTrue();
        assertThat(result.getLeft()).isInstanceOf(DomainError.ValidationError.class);
    }

    @Test
    @DisplayName("Should reject null")
    void shouldRejectNull() {
        // When
        Either<DomainError, TeamCode> result = TeamCode.of(null);
        
        // Then
        assertThat(result.isLeft()).isTrue();
        assertThat(result.getLeft()).isInstanceOf(DomainError.ValidationError.class);
    }

    @Test
    @DisplayName("Should implement equality correctly")
    void shouldImplementEquality() {
        // Given
        TeamCode code1 = TeamCode.of("MCI").get();
        TeamCode code2 = TeamCode.of("MCI").get();
        TeamCode code3 = TeamCode.of("ARS").get();
        
        // Then
        assertThat(code1).isEqualTo(code2);
        assertThat(code1).isNotEqualTo(code3);
        assertThat(code1.hashCode()).isEqualTo(code2.hashCode());
    }

    @Test
    @DisplayName("Should implement toString")
    void shouldImplementToString() {
        // Given
        TeamCode code = TeamCode.of("LIV").get();
        
        // Then
        assertThat(code.toString()).isEqualTo("LIV");
    }
}
