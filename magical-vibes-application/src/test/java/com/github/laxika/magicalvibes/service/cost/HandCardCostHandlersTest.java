package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.o.ObstinateBaloth;
import com.github.laxika.magicalvibes.cards.s.ScroungingSkyray;
import com.github.laxika.magicalvibes.cards.t.TamiyoCollectorOfTales;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardHandCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.PutCardFromHandOnTopOfLibraryCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The hand-card cost handlers and their shared {@link HandCardPaymentSupport}: which cards they offer, what they accept,
 * and that a payment of several cards is one discard.
 */
@CardUsed({CatharticReunion.class, Forest.class, GrizzlyBears.class, Island.class, ObstinateBaloth.class,
        ScroungingSkyray.class, TamiyoCollectorOfTales.class})
@DisplayName("Hand-card cost handlers")
class HandCardCostHandlersTest extends BaseCardTest {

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

    private CostContext activation() {
        return CostContext.activation(gd, player1, new GrizzlyBears(), null);
    }

    private long skyrayTriggers(Permanent skyray) {
        return gd.stack.stream().filter(entry -> skyray.getId().equals(entry.getSourcePermanentId())).count();
    }

    private List<String> log() {
        return gd.gameLog.stream().map(GameLogEntry::plainText).toList();
    }

    @Nested
    @DisplayName("Discard your hand")
    class DiscardHand {

        @Test
        @DisplayName("Discards every card as one discard, logged as one line with the count")
        void discardsTheHandAsOneEvent() {
            Permanent skyray = harness.addToBattlefieldAndReturn(player1, new ScroungingSkyray());
            harness.setHand(player1, List.of(new Forest(), new Island(), new GrizzlyBears()));
            DiscardHandCost cost = new DiscardHandCost();

            PaidCost paid = pay(cost, activation(), 0, CostObjects.NONE);

            assertThat(paid.cards()).hasSize(3);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
            assertThat(skyrayTriggers(skyray)).isEqualTo(1);
            assertThat(log()).contains(player1.getUsername() + " discards their hand (3 cards) as an activation cost.");
        }

        @Test
        @DisplayName("Can be paid with an empty hand")
        void payableWithAnEmptyHand() {
            harness.setHand(player1, List.of());
            DiscardHandCost cost = new DiscardHandCost();

            assertThat(handler(cost).canPay(activation(), cost, 0)).isTrue();
            assertThat(pay(cost, activation(), 0, CostObjects.NONE).cards()).isEmpty();
        }

        @Test
        @DisplayName("Can't be paid for an opponent's effect that can't make the payer discard")
        void notPayableUnderTheOpponentDiscardLock() {
            harness.addToBattlefield(player1, new TamiyoCollectorOfTales());
            DiscardHandCost cost = new DiscardHandCost();

            assertThat(handler(cost).canPay(
                    CostContext.resolution(gd, player1, new GrizzlyBears(), player2.getId()), cost, 0)).isFalse();
            assertThat(handler(cost).canPay(
                    CostContext.resolution(gd, player1, new GrizzlyBears(), player1.getId()), cost, 0)).isTrue();
        }

        @Test
        @DisplayName("A card discarded for an opponent's effect that enters instead enters the battlefield")
        void opponentCausedDiscardLetsBalothEnter() {
            harness.setHand(player1, List.of(new ObstinateBaloth()));
            DiscardHandCost cost = new DiscardHandCost();

            pay(cost, CostContext.resolution(gd, player1, new GrizzlyBears(), player2.getId()), 0,
                    CostObjects.NONE);

            harness.assertOnBattlefield(player1, "Obstinate Baloth");
        }

        @Test
        @DisplayName("A cost discard for one's own spell is never marked as caused by an opponent")
        void ownCostDiscardIsNotOpponentCaused() {
            harness.setHand(player1, List.of(new ObstinateBaloth()));
            gd.discardCausedByOpponent = true;
            DiscardHandCost cost = new DiscardHandCost();

            pay(cost, CostContext.spellCast(gd, player1, new CatharticReunion()), 0, CostObjects.NONE);

            assertThat(gd.discardCausedByOpponent).isFalse();
            harness.assertInGraveyard(player1, "Obstinate Baloth");
        }
    }

    @Nested
    @DisplayName("Discard at random")
    class DiscardRandom {

        @Test
        @DisplayName("Discards as many cards as the cost counts, as one discard")
        void discardsTheCountAsOneEvent() {
            Permanent skyray = harness.addToBattlefieldAndReturn(player1, new ScroungingSkyray());
            harness.setHand(player1, List.of(new Forest(), new Island(), new GrizzlyBears()));
            DiscardRandomCardCost cost = new DiscardRandomCardCost(2);

            PaidCost paid = pay(cost, activation(), 0, CostObjects.NONE);

            assertThat(paid.cards()).hasSize(2);
            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
            assertThat(skyrayTriggers(skyray)).isEqualTo(1);
        }

