package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.d.DeeprootPilgrimage;
import com.github.laxika.magicalvibes.cards.e.Earthlore;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.r.RiverHeraldScout;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapEnchantedPermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapTwoCreaturesSharingTypeCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.UntapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.rules.ActionEvent;
import com.github.laxika.magicalvibes.model.rules.CrewEvent;
import com.github.laxika.magicalvibes.model.rules.RulesEvent;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.testutil.RulesEventRecorder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The tap and untap cost handlers and their shared {@link PermanentTapPaymentSupport}: which permanents they offer,
 * what they accept, how much each permanent pays, that a payment of several permanents is one batch of taps, and the
 * events a crew, station or teamwork tap raises.
 */
@CardUsed({Forest.class, GrizzlyBears.class, HillGiant.class, RiverHeraldScout.class, DeeprootPilgrimage.class,
        Earthlore.class})
@DisplayName("Tap cost handlers")
class TapCostHandlersTest extends BaseCardTest {

    private final CostHandlerRegistry registry = GameTestEngineContext.get().getBean(CostHandlerRegistry.class);

    private <C extends CostEffect> CostHandler<C> handler(C cost) {
        return registry.handlerFor(cost);
    }

    @SuppressWarnings("unchecked")
    private <C extends CostEffect> ChosenPermanentsCostHandler<C> choiceHandler(C cost) {
        return (ChosenPermanentsCostHandler<C>) registry.handlerFor(cost);
    }

    /** Pays {@code cost} through its handler inside the game's mutation scope, as every engine payment is. */
    private <C extends CostEffect> PaidCost pay(C cost, CostContext context, int xValue, List<UUID> permanentIds) {
        AtomicReference<PaidCost> paid = new AtomicReference<>();
        harness.inMutationScope(() -> {
            CostObjects objects = CostObjects.permanents(permanentIds);
            GameActionException.throwIfPresent(handler(cost).check(context, cost, xValue, objects));
            paid.set(handler(cost).pay(context, cost, xValue, objects));
        });
        return paid.get();
    }

    private List<String> log() {
        return gd.gameLog.stream().map(GameLogEntry::plainText).toList();
    }

    private CostContext activation(Permanent source) {
        return CostContext.activation(gd, player1, source.getCard(), source.getId());
    }

    private List<RulesEvent> events(RulesEventRecorder recorder) {
        return recorder.batches().stream().flatMap(batch -> batch.events().stream()).toList();
    }

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Nested
    @DisplayName("Tap permanents")
    class TapPermanents {

        private final TapMultiplePermanentsCost twoCreatures =
                new TapMultiplePermanentsCost(2, new PermanentIsCreaturePredicate()).withDescription("creatures");

        @Test
        @DisplayName("Offers untapped matching permanents, a summoning-sick creature included, and not the excluded source")
        void offersUntappedMatchingPermanents() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Permanent sick = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            sick.setSummoningSick(true);
            Permanent tapped = addCreatureReady(player1, new GrizzlyBears());
            tapped.tap();
            harness.addToBattlefield(player1, new Forest());
            TapMultiplePermanentsCost another = new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(),
                    true);

