package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Inspiration;
import com.github.laxika.magicalvibes.cards.u.UginTheSpiritDragon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AleshaWhoSmilesAtDeath.class, Clone.class, GrizzlyBears.class, HillGiant.class, Inspiration.class, UginTheSpiritDragon.class})
class AleshaWhoSmilesAtDeathTest extends BaseCardTest {

    @Test
    @DisplayName("The attack trigger can target only creature cards with power 2 or less")
    void attackTriggerOnlyOffersCreatureCardsWithPowerAtMostTwo() {
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Card valid = new GrizzlyBears();
        Card tooPowerful = new HillGiant();
        Card nonCreature = new Inspiration();
        harness.setGraveyard(player1, List.of(valid, tooPowerful, nonCreature));

        declareAttackers(List.of(0));

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(valid.getId());
    }

    @Test
    @DisplayName("Paying returns the target tapped and attacking without it having attacked")
    void payingTwoHybridManaReturnsTheChosenCreatureTappedAndAttacking() {
        gd.orderedPlayerIds.forEach(id -> gd.playerAutoStopSteps.put(id,
                java.util.EnumSet.allOf(com.github.laxika.magicalvibes.model.TurnStep.class)));
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Card returnedCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(returnedCard));
        harness.addMana(player1, ManaColor.WHITE, 2);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(returnedCard.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        Permanent returned = findPermanent(player1, "Grizzly Bears");
        assertThat(returned.isTapped()).isTrue();
        assertThat(returned.isAttacking()).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), returned.getId())).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Without the mana to pay, the target stays in the graveyard")
    void decliningPaymentLeavesTheTargetInTheGraveyard() {
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Card returnedCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(returnedCard));

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(returnedCard.getId()));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(findPermanents(player1, "Grizzly Bears")).isEmpty();
    }

    @Test
    @DisplayName("Without a legal target, the attack trigger isn't put on the stack")
    void noMatchingCardMeansTheAttackTriggerIsNotPutOnTheStack() {
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        harness.setGraveyard(player1, List.of(new HillGiant()));

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The hybrid cost can be paid with one white and one black mana")
    void mixedHybridManaReturnsTheCreature() {
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Card returnedCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(returnedCard));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(returnedCard.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The hybrid cost can be paid with two black mana")
    void twoBlackManaReturnsTheCreature() {
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Card returnedCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(returnedCard));
        harness.addMana(player1, ManaColor.BLACK, 2);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(returnedCard.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Can't target a creature card in an opponent's graveyard")
    void opponentGraveyardCardsAreNotOfferedAsTargets() {
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Card ownCard = new GrizzlyBears();
        Card opponentCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));

        declareAttackers(List.of(0));

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(ownCard.getId());
    }

    @Test
    @DisplayName("The returned creature can attack a planeswalker while Alesha attacks the player")
    void returnedCreatureCanAttackAPlaneswalkerInsteadOfAleshasDefender() {
        gd.orderedPlayerIds.forEach(id -> gd.playerAutoStopSteps.put(id,
                java.util.EnumSet.allOf(com.github.laxika.magicalvibes.model.TurnStep.class)));
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Permanent ugin = harness.addToBattlefieldAndReturn(player2, new UginTheSpiritDragon());
        ugin.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY, 7);
        Card returnedCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(returnedCard));
        harness.addMana(player1, ManaColor.WHITE, 2);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(returnedCard.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPermanentIds()).contains(ugin.getId());
        assertThat(choice.validPlayerIds()).contains(player2.getId());
        harness.handlePermanentChosen(player1, ugin.getId());
        assertThat(findPermanent(player1, "Grizzly Bears").getAttackTarget()).isEqualTo(ugin.getId());
    }

    @Test
    @DisplayName("Declining to pay with the mana available leaves the target in the graveyard")
    void decliningAnAffordablePaymentLeavesTheTargetInTheGraveyard() {
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Card target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.WHITE, 2);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("No payment is offered when the target has left the graveyard")
    void noPaymentIsOfferedForAnIllegalTarget() {
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Card target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.WHITE, 2);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A returned Clone that enters as a copy can attack a planeswalker while Alesha attacks the player")
    void returnedCloneCanAttackAPlaneswalker() {
        gd.orderedPlayerIds.forEach(id -> gd.playerAutoStopSteps.put(id,
                java.util.EnumSet.allOf(com.github.laxika.magicalvibes.model.TurnStep.class)));
        addCreatureReady(player1, new AleshaWhoSmilesAtDeath());
        Permanent ugin = harness.addToBattlefieldAndReturn(player2, new UginTheSpiritDragon());
        ugin.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY, 7);
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Card clone = new Clone();
        harness.setGraveyard(player1, List.of(clone));
        harness.addMana(player1, ManaColor.WHITE, 2);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(clone.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, giant.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPermanentIds()).contains(ugin.getId());
        assertThat(choice.validPlayerIds()).contains(player2.getId());
        harness.handlePermanentChosen(player1, ugin.getId());

        Permanent copy = findPermanent(player1, "Hill Giant");
        assertThat(copy.isTapped()).isTrue();
        assertThat(copy.isAttacking()).isTrue();
        assertThat(copy.getAttackTarget()).isEqualTo(ugin.getId());
    }
}
