package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GatherSpecimens;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnnieFlashTheVeteran.class, Forest.class, GatherSpecimens.class, GrizzlyBears.class, HolyDay.class,
        SerraAngel.class})
class AnnieFlashTheVeteranTest extends BaseCardTest {

    @Test
    @DisplayName("When cast, returns a permanent with mana value three or less tapped")
    void castReturnsCheapPermanentTapped() {
        Card valid = new GrizzlyBears();
        Card nonPermanent = new HolyDay();
        Card expensive = new SerraAngel();
        harness.setGraveyard(player1, List.of(valid, nonPermanent, expensive));

        castAnnieFlash();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(valid.getId());

        harness.handleMultipleCardsChosen(player1, List.of(valid.getId()));
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Grizzly Bears");
        assertThat(returned.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Entering the battlefield without being cast does not return a graveyard card")
    void uncastEntryDoesNotReturnCard() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.enterBattlefieldAndReturn(player1, new AnnieFlashTheVeteran());

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Becoming tapped exiles the top two cards with play permission this turn")
    void becomingTappedExilesTopTwoCards() {
        Permanent annie = harness.addToBattlefieldAndReturn(player1, new AnnieFlashTheVeteran());
        annie.setSummoningSick(false);
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second, third));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(first.getId(), player1.getId())
                .containsEntry(second.getId(), player1.getId());
        assertThat(ExilePlayPermissions.cardsWithDuration(gd, Duration.UNTIL_END_OF_TURN))
                .contains(first.getId(), second.getId());
    }

    @Test
    @DisplayName("Tapping another creature doesn't exile cards")
    void tappingAnotherCreatureDoesNotExileCards() {
        harness.addToBattlefield(player1, new AnnieFlashTheVeteran());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setSummoningSick(false);
        Card top = new GrizzlyBears();
        harness.setLibrary(player1, List.of(top));

        declareAttackers(List.of(1));
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top);
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(top.getId());
    }

    @Test
    @DisplayName("Becoming tapped with one card in the library exiles that card")
    void tappingWithOnlyOneLibraryCardExilesThatCard() {
        Permanent annie = harness.addToBattlefieldAndReturn(player1, new AnnieFlashTheVeteran());
        annie.setSummoningSick(false);
        Card top = new GrizzlyBears();
        harness.setLibrary(player1, List.of(top));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).anySatisfy(entry -> {
            assertThat(entry.card()).isSameAs(top);
            assertThat(entry.ownerId()).isEqualTo(player1.getId());
        });
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(top.getId(), player1.getId());
        assertThat(ExilePlayPermissions.withoutPayingCardIds(gd)).doesNotContain(top.getId());
    }

    @Test
    @DisplayName("When cast with no eligible graveyard card, Annie enters and nothing is returned")
    void castWithNoEligibleGraveyardCardStillEnters() {
        harness.setGraveyard(player1, List.of(new HolyDay(), new SerraAngel()));

        castAnnieFlash();

        harness.assertOnBattlefield(player1, "Annie Flash, the Veteran");
        harness.assertInGraveyard(player1, "Holy Day");
        harness.assertInGraveyard(player1, "Serra Angel");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Can target only cards in your own graveyard")
    void opponentGraveyardCardsCannotBeReturned() {
        Card ownCard = new GrizzlyBears();
        Card opposingCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opposingCard));

        castAnnieFlash();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(ownCard.getId());
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(findPermanent(player1, "Grizzly Bears").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can return a land card tapped")
    void castReturnsLandCardTapped() {
        Card forest = new Forest();
        harness.setGraveyard(player1, List.of(forest));

        castAnnieFlash();
        harness.handleMultipleCardsChosen(player1, List.of(forest.getId()));
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Forest").isTapped()).isTrue();
        harness.assertNotInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Doesn't return a card when an opponent cast Annie and it enters under your control")
    void annieCastByOpponentEnteringUnderYourControlDoesNotReturnCard() {
        harness.castFromHand(player1, new GatherSpecimens(), "{3}{U}{U}{U}");
        harness.passBothPriorities();
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromHand(player2, new AnnieFlashTheVeteran(), "{3}{R}{G}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Annie Flash, the Veteran");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Both exiled cards can be played this turn, a spell only by paying its mana cost")
    void bothExiledCardsCanBePlayed() {
        Permanent annie = harness.addToBattlefieldAndReturn(player1, new AnnieFlashTheVeteran());
        annie.setSummoningSick(false);
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(forest, bears));
        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.castFromExile(player1, forest.getId());
        harness.assertOnBattlefield(player1, "Forest");

        assertThatThrownBy(() -> harness.castFromExile(player1, bears.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castFromExile(player1, bears.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    private void castAnnieFlash() {
        harness.setHand(player1, List.of(new AnnieFlashTheVeteran()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }
}