            assertThat(handler(another).candidates(activation(source), another, 0).permanentIds())
                    .containsExactly(sick.getId());
            assertThat(handler(twoCreatures).candidates(activation(source), twoCreatures, 0).permanentIds())
                    .containsExactly(source.getId(), sick.getId());
        }

        @Test
        @DisplayName("Can't be paid with fewer than the count, and says how many it needs")
        void cannotPayWithTooFew() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            addCreatureReady(player1, new GrizzlyBears());

            assertThat(handler(twoCreatures).canPay(activation(source), twoCreatures, 0)).isFalse();
            assertThat(choiceHandler(twoCreatures).cannotPayMessage(activation(source), twoCreatures, 0))
                    .isEqualTo("Not enough untapped permanents to tap (need 2, have 1)");
            assertThat(choiceHandler(twoCreatures).prompt(twoCreatures, List.of(), 2))
                    .isEqualTo("Choose untapped creatures to tap (2 remaining).");
        }

        @Test
        @DisplayName("An X count taps the X announced")
        void xCountReadsTheAnnouncedX() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            TapMultiplePermanentsCost xCreatures = new TapMultiplePermanentsCost(
                    new com.github.laxika.magicalvibes.model.amount.XValue(), new PermanentIsCreaturePredicate(),
                    false);

            assertThat(choiceHandler(xCreatures).count(activation(source), xCreatures, 3)).isEqualTo(3);
        }

        @Test
        @DisplayName("Rejects a tapped permanent, one outside the filter and a permanent chosen twice")
        void rejectsWrongChoices() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent tapped = addCreatureReady(player1, new GrizzlyBears());
            tapped.tap();
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

            assertThatThrownBy(() -> pay(twoCreatures, activation(source), 0, List.of(bears.getId(), tapped.getId())))
                    .hasMessage("Permanent is already tapped");
            assertThatThrownBy(() -> pay(twoCreatures, activation(source), 0, List.of(bears.getId(), forest.getId())))
                    .hasMessage("Permanent does not match the tap cost");
            assertThatThrownBy(() -> pay(twoCreatures, activation(source), 0, List.of(bears.getId(), bears.getId())))
                    .hasMessageContaining("Duplicate");
            assertThat(bears.isTapped()).isFalse();
        }

        @Test
        @DisplayName("Several permanents become tapped as one batch: a \"one or more\" ability triggers once")
        void severalPermanentsAreOneBatchOfTaps() {
            harness.addToBattlefield(player1, new DeeprootPilgrimage());
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent first = addCreatureReady(player1, new RiverHeraldScout());
            Permanent second = addCreatureReady(player1, new RiverHeraldScout());

            PaidCost paid = pay(twoCreatures, activation(source), 0, List.of(first.getId(), second.getId()));

            assertThat(paid.permanentIds()).containsExactly(first.getId(), second.getId());
            assertThat(first.isTapped()).isTrue();
            assertThat(second.isTapped()).isTrue();
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.permanentTapTriggerBatchDepth).isZero();
            assertThat(log()).contains(player1.getUsername() + " taps River Herald Scout as an activation cost.");
        }

        @Test
        @DisplayName("A station cost reports each creature tapped as stationing the source")
        void stationReportsEachCreature() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            TapMultiplePermanentsCost station = new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate())
                    .asStation();
            RulesEventRecorder recorder = harness.getRulesEventRecorder();
            recorder.clear();

            pay(station, activation(source), 0, List.of(bears.getId()));

            assertThat(events(recorder)).filteredOn(CrewEvent.CreatureStations.class::isInstance).hasSize(1);
            assertThat(events(recorder)).filteredOn(TapEvent.BecameTapped.class::isInstance).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Tap any number of permanents")
    class TapAnyNumber {

        @Test
        @DisplayName("Any number, none included, can be tapped, and the number tapped is the X")
        void numberTappedIsTheX() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            TapAnyNumberOfPermanentsCost cost = new TapAnyNumberOfPermanentsCost(new PermanentIsCreaturePredicate());
            CostContext cast = CostContext.spellCast(gd, player1, new GrizzlyBears());

            assertThat(handler(cost).canPay(cast, cost, 0)).isTrue();
            assertThat(pay(cost, cast, 0, List.of()).xValue()).isZero();
            assertThat(pay(cost, cast, 0, List.of(bears.getId(), giant.getId())).xValue()).isEqualTo(2);
            assertThat(log()).contains(player1.getUsername() + " taps Hill Giant to cast Grizzly Bears.");
        }
    }

    @Nested
    @DisplayName("Tap two creatures that share a creature type")
    class TapTwoSharingType {

        private final TapTwoCreaturesSharingTypeCost cost = new TapTwoCreaturesSharingTypeCost();

        @Test
        @DisplayName("The first pick needs a partner, the second must share a type with the first")
        void secondPickSharesATypeWithTheFirst() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent firstBears = addCreatureReady(player1, new GrizzlyBears());
            Permanent secondBears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());

            assertThat(choiceHandler(cost).choosableNext(activation(source), cost, 0, List.of()))
                    .containsExactly(firstBears.getId(), secondBears.getId());
            assertThat(choiceHandler(cost).choosableNext(activation(source), cost, 0, List.of(firstBears.getId())))
                    .containsExactly(secondBears.getId());
            assertThatThrownBy(() -> pay(cost, activation(source), 0, List.of(firstBears.getId(), giant.getId())))
                    .hasMessage("The two creatures must share a creature type");
        }
    }

    @Nested
    @DisplayName("Untap permanents")
    class UntapPermanents {

        private final UntapMultiplePermanentsCost oneLand = new UntapMultiplePermanentsCost(1,
                new PermanentIsLandPredicate());

        @Test
        @DisplayName("Offers tapped permanents only, and untaps the one chosen")
        void untapsATappedPermanent() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Permanent tapped = harness.addToBattlefieldAndReturn(player1, new Forest());
            tapped.tap();
            harness.addToBattlefield(player1, new Forest());

            assertThat(handler(oneLand).candidates(activation(source), oneLand, 0).permanentIds())
                    .containsExactly(tapped.getId());
            pay(oneLand, activation(source), 0, List.of(tapped.getId()));

            assertThat(tapped.isTapped()).isFalse();
        }

        @Test
        @DisplayName("With {T} in the cost, an untapped source counts as tapped and untaps after its {T} is paid")
        void sourceThatAlsoTapsMayPay() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            CostContext tapsToo = activation(source).withSourceTapsToo(true);

            assertThat(handler(oneLand).candidates(tapsToo, oneLand, 0).permanentIds())
                    .containsExactly(source.getId());
            pay(oneLand, tapsToo, 0, List.of(source.getId()));

            assertThat(source.isTapped()).isFalse();
            assertThat(source.isUntapAfterTapCost()).isTrue();
        }

        @Test
        @DisplayName("With {T} in the cost, a tapped source must be the last permanent untapped")
        void tappedSourceMustBeUntapped() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            source.tap();
            Permanent other = harness.addToBattlefieldAndReturn(player1, new Forest());
            other.tap();
            CostContext tapsToo = activation(source).withSourceTapsToo(true);

            assertThat(choiceHandler(oneLand).choosableNext(tapsToo, oneLand, 0, List.of()))
                    .containsExactly(source.getId());
        }
    }

    @Nested
    @DisplayName("Crew and teamwork")
    class PowerBased {

        @Test
        @DisplayName("Each creature pays its power; the choice is forced when none can be left out")
        void creaturesPayTheirPower() {
            Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            CrewCost crewFive = new CrewCost(5);
            CrewCost crewThree = new CrewCost(3);

            assertThat(choiceHandler(crewFive).weight(activation(vehicle), crewFive, giant)).isEqualTo(3);
            assertThat(handler(crewFive).canPay(activation(vehicle), crewFive, 0)).isTrue();
            assertThat(choiceHandler(crewFive).forced(activation(vehicle), crewFive, 0, List.of(), 5)).isTrue();
            assertThat(choiceHandler(crewThree).forced(activation(vehicle), crewThree, 0, List.of(), 3)).isFalse();
            assertThat(handler(new CrewCost(6)).canPay(activation(vehicle), new CrewCost(6), 0)).isFalse();
            assertThat(choiceHandler(crewThree).cannotPayMessage(activation(vehicle), new CrewCost(6), 0))
                    .isEqualTo("Not enough creature power to crew (need 6, have 5)");
            assertThatThrownBy(() -> pay(crewThree, activation(vehicle), 0, List.of(bears.getId())))
                    .hasMessageContaining("total power at least 3");
        }

        @Test
        @DisplayName("A creature with negative power is offered only while the others can still reach the power needed")
        void negativePowerIsOfferedOnlyWhileTheCostStaysPayable() {
            Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent weakened = addCreatureReady(player1, new GrizzlyBears());
            PermanentGrants.boostUntilEndOfTurn(gd, weakened, -4, 0);
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            CrewCost crewThree = new CrewCost(3);
            CrewCost crewFour = new CrewCost(4);

            assertThat(choiceHandler(crewThree).choosableNext(activation(vehicle), crewThree, 0, List.of()))
                    .containsExactly(weakened.getId(), bears.getId(), giant.getId());
            assertThat(choiceHandler(crewFour).choosableNext(activation(vehicle), crewFour, 0, List.of()))
                    .containsExactly(bears.getId(), giant.getId());
            assertThat(choiceHandler(crewThree).choosableNext(activation(vehicle), crewThree, 0,
                    List.of(bears.getId(), giant.getId()))).containsExactly(weakened.getId());
            assertThat(choiceHandler(crewThree).forced(activation(vehicle), crewThree, 0,
                    List.of(weakened.getId()), 5)).isTrue();
        }

        @Test
        @DisplayName("Crewing taps the creatures as one batch, each reported as crewing the Vehicle")
        void crewReportsEachCreature() {
            Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            RulesEventRecorder recorder = harness.getRulesEventRecorder();
            recorder.clear();

            pay(new CrewCost(5), activation(vehicle), 0, List.of(bears.getId(), giant.getId()));

            assertThat(events(recorder)).filteredOn(CrewEvent.CreatureTappedToCrewOrSaddle.class::isInstance)
                    .hasSize(2);
            assertThat(log()).contains(player1.getUsername() + " taps Hill Giant (power 3) to crew.");
        }

        @Test
        @DisplayName("Teamwork reports each creature tapped for it")
        void teamworkReportsEachCreature() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            RulesEventRecorder recorder = harness.getRulesEventRecorder();
            recorder.clear();

            pay(new TeamworkCost(2), CostContext.spellCast(gd, player1, new HillGiant()), 0,
                    List.of(bears.getId()));

            assertThat(events(recorder)).filteredOn(TapEvent.TappedForTeamwork.class::isInstance).hasSize(1);
            assertThat(log()).contains(player1.getUsername() + " taps Grizzly Bears to cast Hill Giant using teamwork.");
        }
    }

    @Nested
    @DisplayName("Tap the enchanted permanent")
    class TapEnchanted {

        @Test
        @DisplayName("Taps the permanent the source Aura enchants, and can't be paid once it is tapped")
        void tapsTheEnchantedPermanent() {
            Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent aura = harness.addToBattlefieldAndReturn(player1, new Earthlore());
            aura.setAttachedTo(land.getId());
            TapEnchantedPermanentCost cost = new TapEnchantedPermanentCost();

            assertThat(handler(cost).candidates(activation(aura), cost, 0).permanentIds())
                    .containsExactly(land.getId());
            pay(cost, activation(aura), 0, List.of());

            assertThat(land.isTapped()).isTrue();
            assertThat(aura.isTapped()).isFalse();
            assertThat(handler(cost).canPay(activation(aura), cost, 0)).isFalse();
            assertThatThrownBy(() -> pay(cost, activation(aura), 0, List.of())).hasMessageContaining("already tapped");
        }
    }

    @Nested
    @DisplayName("Waterbend")
    class Waterbend {

        private final WaterbendCost three = new WaterbendCost(3);

        private WaterbendCostHandler waterbend() {
            return (WaterbendCostHandler) (CostHandler<?>) handler(three);
        }

        @Test
        @DisplayName("Offers untapped artifacts and creatures, and not the source of an ability that taps for {T}")
        void offersArtifactsAndCreatures() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent sick = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            sick.setSummoningSick(true);
            Permanent tapped = addCreatureReady(player1, new GrizzlyBears());
            tapped.tap();
            harness.addToBattlefield(player1, new Forest());
            harness.addToBattlefield(player2, new GrizzlyBears());

            assertThat(waterbend().candidates(activation(source), three, 0).permanentIds())
                    .containsExactly(source.getId(), sick.getId());
            assertThat(waterbend().candidates(activation(source).withAbility(new ActivatedAbility(true, null,
                    List.of(three), "Waterbend {3}, {T}")), three, 0).permanentIds()).containsExactly(sick.getId());
        }

        @Test
        @DisplayName("Allows from the fewest taps the mana needs to the most the cost has mana for")
        void tapsBetweenWhatTheManaNeedsAndTheCost() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            for (int i = 0; i < 4; i++) {
                harness.addToBattlefield(player1, new GrizzlyBears());
            }

            WaterbendCostHandler.Taps taps = waterbend().taps(activation(source), three, 0, count -> count >= 2)
                    .orElseThrow();

            assertThat(taps.least()).isEqualTo(2);
            assertThat(taps.most()).isEqualTo(3);
            assertThat(taps.forced()).isFalse();
            assertThat(taps.fewest()).hasSize(2);
            assertThat(waterbend().taps(activation(source), three, 0, count -> count > 3)).isEmpty();
            assertThat(waterbend().taps(activation(source), three, 0, count -> count == 0).orElseThrow().forced())
                    .isTrue();
        }

        @Test
        @DisplayName("Refuses more permanents than its generic mana, the same one twice and a land")
        void refusesPermanentsThatPayNothing() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            WaterbendCost x = WaterbendCost.x();

            assertThatThrownBy(() -> pay(x, activation(forest), 1, List.of(bears.getId(), giant.getId())))
                    .hasMessageContaining("Cannot tap more than 1");
            assertThatThrownBy(() -> pay(x, activation(forest), 2, List.of(bears.getId(), bears.getId())))
                    .hasMessageContaining("Duplicate");
            assertThatThrownBy(() -> pay(x, activation(forest), 2, List.of(forest.getId())))
                    .hasMessageContaining("only artifacts or creatures");
        }

        @Test
        @DisplayName("Its payer waterbends whether or not a permanent is tapped for it")
        void payerWaterbendsHoweverItIsPaid() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            RulesEventRecorder recorder = harness.getRulesEventRecorder();

            assertThat(pay(three, activation(forest), 0, List.of(bears.getId())).permanentIds())
                    .containsExactly(bears.getId());
            pay(three, activation(forest), 0, List.of());

            assertThat(bears.isTapped()).isTrue();
            assertThat(events(recorder)).filteredOn(ActionEvent.Bent.class::isInstance).hasSize(2);
        }
    }
}
