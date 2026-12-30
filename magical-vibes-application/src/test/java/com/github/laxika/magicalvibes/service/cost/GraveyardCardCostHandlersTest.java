package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.a.AttunedHunter;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardExiledWithSourceIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.rules.ActionEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.RulesEventRecorder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The graveyard-card cost handlers and their shared {@link GraveyardCardPaymentSupport}: which cards they offer, what
 * they accept, that a payment of several cards leaves the graveyard as one event, and which exiled cards stay linked to
 * what paid with them.
 */
@CardUsed({AttunedHunter.class, CatharticReunion.class, Forest.class, GrizzlyBears.class, Island.class})
@DisplayName("Graveyard-card cost handlers")
class GraveyardCardCostHandlersTest extends BaseCardTest {

    private final CostHandlerRegistry registry = GameTestEngineContext.get().getBean(CostHandlerRegistry.class);

    private <C extends CostEffect> CostHandler<C> handler(C cost) {
        return registry.handlerFor(cost);
    }

    /** Pays {@code cost} through its handler inside the game's mutation scope, as every engine payment is. */
    private <C extends CostEffect> PaidCost pay(C cost, CostContext context, int xValue, CostObjects objects) {
        AtomicReference<PaidCost> paid = new AtomicReference<>();
        harness.inMutationScope(() -> paid.set(handler(cost).pay(context, cost, xValue, objects)));
        return paid.get();
    }

    private List<String> log() {
        return gd.gameLog.stream().map(GameLogEntry::plainText).toList();
    }

    private List<Card> graveyard() {
        return gd.playerGraveyards.get(player1.getId());
    }

    private long hunterTriggers(Permanent hunter) {
        return gd.stack.stream().filter(entry -> hunter.getId().equals(entry.getSourcePermanentId())).count();
    }

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Nested
    @DisplayName("Exile cards from your graveyard")
    class ExileCards {

        @Test
        @DisplayName("Offers only the cards of the required type")
        void offersOnlyMatchingCards() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(new Forest(), bears));
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.one(CardType.CREATURE);
            CostContext context = CostContext.activation(gd, player1, new GrizzlyBears(), null);

