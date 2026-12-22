package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrazedGoblin;
import com.github.laxika.magicalvibes.cards.d.DarksteelGargoyle;
import com.github.laxika.magicalvibes.cards.o.Oxidize;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcboundOverseer.class, ArcboundBruiser.class, CrazedGoblin.class,
        DarksteelGargoyle.class, Oxidize.class})
class ArcboundOverseerTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with six +1/+1 counters")
    void entersWithSixPlusOnePlusOneCounters() {
        harness.castFromHand(player1, new ArcboundOverseer(), "{8}");
        harness.passBothPriorities();

        Permanent overseer = findPermanent(player1, "Arcbound Overseer");
        assertThat(overseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
    }

    @Test
    @DisplayName("Your upkeep puts a +1/+1 counter on each creature you control with modular and no other creature")
    void upkeepPutsCountersOnEachControlledCreatureWithModular() {
        Permanent overseer = addCreatureReady(player1, new ArcboundOverseer());
        overseer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());
        Permanent opponentBruiser = addCreatureReady(player2, new ArcboundBruiser());
        opponentBruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(overseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(7);
        assertThat(bruiser.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opponentBruiser.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("When it dies, its controller may put its +1/+1 counters on target artifact creature")
    void modularMayPutItsCountersOnTargetArtifactCreatureWhenItDies() {
        Permanent overseer = addCreatureReady(player1, new ArcboundOverseer());
        overseer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());

        destroyOverseer(overseer);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId()).doesNotContain(goblin.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
    }

    @Test
    @DisplayName("An opponent's upkeep puts no counters on your creatures with modular")
    void opponentUpkeepDoesNotPutCountersOnModularCreatures() {
        Permanent overseer = addCreatureReady(player1, new ArcboundOverseer());
        overseer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(overseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(bruiser.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular can put every counter it died with on an opponent's artifact creature")
    void modularCanPutAllCountersAtDeathOnOpponentsArtifactCreature() {
        Permanent overseer = addCreatureReady(player1, new ArcboundOverseer());
        overseer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        Permanent gargoyle = addCreatureReady(player2, new DarksteelGargoyle());

        advanceToUpkeep(player1);
        resolveAllTriggers();
        assertThat(overseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(7);

        destroyOverseer(overseer);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(7);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(overseer);
    }

    @Test
    @DisplayName("Declining modular puts no counters on the target")
    void modularMayDeclineToPutItsCountersOnTargetArtifactCreature() {
        Permanent overseer = addCreatureReady(player1, new ArcboundOverseer());
        overseer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyOverseer(overseer);

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The upkeep ability still resolves when Arcbound Overseer dies in response")
    void upkeepAbilityResolvesAfterOverseerDiesInResponse() {
        Permanent overseer = addCreatureReady(player1, new ArcboundOverseer());
        overseer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new Oxidize()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, overseer.getId());
        harness.assertInGraveyard(player1, "Arcbound Overseer");

        harness.handlePermanentChosen(player1, bruiser.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(bruiser.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(9);

        resolveAllTriggers();
        assertThat(bruiser.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(10);
    }

    @Test
    @DisplayName("Dying from -1/-1 counters still gives the target every +1/+1 counter it had")
    void deathFromMinusCountersStillUsesAllPlusCounters() {
        Permanent overseer = addCreatureReady(player1, new ArcboundOverseer());
        overseer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        overseer.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 6);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arcbound Overseer");
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(gargoyle.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    private void destroyOverseer(Permanent overseer) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, overseer.getId());
    }
}
