package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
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
                .append(new TapEvent.LandTappedForMana(alice, UUID.randomUUID(),
                        new TapEvent.ProducedMana(Set.of(ManaColor.GREEN), false)), alice);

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

    @Test
    @DisplayName("A tap is its permanent's first this turn only when no tap of that permanent is recorded before it")
    void firstTapOfItsPermanent() {
        Permanent permanent = new Permanent(new Card());
        Permanent other = new Permanent(new Card());
        TapEvent.BecameTapped otherTap = new TapEvent.BecameTapped(other, null, false);
        TapEvent.BecameTapped first = new TapEvent.BecameTapped(permanent, null, false);
        TapEvent.BecameTapped second = new TapEvent.BecameTapped(permanent, null, false);
        TurnHistory history = TurnHistory.EMPTY.withPending(
                List.of(new RulesEventBatch(1, List.<RulesEvent>of(otherTap, first, second), new TurnStamp(0, alice))), 0);

        assertThat(PermanentStatusHistory.firstTapOfItsPermanent(history, first)).isTrue();
        assertThat(PermanentStatusHistory.firstTapOfItsPermanent(history, second)).isFalse();
        assertThat(PermanentStatusHistory.firstTapOfItsPermanent(history, otherTap)).isTrue();
    }

    @Test
    @DisplayName("A tap drained earlier this turn makes a later tap of the same permanent not its first")
    void drainedTapIsEarlier() {
        Permanent permanent = new Permanent(new Card());
        TapEvent.BecameTapped later = new TapEvent.BecameTapped(permanent, null, false);
        TurnHistory history = TurnHistory.EMPTY
                .append(new TapEvent.BecameTapped(permanent, null, false), alice)
                .withPending(List.of(new RulesEventBatch(2, List.<RulesEvent>of(later), new TurnStamp(0, alice))), 0);

        assertThat(PermanentStatusHistory.firstTapOfItsPermanent(history, later)).isFalse();
    }

    @Test
    @DisplayName("Each regeneration of a permanent counts, and no other change of it")
    void timesRegenerated() {
        UUID player = UUID.randomUUID();
        Permanent starfish = new Permanent(new Card());
        TurnHistory history = TurnHistory.EMPTY
                .append(new PermanentChangeEvent(PermanentChange.REGENERATED, starfish, player), player)
                .append(new PermanentChangeEvent(PermanentChange.TURNED_FACE_UP, starfish, player), player)
                .append(new PermanentChangeEvent(PermanentChange.REGENERATED, starfish, player), player);

        assertThat(PermanentStatusHistory.timesRegenerated(history, starfish.getId())).isEqualTo(2);
        assertThat(PermanentStatusHistory.timesRegenerated(history, UUID.randomUUID())).isZero();
    }
}
