package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LastKnownInformationTest {

    private final GameQueryService gameQueryService = mock(GameQueryService.class);
    private final GameData gameData = mock(GameData.class);
    private final Permanent permanent = new Permanent(new Card());
    private final Permanent copy = new Permanent(permanent);

    @Test
    @DisplayName("A creature's current power, toughness and station bonus are recorded on the copy")
    void creatureRecordsItsPowerAndToughness() {
        when(gameQueryService.isCreature(gameData, permanent)).thenReturn(true);
        when(gameQueryService.getEffectivePower(gameData, permanent)).thenReturn(-1);
        when(gameQueryService.getEffectiveToughness(gameData, permanent)).thenReturn(3);
        when(gameQueryService.stationPowerBonus(gameData, permanent)).thenReturn(2);

        LastKnownInformation.recordPowerAndToughness(gameQueryService, gameData, copy, permanent);

        assertThat(copy.getLastKnownPower()).isEqualTo(-1);
        assertThat(copy.getLastKnownToughness()).isEqualTo(3);
        assertThat(copy.getLastKnownStationPowerBonus()).isEqualTo(2);
        assertThat(permanent.getLastKnownPower()).isNull();
    }

    @Test
    @DisplayName("A permanent that isn't a creature records 0 power and toughness, whatever is printed on it")
    void noncreatureRecordsZero() {
        when(gameQueryService.isCreature(gameData, permanent)).thenReturn(false);
        when(gameQueryService.getEffectivePower(gameData, permanent)).thenReturn(4);
        when(gameQueryService.getEffectiveToughness(gameData, permanent)).thenReturn(4);
        when(gameQueryService.stationPowerBonus(gameData, permanent)).thenReturn(2);

        LastKnownInformation.recordPowerAndToughness(gameQueryService, gameData, permanent, permanent);

        assertThat(permanent.getLastKnownPower()).isZero();
        assertThat(permanent.getLastKnownToughness()).isZero();
        assertThat(permanent.getLastKnownStationPowerBonus()).isZero();
    }

    @Test
    @DisplayName("Only the damage keywords the permanent has are recorded, and none is recorded as none")
    void recordsTheDamageKeywordsItHas() {
        LastKnownInformation.recordDamageKeywords(gameQueryService, gameData, copy, permanent);
        assertThat(copy.getLastKnownKeywords()).isEmpty();

        when(gameQueryService.hasKeyword(gameData, permanent, Keyword.LIFELINK)).thenReturn(true);
        when(gameQueryService.hasKeyword(gameData, permanent, Keyword.FLYING)).thenReturn(true);
        LastKnownInformation.recordDamageKeywords(gameQueryService, gameData, copy, permanent);

        assertThat(copy.getLastKnownKeywords()).containsExactly(Keyword.LIFELINK);
    }
}
