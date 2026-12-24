package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.b.Bonesplitter;
import com.github.laxika.magicalvibes.cards.d.DourPortMage;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.ExileSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.PutSelfOnBottomOfOwnersLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.ReturnSelfToHandCost;
import com.github.laxika.magicalvibes.model.effect.UnattachEquipmentFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.UnattachSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The cost handlers that move permanents off the battlefield or unattach Equipment, and their shared
 * {@link PermanentMovePaymentSupport}: which permanents they offer, what they accept, that a payment of several
 * permanents is one leave event, and what the payment gives back.
 */
@CardUsed({Forest.class, GrizzlyBears.class, HillGiant.class, DourPortMage.class, Bonesplitter.class})
@DisplayName("Move cost handlers")
class MoveCostHandlersTest extends BaseCardTest {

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

    private CostContext activation(Permanent source) {
        return CostContext.activation(gd, player1, source.getCard(), source.getId());
    }

    private long dourPortMageTriggers() {
        return gd.stack.stream().filter(entry -> entry.getCard().getName().equals("Dour Port-Mage")).count();
    }

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Nested
    @DisplayName("Return permanents to hand")
    class ReturnToHand {

        private final ReturnPermanentToHandCost twoCreatures =
                ReturnPermanentToHandCost.youControl(2, new PermanentIsCreaturePredicate(), "creatures you control");

        @Test
        @DisplayName("Offers the payer's matching permanents, or any player's when the cost says so")
        void offersMatchingPermanents() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent opposing = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            ReturnPermanentToHandCost anyPlayers =
                    ReturnPermanentToHandCost.anyPlayers(new PermanentIsCreaturePredicate(), "creature");

            assertThat(handler(twoCreatures).candidates(activation(source), twoCreatures, 0).permanentIds())
                    .containsExactly(bears.getId());
            assertThat(handler(anyPlayers).candidates(activation(source), anyPlayers, 0).permanentIds())
                    .containsExactlyInAnyOrder(bears.getId(), opposing.getId());
        }

        @Test
        @DisplayName("Can't be paid with fewer than the count, and says how many it needs")
        void cannotPayWithTooFew() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.addToBattlefield(player1, new GrizzlyBears());

