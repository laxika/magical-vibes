package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HapatraTheDesertFang.class, GrizzlyBears.class, HillGiant.class})
class HapatraTheDesertFangTest extends BaseCardTest {

    @Test
    @DisplayName("Puts -1/-1 counters equal to the greatest mana value in your graveyard on the target")
    void putsCountersEqualToGreatestManaValue() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new HillGiant()));
        Permanent target = addCreatureReady(player2, new HillGiant());
        Permanent other = addCreatureReady(player2, new HillGiant());

        castHapatra(List.of(target.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        harness.assertInGraveyard(player2, "Hill Giant");
        assertThat(other.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("X counts only your graveyard, not an opponent's")
    void countsOnlyYourGraveyard() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new HillGiant()));
        Permanent target = addCreatureReady(player2, new HillGiant());

        castHapatra(List.of(target.getId()));

        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("With an empty graveyard X is 0 and no counters are put")
    void emptyGraveyardPutsNoCounters() {
        Permanent target = addCreatureReady(player2, new HillGiant());

        castHapatra(List.of(target.getId()));

        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Up to one target — enters with no target chosen")
    void canChooseNoTargets() {
        addCreatureReady(player2, new HillGiant());

        castHapatra(List.of());

        harness.assertOnBattlefield(player1, "Hapatra, the Desert Fang");
    }

    @Test
    @DisplayName("Cannot target two creatures controlled by the same opponent")
    void cannotTargetTwoOfSameOpponent() {
        Permanent first = addCreatureReady(player2, new HillGiant());
        Permanent second = addCreatureReady(player2, new HillGiant());
        prepareCast();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a creature you control")
    void cannotTargetOwnCreature() {
        Permanent own = addCreatureReady(player1, new HillGiant());
        prepareCast();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, List.of(own.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castHapatra(List<UUID> targetIds) {
        prepareCast();
        harness.castCreature(player1, 0, targetIds);
        resolveAllTriggers();
    }

    private void prepareCast() {
        harness.setHand(player1, List.of(new HapatraTheDesertFang()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
