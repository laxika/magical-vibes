package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.cards.e.EleshNornGrandCenobite;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.m.MatterReshaper;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({NantukoSlicer.class, EleshNornGrandCenobite.class, GrizzlyBears.class, Shock.class, ThayanEvokers.class, MatterReshaper.class})
class NantukoSlicerTest extends BaseCardTest {

    @Test
    void returnsTargetCardFromYourGraveyard() {
        Shock ownCard = new Shock();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(ownCard.getId());
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Shock");
        harness.assertNotInGraveyard(player1, "Shock");
    }

    @Test
    void kickedAlsoConjuresAnAnyColorDuplicateFromAnOpponentsGraveyard() {
        Shock ownCard = new Shock();
        GrizzlyBears opponentCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));

        PendingInteraction.MultiGraveyardChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(opponentChoice.validCardIds()).containsExactly(opponentCard.getId());
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.passBothPriorities();

        Card duplicate = gd.playerHands.get(player1.getId()).stream()
                .filter(card -> card.getName().equals("Grizzly Bears"))
                .findFirst().orElseThrow();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentCard);

        int duplicateIndex = gd.playerHands.get(player1.getId()).indexOf(duplicate);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, duplicateIndex);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The kicked duplicate gains prismatic: mana as though of any color, which pays no colorless cost")
    void prismaticDuplicateCannotPayAColorlessCostWithColoredMana() {
        Shock ownCard = new Shock();
        MatterReshaper opponentCard = new MatterReshaper();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.passBothPriorities();

        Card duplicate = gd.playerHands.get(player1.getId()).stream()
                .filter(card -> card.getName().equals("Matter Reshaper"))
                .findFirst().orElseThrow();
        assertThat(gd.perpetualAnyColorManaForCastCardIds).contains(duplicate.getId());
        int duplicateIndex = gd.playerHands.get(player1.getId()).indexOf(duplicate);
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, duplicateIndex))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void kickedOpponentTargetCannotBeDeclined() {
        Shock ownCard = new Shock();
        GrizzlyBears opponentCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.passBothPriorities();
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    void kickedTriggerCannotReturnACardWhenOpponentHasNoLegalTarget() {
        Shock ownCard = new Shock();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of());
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        resolveAllTriggers();
        harness.assertInGraveyard(player1, "Shock");
        harness.assertNotInHand(player1, "Shock");
        harness.assertOnBattlefield(player1, "Nantuko Slicer");
    }

    @Test
    @DisplayName("A kicked Nantuko Slicer that dies as it enters still conjures a duplicate of the opponent's card")
    void kickedSlicerThatDiesAsItEntersStillHasBothTargets() {
        harness.addToBattlefield(player2, new EleshNornGrandCenobite());
        Shock ownCard = new Shock();
        GrizzlyBears opponentCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Nantuko Slicer");
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Shock");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    void stillConjuresWhenOwnTargetLeavesTheGraveyard() {
        Shock ownCard = new Shock();
        GrizzlyBears opponentCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(ownCard));
        harness.passBothPriorities();

        harness.assertNotInHand(player1, "Shock");
        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentCard);
    }

    @Test
    void stillReturnsOwnTargetWhenOpponentTargetLeavesTheGraveyard() {
        Shock ownCard = new Shock();
        GrizzlyBears opponentCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.setGraveyard(player2, List.of());
        harness.setExile(player2, List.of(opponentCard));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Shock");
        harness.assertNotInGraveyard(player1, "Shock");
        harness.assertNotInHand(player1, "Grizzly Bears");
    }

    @Test
    void conjuredCreatureCountsAsANontokenCreatureWhenItDies() {
        Shock ownCard = new Shock();
        GrizzlyBears opponentCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.passBothPriorities();

        Card duplicate = gd.playerHands.get(player1.getId()).stream()
                .filter(card -> card.getName().equals("Grizzly Bears"))
                .findFirst().orElseThrow();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, gd.playerHands.get(player1.getId()).indexOf(duplicate));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, gd.playerHands.get(player1.getId()).indexOf(ownCard),
                harness.getPermanentId(player1, "Grizzly Bears"));

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(DepartureHistory.countNontokenCreatureDeathsUnder(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    void kickedDuplicateConjureTriggersConjureAbilities() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        Shock ownCard = new Shock();
        GrizzlyBears opponentCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new NantukoSlicer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .contains("Grizzly Bears");
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
