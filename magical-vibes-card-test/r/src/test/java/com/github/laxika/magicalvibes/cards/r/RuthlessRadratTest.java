package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.u.UnderworldBreach;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RuthlessRadrat.class, Forest.class, FutureSight.class, UnderworldBreach.class, BloodbraidElf.class})
class RuthlessRadratTest extends BaseCardTest {

    @Test
    @DisplayName("Squad exiles four graveyard cards per payment and creates matching token copies")
    void squadExilesCardsAndCreatesCopies() {
        List<Card> graveyard = List.of(
                new RuthlessRadrat(), new RuthlessRadrat(), new RuthlessRadrat(), new RuthlessRadrat(),
                new RuthlessRadrat(), new RuthlessRadrat(), new RuthlessRadrat(), new RuthlessRadrat());
        harness.setGraveyard(player1, graveyard);
        harness.setHand(player1, List.of(new RuthlessRadrat()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreatureWithRepeatedCostsAndGraveyardExile(
                player1, 0, List.of("{0}", "{0}"), List.of(0, 1, 2, 3, 4, 5, 6, 7));
        harness.passBothPriorities();
        resolveAllTriggers();

        List<Permanent> radrats = findPermanents(player1, "Ruthless Radrat");
        assertThat(radrats).hasSize(3);
        assertThat(radrats).filteredOn(permanent -> permanent.getCard().isToken()).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).hasSize(8);
    }

    @Test
    @DisplayName("Squad is optional")
    void squadMayBePaidZeroTimes() {
        harness.setHand(player1, List.of(new RuthlessRadrat()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Ruthless Radrat")).hasSize(1);
    }

    @Test
    @DisplayName("Squad rejects a payment without enough graveyard cards")
    void squadRequiresFourCardsPerPayment() {
        harness.setGraveyard(player1, List.of(new RuthlessRadrat(), new RuthlessRadrat(), new RuthlessRadrat()));
        harness.setHand(player1, List.of(new RuthlessRadrat()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castCreatureWithRepeatedCostsAndGraveyardExile(
                player1, 0, List.of("{0}"), List.of(0, 1, 2)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must exile exactly 4 cards");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Squad does not trigger when the creature enters without being cast")
    void enteringWithoutCastingDoesNotTriggerSquad() {
        harness.enterBattlefieldAndReturn(player1, new RuthlessRadrat());

        assertThat(findPermanents(player1, "Ruthless Radrat")).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Squad cannot exile the same graveyard card more than once")
    void squadRejectsDuplicateExileSelections() {
        harness.setGraveyard(player1, List.of(
                new RuthlessRadrat(), new RuthlessRadrat(), new RuthlessRadrat(), new RuthlessRadrat()));
        harness.setHand(player1, List.of(new RuthlessRadrat()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castCreatureWithRepeatedCostsAndGraveyardExile(
                player1, 0, List.of("{0}"), List.of(0, 0, 1, 2)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate graveyard card indices");

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        assertThat(gd.exiledCards).isEmpty();
        harness.assertInHand(player1, "Ruthless Radrat");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Squad pays its exile cost while casting and leaves unselected cards alone")
    void squadExilesSelectedCardsBeforeResolution() {
        Card unselected = new RuthlessRadrat();
        harness.setGraveyard(player1, List.of(
                unselected, new RuthlessRadrat(), new RuthlessRadrat(),
                new RuthlessRadrat(), new RuthlessRadrat()));
        harness.setHand(player1, List.of(new RuthlessRadrat()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreatureWithRepeatedCostsAndGraveyardExile(
                player1, 0, List.of("{0}"), List.of(4, 2, 1, 3));

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(unselected);
        assertThat(gd.exiledCards).hasSize(4);
        assertThat(findPermanents(player1, "Ruthless Radrat")).isEmpty();

        resolveAllTriggers();

        assertThat(findPermanents(player1, "Ruthless Radrat")).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(unselected);
    }

    @Test
    @DisplayName("Menace rejects a single blocker")
    void menaceRejectsOneBlocker() {
        addCreatureReady(player1, new RuthlessRadrat());
        addCreatureReady(player2, new RuthlessRadrat());
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("two or more creatures");
    }

    @Test
    @DisplayName("Menace allows two blockers")
    void menaceAllowsTwoBlockers() {
        addCreatureReady(player1, new RuthlessRadrat());
        Permanent firstBlocker = addCreatureReady(player2, new RuthlessRadrat());
        Permanent secondBlocker = addCreatureReady(player2, new RuthlessRadrat());
        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));

        assertThat(firstBlocker.isBlocking()).isTrue();
        assertThat(secondBlocker.isBlocking()).isTrue();
    }

    @Nested
    @DisplayName("Squad paid on a cast outside the hand")
    class SquadOutsideTheHand {

        @Test
        @DisplayName("Cast from exile, squad exiles the four graveyard cards named for it and makes a token copy")
        void squadIsPaidWhenCastFromExile() {
            RuthlessRadrat radrat = new RuthlessRadrat();
            harness.setExile(player1, List.of(radrat));
            gd.grantExilePlayPermission(radrat.getId(), player1.getId(), Duration.PERMANENT);
            harness.setGraveyard(player1, forests(4));
            prepareCast();

            dispatch(PlayCardRequest.forCard(0).fromExileCardId(radrat.getId())
                    .repeatedAdditionalCosts(List.of("{0}")).build()
                    .withPayment(CostPayment.graveyardCards(CostKey.repeated(0), List.of(0, 1, 2, 3))));
            harness.passBothPriorities();
            resolveAllTriggers();

            assertThat(findPermanents(player1, "Ruthless Radrat"))
                    .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("Cast from the top of the library with Future Sight, squad exiles the graveyard cards named for it")
        void squadIsPaidWhenCastFromTheTopOfTheLibrary() {
            harness.addToBattlefield(player1, new FutureSight());
            harness.setLibrary(player1, List.of(new RuthlessRadrat()));
            harness.setGraveyard(player1, forests(4));
            prepareCast();

            dispatch(PlayCardRequest.forCard(0).fromLibraryTop(true).repeatedAdditionalCosts(List.of("{0}"))
                    .build()
                    .withPayment(CostPayment.graveyardCards(CostKey.repeated(0), List.of(0, 1, 2, 3))));
            harness.passBothPriorities();
            resolveAllTriggers();

            assertThat(findPermanents(player1, "Ruthless Radrat")).hasSize(2);
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("Escaped with Underworld Breach, squad exiles other graveyard cards than escape does")
        void squadIsPaidBesideEscape() {
            harness.addToBattlefield(player1, new UnderworldBreach());
            List<Card> graveyard = new ArrayList<>(List.of(new RuthlessRadrat()));
            graveyard.addAll(forests(7));
            harness.setGraveyard(player1, graveyard);
            prepareCast();

            dispatch(escapeRequest(List.of(3, 4, 5, 6)));
            harness.passBothPriorities();
            resolveAllTriggers();

            assertThat(findPermanents(player1, "Ruthless Radrat"))
                    .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
            assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(7);
        }

        @Test
        @DisplayName("Escaped, squad can't exile a card escape exiles, and nothing is paid")
        void squadCannotExileACardEscapeExiles() {
            harness.addToBattlefield(player1, new UnderworldBreach());
            List<Card> graveyard = new ArrayList<>(List.of(new RuthlessRadrat()));
            graveyard.addAll(forests(7));
            harness.setGraveyard(player1, graveyard);
            prepareCast();

            assertThatThrownBy(() -> dispatch(escapeRequest(List.of(2, 3, 4, 5))))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("can't both be paid");

            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(8);
            assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        }

        @Test
        @DisplayName("Cast from exile, squad paid with too few named graveyard cards is refused and nothing is paid")
        void squadWithTooFewNamedCardsIsRefusedFromExile() {
            RuthlessRadrat radrat = new RuthlessRadrat();
            harness.setExile(player1, List.of(radrat));
            gd.grantExilePlayPermission(radrat.getId(), player1.getId(), Duration.PERMANENT);
            harness.setGraveyard(player1, forests(4));
            prepareCast();

            assertThatThrownBy(() -> dispatch(PlayCardRequest.forCard(0).fromExileCardId(radrat.getId())
                    .repeatedAdditionalCosts(List.of("{0}")).build()
                    .withPayment(CostPayment.graveyardCards(CostKey.repeated(0), List.of(0, 1, 2)))))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gd.findExiledCard(radrat.getId())).isNotNull();
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        }

        /** Escapes the Radrat at graveyard index 0 exiling three others, paying squad once with {@code squadCards}. */
        private PlayCardRequest escapeRequest(List<Integer> squadCards) {
            return PlayCardRequest.forCard(0).flashback(true).repeatedAdditionalCosts(List.of("{0}"))
                    .pay(CostPayment.graveyardCards(CostKey.permission(0), List.of(0, 1, 2))).build()
                    .withPayment(CostPayment.graveyardCards(CostKey.repeated(0), squadCards));
        }

        private void prepareCast() {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.addMana(player1, ManaColor.BLACK, 2);
        }

        private void dispatch(PlayCardRequest request) {
            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, request);
        }

        private List<Card> forests(int count) {
            List<Card> cards = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                cards.add(new Forest());
            }
            return cards;
        }
    }

    @Test
    @DisplayName("A cascade cast's squad payments are capped by the graveyard, then which four cards are asked")
    void cascadeCastPaysSquadFromTheGraveyard() {
        List<Card> graveyard = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            graveyard.add(new Forest());
        }
        harness.setGraveyard(player1, graveyard);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(new RuthlessRadrat()));
        harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue()).isEqualTo(1);
        harness.handleXValueChosen(player1, 1);
        harness.handleMultipleCardsChosen(player1, graveyard.subList(0, 4).stream().map(Card::getId).toList());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() instanceof RuthlessRadrat
                && entry.getRepeatedAdditionalCosts().equals(List.of("{0}")));
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(graveyard.get(4));
    }
}
