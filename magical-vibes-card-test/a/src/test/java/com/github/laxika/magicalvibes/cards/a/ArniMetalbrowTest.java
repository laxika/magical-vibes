package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.IlhargTheRazeBoar;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.p.PhantasmalImage;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Mountain.class, ArniMetalbrow.class, GrizzlyBears.class, HillGiant.class, IlhargTheRazeBoar.class,
        JaceBeleren.class, LlanowarElves.class, PhantasmalImage.class})
class ArniMetalbrowTest extends BaseCardTest {

    @Test
    @DisplayName("A creature put onto the battlefield attacking triggers the ability again, bounded by its own mana value")
    void creaturePutOntoBattlefieldTriggersAbilityAgain() {
        addCreatureReady(player1, new ArniMetalbrow());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new LlanowarElves()));
        harness.addMana(player1, ManaColor.RED, 4);

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.HandCardChoice.class).validIndices())
                .containsExactly(1);
        harness.handleCardChosen(player1, 1);

        Permanent elves = findPermanent(player1, "Llanowar Elves");
        assertThat(elves.isTapped()).isTrue();
        assertThat(elves.isAttacking()).isTrue();
        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature that enters without attacking doesn't trigger the ability")
    void creatureEnteringWithoutAttackingDoesNotTrigger() {
        addCreatureReady(player1, new ArniMetalbrow());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("An opponent's attacking creature doesn't trigger the ability")
    void opponentsAttackerDoesNotTrigger() {
        addCreatureReady(player1, new ArniMetalbrow());
        addCreatureReady(player2, new HillGiant());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 2);

        declareAttackers(player2, List.of(0));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("A creature put onto the battlefield attacking triggers the ability when its controller chooses what it attacks")
    void enteringAttackerTriggersAbilityWhenOpponentControlsAPlaneswalker() {
        addCreatureReady(player1, new ArniMetalbrow());
        addJace();
        harness.setHand(player1, List.of(new GrizzlyBears(), new LlanowarElves()));
        harness.addMana(player1, ManaColor.RED, 4);

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("After the attacked planeswalker leaves, the creature put onto the battlefield attacks the defending player")
    void enteringAttackerAttacksPlayerAfterAttackedPlaneswalkerLeft() {
        addCreatureReady(player1, new ArniMetalbrow());
        Permanent jace = addJace();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        harness.inMutationScope(() -> harness.getCombatAttackService().declareAttackers(
                gd, player1, List.of(0), Map.of(0, jace.getId())));
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, jace));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.isAttacking()).isTrue();
        assertThat(bears.getAttackTarget()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("A Phantasmal Image put onto the battlefield as a copy can attack a planeswalker while Arni attacks the player")
    void enteringCopyCanAttackAPlaneswalker() {
        addCreatureReady(player1, new ArniMetalbrow());
        Permanent jace = addJace();
        Permanent giant = addCreatureReady(player2, new HillGiant());
        harness.setHand(player1, List.of(new PhantasmalImage()));
        harness.addMana(player1, ManaColor.RED, 2);

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, giant.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPermanentIds()).contains(jace.getId());
        assertThat(choice.validPlayerIds()).contains(player2.getId());
        harness.handlePermanentChosen(player1, jace.getId());
        assertThat(findPermanent(player1, "Hill Giant").getAttackTarget()).isEqualTo(jace.getId());
    }

    private Permanent addJace() {
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        return jace;
    }

    @Test
    @DisplayName("Declining to pay leaves the creature card in hand")
    void decliningPaymentLeavesCreatureInHand() {
        addCreatureReady(player1, new ArniMetalbrow());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(countPermanents(player1, "Grizzly Bears")).isZero();
        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Grizzly Bears");
    }

    @Test
    @DisplayName("A creature card with mana value equal to the attacker's can't be put onto the battlefield")
    void equalManaValueCreatureCannotBePutOntoBattlefield() {
        addCreatureReady(player1, new ArniMetalbrow());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        declareAttackers(List.of(1));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("After paying, the player may still put no creature card onto the battlefield")
    void paymentDoesNotRequirePuttingACreatureOntoBattlefield() {
        addCreatureReady(player1, new ArniMetalbrow());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, -1);

        assertThat(countPermanents(player1, "Grizzly Bears")).isZero();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The attacker's current mana value is used if it became a copy of another creature")
    void manaValueUsesCurrentCharacteristicsAfterAttackerBecomesACopy() {
        addCreatureReady(player1, new ArniMetalbrow());
        Permanent attacker = addCreatureReady(player1, new HillGiant());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        declareAttackers(List.of(1));
        attacker.setCard(new GrizzlyBears());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A creature put in by the enters-attacking trigger attacks the defending player while Arni isn't attacking")
    void enteringAttackingTriggerHasDefendingPlayerWhenArniIsNotAttacking() {
        addCreatureReady(player1, new ArniMetalbrow());
        addCreatureReady(player1, new IlhargTheRazeBoar());
        harness.setHand(player1, List.of(new HillGiant(), new GrizzlyBears()));

        declareAttackers(List.of(1));
        harness.addToBattlefield(player1, new Mountain());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.isAttacking()).isTrue();
        assertThat(bears.getAttackTarget()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Paying for the attack trigger puts a lower-mana-value creature onto the battlefield tapped and attacking")
    void attackTriggerPutsLowerManaValueCreatureTappedAndAttacking() {
        addCreatureReady(player1, new ArniMetalbrow());
        harness.setHand(player1, List.of(new GrizzlyBears(), new HillGiant()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.isAttacking()).isTrue();
        assertThat(bears.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Hill Giant");
    }

    @Test
    @DisplayName("Entering attacking causes Arni Metalbrow's ability to trigger")
    void enteringAttackingTriggersAbility() {
        addCreatureReady(player1, new IlhargTheRazeBoar());
        harness.setHand(player1, List.of(new ArniMetalbrow(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.isAttacking()).isTrue();
        assertThat(bears.getAttackTarget()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("An attacker that left before the ability resolves bounds the choice by its last-known mana value")
    void attackerThatLeftBoundsTheChoiceByItsLastKnownManaValue() {
        addCreatureReady(player1, new ArniMetalbrow());
        Permanent giant = addCreatureReady(player1, new HillGiant());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        declareAttackers(List.of(1));
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, giant);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }
}