        @Test
        @DisplayName("Can't be paid with fewer cards in hand than it counts")
        void needsEnoughCards() {
            harness.setHand(player1, List.of(new Forest()));
            DiscardRandomCardCost cost = new DiscardRandomCardCost(2);

            assertThat(handler(cost).canPay(activation(), cost, 0)).isFalse();
            assertThat(handler(cost).check(activation(), cost, 0, CostObjects.NONE).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must discard 2 cards at random"));
        }

        @Test
        @DisplayName("Never discards the spell being cast")
        void neverDiscardsTheSpell() {
            CatharticReunion spell = new CatharticReunion();
            harness.setHand(player1, List.of(spell, new Forest()));
            DiscardRandomCardCost cost = new DiscardRandomCardCost(1);
            CostContext cast = CostContext.spellCast(gd, player1, spell);

            assertThat(pay(cost, cast, 0, CostObjects.NONE).cards())
                    .extracting(Card::getName).containsExactly("Forest");
            assertThat(handler(cost).canPay(cast, cost, 0)).isFalse();
        }
    }

    @Nested
    @DisplayName("Discard chosen cards")
    class DiscardChosen {

        @Test
        @DisplayName("Offers only the matching cards and never the spell being cast")
        void candidatesMatchThePredicate() {
            CatharticReunion spell = new CatharticReunion();
            Forest forest = new Forest();
            harness.setHand(player1, List.of(spell, forest, new GrizzlyBears()));
            DiscardCardTypeCost cost = new DiscardCardTypeCost(new CardTypePredicate(CardType.LAND), "land");

            assertThat(handler(cost).candidates(CostContext.spellCast(gd, player1, spell), cost, 0).handCards())
                    .containsExactly(forest);
        }

