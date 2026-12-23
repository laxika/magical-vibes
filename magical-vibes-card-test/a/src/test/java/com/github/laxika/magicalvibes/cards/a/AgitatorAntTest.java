package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Blightbeetle;
import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.cards.d.DeadlyInsect;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.Tatterkite;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgitatorAnt.class, GrizzlyBears.class, DeadlyInsect.class, Tatterkite.class, Blightbeetle.class,
        VorinclexMonstrousRaider.class, HardenedScales.class, CorpsejackMenace.class, Shock.class})
class AgitatorAntTest extends BaseCardTest {

    @Test
    @DisplayName("Every player chooses before any counters are put, then each chosen creature gets them and is goaded")
    void everyPlayerChoosesBeforeCountersThenEachChosenCreatureIsGoaded() {
        harness.addToBattlefield(player1, new AgitatorAnt());
        Permanent player1Creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player2Creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(player1Creature.getId()));

        assertThat(choice().playerId()).isEqualTo(player2.getId());
        assertThat(player1Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.handleMultiplePermanentsChosen(player2, List.of(player2Creature.getId()));

        assertThat(player1Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(player2Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        // Goad is two requirements (CR 701.15b): it attacks, and it attacks a player other than the one who goaded it.
        assertThat(als.getMustAttackRequirementCount(gd, player1Creature)).isEqualTo(2);
        assertThat(als.getMustAttackRequirementCount(gd, player2Creature)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The goad ends at the Ant's controller's next turn")
    void goadExpiresAtAgitatorControllersNextTurn() {
        harness.addToBattlefield(player1, new AgitatorAnt());
        Permanent player1Creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player2Creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(player1Creature.getId()));
        harness.handleMultiplePermanentsChosen(player2, List.of(player2Creature.getId()));

        gd.rulesEvents.occur(new TurnEvent.Began(player1.getId()));

        assertThat(als.getMustAttackRequirementCount(gd, player1Creature)).isZero();
        assertThat(als.getMustAttackRequirementCount(gd, player2Creature)).isZero();
    }

    @Test
    @DisplayName("A creature with shroud can be chosen because the ability doesn't target")
    void creatureWithShroudCanBeChosenBecauseTheAbilityDoesNotTarget() {
        harness.addToBattlefield(player1, new AgitatorAnt());
        Permanent insect = harness.addToBattlefieldAndReturn(player1, new DeadlyInsect());
        harness.addToBattlefield(player2, new GrizzlyBears());

        advanceToEndStep(player1);

        assertThat(choice().validIds()).contains(insect.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(insect.getId()));
        harness.handleMultiplePermanentsChosen(player2, List.of());

        assertThat(insect.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        // Goad is two requirements (CR 701.15b): it attacks, and it attacks a player other than the one who goaded it.
        assertThat(als.getMustAttackRequirementCount(gd, insect)).isEqualTo(2);
    }

    @Test
    @DisplayName("A player who chooses none gets no counters and no goad")
    void decliningDoesNotPutCountersOnOrGoadAnyCreature() {
        Permanent ant = harness.addToBattlefieldAndReturn(player1, new AgitatorAnt());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player2, List.of());

        assertThat(ant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(als.getMustAttackRequirementCount(gd, ant)).isZero();
        assertThat(als.getMustAttackRequirementCount(gd, opponentCreature)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doesn't trigger at an opponent's end step")
    void doesNotTriggerAtOpponentsEndStep() {
        Permanent ant = harness.addToBattlefieldAndReturn(player1, new AgitatorAnt());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(ant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Each player may decline on their own, and only the chosen creature gets counters and is goaded")
    void onePlayerDecliningDoesNotStopTheOther() {
        Permanent ant = harness.addToBattlefieldAndReturn(player1, new AgitatorAnt());
        Permanent chosen = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent notChosen = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        assertThat(choice().validIds()).containsExactlyInAnyOrder(chosen.getId(), notChosen.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(chosen.getId()));

        assertThat(chosen.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.isGoaded(gd, chosen)).isTrue();
        assertThat(notChosen.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.isGoaded(gd, notChosen)).isFalse();
        assertThat(gqs.isGoaded(gd, ant)).isFalse();
    }

    @Test
    @DisplayName("An opponent's goaded creature must attack during that opponent's turn")
    void goadedCreatureMustAttackOnOpponentsTurn() {
        harness.addToBattlefield(player1, new AgitatorAnt());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player2, List.of(opponentCreature.getId()));

        assertThatThrownBy(() -> declareAttackers(player2, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
    }

    @Test
    @CardUsed({AgitatorAnt.class, GrizzlyBears.class, Tatterkite.class})
    @DisplayName("A creature that can't have counters put on it can't be chosen")
    void creatureThatCantHaveCountersCantBeChosen() {
        harness.addToBattlefield(player1, new AgitatorAnt());
        Permanent kite = harness.addToBattlefieldAndReturn(player1, new Tatterkite());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        advanceToEndStep(player1);

        assertThat(choice().validIds()).contains(bears.getId()).doesNotContain(kite.getId());
    }

    @Test
    @CardUsed({AgitatorAnt.class, GrizzlyBears.class, Blightbeetle.class})
    @DisplayName("An opponent whose creatures can't have +1/+1 counters put on them has nothing to choose")
    void playerWithOnlyCreaturesThatCantHavePlusOneCountersIsNotAsked() {
        Permanent ant = harness.addToBattlefieldAndReturn(player1, new AgitatorAnt());
        harness.addToBattlefield(player1, new Blightbeetle());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(ant.getId()));

        assertThat(choice()).isNull();
        assertThat(ant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.isGoaded(gd, ant)).isTrue();
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.isGoaded(gd, opponentCreature)).isFalse();
    }

    @Test
    @CardUsed({AgitatorAnt.class, GrizzlyBears.class, VorinclexMonstrousRaider.class})
    @DisplayName("Each player puts the counters on their own creature, so Vorinclex doubles its controller's and halves the opponent's")
    void eachPlayerPutsTheirOwnCounters() {
        Permanent ant = harness.addToBattlefieldAndReturn(player1, new AgitatorAnt());
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(ant.getId()));
        harness.handleMultiplePermanentsChosen(player2, List.of(opponentCreature.getId()));

        assertThat(ant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.isGoaded(gd, ant)).isTrue();
        assertThat(gqs.isGoaded(gd, opponentCreature)).isTrue();
    }

    @Test
    @CardUsed({AgitatorAnt.class, GrizzlyBears.class, HardenedScales.class, CorpsejackMenace.class})
    @DisplayName("Every chosen creature is still goaded after a player orders the counter replacement effects")
    void goadsEveryChosenCreatureAfterReplacementOrderChoice() {
        Permanent ant = harness.addToBattlefieldAndReturn(player1, new AgitatorAnt());
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(ant.getId()));
        harness.handleMultiplePermanentsChosen(player2, List.of(opponentCreature.getId()));

        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order).isNotNull();
        assertThat(order.playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, order.options().stream()
                .filter(option -> option.contains("Hardened Scales"))
                .findFirst().orElseThrow());

        assertThat(ant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.isGoaded(gd, ant)).isTrue();
        assertThat(gqs.isGoaded(gd, opponentCreature)).isTrue();
    }

    @Test
    @CardUsed({AgitatorAnt.class, GrizzlyBears.class, Shock.class})
    @DisplayName("The ability still resolves for every player after the Ant dies in response")
    void resolvesAfterAntDiesInResponse() {
        Permanent ant = harness.addToBattlefieldAndReturn(player1, new AgitatorAnt());
        Permanent player1Creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player2Creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, ant.getId());
        harness.assertInGraveyard(player1, "Agitator Ant");
        harness.passBothPriorities();

        assertThat(choice().validIds()).containsExactly(player1Creature.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(player1Creature.getId()));
        harness.handleMultiplePermanentsChosen(player2, List.of(player2Creature.getId()));

        assertThat(player1Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(player2Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.isGoaded(gd, player1Creature)).isTrue();
        assertThat(gqs.isGoaded(gd, player2Creature)).isTrue();
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();
        assertThat(choice().playerId()).isEqualTo(player1.getId());
    }

    private PendingInteraction.MultiPermanentChoice choice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
    }
}
