package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PermanentStatusHistoryTest {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    @DisplayName("A land tapped for mana is credited to the player who tapped it")
    void landTappedForMana() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new TapEvent.LandTappedForMana(alice, UUID.randomUUID(), Set.of()), alice);

        assertThat(PermanentStatusHistory.tappedLandForMana(history, alice)).isTrue();
        assertThat(PermanentStatusHistory.tappedLandForMana(history, bob)).isFalse();
        assertThat(PermanentStatusHistory.tappedLandForMana(history, null)).isFalse();
    }

    @Test
    @DisplayName("A permanent turned face up is recorded by its id and under the player who controlled it")
    void turnedFaceUp() {
        Permanent permanent = new Permanent(new Card());
        TurnHistory history = TurnHistory.EMPTY
                .append(new PermanentChangeEvent(PermanentChange.PHASED_OUT, new Permanent(new Card()), bob), alice)
                .append(new PermanentChangeEvent(PermanentChange.TURNED_FACE_UP, permanent, alice), alice);

        assertThat(PermanentStatusHistory.turnedFaceUp(history, permanent.getId())).isTrue();
        assertThat(PermanentStatusHistory.permanentTurnedFaceUpUnder(history, alice)).isTrue();
        assertThat(PermanentStatusHistory.permanentTurnedFaceUpUnder(history, bob)).isFalse();
        assertThat(PermanentStatusHistory.turnedFaceUp(TurnHistory.EMPTY, permanent.getId())).isFalse();
    }
}