        @Test
        @DisplayName("A same-name cost offers only cards whose name enough candidates share")
        void sameNameNarrowsCandidates() {
            Forest first = new Forest();
            Forest second = new Forest();
            harness.setHand(player1, List.of(first, new Island(), second));
            DiscardCardTypeCost cost = new DiscardCardTypeCost(null, null, 2, true);

            assertThat(handler(cost).candidates(activation(), cost, 0).handCards()).containsExactly(first, second);
            assertThat(handler(cost).canPay(activation(), cost, 0)).isTrue();
            assertThat(handler(cost).check(activation(), cost, 0,
                    CostObjects.handCards(List.of(first, gd.playerHands.get(player1.getId()).get(1)))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("must share a name"));
        }

        @Test
        @DisplayName("Rejects the wrong number of cards and a card that doesn't match, naming the spell")
        void validateRejectsWrongChoices() {
            CatharticReunion spell = new CatharticReunion();
            Forest forest = new Forest();
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(player1, List.of(forest, bears));
            CostContext cast = CostContext.spellCast(gd, player1, spell);
            DiscardCardTypeCost two = new DiscardCardTypeCost(null, null, 2);
            DiscardCardTypeCost land = new DiscardCardTypeCost(new CardTypePredicate(CardType.LAND), "land");

            assertThat(handler(two).check(cast, two, 0, CostObjects.handCards(List.of(forest))).map(GameText::renderPublic))
                    .contains("Must discard 2 cards to cast Cathartic Reunion");
            assertThat(handler(land).check(cast, land, 0, CostObjects.handCards(List.of(bears))).map(GameText::renderPublic))
                    .contains("Must discard a land card to cast Cathartic Reunion");
            assertThat(handler(two).check(cast, two, 0, CostObjects.handCards(List.of(forest, forest))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Duplicate"));
            assertThat(handler(two).check(cast, two, 0, CostObjects.handCards(List.of(forest, bears)))).isEmpty();
        }

        @Test
        @DisplayName("Discards the chosen cards as one discard, imprints the last and gives their mana value as X")
        void paysTheChosenCards() {
            Permanent skyray = harness.addToBattlefieldAndReturn(player1, new ScroungingSkyray());
            Forest forest = new Forest();
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(player1, List.of(forest, new Island(), bears));
            GrizzlyBears source = new GrizzlyBears();
            DiscardCardTypeCost cost = new DiscardCardTypeCost(null, null, false, 2, false, true, true);

            PaidCost paid = pay(cost, CostContext.activation(gd, player1, source, null), 0,
                    CostObjects.handCards(List.of(forest, bears)));

            assertThat(paid.cards()).containsExactly(forest, bears);
            assertThat(paid.xValue()).isEqualTo(2);
            assertThat(gd.getImprintedCard(source)).isSameAs(bears);
            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Island");
            assertThat(skyrayTriggers(skyray)).isEqualTo(1);
            assertThat(log()).contains(player1.getUsername() + " discards Forest as an activation cost.");
        }

        @Test
        @DisplayName("A payment made inside a discard event its caller holds open leaves that event open")
        void callerHeldEventStaysOpen() {
            Permanent skyray = harness.addToBattlefieldAndReturn(player1, new ScroungingSkyray());
            Forest forest = new Forest();
            Island island = new Island();
            harness.setHand(player1, List.of(forest, island));
            DiscardCardTypeCost cost = new DiscardCardTypeCost(null, null, 2);

            gd.beginDiscardEvent(player1.getId());
            pay(cost, activation(), 0, CostObjects.handCards(List.of(forest)));
            pay(cost, activation(), 0, CostObjects.handCards(List.of(island)));
            assertThat(skyrayTriggers(skyray)).isZero();
            harness.inMutationScope(gd::finishDiscardEvent);

            assertThat(skyrayTriggers(skyray)).isEqualTo(1);
        }

        @Test
        @DisplayName("Discarding X cards at random discards X cards as one discard")
        void discardsXCardsAtRandom() {
            Permanent skyray = harness.addToBattlefieldAndReturn(player1, new ScroungingSkyray());
            harness.setHand(player1, List.of(new Forest(), new Island(), new GrizzlyBears()));
            DiscardXCardsCost cost = DiscardXCardsCost.random();

            assertThat(handler(cost).candidates(activation(), cost, 2)).isEqualTo(CostObjects.NONE);
            assertThat(pay(cost, activation(), 2, CostObjects.NONE).cards()).hasSize(2);
            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
            assertThat(skyrayTriggers(skyray)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Hand cards moved elsewhere")
    class OtherDestinations {

        @Test
        @DisplayName("An exile cost exiles the chosen card, which is no discard")
        void exileIsNoDiscard() {
            Permanent skyray = harness.addToBattlefieldAndReturn(player1, new ScroungingSkyray());
            Forest forest = new Forest();
            harness.setHand(player1, List.of(forest));
            ExileCardFromHandCost cost = new ExileCardFromHandCost();

            pay(cost, activation(), 0, CostObjects.handCards(List.of(forest)));

            assertThat(gd.exiledCards).extracting(ExiledCardEntry::card).contains(forest);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(skyrayTriggers(skyray)).isZero();
        }

        @Test
        @DisplayName("Exiling a card with mana value X takes one with it, and some X is payable before X is announced")
        void exilesACardWithManaValueX() {
            Card forest = new Forest();
            Card bears = new GrizzlyBears();
            harness.setHand(player1, List.of(forest, bears));
            ExileCardFromHandCost cost = ExileCardFromHandCost.withManaValueX(null, null);
            CostContext context = CostContext.spellCast(gd, player1, new GrizzlyBears());

            assertThat(handler(cost).candidates(context, cost, 2).handCards()).containsExactly(bears);
            assertThat(handler(cost).check(context, cost, 2, CostObjects.handCards(List.of(bears)))).isEmpty();
            assertThat(handler(cost).check(context, cost, 2, CostObjects.handCards(List.of(forest)))).isPresent();
            assertThat(handler(cost).canPay(context, cost, 1)).isFalse();
            assertThat(handler(cost).canPayWithSomeX(context, cost)).isTrue();
        }

        @Test
        @DisplayName("Exiling any number of cards can be paid with none")
        void anyNumberIsPayableWithNone() {
            harness.setHand(player1, List.of());
            ExileCardFromHandCost cost = ExileCardFromHandCost.anyNumber(null, 1);
            CostContext cast = CostContext.spellCast(gd, player1, new CatharticReunion());

            assertThat(handler(cost).canPay(cast, cost, 0)).isTrue();
            assertThat(handler(cost).check(cast, cost, 0, CostObjects.NONE)).isEmpty();
        }

        @Test
        @DisplayName("A library-top cost puts the chosen card on top of the library")
        void putsTheCardOnTop() {
            Forest forest = new Forest();
            harness.setHand(player1, List.of(forest, new Island()));
            harness.setLibrary(player1, List.of(new GrizzlyBears()));
            PutCardFromHandOnTopOfLibraryCost cost = new PutCardFromHandOnTopOfLibraryCost();

            pay(cost, activation(), 0, CostObjects.handCards(List.of(forest)));

            assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(forest);
            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Island");
        }
    }
}
