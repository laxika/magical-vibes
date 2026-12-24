package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.c.CloudsculptArmorer;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.MelirasKeepers;
import com.github.laxika.magicalvibes.cards.r.RikkuResourcefulGuardian;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnOpponentCreatureCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromControlledPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The cost handlers that put counters on permanents or remove them, and their shared {@link CounterPaymentSupport}:
 * which permanents they offer, what they accept, that one payment is one placement or removal event however many
 * counters it moves, and what the payment gives back.
 */
@CardUsed({Forest.class, GrizzlyBears.class, HillGiant.class, MelirasKeepers.class, CloudsculptArmorer.class,
        RikkuResourcefulGuardian.class})
@DisplayName("Counter cost handlers")
class CounterCostHandlersTest extends BaseCardTest {

    private final CostHandlerRegistry registry = GameTestEngineContext.get().getBean(CostHandlerRegistry.class);

    private <C extends CostEffect> CostHandler<C> handler(C cost) {
        return registry.handlerFor(cost);
    }

    @SuppressWarnings("unchecked")
    private <C extends CostEffect> ChosenPermanentsCostHandler<C> choiceHandler(C cost) {
        return (ChosenPermanentsCostHandler<C>) registry.handlerFor(cost);
    }

    /** Pays {@code cost} through its handler inside the game's mutation scope, as every engine payment is. */
    private <C extends CostEffect> PaidCost pay(C cost, CostContext context, int xValue, CostObjects objects) {
        AtomicReference<PaidCost> paid = new AtomicReference<>();
        harness.inMutationScope(() -> {
            GameActionException.throwIfPresent(handler(cost).check(context, cost, xValue, objects));
            paid.set(handler(cost).pay(context, cost, xValue, objects));
        });
        return paid.get();
    }

    private CostContext activation(Permanent source) {
        return CostContext.activation(gd, player1, source.getCard(), source.getId());
    }

    private long stackEntriesNamed(String name) {
        return gd.stack.stream().filter(entry -> entry.getCard().getName().equals(name)).count();
    }

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Nested
    @DisplayName("Put counters on a creature you control")
    class PutOnControlledCreature {

        private final PutCounterOnControlledCreatureCost minusCounter =
                PutCounterOnControlledCreatureCost.blight(1);

        @Test
        @DisplayName("Offers only the payer's creatures that can get the counter")
        void offersCreaturesThatCanGetTheCounter() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new MelirasKeepers());
            harness.addToBattlefield(player2, new HillGiant());

