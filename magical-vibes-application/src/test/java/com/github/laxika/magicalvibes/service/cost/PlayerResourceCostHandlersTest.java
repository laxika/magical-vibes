package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.c.CorpseberryCultivator;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HavocFestival;
import com.github.laxika.magicalvibes.cards.k.KarnsSylex;
import com.github.laxika.magicalvibes.cards.p.PlatinumEmperion;
import com.github.laxika.magicalvibes.cards.s.SidisiBroodTyrant;
import com.github.laxika.magicalvibes.cards.s.StormElemental;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.EachOpponentGainsLifeCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The cost handlers that spend a player's own resources rather than a chosen object: life, a land drop, the top cards
 * of their library, life an opponent gains, and forage, which composes the Food sacrifice and graveyard exile handlers. Covers what each can
 * pay, what it refuses, and that one payment is one rules event however many cards it moves.
 */
@CardUsed({Forest.class, GrizzlyBears.class, HavocFestival.class, KarnsSylex.class, PlatinumEmperion.class,
        SidisiBroodTyrant.class, StormElemental.class, CorpseberryCultivator.class})
@DisplayName("Player resource cost handlers")
class PlayerResourceCostHandlersTest extends BaseCardTest {

    private final CostHandlerRegistry registry = GameTestEngineContext.get().getBean(CostHandlerRegistry.class);

