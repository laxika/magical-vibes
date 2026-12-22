package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Censor;
import com.github.laxika.magicalvibes.cards.c.Compulsion;
import com.github.laxika.magicalvibes.cards.g.Goatnap;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GusthasScepter;
import com.github.laxika.magicalvibes.cards.m.MotherBear;
import com.github.laxika.magicalvibes.cards.s.SecludedSteppe;
import com.github.laxika.magicalvibes.cards.s.SplicersSkill;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AstralDrift.class, Censor.class, Compulsion.class, Goatnap.class, GrizzlyBears.class, GusthasScepter.class,
        MotherBear.class, SecludedSteppe.class, SplicersSkill.class})
class AstralDriftTest extends BaseCardTest {

    @Test
    @DisplayName("Cycling may exile a target creature until the next end step")
    void cyclingMayExileCreatureUntilNextEndStep() {
        harness.addToBattlefield(player1, new AstralDrift());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Censor()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(creature.getId()));
        harness.assertInGraveyard(player1, "Censor");
        harness.assertInHand(player1, "Grizzly Bears");

        advanceToEndStep();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> !permanent.getId().equals(creature.getId())
                        && permanent.getCard().getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Declining the cycling trigger leaves the creature in play")
    void decliningTriggerDoesNotExileCreature() {
        harness.addToBattlefield(player1, new AstralDrift());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Censor()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getId().equals(creature.getId()));
    }

    @Test
    @DisplayName("The cycling trigger only targets creatures")
    void cyclingCannotTargetNonCreature() {
        harness.addToBattlefield(player1, new AstralDrift());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new GusthasScepter());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Censor()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("A normal discard does not trigger Astral Drift")
    void normalDiscardDoesNotTrigger() {
        harness.addToBattlefield(player1, new AstralDrift());
        harness.addToBattlefield(player1, new Compulsion());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Censor()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        harness.activateAbility(player1, 1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Censor");
        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getId().equals(creature.getId()));
    }

    @Test
    @CardUsed({AstralDrift.class, MotherBear.class, SecludedSteppe.class})
    @DisplayName("With no creature to target, cycling only draws a card")
    void cyclingWithoutLegalTargetOnlyDraws() {
        harness.addToBattlefield(player1, new AstralDrift());
        harness.setHand(player1, List.of(new SecludedSteppe()));
        harness.setLibrary(player1, List.of(new MotherBear()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateHandAbility(player1, 0, null);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Mother Bear");
        harness.assertOnBattlefield(player1, "Astral Drift");
    }

    @Test
    @CardUsed({AstralDrift.class, MotherBear.class, SecludedSteppe.class, SplicersSkill.class})
    @DisplayName("An exiled token ceases to exist and does not return")
    void exiledTokenDoesNotReturn() {
        harness.addToBattlefield(player1, new AstralDrift());
        harness.setHand(player1, List.of(new SplicersSkill()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castAndResolveSorcery(player1, 0, (UUID) null);
        Permanent token = findPermanent(player1, "Phyrexian Golem");

        cycleSteppeExiling(token);

        harness.assertNotOnBattlefield(player1, "Phyrexian Golem");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        advanceToEndStep();
        harness.assertNotOnBattlefield(player1, "Phyrexian Golem");
    }

    @Test
    @CardUsed({AstralDrift.class, Goatnap.class, MotherBear.class, SecludedSteppe.class})
    @DisplayName("A creature controlled temporarily returns under its owner's control")
    void stolenCreatureReturnsUnderOwnersControl() {
        harness.addToBattlefield(player1, new AstralDrift());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new MotherBear());
        harness.setHand(player1, List.of(new Goatnap()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveSorcery(player1, 0, creature.getId());
        harness.assertOnBattlefield(player1, "Mother Bear");

        cycleSteppeExiling(creature);

        harness.assertNotOnBattlefield(player1, "Mother Bear");
        advanceToEndStep();
        harness.assertOnBattlefield(player2, "Mother Bear");
        harness.assertNotOnBattlefield(player1, "Mother Bear");
    }

    @Test
    @CardUsed({AstralDrift.class, MotherBear.class})
    @DisplayName("Cycling Astral Drift triggers both itself and another Astral Drift on the battlefield")
    void cyclingAstralDriftAlsoTriggersAnotherOnBattlefield() {
        harness.addToBattlefield(player1, new AstralDrift());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new MotherBear());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new MotherBear());
        harness.setHand(player1, List.of(new AstralDrift()));
        harness.setLibrary(player1, List.of(new MotherBear()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        Iterator<Permanent> targets = List.of(first, second).iterator();

        harness.activateHandAbility(player1, 0, null);
        while (gd.interaction.isAwaitingInput() || !gd.stack.isEmpty()) {
            PendingInteraction interaction = gd.interaction.activeInteraction();
            if (interaction instanceof PendingInteraction.PermanentChoice) {
                harness.handlePermanentChosen(player1, targets.next().getId());
            } else if (interaction instanceof PendingInteraction.MayAbilityChoice) {
                harness.handleMayAbilityChosen(player1, true);
            } else if (interaction instanceof PendingInteraction.ColorChoice) {
                harness.chooseTriggerToStackNext(player1, "");
            } else {
                assertThat(gd.interaction.isAwaitingInput()).isFalse();
                harness.passBothPriorities();
            }
        }

        assertThat(targets.hasNext()).isFalse();
        harness.assertNotOnBattlefield(player2, "Mother Bear");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        advanceToEndStep();
        assertThat(countPermanents(player2, "Mother Bear")).isEqualTo(2);
    }

    @Test
    @CardUsed({AstralDrift.class, MotherBear.class})
    @DisplayName("Cycling Astral Drift from hand triggers exile before drawing")
    void cyclingAstralDriftItselfTriggers() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new MotherBear());
        harness.setHand(player1, List.of(new AstralDrift()));
        harness.setLibrary(player1, List.of(new MotherBear()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player2, "Mother Bear");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        resolveAllTriggers();
        harness.assertInHand(player1, "Mother Bear");
        harness.assertInGraveyard(player1, "Astral Drift");
        advanceToEndStep();
        harness.assertOnBattlefield(player2, "Mother Bear");
    }

    @Test
    @DisplayName("The return at the next end step uses the stack")
    void endStepReturnWaitsForDelayedTriggerToResolve() {
        harness.addToBattlefield(player1, new AstralDrift());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Censor()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.stack).isNotEmpty();
        resolveAllTriggers();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("An opponent cycling a card does not trigger your Astral Drift")
    void opponentCyclingDoesNotTrigger() {
        harness.addToBattlefield(player1, new AstralDrift());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player2, List.of(new Censor()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateHandAbility(player2, 0, null);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getId().equals(creature.getId()));
    }

    @Test
    @DisplayName("Cycling during an end step delays the return until the next turn's end step")
    void cyclingDuringEndStepReturnsNextTurn() {
        harness.addToBattlefield(player1, new AstralDrift());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Censor()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.passUntil(player2, TurnStep.END_STEP);
        resolveAllTriggers();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    private void cycleSteppeExiling(Permanent target) {
        harness.setHand(player1, List.of(new SecludedSteppe()));
        harness.setLibrary(player1, List.of(new MotherBear()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateHandAbility(player1, 0, null);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
    }

    private void advanceToEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();
    }
}