            assertThat(handler(minusCounter).candidates(activation(forest), minusCounter, 0).permanentIds())
                    .containsExactly(bears.getId());
        }

        @Test
        @DisplayName("Refuses a creature that can't get the counter")
        void refusesACreatureThatCantGetIt() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent keepers = harness.addToBattlefieldAndReturn(player1, new MelirasKeepers());

            assertThat(handler(minusCounter).check(activation(forest), minusCounter, 0,
                    CostObjects.permanents(List.of(keepers.getId()))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("can't have -1/-1 counters put on it"));
        }

        @Test
        @DisplayName("The payer puts the counter, so a \"whenever you put counters on a creature\" ability triggers once")
        void payerPutsTheCounterOnce() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.addToBattlefield(player1, new RikkuResourcefulGuardian());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            PaidCost paid = pay(minusCounter, activation(forest), 0, CostObjects.permanents(List.of(bears.getId())));

            assertThat(bears.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
            assertThat(paid.permanentIds()).containsExactly(bears.getId());
            assertThat(stackEntriesNamed("Rikku, Resourceful Guardian")).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Put counters on the source")
    class PutOnSource {

        @Test
        @DisplayName("Can't be paid by a source that can't get the counter")
        void sourceThatCantGetTheCounter() {
            Permanent keepers = harness.addToBattlefieldAndReturn(player1, new MelirasKeepers());
            PutCounterOnSourceCost cost = new PutCounterOnSourceCost(CounterType.MINUS_ONE_MINUS_ONE, 1);

            assertThat(handler(cost).canPay(activation(keepers), cost, 0)).isFalse();
            assertThat(handler(cost).check(activation(keepers), cost, 0, CostObjects.NONE).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("an't be put on this permanent"));
        }

        @Test
        @DisplayName("Puts the counters on the source")
        void putsTheCountersOnTheSource() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            PutCounterOnSourceCost cost = new PutCounterOnSourceCost(CounterType.CHARGE, 2);

            PaidCost paid = pay(cost, activation(bears), 0, CostObjects.NONE);

            assertThat(bears.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
            assertThat(paid.permanentIds()).containsExactly(bears.getId());
        }
    }

    @Nested
    @DisplayName("Put counters on creatures an opponent controls")
    class PutOnOpponentCreatures {

        private final PutCounterOnOpponentCreatureCost twoCounters =
                new PutCounterOnOpponentCreatureCost(CounterType.PLUS_ONE_PLUS_ONE, 2);

        @Test
        @DisplayName("Offers only the opponents' creatures")
        void offersOpponentsCreatures() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.addToBattlefield(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            assertThat(handler(twoCounters).candidates(activation(forest), twoCounters, 0).permanentIds())
                    .containsExactly(giant.getId());
        }

        @Test
        @DisplayName("One creature named alone gets every counter; several named get one each")
        void spreadsTheCountersAsNamed() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            pay(twoCounters, activation(forest), 0, CostObjects.permanents(List.of(giant.getId())));
            pay(twoCounters, activation(forest), 0, CostObjects.permanents(List.of(giant.getId(), bears.getId())));

            assertThat(giant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Remove counters from permanents you control")
    class RemoveFromControlled {

        private final RemoveCounterFromControlledCreatureCost twoPlusCounters =
                new RemoveCounterFromControlledCreatureCost(2, CounterType.PLUS_ONE_PLUS_ONE);

        @Test
        @DisplayName("Can't be paid with fewer counters than the cost, and says how many it needs")
        void cannotPayWithTooFew() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

            assertThat(handler(twoPlusCounters).canPay(activation(forest), twoPlusCounters, 0)).isFalse();
            assertThat(choiceHandler(twoPlusCounters).cannotPayMessage(activation(forest), twoPlusCounters, 0))
                    .isEqualTo("No creature with enough +1/+1 counters to remove");
        }

        @Test
        @DisplayName("Names a permanent once for each counter it gives, and offers it again while it has more")
        void namesAPermanentOncePerCounter() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            ChosenPermanentsCostHandler<RemoveCounterFromControlledCreatureCost> handler =
                    choiceHandler(twoPlusCounters);

            assertThat(handler.choosableNext(activation(forest), twoPlusCounters, 0, List.of(bears.getId())))
                    .containsExactly(bears.getId());
            assertThat(handler.choosableNext(activation(forest), twoPlusCounters, 0,
                    List.of(bears.getId(), bears.getId()))).isEmpty();
            assertThat(handler.forced(activation(forest), twoPlusCounters, 0, List.of(), 2)).isTrue();
            assertThat(handler.forcedPicks(activation(forest), twoPlusCounters, 0, List.of(), 2))
                    .containsExactly(bears.getId(), bears.getId());
        }

        @Test
        @DisplayName("Two counters from one creature are one removal, so a \"whenever counters are removed\" "
                + "ability triggers once")
        void oneRemovalForThePayment() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.addToBattlefield(player1, new CloudsculptArmorer());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

            PaidCost paid = pay(twoPlusCounters, activation(forest), 0,
                    CostObjects.permanents(List.of(bears.getId(), bears.getId())));

            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(paid.xValue()).isEqualTo(2);
            assertThat(stackEntriesNamed("Cloudsculpt Armorer")).isEqualTo(1);
        }

        @Test
        @DisplayName("Removes the kind of counter its payer chose, a -1/-1 counter when none was chosen")
        void removesTheChosenKind() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            bears.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
            bears.setCounterCount(CounterType.CHARGE, 1);
            RemoveCounterFromControlledPermanentCost anyCounter = new RemoveCounterFromControlledPermanentCost();

            pay(anyCounter, activation(forest), 0,
                    CostObjects.counters(List.of(bears.getId()), List.of(CounterType.CHARGE)));
            pay(anyCounter, activation(forest), 0,
                    CostObjects.counters(List.of(bears.getId()), Arrays.asList((CounterType) null)));

            assertThat(bears.getCounterCount(CounterType.CHARGE)).isZero();
            assertThat(bears.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Leaves the source out when the cost says so")
        void leavesTheSourceOut() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            source.setCounterCount(CounterType.CHARGE, 1);
            Permanent other = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            other.setCounterCount(CounterType.CHARGE, 1);
            RemoveCounterFromControlledPermanentCost fromAnother =
                    new RemoveCounterFromControlledPermanentCost(1, null, true);

            assertThat(handler(fromAnother).candidates(activation(source), fromAnother, 0).permanentIds())
                    .containsExactly(other.getId());
        }

        @Test
        @DisplayName("X counters from one permanent all come from the one chosen, which needs that many")
        void xCountersFromOnePermanent() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.CHARGE, 3);
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            giant.setCounterCount(CounterType.CHARGE, 1);
            RemoveOneOrMoreCountersFromControlledPermanentsCost xFromOne =
                    RemoveOneOrMoreCountersFromControlledPermanentsCost.xFromOnePermanent(CounterType.ANY, null);

            assertThat(choiceHandler(xFromOne).count(activation(forest), xFromOne, 2)).isEqualTo(1);
            assertThat(handler(xFromOne).candidates(activation(forest), xFromOne, 2).permanentIds())
                    .containsExactly(bears.getId());

            PaidCost paid = pay(xFromOne, activation(forest), 2, CostObjects.permanents(List.of(bears.getId())));

            assertThat(bears.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
            assertThat(paid.xValue()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Remove counters from the source")
    class RemoveFromSource {

        @Test
        @DisplayName("Can't be paid with fewer counters than the cost, and says how many it needs")
        void cannotPayWithTooFew() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.CHARGE, 2);
            RemoveCounterFromSourceCost three = new RemoveCounterFromSourceCost(3, CounterType.CHARGE);

            assertThat(handler(three).canPay(activation(bears), three, 0)).isFalse();
            assertThat(handler(three).check(activation(bears), three, 0, CostObjects.NONE).map(GameText::renderPublic))
                    .contains("Not enough counters to remove (need 3, have 2)");
        }

        @Test
        @DisplayName("Removing all of a kind gives the number removed as X, none being a legal payment")
        void removeAllGivesTheNumberRemoved() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.AIM, 3);
            RemoveXCountersFromSourceCost all = RemoveXCountersFromSourceCost.all(CounterType.AIM);

            assertThat(pay(all, activation(bears), 0, CostObjects.NONE).xValue()).isEqualTo(3);
            assertThat(bears.getCounterCount(CounterType.AIM)).isZero();
            assertThat(pay(all, activation(bears), 0, CostObjects.NONE).xValue()).isZero();
        }

        @Test
        @DisplayName("A cost of any kind removes the kinds its payer chose, else a -1/-1 counter first")
        void anyKindRemovesTheChosenKinds() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
            bears.setCounterCount(CounterType.CHARGE, 2);
            RemoveCounterFromSourceCost two = new RemoveCounterFromSourceCost(2, CounterType.ANY);

            pay(two, activation(bears), 0, CostObjects.counters(List.of(),
                    List.of(CounterType.CHARGE, CounterType.CHARGE)));

            assertThat(bears.getCounterCount(CounterType.CHARGE)).isZero();
            assertThat(bears.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);

            bears.setCounterCount(CounterType.CHARGE, 1);
            pay(new RemoveCounterFromSourceCost(1, CounterType.ANY), activation(bears), 0, CostObjects.NONE);

            assertThat(bears.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
            assertThat(bears.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Counter payment support")
    class Support {

        private final CounterPaymentSupport support =
                GameTestEngineContext.get().getBean(CounterPaymentSupport.class);

        @Test
        @DisplayName("A casting cost's counters named across permanents come off each permanent in one removal")
        void removeNamedRemovesEachPermanentOnce() {
            harness.addToBattlefield(player1, new CloudsculptArmorer());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            giant.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            CostContext context = CostContext.spellCast(gd, player1, new GrizzlyBears());

            harness.inMutationScope(() -> support.removeNamed(context,
                    List.of(bears.getId(), giant.getId(), bears.getId()), List.of(),
                    CounterPaymentSupport.castingCostKinds(CounterType.ANY)));

            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(giant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(stackEntriesNamed("Cloudsculpt Armorer")).isEqualTo(2);
        }

        @Test
        @DisplayName("Refuses a removal of more counters than the permanent has, removing none")
        void refusesTooManyCounters() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.CHARGE, 1);
            UUID bearsId = bears.getId();
            CostContext context = activation(bears);

            assertThatThrownBy(() -> harness.inMutationScope(() -> support.removeNamed(context,
                    List.of(bearsId, bearsId), List.of(), CounterPaymentSupport.castingCostKinds(null))))
                    .isInstanceOf(RuntimeException.class);
            assertThat(bears.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
        }
    }
}
