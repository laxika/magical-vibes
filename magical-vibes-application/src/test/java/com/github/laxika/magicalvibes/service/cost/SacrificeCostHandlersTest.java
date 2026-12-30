package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.OwnEffectsCantAffectSourceEffect;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsSequenceCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.rules.ActionEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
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
 * The sacrifice cost handlers and their shared {@link PermanentSacrificePaymentSupport}: which permanents they offer,
 * what they accept, the X a payment gives, that a payment of several permanents is one sacrifice, and who caused it.
 */
@CardUsed({Forest.class, GrizzlyBears.class, HillGiant.class})
@DisplayName("Sacrifice cost handlers")
class SacrificeCostHandlersTest extends BaseCardTest {

    private final CostHandlerRegistry registry = GameTestEngineContext.get().getBean(CostHandlerRegistry.class);

    private <C extends CostEffect> CostHandler<C> handler(C cost) {
        return registry.handlerFor(cost);
    }

    @SuppressWarnings("unchecked")
    private <C extends CostEffect> SacrificeCostHandler<C> choiceHandler(C cost) {
        return (SacrificeCostHandler<C>) registry.handlerFor(cost);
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

    private CostContext activation(Permanent source) {
        return CostContext.activation(gd, player1, source.getCard(), source.getId());
    }

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Nested
    @DisplayName("Sacrifice the granting Equipment")
    class SacrificeSourceEquipment {

        /** An Equipment card under {@code player}'s control, attached to {@code creature}. */
        private Permanent equipmentOn(com.github.laxika.magicalvibes.model.Player player, Permanent creature) {
            Card card = new Card();
            card.setName("Test Equipment");
            card.setType(CardType.ARTIFACT);
            card.setSubtypes(List.of(CardSubtype.EQUIPMENT));
            Permanent equipment = harness.addToBattlefieldAndReturn(player, card);
            equipment.setAttachedTo(creature.getId());
            return equipment;
        }

        @Test
        @DisplayName("Offers the payer's Equipment attached to the source and sacrifices the one named")
        void offersAttachedEquipmentAndSacrificesIt() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent equipment = equipmentOn(player1, bears);
            SacrificeSourceEquipmentCost cost = new SacrificeSourceEquipmentCost();

            assertThat(handler(cost).candidates(activation(bears), cost, 0).permanentIds())
                    .containsExactly(equipment.getId());
            pay(cost, activation(bears), 0, CostObjects.permanents(List.of(equipment.getId())));

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(equipment);
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(equipment.getCard());
        }

        @Test
        @DisplayName("Refuses an Equipment the payer doesn't control")
        void refusesAnOpponentsEquipment() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent equipment = equipmentOn(player2, bears);
            SacrificeSourceEquipmentCost cost = new SacrificeSourceEquipmentCost();

            assertThat(handler(cost).candidates(activation(bears), cost, 0).permanentIds()).isEmpty();
            assertThat(handler(cost).check(activation(bears), cost, 0,
                    CostObjects.permanents(List.of(equipment.getId()))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("You cannot sacrifice an Equipment you do not control"));
        }
    }

    @Nested
    @DisplayName("Sacrifice permanents")
    class SacrificePermanents {

        @Test
        @DisplayName("\"Another\" creature leaves out the ability's source, and a land isn't a creature")
        void anotherCreatureLeavesOutTheSource() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new Forest());
            SacrificePermanentCost cost = SacrificePermanentCost.anotherCreature();

