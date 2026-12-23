package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DomriRade;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.Solemnity;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuronVeneratedGuardian.class, GrizzlyBears.class, SerraAngel.class, Murder.class, GiantGrowth.class,
        HillGiant.class, LlanowarElves.class, Solemnity.class, DomriRade.class})
class AuronVeneratedGuardianTest extends BaseCardTest {

    @Test
    @DisplayName("A creature with power equal to Auron's power after the counter can't be targeted")
    void equalPowerCreatureIsNotALegalTarget() {
        Permanent auron = addCreatureReady(player1, new AuronVeneratedGuardian());
        addCreatureReady(player2, new HillGiant());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(auron.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        // No target is asked for: combat has gone on to the blocks of the defending player's creature.
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.BlockerDeclaration.class);
        harness.assertOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @DisplayName("Nothing is exiled when the +1/+1 counter can't be put on Auron")
    void noCounterMeansNoReflexiveAbility() {
        Permanent auron = addCreatureReady(player1, new AuronVeneratedGuardian());
        harness.addToBattlefield(player2, new Solemnity());
        addCreatureReady(player2, new LlanowarElves());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(auron.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        // No target is asked for: combat has gone on to the blocks of the defending player's creature.
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.BlockerDeclaration.class);
        harness.assertOnBattlefield(player2, "Llanowar Elves");
    }

    @Test
    @DisplayName("Raising Auron's power in response to the attack trigger makes bigger creatures legal targets")
    void currentPowerIsUsedWhenTheTargetIsChosen() {
        Permanent auron = addCreatureReady(player1, new AuronVeneratedGuardian());
        Permanent angel = addCreatureReady(player2, new SerraAngel());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        declareAttackers(List.of(0));
        harness.castAndResolveInstant(player1, 0, auron.getId());
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(angel.getId());
        harness.handlePermanentChosen(player1, angel.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Serra Angel");
    }

    @Test
    @DisplayName("Attacking a planeswalker lets Auron exile a creature its controller controls")
    void attackingPlaneswalkerExilesItsControllersCreature() {
        addCreatureReady(player1, new AuronVeneratedGuardian());
        Permanent domri = harness.addToBattlefieldAndReturn(player2, new DomriRade());
        domri.setCounterCount(CounterType.LOYALTY, 3);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0), Map.of(0, domri.getId()));
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(bears.getId());
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The counter is put on Auron before the exile target is chosen")
    void attackPutsCounterBeforeChoosingExileTarget() {
        Permanent auron = addCreatureReady(player1, new AuronVeneratedGuardian());
        Permanent weakCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent equalOrGreaterCreature = addCreatureReady(player2, new SerraAngel());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(auron.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(weakCreature.getId());
        assertThat(choice.validIds()).doesNotContain(equalOrGreaterCreature.getId());

        harness.handlePermanentChosen(player1, weakCreature.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("The exiled creature returns when Auron leaves the battlefield")
    void exiledCreatureReturnsWhenAuronLeaves() {
        Permanent auron = addCreatureReady(player1, new AuronVeneratedGuardian());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player2, 0, auron.getId());

        assertThat(findPermanents(player1, "Auron, Venerated Guardian")).isEmpty();
        assertThat(findPermanents(player2, "Grizzly Bears")).hasSize(1);
    }

    @Test
    @DisplayName("Auron gets the counter and stays untapped when the defending player has no creatures")
    void counterIsPlacedEvenWhenDefenderHasNoCreatures() {
        Permanent auron = addCreatureReady(player1, new AuronVeneratedGuardian());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(auron.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(auron.isTapped()).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Only creatures the defending player controls can be exiled")
    void ownCreaturesCannotBeExiledByShootingStar() {
        Permanent auron = addCreatureReady(player1, new AuronVeneratedGuardian());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(target.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(auron.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Nothing is exiled when Auron dies before the attack trigger resolves")
    void killingAuronBeforeAttackTriggerResolvesDoesNotExileAnything() {
        Permanent auron = addCreatureReady(player1, new AuronVeneratedGuardian());
        addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);

        declareAttackers(List.of(0));
        harness.castAndResolveInstant(player2, 0, auron.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Auron, Venerated Guardian");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The target isn't exiled when Auron dies in response to the reflexive ability")
    void killingAuronInResponseToReflexiveTriggerDoesNotExileTarget() {
        Permanent auron = addCreatureReady(player1, new AuronVeneratedGuardian());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.castAndResolveInstant(player2, 0, auron.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Auron, Venerated Guardian");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A target whose power is no longer less than Auron's isn't exiled")
    void targetThatGrowsBeyondAuronsPowerIsNotExiled() {
        addCreatureReady(player1, new AuronVeneratedGuardian());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new GiantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.castAndResolveInstant(player2, 0, target.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }
}