            assertThat(handler(cost).candidates(context, cost, 0).graveyardCards()).containsExactly(bears);
            assertThat(handler(cost).canPay(context, cost, 0)).isTrue();
        }

        @Test
        @DisplayName("Rejects a card of the wrong type and the wrong number of cards")
        void rejectsWrongCards() {
            Card forest = new Forest();
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(forest, bears));
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.one(CardType.CREATURE);
            CostContext context = CostContext.activation(gd, player1, new GrizzlyBears(), null);

            assertThat(handler(cost).check(context, cost, 0, CostObjects.graveyardCards(
                    List.of(forest))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must exile creature cards"));
            assertThat(handler(cost).check(context, cost, 0, CostObjects.graveyardCards(
                    List.of(bears, forest))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("exactly 1"));
        }

        @Test
        @DisplayName("Several cards leave the graveyard as one event and stay linked to the permanent that paid")
        void exilesAsOneEventLinkedToThePermanent() {
            Permanent hunter = harness.addToBattlefieldAndReturn(player1, new AttunedHunter());
            Card forest = new Forest();
            Card island = new Island();
            harness.setGraveyard(player1, List.of(forest, island, new GrizzlyBears()));
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.x();

            PaidCost paid = pay(cost, CostContext.activation(gd, player1, hunter.getCard(), hunter.getId()), 2,
                    CostObjects.graveyardCards(List.of(forest, island)));

            assertThat(paid.cards()).containsExactly(forest, island);
            assertThat(paid.xValue()).isEqualTo(2);
            assertThat(graveyard()).extracting(Card::getName).containsExactly("Grizzly Bears");
            assertThat(hunterTriggers(hunter)).isEqualTo(1);
            assertThat(gd.getCardsExiledWith(hunter.getId(), hunter.getCard())).containsExactly(forest, island);
            assertThat(log()).contains(player1.getUsername() + " exiles Forest from their graveyard as an activation cost.");
        }

        @Test
        @DisplayName("A spell's cost never offers the spell itself, and an exile-X cost links nothing to the spell")
        void spellCostSkipsTheSpell() {
            Card spell = new CatharticReunion();
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(spell, bears));
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.x();
            CostContext context = CostContext.spellCast(gd, player1, spell);

            assertThat(handler(cost).candidates(context, cost, 1).graveyardCards()).containsExactly(bears);

            pay(cost, context, 1, CostObjects.graveyardCards(List.of(bears)));

            assertThat(gd.findExiledCard(bears.getId()).sourcePermanentId()).isNull();
        }

        @Test
        @DisplayName("A spell's \"exile any number\" cost links what it exiles to the spell, for its own ability to read")
        void anyNumberCostLinksToTheSpell() {
            Card spell = new CatharticReunion();
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears));
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.anyNumber(null, 0);

            pay(cost, CostContext.spellCast(gd, player1, spell), 0, CostObjects.graveyardCards(List.of(bears)));

            ExiledCardEntry exiled = gd.findExiledCard(bears.getId());
            assertThat(exiled.sourcePermanentId()).isEqualTo(spell.getId());
        }

        @Test
        @DisplayName("A cost paid as an effect resolves is not linked to anything")
        void resolutionCostIsUnlinked() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears));
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.one(CardType.CREATURE);

            pay(cost, CostContext.resolution(gd, player1, new Forest(), player2.getId()), 0,
                    CostObjects.graveyardCards(List.of(bears)));

            assertThat(gd.findExiledCard(bears.getId()).sourcePermanentId()).isNull();
        }

        @Test
        @DisplayName("Exiling any number of cards with enough card types among them needs those types, not a number")
        void needsCardTypesAmongTheCards() {
            Card forest = new Forest();
            Card bears = new GrizzlyBears();
            Card reunion = new CatharticReunion();
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.anyNumberWithCardTypes(2);
            CostContext context = CostContext.spellCast(gd, player1, new GrizzlyBears());
            harness.setGraveyard(player1, List.of(forest, new Island()));

            assertThat(handler(cost).canPay(context, cost, 0)).isFalse();

            harness.setGraveyard(player1, List.of(forest, bears, reunion));

            assertThat(handler(cost).canPay(context, cost, 0)).isTrue();
            assertThat(handler(cost).check(context, cost, 0, CostObjects.graveyardCards(List.of(forest)))).isPresent();
            assertThat(handler(cost).check(context, cost, 0, CostObjects.graveyardCards(List.of(forest, bears))))
                    .isEmpty();
            assertThat(handler(cost).check(context, cost, 0,
                    CostObjects.graveyardCards(List.of(forest, bears, reunion)))).isEmpty();
        }

        @Test
        @DisplayName("Exiling X cards of a quality takes X cards that match it")
        void exilesXMatchingCards() {
            Card forest = new Forest();
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(forest, bears));
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.x(new CardTypePredicate(CardType.LAND));
            CostContext context = CostContext.spellCast(gd, player1, new GrizzlyBears());

            assertThat(handler(cost).canPay(context, cost, 1)).isTrue();
            assertThat(handler(cost).canPay(context, cost, 2)).isFalse();
            assertThat(handler(cost).check(context, cost, 1, CostObjects.graveyardCards(List.of(forest)))).isEmpty();
            assertThat(handler(cost).check(context, cost, 1, CostObjects.graveyardCards(List.of(bears)))).isPresent();
        }

        @Test
        @DisplayName("Exiling the whole graveyard takes every card")
        void allFormTakesTheGraveyard() {
            harness.setGraveyard(player1, List.of(new Forest(), new Island(), new GrizzlyBears()));
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.all();

            PaidCost paid = pay(cost, CostContext.resolution(gd, player1, new Forest(), player1.getId()), 0,
                    CostObjects.NONE);

            assertThat(paid.cards()).hasSize(3);
            assertThat(graveyard()).isEmpty();
        }

        @Test
        @DisplayName("A single-graveyard cost rejects cards from two graveyards")
        void singleGraveyardRejectsTwoGraveyards() {
            Card ownForest = new Forest();
            Card theirForest = new Forest();
            harness.setGraveyard(player1, List.of(ownForest, new Island()));
            harness.setGraveyard(player2, List.of(theirForest, new Island()));
            ExileCardsFromGraveyardCost cost = ExileCardsFromGraveyardCost.fromSingleGraveyard(2, null);
            CostContext context = CostContext.activation(gd, player1, new GrizzlyBears(), null);

            assertThat(handler(cost).check(context, cost, 0, CostObjects.graveyardCards(
                    List.of(ownForest, theirForest))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("single graveyard"));
        }
    }

    @Nested
    @DisplayName("Collect evidence")
    class CollectEvidence {

        @Test
        @DisplayName("Can't be paid while the graveyard's total mana value is below the evidence")
        void needsEnoughManaValue() {
            harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Forest()));
            CollectEvidenceCost cost = new CollectEvidenceCost(3);
            CostContext context = CostContext.activation(gd, player1, new GrizzlyBears(), null);

            assertThat(handler(cost).canPay(context, cost, cost.minimumManaValue())).isFalse();
        }

        @Test
        @DisplayName("Rejects cards whose total mana value is below the evidence")
        void rejectsTooLittleEvidence() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears, new CatharticReunion()));
            CollectEvidenceCost cost = new CollectEvidenceCost(4);
            CostContext context = CostContext.activation(gd, player1, new GrizzlyBears(), null);

            assertThat(handler(cost).check(context, cost, 4,
                    CostObjects.graveyardCards(List.of(bears))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must collect evidence 4"));
        }

        @Test
        @DisplayName("Exiles the cards as one event and collects evidence (CR 701.59a)")
        void collectsEvidence() {
            Permanent hunter = harness.addToBattlefieldAndReturn(player1, new AttunedHunter());
            Card bears = new GrizzlyBears();
            Card reunion = new CatharticReunion();
            harness.setGraveyard(player1, List.of(bears, reunion));
            RulesEventRecorder recorder = harness.getRulesEventRecorder();
            recorder.clear();
            CollectEvidenceCost cost = new CollectEvidenceCost(4);

            pay(cost, CostContext.activation(gd, player1, hunter.getCard(), hunter.getId()), 4,
                    CostObjects.graveyardCards(List.of(bears, reunion)));

            assertThat(graveyard()).isEmpty();
            assertThat(hunterTriggers(hunter)).isEqualTo(1);
            assertThat(recorder.batches().stream().flatMap(batch -> batch.events().stream())
                    .filter(ActionEvent.EvidenceCollected.class::isInstance)).hasSize(1);
        }

        @Test
        @DisplayName("Exiling cards by total mana value without collecting evidence raises no evidence event")
        void manaSymbolExileCollectsNoEvidence() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears));
            RulesEventRecorder recorder = harness.getRulesEventRecorder();
            recorder.clear();
            CollectEvidenceCost cost = CollectEvidenceCost.forManaValueWithoutCollectingEvidence(2,
                    new CardTypePredicate(CardType.CREATURE));

            pay(cost, CostContext.resolution(gd, player1, new Forest(), player1.getId()), 2,
                    CostObjects.graveyardCards(List.of(bears)));

            assertThat(graveyard()).isEmpty();
            assertThat(recorder.batches().stream().flatMap(batch -> batch.events().stream())
                    .filter(ActionEvent.EvidenceCollected.class::isInstance)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Put cards from your graveyard on the bottom of your library")
    class LibraryBottom {

        @Test
        @DisplayName("Puts the cards on the bottom in order, leaving the graveyard as one event")
        void putsOnTheBottomAsOneEvent() {
            Permanent hunter = harness.addToBattlefieldAndReturn(player1, new AttunedHunter());
            Card forest = new Forest();
            Card island = new Island();
            harness.setGraveyard(player1, List.of(forest, island));
            PutCardsFromGraveyardOnBottomOfLibraryCost cost = new PutCardsFromGraveyardOnBottomOfLibraryCost(2);

            pay(cost, CostContext.activation(gd, player1, hunter.getCard(), hunter.getId()), 0,
                    CostObjects.graveyardCards(List.of(forest, island)));

            List<Card> library = gd.playerDecks.get(player1.getId());
            assertThat(library.subList(library.size() - 2, library.size())).containsExactly(forest, island);
            assertThat(graveyard()).isEmpty();
            assertThat(hunterTriggers(hunter)).isEqualTo(1);
            assertThat(log()).contains(player1.getUsername()
                    + " puts Forest on the bottom of their library as an activation cost.");
        }

        @Test
        @DisplayName("Can't be paid with fewer cards in the graveyard than it needs")
        void needsEnoughCards() {
            harness.setGraveyard(player1, List.of(new Forest()));
            PutCardsFromGraveyardOnBottomOfLibraryCost cost = new PutCardsFromGraveyardOnBottomOfLibraryCost(2);

            assertThat(handler(cost).canPay(CostContext.activation(gd, player1, new GrizzlyBears(), null), cost, 0))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("Exile the top card of your graveyard")
    class TopOfGraveyard {

        @Test
        @DisplayName("Exiles the card on top of the graveyard")
        void exilesTheTopCard() {
            Card island = new Island();
            harness.setGraveyard(player1, List.of(new Forest(), island));
            ExileTopCardOfGraveyardCost cost = new ExileTopCardOfGraveyardCost();

            PaidCost paid = pay(cost, CostContext.activation(gd, player1, new GrizzlyBears(), null), 0,
                    CostObjects.NONE);

            assertThat(paid.cards()).containsExactly(island);
            assertThat(graveyard()).extracting(Card::getName).containsExactly("Forest");
        }

        @Test
        @DisplayName("Exiles the topmost matching cards, skipping others, and needs as many as it takes")
        void exilesTheTopMatchingCards() {
            Card bottom = new Forest();
            Card middle = new Island();
            Card top = new Forest();
            Card bears = new GrizzlyBears();
            ExileTopCardOfGraveyardCost cost =
                    new ExileTopCardOfGraveyardCost(null, new CardTypePredicate(CardType.LAND), 2);
            CostContext context = CostContext.spellCast(gd, player1, new GrizzlyBears());
            harness.setGraveyard(player1, List.of(bottom, bears));

            assertThat(handler(cost).canPay(context, cost, 0)).isFalse();
            assertThat(handler(cost).check(context, cost, 0, CostObjects.NONE)).isPresent();

            harness.setGraveyard(player1, List.of(bottom, middle, bears, top));

            assertThat(pay(cost, context, 0, CostObjects.NONE).cards()).containsExactlyInAnyOrder(top, middle);
            assertThat(graveyard()).containsExactly(bottom, bears);
        }

        @Test
        @DisplayName("Can't be paid from an empty graveyard")
        void notPayableFromAnEmptyGraveyard() {
            harness.setGraveyard(player1, List.of());
            ExileTopCardOfGraveyardCost cost = new ExileTopCardOfGraveyardCost();

            assertThat(handler(cost).canPay(CostContext.activation(gd, player1, new GrizzlyBears(), null), cost, 0))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("Exile this card from your graveyard")
    class ExileSelf {

        @Test
        @DisplayName("Exiles the card whose ability is activated, only while it is in a graveyard")
        void exilesTheSourceFromTheGraveyard() {
            Card bears = new GrizzlyBears();
            ExileSelfFromGraveyardCost cost = new ExileSelfFromGraveyardCost();
            CostContext context = CostContext.activation(gd, player1, bears, null);

            assertThat(handler(cost).canPay(context, cost, 0)).isFalse();

            harness.setGraveyard(player1, List.of(bears));
            pay(cost, context, 0, CostObjects.NONE);

            assertThat(graveyard()).isEmpty();
            assertThat(gd.findExiledCard(bears.getId())).isNotNull();
        }
    }

    @Nested
    @DisplayName("Put a card from exile into its owner's graveyard")
    class ExiledIntoGraveyard {

        @Test
        @DisplayName("Offers only exiled cards an opponent owns, and puts the chosen one into its owner's graveyard")
        void opponentOwnedCard() {
            Card own = new Forest();
            Card theirs = new Island();
            gd.addToExile(player1.getId(), own);
            gd.addToExile(player2.getId(), theirs);
            PutOpponentOwnedExiledCardIntoGraveyardCost cost = new PutOpponentOwnedExiledCardIntoGraveyardCost();
            CostContext context = CostContext.activation(gd, player1, new GrizzlyBears(), null);

            assertThat(handler(cost).candidates(context, cost, 0).exiledCards()).containsExactly(theirs);

            pay(cost, context, 0, CostObjects.exiledCards(List.of(theirs)));

            assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(theirs);
            assertThat(gd.findExiledCard(theirs.getId())).isNull();
        }

        @Test
        @DisplayName("Offers only cards exiled with the permanent whose ability is activated")
        void cardExiledWithTheSource() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Card linked = new Forest();
            Card unlinked = new Island();
            gd.addToExile(player1.getId(), linked, source.getId());
            gd.addToExile(player1.getId(), unlinked);
            PutCardExiledWithSourceIntoGraveyardCost cost = new PutCardExiledWithSourceIntoGraveyardCost();
            CostContext context = CostContext.activation(gd, player1, source.getCard(), source.getId());

            assertThat(handler(cost).candidates(context, cost, 0).exiledCards()).containsExactly(linked);
            assertThat(handler(cost).check(context, cost, 0,
                    CostObjects.exiledCards(List.of(unlinked)))).isPresent();

            pay(cost, context, 0, CostObjects.exiledCards(List.of(linked)));

            assertThat(graveyard()).containsExactly(linked);
        }
    }
}
