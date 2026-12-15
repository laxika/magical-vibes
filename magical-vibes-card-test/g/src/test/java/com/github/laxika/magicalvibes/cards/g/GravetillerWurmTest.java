package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import com.github.laxika.magicalvibes.model.CounterType;

@CardUsed({GravetillerWurm.class, Shock.class, GrizzlyBears.class})
class GravetillerWurmTest extends BaseCardTest {

    

    @Test
    @DisplayName("Enters as a 4/4 without morbid (no counters)")
    void entersWithoutMorbid() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GravetillerWurm()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        Permanent wurm = findPermanent(player1, "Gravetiller Wurm");

        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Enters with four +1/+1 counters when morbid is met (effectively 8/8)")
    void entersWithMorbidCounters() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GravetillerWurm()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent wurm = findPermanent(player1, "Gravetiller Wurm");

        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, wurm)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, wurm)).isEqualTo(8);
    }

    @Test
    @DisplayName("Killing a creature with Shock enables morbid for Gravetiller Wurm")
    void actualCreatureDeathEnablesMorbid() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Shock(), new GravetillerWurm()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addToBattlefield(player2, new GrizzlyBears());

        java.util.UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, bearsId);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent wurm = findPermanent(player1, "Gravetiller Wurm");

        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, wurm)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, wurm)).isEqualTo(8);
    }

    @Test
    @DisplayName("Morbid counters are present immediately on entry without a triggered ability")
    void morbidCountersArePresentAsSpellResolves() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Shock(), new GravetillerWurm()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player2, "Grizzly Bears"));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent wurm = findPermanent(player1, "Gravetiller Wurm");
        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Putting the Wurm onto the battlefield without casting still gives exactly four morbid counters")
    void uncastEntryWithMultipleDeathsGetsFourCounters() {
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 2);
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 1);

        Permanent wurm = harness.enterBattlefieldAndReturn(player1, new GravetillerWurm());

        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A creature card already in a graveyard does not enable morbid")
    void creatureInGraveyardWithoutDeathThisTurnDoesNotEnableMorbid() {
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        Permanent wurm = harness.enterBattlefieldAndReturn(player1, new GravetillerWurm());

        assertThat(wurm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }
}
