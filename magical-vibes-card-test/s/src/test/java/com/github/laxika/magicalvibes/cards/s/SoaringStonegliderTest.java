package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.d.DjinnOfWishes;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.networking.model.AdditionalCostAlternativeView;
import com.github.laxika.magicalvibes.networking.model.AdditionalCostAlternativeView.Kind;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@CardUsed({SoaringStoneglider.class, Island.class, GiantGrowth.class})
class SoaringStonegliderTest extends BaseCardTest {

    /** The key of the graveyard-exile side of its "[A] or [B]" additional cost. */
    private static final CostKey EXILE_SIDE = CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0);

    @Test
    @DisplayName("Exiles two cards from the graveyard as the additional cost")
    void exilesTwoGraveyardCards() {
        Card first = new Island();
        Card second = new GiantGrowth();
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new SoaringStoneglider()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreatureWithMultipleGraveyardExile(player1, 0, List.of(0, 1));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof SoaringStoneglider);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                .containsExactlyInAnyOrder(first.getId(), second.getId());
    }

    @Test
    @DisplayName("Pays the alternate mana cost when the graveyard option is not chosen")
    void paysAlternateManaCost() {
        harness.setHand(player1, List.of(new SoaringStoneglider()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof SoaringStoneglider);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Cannot be cast when neither additional cost option can be paid")
    void rejectsWhenNeitherAdditionalCostOptionIsAvailable() {
        harness.setHand(player1, List.of(new SoaringStoneglider()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("May pay mana even when two graveyard cards are available")
    void paysManaWithoutExilingAvailableCards() {
        Card first = new Island();
        Card second = new GiantGrowth();
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new SoaringStoneglider()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Soaring Stoneglider");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Cannot exile the same graveyard card twice to pay the cost")
    void rejectsDuplicateExileSelection() {
        Card first = new Island();
        Card second = new GiantGrowth();
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new SoaringStoneglider()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castCreatureWithMultipleGraveyardExile(
                player1, 0, List.of(0, 0))).isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second);
        assertThat(gd.exiledCards).isEmpty();
        harness.assertInHand(player1, "Soaring Stoneglider");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("Exile cost is paid before the creature resolves")
    void paysExileCostWhileSpellIsOnStack() {
        Card first = new Island();
        Card second = new GiantGrowth();
        Card remaining = new Island();
        harness.setGraveyard(player1, List.of(first, remaining, second));
        harness.setHand(player1, List.of(new SoaringStoneglider()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreatureWithMultipleGraveyardExile(player1, 0, List.of(0, 2));

        harness.assertNotOnBattlefield(player1, "Soaring Stoneglider");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(remaining);
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                .containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Soaring Stoneglider");
    }

    @Test
    @DisplayName("Pays {1}{W} as part of the total cost, so white mana the base cost's generic part could take still pays it")
    void paysTheManaAlternativeAsPartOfTheTotalCost() {
        harness.setHand(player1, List.of(new SoaringStoneglider()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof SoaringStoneglider);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }


    @Nested
    @DisplayName("Choosing how to pay the additional cost")
    class AdditionalCostChoice {

        @Test
        @DisplayName("Offers exiling two cards from the graveyard, listing the graveyard cards")
        void offersGraveyardExile() {
            harness.setGraveyard(player1, List.of(new Island(), new GiantGrowth()));
            harness.setHand(player1, List.of(new SoaringStoneglider()));

            List<AdditionalCostAlternativeView> alternatives =
                    harness.publishedHand(player1).getFirst().additionalCostAlternatives();

            assertThat(alternatives).extracting(AdditionalCostAlternativeView::kind,
                            AdditionalCostAlternativeView::label, AdditionalCostAlternativeView::count)
                    .containsExactly(tuple(Kind.EXILE_FROM_GRAVEYARD, "Exile 2 cards from your graveyard", 2),
                            tuple(Kind.PAY_MANA, "Pay {1}{W}", 0));
            assertThat(alternatives.getFirst().payable()).isTrue();
            assertThat(alternatives.getFirst().graveyardCardIndices()).containsExactly(0, 1);
        }

        @Test
        @DisplayName("Greys out exiling with fewer than two cards in the graveyard")
        void graveyardExileUnpayableWithOneCard() {
            harness.setGraveyard(player1, List.of(new Island()));
            harness.setHand(player1, List.of(new SoaringStoneglider()));

            assertThat(harness.publishedHand(player1).getFirst().additionalCostAlternatives().getFirst().payable())
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("Cast from exile or the top of a library")
    @CardUsed({SoaringStoneglider.class, Island.class, GiantGrowth.class, BloodbraidElf.class, DjinnOfWishes.class,
            FutureSight.class})
    class CastOutsideTheHand {

        @Test
        @DisplayName("A cascade cast exiles two graveyard cards instead of paying {1}{W}")
        void cascadeCastExilesTwoGraveyardCards() {
            Card first = new Island();
            Card second = new GiantGrowth();
            Card kept = new Island();
            harness.setGraveyard(player1, List.of(first, second, kept));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.setLibrary(player1, List.of(new SoaringStoneglider()));
            harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);

            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.minCount()).isEqualTo(2);
            assertThat(choice.maxCount()).isEqualTo(2);
            harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));

            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(kept);
            assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                    .contains(first.getId(), second.getId());
            assertThat(gd.stack).anyMatch(entry -> entry.getCard() instanceof SoaringStoneglider);
        }

        @Test
        @DisplayName("A free cast from the top of the library asks whether to exile two graveyard cards or pay {1}{W}")
        void freeLibraryTopCastChoosesTheGraveyardExile() {
            Card first = new Island();
            Card second = new GiantGrowth();
            Card kept = new Island();
            harness.setGraveyard(player1, List.of(first, second, kept));
            harness.addToBattlefieldAndReturn(player1, new DjinnOfWishes()).setCounterCount(CounterType.WISH, 3);
            harness.setLibrary(player1, List.of(new SoaringStoneglider()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.addMana(player1, ManaColor.BLUE, 2);
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.activateAbility(player1, 0, null, null);
            harness.addMana(player1, ManaColor.WHITE, 2);
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);

            assertThat(harness.optionLabels(player1))
                    .containsExactly("Exile 2 cards from your graveyard", "Pay {1}{W}");
            harness.handleListChoice(player1, "Exile 2 cards from your graveyard");
            harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .anyMatch(permanent -> permanent.getCard() instanceof SoaringStoneglider);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(kept);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
        }

        @Test
        @DisplayName("A card playable from exile offers exiling two graveyard cards, greying out {1}{W} without its mana")
        void exileViewOffersTheWaysToPay() {
            harness.setGraveyard(player1, List.of(new Island(), new GiantGrowth()));
            SoaringStoneglider stoneglider = new SoaringStoneglider();
            harness.setExile(player1, List.of(stoneglider));
            gd.grantExilePlayPermission(stoneglider.getId(), player1.getId(), Duration.PERMANENT);
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.addMana(player1, ManaColor.WHITE, 1);

            List<AdditionalCostAlternativeView> alternatives = harness.publishedGameState(player1)
                    .playableExileCards().getFirst().additionalCostAlternatives();

            assertThat(alternatives).extracting(AdditionalCostAlternativeView::kind,
                            AdditionalCostAlternativeView::payable)
                    .containsExactly(tuple(Kind.EXILE_FROM_GRAVEYARD, true), tuple(Kind.PAY_MANA, false));
            assertThat(alternatives.getFirst().graveyardCardIndices()).containsExactly(0, 1);
        }

        @Test
        @DisplayName("The top card of the library is playable and offers exiling two graveyard cards or paying {1}{W}")
        void libraryTopViewOffersTheWaysToPay() {
            harness.setGraveyard(player1, List.of(new Island(), new GiantGrowth()));
            harness.addToBattlefield(player1, new FutureSight());
            harness.setLibrary(player1, List.of(new SoaringStoneglider()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.addMana(player1, ManaColor.WHITE, 1);

            List<AdditionalCostAlternativeView> alternatives = harness.publishedGameState(player1)
                    .playableLibraryTopCards().getFirst().additionalCostAlternatives();

            assertThat(alternatives).extracting(AdditionalCostAlternativeView::kind)
                    .containsExactly(Kind.EXILE_FROM_GRAVEYARD, Kind.PAY_MANA);
        }

        @Test
        @DisplayName("Cast from exile with a play permission, exiles two graveyard cards instead of paying {1}{W}")
        void castFromExileExilesTwoGraveyardCards() {
            Card first = new Island();
            Card second = new GiantGrowth();
            harness.setGraveyard(player1, List.of(first, second));
            SoaringStoneglider stoneglider = new SoaringStoneglider();
            harness.setExile(player1, List.of(stoneglider));
            gd.grantExilePlayPermission(stoneglider.getId(), player1.getId(), Duration.PERMANENT);
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.addMana(player1, ManaColor.WHITE, 1);

            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                    .fromExileCardId(stoneglider.getId())
                    .pay(CostPayment.graveyardCards(EXILE_SIDE, List.of(0, 1))).build());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .anyMatch(permanent -> permanent.getCard() instanceof SoaringStoneglider);
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Cast from the top of the library, exiles two graveyard cards instead of paying {1}{W}")
        void castFromLibraryTopExilesTwoGraveyardCards() {
            Card first = new Island();
            Card second = new GiantGrowth();
            harness.setGraveyard(player1, List.of(first, second));
            harness.addToBattlefield(player1, new FutureSight());
            harness.setLibrary(player1, List.of(new SoaringStoneglider()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.addMana(player1, ManaColor.WHITE, 1);

            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                    .fromLibraryTop(true).pay(CostPayment.graveyardCards(EXILE_SIDE, List.of(0, 1)))
                    .build());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .anyMatch(permanent -> permanent.getCard() instanceof SoaringStoneglider);
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }
    }
}