    private <C extends CostEffect> CostHandler<C> handler(C cost) {
        return registry.handlerFor(cost);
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

    private List<Card> bears(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new GrizzlyBears());
        }
        return cards;
    }

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Nested
    @DisplayName("Pay energy")
    class PayEnergy {

        @Test
        @DisplayName("Pays the energy and refuses more energy than the payer has")
        void paysTheEnergyAndRefusesMoreThanTheyHave() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            gd.playerEnergyCounters.put(player1.getId(), 3);

            assertThat(handler(new PayEnergyCost(4)).canPay(activation(forest), new PayEnergyCost(4), 0)).isFalse();
            assertThat(handler(new PayEnergyCost(4)).check(activation(forest), new PayEnergyCost(4),
                    0, CostObjects.NONE).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Not enough energy to pay (need 4, have 3)"));

            pay(new PayEnergyCost(2), activation(forest), 0, CostObjects.NONE);

            assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        }

        @Test
        @DisplayName("Paying X energy pays the announced X")
        void payingXEnergyPaysTheAnnouncedX() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            gd.playerEnergyCounters.put(player1.getId(), 5);

            pay(PayEnergyCost.x(), activation(forest), 4, CostObjects.NONE);

            assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Pay life")
    class PayLife {

        @Test
        @DisplayName("Pays the life and refuses more life than the payer has")
        void paysTheLifeAndRefusesMoreThanTheyHave() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.setLife(player1, 3);

            assertThat(handler(new PayLifeCost(4)).canPay(activation(forest), new PayLifeCost(4), 0)).isFalse();
            assertThat(handler(new PayLifeCost(4)).check(activation(forest), new PayLifeCost(4), 0,
                    CostObjects.NONE).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Not enough life to pay 4 life (have 3)"));

            pay(new PayLifeCost(3), activation(forest), 0, CostObjects.NONE);

            assertThat(gd.getLife(player1.getId())).isZero();
        }

        @Test
        @DisplayName("Paying X life pays the announced X")
        void payingXLifePaysTheAnnouncedX() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.setLife(player1, 20);

            pay(PayLifeCost.x(), activation(forest), 6, CostObjects.NONE);

            assertThat(gd.getLife(player1.getId())).isEqualTo(14);
        }

        @Test
        @DisplayName("A player whose life total can't change can't pay life, but can still pay 0 life")
        void lifeThatCantChangeCantBePaid() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.addToBattlefield(player1, new PlatinumEmperion());
            harness.setLife(player1, 20);

            assertThat(handler(new PayLifeCost(1)).canPay(activation(forest), new PayLifeCost(1), 0)).isFalse();
            assertThat(handler(PayLifeCost.x()).canPay(activation(forest), PayLifeCost.x(), 0)).isTrue();
        }

        @Test
        @DisplayName("Karn's Sylex stops paying life for an activation, but not for a mana ability or a resolving effect")
        void sylexStopsActivationsOnly() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.addToBattlefield(player2, new KarnsSylex());
            harness.setLife(player1, 20);
            PayLifeCostHandler life = (PayLifeCostHandler) handler(new PayLifeCost(2));

            assertThat(life.check(activation(forest), new PayLifeCost(2), 0, CostObjects.NONE).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Players can't pay life to activate abilities"));
            assertThat(life.canPay(activation(forest), new PayLifeCost(2), 0, true)).isTrue();
            assertThat(life.canPay(CostContext.resolution(gd, player1, forest.getCard(), player1.getId()),
                    new PayLifeCost(2), 0)).isTrue();
        }

        @Test
        @DisplayName("A life payment for a resolving ability is recorded as its PAY_LIFE step")
        void resolutionPaymentIsRecorded() {
            Card source = new GrizzlyBears();
            StackEntry entry = new StackEntry(source, player1.getId());
            harness.setLife(player1, 20);

            pay(new PayLifeCost(5), CostContext.resolutionOf(gd, player1, source, entry), 0, CostObjects.NONE);

            assertThat(gd.getLife(player1.getId())).isEqualTo(15);
            assertThat(entry.getResolutionResults().outcome(StepKind.PAY_LIFE).amount()).isEqualTo(5);
        }
    }

    @Nested
    @DisplayName("Pay a land drop")
    class PayLandDrop {

        @Test
        @DisplayName("Uses up the active player's land drop, after which none is left to pay")
        void usesUpTheLandDrop() {
            Card spell = new GrizzlyBears();
            LandDropCost landDrop = new LandDropCost();
            CostContext cast = CostContext.spellCast(gd, player1, spell);

            pay(landDrop, cast, 0, CostObjects.NONE);

            assertThat(gd.landDropsUsedThisTurn(player1.getId())).isOne();
            assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
            assertThat(handler(landDrop).canPay(cast, landDrop, 0)).isFalse();
            assertThat(handler(landDrop).check(cast, landDrop, 0, CostObjects.NONE).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("No land drop available to cast Grizzly Bears"));
        }

        @Test
        @DisplayName("A player who isn't the active player has no land drop to pay")
        void nonActivePlayerHasNoLandDrop() {
            LandDropCost landDrop = new LandDropCost();

            assertThat(handler(landDrop).canPay(CostContext.spellCast(gd, player2, new GrizzlyBears()), landDrop, 0))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("Mill cards")
    class MillCards {

        @Test
        @DisplayName("Needs that many library cards, and mills them in one batch")
        void millsInOneBatch() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.addToBattlefield(player1, new SidisiBroodTyrant());
            harness.setLibrary(player1, bears(1));
            MillControllerCost mill = new MillControllerCost(2);

            assertThat(handler(mill).canPay(activation(forest), mill, 0)).isFalse();

            harness.setLibrary(player1, bears(3));
            PaidCost paid = pay(mill, activation(forest), 0, CostObjects.NONE);

            assertThat(paid.cards()).hasSize(2);
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsAll(paid.cards());
            assertThat(stackEntriesNamed("Sidisi, Brood Tyrant")).isOne();
        }
    }

    @Nested
    @DisplayName("Exile the top cards of your library")
    class ExileTopCards {

        @Test
        @DisplayName("Needs that many library cards and exiles them from the top")
        void exilesFromTheTop() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            List<Card> library = bears(3);
            harness.setLibrary(player1, library);
            ExileTopCardOfLibraryCost exileFour = new ExileTopCardOfLibraryCost(4);
            ExileTopCardOfLibraryCost exileTwo = new ExileTopCardOfLibraryCost(2);
            Card first = gd.playerDecks.get(player1.getId()).get(0);
            Card second = gd.playerDecks.get(player1.getId()).get(1);

            assertThat(handler(exileFour).check(activation(forest), exileFour, 0, CostObjects.NONE).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Not enough cards in library to exile (need 4)"));

            PaidCost paid = pay(exileTwo, activation(forest), 0, CostObjects.NONE);

            assertThat(paid.cards()).containsExactly(first, second);
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(first, second);
        }

        @Test
        @DisplayName("An imprinting exile imprints the exiled card on the source")
        void imprintsTheExiledCard() {
            Permanent elemental = harness.addToBattlefieldAndReturn(player1, new StormElemental());
            harness.setLibrary(player1, bears(2));
            Card top = gd.playerDecks.get(player1.getId()).getFirst();
            ExileTopCardOfLibraryCost imprint = new ExileTopCardOfLibraryCost(1, true);

            pay(imprint, activation(elemental), 0, CostObjects.NONE);

            assertThat(gd.getImprintedCard(elemental.getCard())).isSameAs(top);
        }
    }

    @Nested
    @DisplayName("Forage")
    class Forage {

        private final ForageCost forage = new ForageCost();

        private Permanent addFood() {
            Card food = new Card();
            food.setName("Food");
            food.setType(CardType.ARTIFACT);
            food.setManaCost("");
            food.setToken(true);
            food.setSubtypes(List.of(CardSubtype.FOOD));
            return harness.addToBattlefieldAndReturn(player1, food);
        }

        @Test
        @DisplayName("Can't be paid without a Food or three graveyard cards")
        void needsAFoodOrThreeCards() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.setGraveyard(player1, bears(2));

            assertThat(handler(forage).canPay(activation(forest), forage, 0)).isFalse();

            harness.setGraveyard(player1, bears(3));
            assertThat(handler(forage).canPay(activation(forest), forage, 0)).isTrue();
        }

        @Test
        @DisplayName("Refuses a Food and graveyard cards together, and fewer than three graveyard cards")
        void refusesMixedOrShortChoices() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent food = addFood();
            harness.setGraveyard(player1, bears(3));
            List<Card> graveyard = gd.playerGraveyards.get(player1.getId());

            assertThat(handler(forage).check(activation(forest), forage, 0,
                    new CostObjects(List.of(food.getId()), List.of(), List.of(graveyard.getFirst()))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Choose only one way to forage"));
            assertThat(handler(forage).check(activation(forest), forage, 0,
                    CostObjects.graveyardCards(graveyard.subList(0, 2))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must exile exactly 3"));
            assertThat(handler(forage).check(activation(forest), forage, 0, CostObjects.NONE).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must forage"));
        }

        @Test
        @DisplayName("Exiling three graveyard cards forages, which triggers a whenever-you-forage ability")
        void exilingThreeCardsForages() {
            Permanent cultivator = harness.addToBattlefieldAndReturn(player1, new CorpseberryCultivator());
            harness.setGraveyard(player1, bears(3));
            List<Card> graveyard = List.copyOf(gd.playerGraveyards.get(player1.getId()));

            pay(forage, activation(cultivator), 0, CostObjects.graveyardCards(graveyard));

            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
            assertThat(gd.getPlayerExiledCards(player1.getId())).containsAll(graveyard);
            assertThat(stackEntriesNamed("Corpseberry Cultivator")).isOne();
        }

        @Test
        @DisplayName("Sacrificing a Food forages, which triggers a whenever-you-forage ability")
        void sacrificingAFoodForages() {
            Permanent cultivator = harness.addToBattlefieldAndReturn(player1, new CorpseberryCultivator());
            Permanent food = addFood();

            pay(forage, activation(cultivator), 0, CostObjects.permanents(List.of(food.getId())));

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(food);
            assertThat(stackEntriesNamed("Corpseberry Cultivator")).isOne();
        }
    }

    @Nested
    @DisplayName("Each opponent gains life")
    class EachOpponentGainsLife {

        private final EachOpponentGainsLifeCost cost = new EachOpponentGainsLifeCost(3);

        @Test
        @DisplayName("Each opponent gains the life and the payer none")
        void opponentsGainLife() {
            harness.setLife(player1, 20);
            harness.setLife(player2, 20);

            pay(cost, CostContext.spellCast(gd, player1, new GrizzlyBears()), 0, CostObjects.NONE);

            harness.assertLife(player1, 20);
            harness.assertLife(player2, 23);
        }

        @Test
        @DisplayName("Can't be paid while the opponent can't gain life")
        void notPayableWhileOpponentCantGainLife() {
            harness.addToBattlefield(player1, new HavocFestival());
            CostContext context = CostContext.spellCast(gd, player1, new GrizzlyBears());

            assertThat(handler(cost).canPay(context, cost, 0)).isFalse();
            assertThat(handler(cost).check(context, cost, 0, CostObjects.NONE)).isPresent();
        }
    }
}
