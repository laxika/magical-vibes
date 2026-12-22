package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrazedGoblin;
import com.github.laxika.magicalvibes.cards.d.DarksteelGargoyle;
import com.github.laxika.magicalvibes.cards.e.EchoingTruth;
import com.github.laxika.magicalvibes.cards.o.Oxidize;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcboundSlith.class, CrazedGoblin.class, DarksteelGargoyle.class, EchoingTruth.class,
        Oxidize.class})
class ArcboundSlithTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with one +1/+1 counter")
    void entersWithOnePlusOneCounter() {
        harness.setHand(player1, List.of(new ArcboundSlith()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent slith = findPermanent(player1, "Arcbound Slith");
        assertThat(slith.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Gets a +1/+1 counter when it deals combat damage to a player")
    void getsACounterWhenItDealsCombatDamageToAPlayer() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        slith.setAttacking(true);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(slith.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Modular may put its counter on target artifact creature but can't target a nonartifact creature")
    void modularMayPutItsCountersOnTargetArtifactCreatureWhenItDies() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());

        destroySlith(slith);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId()).doesNotContain(goblin.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining modular puts no counters on the target")
    void modularMayDeclineToPutItsCountersOnTargetArtifactCreatureWhenItDies() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroySlith(slith);

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular can put all its counters on an opponent's artifact creature")
    void modularCanPutAllItsCountersOnAnOpponentsArtifactCreature() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player2, new DarksteelGargoyle());

        destroySlith(slith);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Gets only one counter when it deals several combat damage to a player")
    void gainsOnlyOneCounterEvenWhenItDealsSeveralCombatDamage() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        slith.setAttacking(true);
        harness.setLife(player2, 20);

        resolveCombat();
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        assertThat(slith.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Modular does nothing when there is no artifact creature to target")
    void modularDoesNothingWhenThereIsNoArtifactCreatureToTarget() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());

        destroySlith(slith);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(slith);
        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The modular choice describes +1/+1 counters")
    void modularChoiceDescribesPlusOnePlusOneCounters() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroySlith(slith);
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();

        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        String description = choice.description().renderPublic();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(description).contains("+1/+1").doesNotContain("-1/-1");
    }

    @Test
    @DisplayName("Gets no counter when it is blocked and deals combat damage only to a creature")
    void getsNoCounterForCombatDamageToACreature() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        addCreatureReady(player2, new CrazedGoblin());
        harness.setLife(player2, 20);

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player2, "Crazed Goblin");
        assertThat(slith.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular counts the +1/+1 counters it had when -1/-1 counters reduce its toughness to 0")
    void modularCountsPlusCountersWhenMinusCountersKillIt() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        slith.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arcbound Slith");

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Modular doesn't resolve when its target left the battlefield in response")
    void modularDoesNotResolveWhenTargetLeftInResponse() {
        Permanent slith = addCreatureReady(player1, new ArcboundSlith());
        slith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        Permanent otherSlith = addCreatureReady(player1, new ArcboundSlith());
        otherSlith.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        destroySlith(slith);
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.setHand(player2, List.of(new EchoingTruth()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, gargoyle.getId());
        harness.assertInHand(player1, "Darksteel Gargoyle");

        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(otherSlith.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private void destroySlith(Permanent slith) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, slith.getId());
    }
}