            assertThat(handler(cost).candidates(activation(source), cost, 0).permanentIds())
                    .containsExactly(other.getId());
            assertThat(handler(cost).canPay(activation(source), cost, 0)).isTrue();
        }

        @Test
        @DisplayName("Several permanents are one sacrifice: one event, each logged; an activation has read its X before")
        void severalPermanentsAreOneSacrifice() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            RulesEventRecorder recorder = harness.getRulesEventRecorder();
            recorder.clear();
            SacrificePermanentCost cost = SacrificePermanentCost.anyNumber(new PermanentIsCreaturePredicate());

            PaidCost paid = pay(cost, activation(source), 0,
                    CostObjects.permanents(List.of(bears.getId(), giant.getId())));

            assertThat(paid.permanentIds()).containsExactly(bears.getId(), giant.getId());
            assertThat(paid.xValue()).isNull();
            harness.assertInGraveyard(player1, "Grizzly Bears");
            harness.assertInGraveyard(player1, "Hill Giant");
            assertThat(log()).contains(player1.getUsername() + " sacrifices Grizzly Bears.",
                    player1.getUsername() + " sacrifices Hill Giant.");
            assertThat(recorder.batches().stream().flatMap(batch -> batch.events().stream())
                    .filter(ActionEvent.Sacrificed.class::isInstance)).hasSize(1);
        }

        @Test
        @DisplayName("A sacrifice that tracks power gives the sacrificed creature's power as it last existed")
        void tracksThePowerOfTheSacrificedCreature() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            SacrificePermanentCost cost = SacrificePermanentCost.creature().trackingPower();

            PaidCost paid = pay(cost, activation(source), 0, CostObjects.permanents(List.of(giant.getId())));

            assertThat(paid.xValue()).isEqualTo(3);
            assertThat(paid.firstSacrificed().power()).isEqualTo(3);
        }

        @Test
        @DisplayName("A spell names a wrong permanent with the caster's message")
        void spellRejectsAWrongPermanent() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            SacrificePermanentCost cost = SacrificePermanentCost.creature();
            CostContext context = CostContext.spellCast(gd, player1, new GrizzlyBears());

            assertThat(handler(cost).check(context, cost, 0,
                    CostObjects.permanents(List.of(forest.getId()))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Sacrifice target must be"));
        }

        @Test
        @DisplayName("Half of three matching permanents, rounded up, is two")
        void halfRoundsUp() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new Forest());
            harness.addToBattlefield(player1, new Forest());
            harness.addToBattlefield(player1, new Forest());
            SacrificePermanentCost cost = SacrificePermanentCost.halfRoundedUp(new PermanentIsLandPredicate());

            assertThat(choiceHandler(cost).count(activation(source), cost, 0)).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Who caused the sacrifice")
    class Cause {

        @Test
        @DisplayName("A cost paid while an opponent's spell resolves is the payer's own action, caused by nothing")
        void activationCostIsCausedByNothing() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            gd.currentlyResolvingControllerId = player2.getId();
            RulesEventRecorder recorder = harness.getRulesEventRecorder();
            recorder.clear();
            SacrificePermanentCost cost = SacrificePermanentCost.creature();

            pay(cost, activation(source), 0, CostObjects.permanents(List.of(bears.getId())));

            assertThat(recorder.zoneChanges()).extracting(ZoneChangeEvent::causeControllerId).containsOnlyNulls();
            assertThat(gd.currentlyResolvingControllerId).isEqualTo(player2.getId());
            assertThat(gd.movingPermanentsAsCost).isFalse();
        }

        @Test
        @DisplayName("A cost a resolving effect asks for is caused by that effect's controller")
        void resolutionCostIsCausedByTheResolvingController() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            gd.currentlyResolvingControllerId = player2.getId();
            RulesEventRecorder recorder = harness.getRulesEventRecorder();
            recorder.clear();
            SacrificePermanentCost cost = SacrificePermanentCost.creature();

            pay(cost, CostContext.resolution(gd, player1, new Forest(), player2.getId()), 0,
                    CostObjects.permanents(List.of(bears.getId())));

            assertThat(recorder.zoneChanges()).extracting(ZoneChangeEvent::causeControllerId)
                    .containsOnly(player2.getId());
        }
    }

    @Nested
    @DisplayName("Sacrifice this permanent")
    class SacrificeSelf {

        @Test
        @DisplayName("Only the source, under the payer's control, pays it; its power is the X")
        void onlyTheSourcePays() {
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            SacrificeSelfCost cost = new SacrificeSelfCost(true);

            assertThat(handler(cost).candidates(activation(giant), cost, 0).permanentIds())
                    .containsExactly(giant.getId());
            assertThat(handler(cost).check(activation(giant), cost, 0,
                    CostObjects.permanents(List.of(bears.getId()))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Only this permanent"));
            assertThat(handler(cost).canPay(CostContext.activation(gd, player2, giant.getCard(), giant.getId()),
                    cost, 0)).isFalse();

            PaidCost paid = pay(cost, activation(giant), 0, CostObjects.NONE);

            assertThat(paid.xValue()).isEqualTo(3);
            harness.assertInGraveyard(player1, "Hill Giant");
        }
    }

    @Nested
    @DisplayName("Sacrifice one permanent for each filter")
    class Sequence {

        @Test
        @DisplayName("Offers a permanent for a filter only while the later filters stay payable")
        void keepsTheLaterFiltersPayable() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            SacrificePermanentsSequenceCost cost = new SacrificePermanentsSequenceCost(
                    List.of(new PermanentTruePredicate(), new PermanentIsLandPredicate()),
                    List.of("a permanent", "a land"));

            // The only land must be kept for the second filter.
            assertThat(choiceHandler(cost).choosableNext(activation(source), cost, 0, List.of()))
                    .containsExactly(bears.getId(), giant.getId());
            assertThat(choiceHandler(cost).choosableNext(activation(source), cost, 0, List.of(bears.getId())))
                    .containsExactly(source.getId());
            assertThat(handler(cost).canPay(activation(source), cost, 0)).isTrue();
        }

        @Test
        @DisplayName("Can't be paid when two filters need the same only permanent")
        void unpayableWithoutDistinctPermanents() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            SacrificePermanentsSequenceCost cost = new SacrificePermanentsSequenceCost(
                    List.of(new PermanentIsCreaturePredicate(), new PermanentIsCreaturePredicate()),
                    List.of("a creature", "another creature"));

            assertThat(handler(cost).canPay(activation(source), cost, 0)).isFalse();
        }
    }

    @Nested
    @DisplayName("Sacrifice creatures with total power")
    class TotalPower {

        @Test
        @DisplayName("Can be paid only when the creatures' power reaches the total, and a selection must reach it")
        void selectionMustReachTheTotal() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            SacrificeCreaturesWithTotalPowerCost cost = new SacrificeCreaturesWithTotalPowerCost(4);
            CostContext context = CostContext.resolution(gd, player1, new Forest(), player2.getId());

            assertThat(handler(cost).canPay(context, cost, 0)).isTrue();
            assertThat(handler(new SacrificeCreaturesWithTotalPowerCost(6)).canPay(context,
                    new SacrificeCreaturesWithTotalPowerCost(6), 0)).isFalse();
            assertThat(handler(cost).check(context, cost, 0,
                    CostObjects.permanents(List.of(giant.getId()))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("total power below 4"));

            pay(cost, context, 0, CostObjects.permanents(List.of(bears.getId(), giant.getId())));

            harness.assertInGraveyard(player1, "Grizzly Bears");
            harness.assertInGraveyard(player1, "Hill Giant");
        }
    }

    @Nested
    @DisplayName("Casualty")
    class Casualty {

        @Test
        @DisplayName("Offers only the creatures with power at least the casualty number")
        void offersOnlyPowerfulEnoughCreatures() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            CasualtyCost cost = new CasualtyCost(3, false);
            Card spell = new GrizzlyBears();
            CostContext context = CostContext.spellCast(gd, player1, spell);

            assertThat(handler(cost).candidates(context, cost, 0).permanentIds()).containsExactly(giant.getId());
            assertThat(handler(cost).canPay(context, cost, 0)).isTrue();
        }
    }

    @Nested
    @DisplayName("Permanents protected from their controller's own effects")
    class ProtectedFromOwnEffects {

        private Permanent protectedBears() {
            Card card = new Card();
            card.setName("Protected Bears");
            card.setType(CardType.CREATURE);
            card.addStaticEffect(new OwnEffectsCantAffectSourceEffect());
            return harness.addToBattlefieldAndReturn(player1, card);
        }

        private CostContext resolving(java.util.UUID controllerId, Permanent source) {
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source.getCard(), controllerId,
                    "test", List.of(), 0, source.getId());
            return CostContext.resolutionOf(gd, player1, source.getCard(), entry);
        }

        @Test
        @DisplayName("Their controller's own effect can't have them sacrificed as its cost, an opponent's can")
        void resolutionCostOfOwnEffectLeavesThemOut() {
            Permanent bears = protectedBears();
            Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            SacrificePermanentCost cost = SacrificePermanentCost.creature();

            assertThat(handler(cost).candidates(resolving(player1.getId(), other), cost, 0).permanentIds())
                    .containsExactly(other.getId());
            assertThat(handler(cost).candidates(resolving(player2.getId(), other), cost, 0).permanentIds())
                    .containsExactly(bears.getId(), other.getId());
        }

        @Test
        @DisplayName("Their own effect can't be paid by sacrificing its source, an opponent's effect can")
        void resolutionCostCantSacrificeTheProtectedSource() {
            Permanent bears = protectedBears();
            SacrificeSelfCost cost = new SacrificeSelfCost();

            assertThat(handler(cost).canPay(resolving(player1.getId(), bears), cost, 0)).isFalse();
            assertThat(handler(cost).canPay(resolving(player2.getId(), bears), cost, 0)).isTrue();
        }

        @Test
        @DisplayName("They can be sacrificed for an activation cost, even while an effect of their controller resolves")
        void activationCostMaySacrificeThem() {
            Permanent bears = protectedBears();
            gd.currentlyResolvingControllerId = player1.getId();
            SacrificePermanentCost cost = SacrificePermanentCost.creature();

            assertThat(handler(cost).candidates(activation(bears), cost, 0).permanentIds())
                    .containsExactly(bears.getId());
            pay(cost, activation(bears), 0, CostObjects.permanents(List.of(bears.getId())));

            harness.assertInGraveyard(player1, "Protected Bears");
        }
    }
}