            assertThat(handler(twoCreatures).canPay(activation(source), twoCreatures, 0)).isFalse();
            assertThat(choiceHandler(twoCreatures).cannotPayMessage(activation(source), twoCreatures, 0))
                    .isEqualTo("Not enough permanents to return to hand (need 2, have 1)");
            assertThat(choiceHandler(twoCreatures).prompt(twoCreatures, List.of(), 2))
                    .isEqualTo("Choose a permanent to return to its owner's hand (2 remaining).");
        }

        @Test
        @DisplayName("Refuses a permanent that doesn't match, and a choice of the wrong size")
        void refusesMismatches() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Card spell = new GrizzlyBears();
            CostContext cast = CostContext.spellCast(gd, player1, spell);

            assertThat(handler(twoCreatures).check(cast, twoCreatures, 0,
                    CostObjects.permanents(List.of(bears.getId(), forest.getId()))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("does not match the return cost"));
            assertThat(handler(twoCreatures).check(cast, twoCreatures, 0,
                    CostObjects.permanents(List.of(bears.getId()))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must return exactly 2 permanents"));
        }

        @Test
        @DisplayName("The permanents one payment returns leave together: a one-or-more leave watcher triggers once")
        void returnsThePermanentsAsOneEvent() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            addCreatureReady(player1, new DourPortMage());

            PaidCost paid = pay(twoCreatures, activation(source), 0, List.of(bears.getId(), giant.getId()));

            assertThat(gd.playerHands.get(player1.getId())).contains(bears.getCard(), giant.getCard());
            assertThat(paid.permanentIds()).containsExactly(bears.getId(), giant.getId());
            assertThat(paid.xValue()).isNull();
            assertThat(dourPortMageTriggers()).isEqualTo(1);
        }

        @Test
        @DisplayName("Any number, none included, is payable, and the number returned is the X")
        void anyNumberGivesTheNumberReturnedAsX() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
            ReturnPermanentToHandCost anyLands =
                    ReturnPermanentToHandCost.anyNumberYouControl(new PermanentIsLandPredicate());
            CostContext cast = CostContext.spellCast(gd, player1, new GrizzlyBears());

            assertThat(pay(anyLands, cast, 0, List.of()).xValue()).isZero();
            assertThat(pay(anyLands, cast, 0, List.of(first.getId(), second.getId())).xValue()).isEqualTo(2);
            assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        }
    }

    @Nested
    @DisplayName("Exile a permanent")
    class ExilePermanent {

        @Test
        @DisplayName("Leaves out the activated ability's source when the cost says another")
        void leavesOutTheSource() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Permanent other = addCreatureReady(player1, new HillGiant());
            ExilePermanentCost another = new ExilePermanentCost(new PermanentIsCreaturePredicate(), "creature");

            assertThat(handler(another).candidates(activation(source), another, 0).permanentIds())
                    .containsExactly(other.getId());
            assertThat(choiceHandler(another).cannotPayMessage(activation(source), another, 0))
                    .isEqualTo("No permanent to exile matching: creature");
        }

        @Test
        @DisplayName("A spell's exile is linked to the spell's card and gives the permanent as it last existed")
        void spellExileIsLinkedToTheSpell() {
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Card spell = new GrizzlyBears();
            ExilePermanentCost exile = new ExilePermanentCost(new PermanentIsCreaturePredicate(), "creature", false);

            PaidCost paid = pay(exile, CostContext.spellCast(gd, player1, spell), 0, List.of(giant.getId()));

            assertThat(gd.getCardsExiledByPermanent(spell.getId())).extracting(Card::getId)
                    .containsExactly(giant.getCard().getId());
            assertThat(paid.lastCard().getId()).isEqualTo(giant.getCard().getId());
        }

        @Test
        @DisplayName("Tracks the exiled permanent's mana value as the X, linked to the source when it tracks that")
        void tracksManaValueAndSource() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            ExilePermanentCost exile = new ExilePermanentCost(new PermanentIsCreaturePredicate(), "creature", true,
                    true, true);

            PaidCost paid = pay(exile, activation(source), 0, List.of(giant.getId()));

            assertThat(paid.xValue()).isEqualTo(4);
            assertThat(gd.getCardsExiledByPermanent(source.getId())).extracting(Card::getId)
                    .containsExactly(giant.getCard().getId());
        }
    }

    @Nested
    @DisplayName("Move the source")
    class MoveTheSource {

        @Test
        @DisplayName("Returns the source to its owner's hand, and can't be paid once it is gone")
        void returnsTheSourceToHand() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            ReturnSelfToHandCost cost = new ReturnSelfToHandCost();
            CostContext context = activation(source);

            pay(cost, context, 0, List.of());

            assertThat(gd.playerHands.get(player1.getId())).contains(source.getCard());
            assertThat(handler(cost).canPay(context, cost, 0)).isFalse();
        }

        @Test
        @DisplayName("Puts the source on the bottom of its owner's library")
        void putsTheSourceOnTheBottomOfTheLibrary() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());

            pay(new PutSelfOnBottomOfOwnersLibraryCost(), activation(source), 0, List.of());

            assertThat(gd.playerDecks.get(player1.getId()).getLast()).isSameAs(source.getCard());
        }

        @Test
        @DisplayName("Exiles the source, linked to itself when the cost tracks it")
        void exilesTheSource() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());

            pay(new ExileSelfCost(true), activation(source), 0, List.of());

            assertThat(gd.getCardsExiledByPermanent(source.getId())).containsExactly(source.getCard());
        }
    }

    @Nested
    @DisplayName("Equipment")
    class EquipmentCosts {

        private Permanent equip(Permanent creature) {
            Permanent equipment = harness.addToBattlefieldAndReturn(player1, new Bonesplitter());
            equipment.setAttachedTo(creature.getId());
            return equipment;
        }

        @Test
        @DisplayName("Unattaching an Equipment from the source offers what is attached and gives its mana value")
        void unattachesAnEquipmentFromTheSource() {
            Permanent creature = addCreatureReady(player1, new GrizzlyBears());
            Permanent equipment = equip(creature);
            harness.addToBattlefield(player1, new Bonesplitter());
            UnattachEquipmentFromSourceCost cost = new UnattachEquipmentFromSourceCost();

            assertThat(handler(cost).candidates(activation(creature), cost, 0).permanentIds())
                    .containsExactly(equipment.getId());

            PaidCost paid = pay(cost, activation(creature), 0, List.of(equipment.getId()));

            assertThat(equipment.isAttached()).isFalse();
            assertThat(paid.xValue()).isEqualTo(1);
        }

        @Test
        @DisplayName("Unattaching the granting Equipment needs it attached")
        void unattachingTheGrantingEquipmentNeedsItAttached() {
            Permanent creature = addCreatureReady(player1, new GrizzlyBears());
            Permanent equipment = equip(creature);
            UnattachSourceEquipmentCost cost = new UnattachSourceEquipmentCost();

            pay(cost, activation(creature), 0, List.of(equipment.getId()));

            assertThat(equipment.isAttached()).isFalse();
            assertThat(handler(cost).check(activation(creature), cost, 0,
                    CostObjects.permanents(List.of(equipment.getId()))).map(GameText::renderPublic))
                    .contains("The granting Equipment is not attached");
        }

        @Test
        @DisplayName("Exiles the granting Equipment named for the payment")
        void exilesTheGrantingEquipment() {
            Permanent creature = addCreatureReady(player1, new GrizzlyBears());
            Permanent equipment = equip(creature);
            ExileSourceEquipmentCost cost = new ExileSourceEquipmentCost();

            assertThat(handler(cost).canPay(activation(creature), cost, 0)).isTrue();
            pay(cost, activation(creature), 0, List.of(equipment.getId()));

            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(equipment.getCard());
            assertThat(handler(cost).check(activation(creature), cost, 0,
                    CostObjects.permanents(List.of(equipment.getId()))).map(GameText::renderPublic))
                    .contains("The granting Equipment is not on the battlefield");
        }
    }
}
