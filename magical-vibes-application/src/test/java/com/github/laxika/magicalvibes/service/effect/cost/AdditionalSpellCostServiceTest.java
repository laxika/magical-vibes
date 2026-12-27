package com.github.laxika.magicalvibes.service.effect.cost;

import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.GrantOffspringToCreatureSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdditionalSpellCostServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;

    private AdditionalSpellCostService svc;
    private GameData gd;
    private Permanent permanent;

    @BeforeEach
    void setUp() {
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        PrintedCharacteristics.stubCasts(predicateEvaluationService, gameQueryService);
        svc = new AdditionalSpellCostService(gameQueryService, predicateEvaluationService,
                com.github.laxika.magicalvibes.testutil.TestCostHandlers.registry(null, null, null,
                        predicateEvaluationService, gameQueryService));
        gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player1");
        permanent = new Permanent(new Card());
    }

    @Nested
    @DisplayName("extractAndRemove")
    class ExtractAndRemove {

        @Test
        @DisplayName("A one-permanent sacrifice and a several-permanent sacrifice are extracted as separate costs")
        void splitsSingleAndMultipleSacrifices() {
            SacrificePermanentCost single = new SacrificePermanentCost(new PermanentIsCreaturePredicate(), "a creature");
            SacrificePermanentCost several = SacrificePermanentCost.of(2, new PermanentIsLandPredicate());
            List<CardEffect> effects = new ArrayList<>(List.of(several, single));

            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(effects);

            assertThat(costs.sacrificePermanentCost()).isSameAs(single);
            assertThat(costs.sacrificeMultiplePermanentsCost()).isSameAs(several);
            assertThat(effects).isEmpty();
        }

        @Test
        @DisplayName("A repeatable cost alone is a cost, but no cost besides a repeatable one")
        void repeatableCostAloneIsNoCostBesidesIt() {
            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(
                    new ArrayList<>(List.of(RepeatableAdditionalManaCost.multikicker(List.of("{1}{G}")))));

            assertThat(costs.any()).isTrue();
            assertThat(costs.hasCostBesidesRepeatableOrEscalate()).isFalse();
        }

        @Test
        @DisplayName("A sacrifice beside a repeatable cost is a cost besides the repeatable one")
        void sacrificeBesideRepeatableCostIsACostBesidesIt() {
            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(new ArrayList<>(List.of(
                    RepeatableAdditionalManaCost.multikicker(List.of("{1}")),
                    new SacrificePermanentCost(new PermanentIsCreaturePredicate(), "a creature"))));

            assertThat(costs.hasCostBesidesRepeatableOrEscalate()).isTrue();
        }

        @Test
        @DisplayName("A several-permanent sacrifice alone leaves the one-permanent sacrifice empty")
        void multipleSacrificeAloneIsNotTheSingleSacrifice() {
            SacrificePermanentCost several = SacrificePermanentCost.of(3, new PermanentIsLandPredicate());

            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(new ArrayList<>(List.of(several)));

            assertThat(costs.sacrificePermanentCost()).isNull();
            assertThat(costs.sacrificeMultiplePermanentsCost()).isSameAs(several);
        }

        @Test
        @DisplayName("Each sacrifice count form is extracted into its own cost, apart from the exact counts")
        void splitsSacrificeCountForms() {
            SacrificePermanentCost single = new SacrificePermanentCost(new PermanentIsCreaturePredicate(), "a creature");
            SacrificePermanentCost several = SacrificePermanentCost.of(2, new PermanentIsLandPredicate());
            SacrificePermanentCost anyNumber = SacrificePermanentCost.anyNumber(new PermanentIsCreaturePredicate());
            SacrificePermanentCost all = SacrificePermanentCost.all(new PermanentIsCreaturePredicate());
            SacrificePermanentCost half = SacrificePermanentCost.halfRoundedUp(new PermanentIsLandPredicate());
            List<CardEffect> effects = new ArrayList<>(List.of(half, all, anyNumber, several, single));

            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(effects);

            assertThat(costs.sacrificePermanentCost()).isSameAs(single);
            assertThat(costs.sacrificeMultiplePermanentsCost()).isSameAs(several);
            assertThat(costs.sacrificeAnyNumberCost()).isSameAs(anyNumber);
            assertThat(costs.sacrificeAllCost()).isSameAs(all);
            assertThat(costs.sacrificeFractionRoundedUpCost()).isSameAs(half);
            assertThat(effects).isEmpty();
        }

        @Test
        @DisplayName("Sacrificing an announced X permanents is refused as a spell's additional cost")
        void refusesXSacrificeOnASpell() {
            List<CardEffect> effects = new ArrayList<>(List.of(SacrificePermanentCost.x(new PermanentIsLandPredicate())));

            assertThatThrownBy(() -> svc.extractAndRemove(effects))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("activated ability's cost only");
        }

        @Test
        @DisplayName("The any-number hand exile is extracted as the spell's hand-exile cost")
        void extractsAnyNumberHandExile() {
            ExileCardFromHandCost anyNumber = ExileCardFromHandCost.anyNumber(null, 2);
            List<CardEffect> effects = new ArrayList<>(List.of(anyNumber));

            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(effects);

            assertThat(costs.exileAnyNumberOfCardsFromHandCost()).isSameAs(anyNumber);
            assertThat(effects).isEmpty();
        }

        @Test
        @DisplayName("Exiling an exact number of cards from hand is refused as a spell's additional cost")
        void refusesExactHandExileOnASpell() {
            List<CardEffect> effects = new ArrayList<>(List.of(new ExileCardFromHandCost()));

            assertThatThrownBy(() -> svc.extractAndRemove(effects))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("activated ability's cost only");
        }

        @Test
        @DisplayName("An any-number return and a one-permanent return are extracted as separate costs")
        void splitsAnyNumberAndSingleReturns() {
            ReturnPermanentToHandCost anyNumber =
                    ReturnPermanentToHandCost.anyNumberYouControl(new PermanentIsLandPredicate());
            ReturnPermanentToHandCost single = new ReturnPermanentToHandCost(new PermanentIsCreaturePredicate());
            List<CardEffect> effects = new ArrayList<>(List.of(single, anyNumber));

            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(effects);

            assertThat(costs.returnAnyNumberCost()).isSameAs(anyNumber);
            assertThat(costs.returnPermanentToHand()).isSameAs(single);
            assertThat(effects).isEmpty();
        }

        @Test
        @DisplayName("Life-or-mana costs are extracted together as units, apart from another any-of cost")
        void extractsLifeOrManaCostsAsUnits() {
            AnyOfCost printed = AnyOfCost.lifeOrMana(5, "{2}");
            AnyOfCost granted = AnyOfCost.lifeOrMana(2, "{W}");
            AnyOfCost sacrificeOrMana = AnyOfCost.of(SacrificePermanentCost.creature(), new PayManaCost("{3}"));
            List<CardEffect> effects = new ArrayList<>(List.of(printed, sacrificeOrMana, granted));

            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(effects);

            assertThat(costs.lifeOrManaCost().units()).containsExactly(printed, granted);
            assertThat(costs.lifeOrManaCost().positions()).containsExactly(0, 2);
            assertThat(costs.lifeOrManaCost().lifeAmount()).isEqualTo(7);
            assertThat(costs.lifeOrManaCost().manaCost()).isEqualTo("{2}{W}");
            assertThat(costs.anyOfCost()).isSameAs(sacrificeOrMana);
            assertThat(effects).isEmpty();
        }

        @Test
        @DisplayName("An any-of cost of life or something other than mana is not a life-or-mana cost")
        void lifeOrSacrificeIsTheAnyOfCost() {
            AnyOfCost lifeOrSacrifice = AnyOfCost.of(new PayLifeCost(5), SacrificePermanentCost.creature());

            AdditionalSpellCostService.ExtractedCosts costs =
                    svc.extractAndRemove(new ArrayList<>(List.of(lifeOrSacrifice)));

            assertThat(costs.lifeOrManaCost()).isNull();
            assertThat(costs.anyOfCost()).isSameAs(lifeOrSacrifice);
        }

        @Test
        @DisplayName("An additional mana cost perpetually granted to the card is one of its costs, whichever zone it is in")
        void readsPerpetuallyGrantedAdditionalManaCost() {
            Card card = new Card();
            RepeatableAdditionalManaCost offspring = RepeatableAdditionalManaCost.singlePayment(List.of("{1}"));
            gd.grantPerpetualAbility(card.getId(), new StaticAbility(List.of(offspring), AbilityZones.STACK));

            AdditionalSpellCostService.ExtractedCosts costs =
                    svc.extractAndRemove(gd, UUID.randomUUID(), card, new ArrayList<>());

            assertThat(costs.repeatableManaCost()).isEqualTo(offspring);
        }
    }

    @Nested
    @DisplayName("The announced side of an \"[A] or [B]\" cost")
    class ChosenAlternative {

        private final Card card = new Card();
        private final AnyOfCost discardOrMana = AnyOfCost.of(new DiscardCardTypeCost(null, null),
                new PayManaCost("{5}"));
        private final AnyOfCost lifeOrSacrifice = AnyOfCost.of(new PayLifeCost(3), SacrificePermanentCost.creature());

        @Test
        @DisplayName("The side a payment is keyed to is paid, whatever other side the cost has")
        void keyedSideIsPaid() {
            assertThat(svc.chosenAlternative(discardOrMana, 0, card))
                    .isSameAs(discardOrMana.alternatives().get(0));
            assertThat(svc.chosenAlternative(lifeOrSacrifice, 1, card))
                    .isSameAs(lifeOrSacrifice.alternatives().get(1));
        }

        @Test
        @DisplayName("A side taking no object is paid when a payment naming nothing announces it")
        void announcedObjectlessSideIsPaid() {
            assertThat(svc.chosenAlternative(lifeOrSacrifice, 0, card))
                    .isSameAs(lifeOrSacrifice.alternatives().get(0));
            assertThat(svc.chosenAlternative(discardOrMana, 1, card))
                    .isSameAs(discardOrMana.alternatives().get(1));
        }

        @Test
        @DisplayName("With no side announced, the mana side is paid, else the life side")
        void unannouncedPaysManaElseLife() {
            assertThat(svc.chosenAlternative(discardOrMana, null, card))
                    .isSameAs(discardOrMana.alternatives().get(1));
            assertThat(svc.chosenAlternative(lifeOrSacrifice, null, card))
                    .isSameAs(lifeOrSacrifice.alternatives().get(0));
        }

        @Test
        @DisplayName("A side the cost doesn't have is refused")
        void impossibleSideRefused() {
            assertThatThrownBy(() -> svc.chosenAlternative(discardOrMana, 2, card))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("no such alternative");
        }

    }

    @Nested
    @DisplayName("The life and the mana of life-or-mana costs")
    class LifeOrManaCosts {

        private final UUID playerId = UUID.randomUUID();
        private final Card card = new Card();
        private final AnyOfCost printed = AnyOfCost.lifeOrMana(5, "{2}");
        private final AnyOfCost granted = AnyOfCost.lifeOrMana(2, "{W}");

        private AdditionalSpellCostService.LifeOrManaCost cost() {
            return svc.extractAndRemove(new ArrayList<>(List.of(printed, granted))).lifeOrManaCost();
        }

        private AdditionalSpellCostService.CostSelection announcing(Map<Integer, Integer> sides) {
            return new AdditionalSpellCostService.CostSelection(null, null, null, null, 0, 0, null, null, null, null,
                    null, null, null, sides);
        }

        @Test
        @DisplayName("Each cost whose life side is announced pays its life, every other one its mana")
        void announcedLifeSidesPayLife() {
            assertThat(cost().lifePaid(announcing(Map.of(1, 0)))).isEqualTo(2);
            assertThat(cost().manaOwed(announcing(Map.of(1, 0)))).isEqualTo("{2}");
        }

        @Test
        @DisplayName("A cost whose mana side is announced, or no side, pays its mana")
        void unannouncedOrManaSidesPayMana() {
            assertThat(cost().lifePaid(announcing(Map.of(0, 1)))).isZero();
            assertThat(cost().manaOwed(announcing(Map.of(0, 1)))).isEqualTo("{2}{W}");
        }

        @Test
        @DisplayName("Announcing more life than the caster has is refused")
        void tooMuchLifeIsRefused() {
            when(gameQueryService.canPayLifeForCosts(gd, playerId)).thenReturn(true);
            gd.playerLifeTotals.put(playerId, 6);

            assertThatThrownBy(() -> svc.validateLifeOrManaCost(gd, playerId, card, cost(),
                    announcing(Map.of(0, 0, 1, 0))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough life to pay 7 life");
        }

        @Test
        @DisplayName("Life can't be announced by a player who can't pay life")
        void lifeOfAPlayerWhoCantPayLifeIsRefused() {
            when(gameQueryService.canPayLifeForCosts(gd, playerId)).thenReturn(false);

            assertThatThrownBy(() -> svc.validateLifeOrManaCost(gd, playerId, card, cost(), announcing(Map.of(1, 0))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("can't pay life");
        }

        @Test
        @DisplayName("Only a side announced as paid with mana adds its mana to the total cost")
        void announcedManaSidesAreTheirMana() {
            AdditionalSpellCostService.ExtractedCosts costs = svc.extractAndRemove(
                    new ArrayList<>(List.of(printed, granted)));

            assertThat(svc.announcedMana(costs, Map.of())).isEmpty();
            assertThat(svc.announcedMana(costs, Map.of(0, 1, 1, 0))).isEqualTo("{2}");
            assertThat(svc.announcedMana(costs, Map.of(0, 1, 1, 1))).isEqualTo("{2}{W}");
        }
    }

    @Nested
    @DisplayName("Offspring a static ability gives creature spells")
    class GrantedOffspring {

        private UUID playerId;
        private Card creature;
        private Permanent zinnia;

        @BeforeEach
        void setUp() {
            playerId = UUID.randomUUID();
            creature = new Card();
            Card zinniaCard = new Card();
            zinniaCard.addStaticEffect(new GrantOffspringToCreatureSpellsEffect("{2}"));
            zinnia = new Permanent(zinniaCard);
            gd.playerBattlefields.put(playerId, new ArrayList<>(List.of(zinnia)));
        }

        private void zinniaIsActiveForCreature(boolean isCreature) {
            when(gameQueryService.cardHasType(creature, CardType.CREATURE, gd, playerId)).thenReturn(isCreature);
            if (isCreature) {
                when(gameQueryService.hasActiveStaticEffect(eq(gd), eq(zinnia), any()))
                        .thenAnswer(invocation -> invocation.getArgument(2) == GrantOffspringToCreatureSpellsEffect.class);
            }
        }

        @Test
        @DisplayName("A creature spell is offered the granted offspring as a single payment after a perpetual one")
        void offersGrantedOffspringAfterPerpetualOne() {
            zinniaIsActiveForCreature(true);
            gd.grantPerpetualAbility(creature.getId(), new StaticAbility(
                    List.of(RepeatableAdditionalManaCost.singlePayment(List.of("{2}"))), AbilityZones.STACK));

            AdditionalSpellCostService.ExtractedCosts costs =
                    svc.extractAndRemove(gd, playerId, creature, new ArrayList<>());

            assertThat(costs.repeatableManaCost().paymentOptions())
                    .extracting(RepeatableAdditionalManaCost.PaymentOption::manaCost,
                            RepeatableAdditionalManaCost.PaymentOption::maxPayments)
                    .containsExactly(tuple("{2}", 1), tuple("{2}", 1));
        }

        @Test
        @DisplayName("A noncreature spell isn't offered the granted offspring")
        void noncreatureSpellGetsNoOffspring() {
            zinniaIsActiveForCreature(false);

            assertThat(svc.grantedOffspringCosts(gd, playerId, creature)).isEmpty();
            assertThat(svc.grantedOffspringEntryAbilities(gd, playerId, creature)).isEmpty();
        }

        @Test
        @DisplayName("Another player's granting permanent doesn't give the spell offspring")
        void opponentsGrantDoesNotApply() {
            UUID opponentId = UUID.randomUUID();
            when(gameQueryService.cardHasType(creature, CardType.CREATURE, gd, opponentId)).thenReturn(true);

            assertThat(svc.grantedOffspringCosts(gd, opponentId, creature)).isEmpty();
        }

        @Test
        @DisplayName("The granted offspring's trigger reads the payment after the card's own single payment of that mana")
        void entryTriggerCountsTheCardsOwnSinglePayments() {
            zinniaIsActiveForCreature(true);
            creature.addCastingCost(RepeatableAdditionalManaCost.singlePayment(List.of("{2}")));

            assertThat(svc.grantedOffspringEntryAbilities(gd, playerId, creature)).singleElement()
                    .satisfies(ability -> assertThat(ability.options().interveningIf())
                            .isEqualTo(Conditions.additionalCostPaid("{2}", 2)));
        }

        @Test
        @DisplayName("Two granting abilities give two instances, each triggering on its own payment")
        void twoGrantsAreTwoInstances() {
            Card doubleGrant = new Card();
            doubleGrant.addStaticEffect(new GrantOffspringToCreatureSpellsEffect("{2}"));
            doubleGrant.addStaticEffect(new GrantOffspringToCreatureSpellsEffect("{2}"));
            zinnia = new Permanent(doubleGrant);
            gd.playerBattlefields.put(playerId, new ArrayList<>(List.of(zinnia)));
            zinniaIsActiveForCreature(true);

            assertThat(svc.grantedOffspringEntryAbilities(gd, playerId, creature))
                    .extracting(ability -> ability.options().interveningIf())
                    .containsExactly(Conditions.additionalCostPaid("{2}", 1), Conditions.additionalCostPaid("{2}", 2));
        }
    }

    @Nested
    @DisplayName("validateExilePermanentCost")
    class ValidateExilePermanentCost {

        private final ExilePermanentCost exileCreature =
                new ExilePermanentCost(new PermanentIsCreaturePredicate(), "a creature", false);
        private final Player player = new Player(UUID.randomUUID(), "Player1");
        private final Card spell = new Card();

        @Test
        @DisplayName("A spell's exile cost is paid with a matching permanent its caster controls")
        void matchingControlledPermanentIsTheOneExiled() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, exileCreature.filter()))
                    .thenReturn(true);

            assertThat(svc.validateExilePermanentCost(gd, player, spell, exileCreature, permanent.getId()))
                    .isSameAs(permanent);
        }

        @Test
        @DisplayName("A permanent that doesn't match the cost's filter can't pay it")
        void nonMatchingPermanentIsRefused() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, exileCreature.filter()))
                    .thenReturn(false);

            assertThatThrownBy(() -> svc.validateExilePermanentCost(gd, player, spell, exileCreature,
                    permanent.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("a creature");
        }

        @Test
        @DisplayName("A permanent another player controls can't pay it")
        void opponentsPermanentIsRefused() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(UUID.randomUUID());

            assertThatThrownBy(() -> svc.validateExilePermanentCost(gd, player, spell, exileCreature,
                    permanent.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("you control");
        }
    }

    @Nested
    @DisplayName("validateSingleTapCost")
    class ValidateSingleTapCost {

        private final Player player = new Player(UUID.randomUUID(), "Player1");
        private final UUID opponentId = UUID.randomUUID();

        @Test
        @DisplayName("A face-down permanent that can't become tapped is named only to who may look at it (CR 708.5, 708.6)")
        void tapRestrictedFaceDownPermanentIsNamedOnlyToItsController() {
            Card angel = new Card();
            angel.setName("Exalted Angel");
            Permanent faceDown = new Permanent(angel);
            faceDown.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            faceDown.addTapRestriction(UUID.randomUUID());
            gd.orderedPlayerIds.add(player.getId());
            gd.orderedPlayerIds.add(opponentId);
            gd.playerBattlefields.put(player.getId(), new ArrayList<>(List.of(faceDown)));
            Card spell = new Card();
            spell.setName("Test Spell");
            when(gameQueryService.findPermanentById(gd, faceDown.getId())).thenReturn(faceDown);
            when(gameQueryService.findPermanentController(gd, faceDown.getId())).thenReturn(player.getId());

            assertThatThrownBy(() -> svc.validateSingleTapCost(gd, player, spell, new PermanentIsCreaturePredicate(),
                    faceDown.getId()))
                    .isInstanceOfSatisfying(GameActionException.class, failure -> {
                        assertThat(failure.messageFor(player.getId()))
                                .isEqualTo("Cannot tap Exalted Angel for Test Spell unless it is attacking");
                        assertThat(failure.messageFor(opponentId))
                                .isEqualTo("Cannot tap a face-down permanent for Test Spell unless it is attacking");
                        assertThat(failure.getMessage())
                                .isEqualTo("Cannot tap a face-down permanent for Test Spell unless it is attacking");
                    });
        }
    }

    @Nested
    @DisplayName("validateReturnPermanentToHandCost")
    class ValidateReturnPermanentToHandCost {

        @Test
        @DisplayName("A spell's return cost of several permanents is refused: a spell returns one")
        void severalPermanentsAreRefused() {
            Card spell = new Card();
            spell.setName("Test Spell");
            ReturnPermanentToHandCost two = ReturnPermanentToHandCost.youControl(
                    2, new PermanentIsLandPredicate(), "lands you control");

            assertThatThrownBy(() -> svc.validateReturnPermanentToHandCost(
                    gd, new Player(UUID.randomUUID(), "Player1"), spell, two, permanent.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("returns one permanent");
        }
    }

    @Nested
    @DisplayName("validateReturnAnyNumberOfPermanentsToHandCost")
    class ValidateReturnAnyNumberOfPermanentsToHandCost {

        private final ReturnPermanentToHandCost anyNumber =
                ReturnPermanentToHandCost.anyNumberYouControl(new PermanentIsLandPredicate());
        private final Player player = new Player(UUID.randomUUID(), "Player1");
        private final Card spell = new Card();

        @Test
        @DisplayName("Returning no permanents is a legal payment")
        void zeroPermanentsIsLegal() {
            assertThat(svc.validateReturnAnyNumberOfPermanentsToHandCost(gd, player, spell, anyNumber, List.of()))
                    .isEmpty();
        }

        @Test
        @DisplayName("Matching permanents the caster controls are returned in the order chosen")
        void matchingControlledPermanentsAreReturned() {
            Permanent other = new Permanent(new Card());
            for (Permanent p : List.of(permanent, other)) {
                when(gameQueryService.findPermanentById(gd, p.getId())).thenReturn(p);
                when(gameQueryService.findPermanentController(gd, p.getId())).thenReturn(player.getId());
                when(predicateEvaluationService.matchesPermanentPredicate(gd, p, anyNumber.filter())).thenReturn(true);
            }

            assertThat(svc.validateReturnAnyNumberOfPermanentsToHandCost(gd, player, spell, anyNumber,
                    List.of(other.getId(), permanent.getId()))).containsExactly(other, permanent);
        }

        @Test
        @DisplayName("A permanent that doesn't match the cost's filter can't be returned")
        void nonMatchingPermanentIsRefused() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, anyNumber.filter()))
                    .thenReturn(false);

            assertThatThrownBy(() -> svc.validateReturnAnyNumberOfPermanentsToHandCost(gd, player, spell, anyNumber,
                    List.of(permanent.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("does not match");
        }
    }

    @Nested
    @DisplayName("costPermanentCandidates")
    class CostPermanentCandidates {

        private final UUID playerId = UUID.randomUUID();

        private Permanent onBattlefield() {
            Permanent other = new Permanent(new Card());
            gd.playerBattlefields.put(playerId, new ArrayList<>(List.of(permanent, other)));
            return other;
        }

        @Test
        @DisplayName("A sacrifice offers only matching permanents its caster may sacrifice for costs (CR 118.3)")
        void sacrificeOffersSacrificeablePermanents() {
            Permanent other = onBattlefield();
            SacrificePermanentCost cost = SacrificePermanentCost.of(2, new PermanentIsCreaturePredicate());
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), any(Permanent.class),
                    eq(cost.filter()))).thenReturn(true);
            when(gameQueryService.canChooseToSacrificeForCosts(gd, permanent)).thenReturn(true);
            when(gameQueryService.canChooseToSacrificeForCosts(gd, other)).thenReturn(false);

            assertThat(svc.costPermanentCandidates(gd, playerId, cost)).containsExactly(permanent.getId());
        }

        @Test
        @DisplayName("A tap cost offers only untapped matching permanents")
        void tapOffersUntappedPermanents() {
            Permanent other = onBattlefield();
            other.tap();
            com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost cost =
                    new com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost(
                            new PermanentIsCreaturePredicate());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, cost.filter()))
                    .thenReturn(true);

            assertThat(svc.costPermanentCandidates(gd, playerId, cost)).containsExactly(permanent.getId());
        }

        @Test
        @DisplayName("An exile cost offers no permanent that can't be chosen")
        void exileSkipsUnchoosable() {
            Permanent other = onBattlefield();
            ExilePermanentCost cost = new ExilePermanentCost(new PermanentIsCreaturePredicate(), "a creature", false);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), any(Permanent.class),
                    eq(cost.filter()))).thenReturn(true);
            when(gameQueryService.cantBeChosen(gd, permanent)).thenReturn(true);

            assertThat(svc.costPermanentCandidates(gd, playerId, cost)).containsExactly(other.getId());
        }

        @Test
        @DisplayName("Casualty offers no creature while creatures can't be sacrificed for costs")
        void casualtyHonorsSacrificeBans() {
            onBattlefield();
            com.github.laxika.magicalvibes.model.effect.CasualtyCost cost =
                    new com.github.laxika.magicalvibes.model.effect.CasualtyCost(1);
            when(gameQueryService.canSacrificeCreaturesForCosts(gd)).thenReturn(false);

            assertThat(svc.costPermanentCandidates(gd, playerId, cost)).isEmpty();
        }

        @Test
        @DisplayName("Casualty offers the creatures of its power its caster may sacrifice (CR 702.153a)")
        void casualtyOffersSacrificeableCreatures() {
            Permanent other = onBattlefield();
            com.github.laxika.magicalvibes.model.effect.CasualtyCost cost =
                    new com.github.laxika.magicalvibes.model.effect.CasualtyCost(1);
            when(gameQueryService.canSacrificeCreaturesForCosts(gd)).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), any(Permanent.class),
                    eq(cost.consumedPermanentFilter()))).thenReturn(true);
            when(gameQueryService.canChooseToSacrificeForCosts(gd, permanent)).thenReturn(false);
            when(gameQueryService.canChooseToSacrificeForCosts(gd, other)).thenReturn(true);

            assertThat(svc.costPermanentCandidates(gd, playerId, cost)).containsExactly(other.getId());
        }

        @Test
        @DisplayName("A waterbend offers untapped artifacts and creatures (CR 701.67a)")
        void waterbendOffersUntappedArtifactsAndCreatures() {
            Permanent other = onBattlefield();
            other.tap();
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(permanent), any()))
                    .thenReturn(true);

            assertThat(svc.costPermanentCandidates(gd, playerId,
                    new com.github.laxika.magicalvibes.model.effect.WaterbendCost(2)))
                    .containsExactly(permanent.getId());
        }

        @Test
        @DisplayName("Teamwork offers untapped creatures")
        void teamworkOffersUntappedCreatures() {
            Permanent other = onBattlefield();
            other.tap();
            com.github.laxika.magicalvibes.model.effect.TeamworkCost cost =
                    new com.github.laxika.magicalvibes.model.effect.TeamworkCost(2);
            when(gameQueryService.isCreature(eq(gd), any(Permanent.class))).thenReturn(true);

            assertThat(svc.costPermanentCandidates(gd, playerId, cost)).containsExactly(permanent.getId());
        }

        @Test
        @DisplayName("A creature-or-warped-card choice offers creatures that can be chosen")
        void chosenCreatureOffersChoosableCreatures() {
            Permanent other = onBattlefield();
            when(gameQueryService.isCreature(gd, permanent)).thenReturn(true);
            when(gameQueryService.isCreature(gd, other)).thenReturn(true);
            when(gameQueryService.cantBeChosen(gd, permanent)).thenReturn(false);
            when(gameQueryService.cantBeChosen(gd, other)).thenReturn(true);

            assertThat(svc.costPermanentCandidates(gd, playerId,
                    new com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost()))
                    .containsExactly(permanent.getId());
        }

        @Test
        @DisplayName("The exiled cards a cost may put into a graveyard are those an opponent owns")
        void exiledCandidatesAreOpponentOwned() {
            UUID opponentId = UUID.randomUUID();
            gd.playerIds.add(playerId);
            gd.playerIds.add(opponentId);
            Card theirs = new Card();
            Card mine = new Card();
            gd.exiledCards.add(new com.github.laxika.magicalvibes.model.ExiledCardEntry(theirs, opponentId, null));
            gd.exiledCards.add(new com.github.laxika.magicalvibes.model.ExiledCardEntry(mine, playerId, null));

            assertThat(svc.costExiledCardCandidates(gd, playerId,
                    new com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost()))
                    .containsExactly(theirs.getId());
        }

        @Test
        @DisplayName("A cost that takes no permanent offers none")
        void otherCostsOfferNone() {
            onBattlefield();

            assertThat(svc.costPermanentCandidates(gd, playerId, new PayLifeCost(2))).isEmpty();
        }
    }

    @Nested
    @DisplayName("costCardCandidates")
    class CostCardCandidates {

        private final UUID playerId = UUID.randomUUID();
        private final Card cast = new Card();

        private Card typed(com.github.laxika.magicalvibes.model.CardType type) {
            Card card = new Card();
            card.setType(type);
            return card;
        }

        @Test
        @DisplayName("A graveyard exile offers the cards of its type, never the card cast (CR 601.2a)")
        void graveyardExileOffersItsTypeButNotTheCardCast() {
            Card creature = typed(com.github.laxika.magicalvibes.model.CardType.CREATURE);
            Card land = typed(com.github.laxika.magicalvibes.model.CardType.LAND);
            cast.setType(com.github.laxika.magicalvibes.model.CardType.CREATURE);
            gd.playerGraveyards.put(playerId, new ArrayList<>(List.of(cast, creature, land)));

            assertThat(svc.costCardCandidates(gd, playerId, cast.getId(),
                    new ExileCardsFromGraveyardCost(1, com.github.laxika.magicalvibes.model.CardType.CREATURE)))
                    .containsExactly(creature);
        }

        @Test
        @DisplayName("A discard offers the hand cards its filter matches, never the card cast")
        void discardOffersMatchingHandCards() {
            Card first = new Card();
            Card second = new Card();
            gd.playerHands.put(playerId, new ArrayList<>(List.of(first, cast, second)));

            assertThat(svc.costCardCandidates(gd, playerId, cast.getId(), new DiscardCardTypeCost(null, null, 2)))
                    .containsExactly(first, second);
        }

        @Test
        @DisplayName("A forage offers every graveyard card but the card cast (CR 701.61a)")
        void forageOffersEveryGraveyardCard() {
            Card other = new Card();
            gd.playerGraveyards.put(playerId, new ArrayList<>(List.of(other, cast)));

            assertThat(svc.costCardCandidates(gd, playerId, cast.getId(),
                    new com.github.laxika.magicalvibes.model.effect.ForageCost())).containsExactly(other);
        }

        @Test
        @DisplayName("A cost that takes no card offers none")
        void otherCostsOfferNone() {
            gd.playerHands.put(playerId, new ArrayList<>(List.of(new Card())));

            assertThat(svc.costCardCandidates(gd, playerId, cast.getId(), new PayLifeCost(2))).isEmpty();
        }
    }

    @Nested
    @DisplayName("Permanents that can't be chosen")
    class UnchoosablePermanents {

        private final UUID playerId = UUID.randomUUID();

        private Card spellWith(CostEffect cost) {
            Card spell = new Card();
            spell.addCastingCost(cost);
            gd.playerBattlefields.put(playerId, new ArrayList<>(List.of(permanent)));
            return spell;
        }

        @Test
        @DisplayName("A behold-and-exile cost can't be paid when the only matching permanent can't be chosen")
        void beholdAndExileSkipsUnchoosable() {
            Card spell = spellWith(new BeholdAndExileCost(CardSubtype.GOBLIN));
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent,
                    new PermanentHasSubtypePredicate(CardSubtype.GOBLIN))).thenReturn(true);
            when(gameQueryService.cantBeChosen(gd, permanent)).thenReturn(true);

            assertThat(svc.satisfiable(gd, playerId, spell)).isFalse();
        }

        @Test
        @DisplayName("A behold-and-exile cost can be paid with a matching permanent that can be chosen")
        void beholdAndExileTakesChoosable() {
            Card spell = spellWith(new BeholdAndExileCost(CardSubtype.GOBLIN));
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent,
                    new PermanentHasSubtypePredicate(CardSubtype.GOBLIN))).thenReturn(true);

            assertThat(svc.satisfiable(gd, playerId, spell)).isTrue();
        }

        @Test
        @DisplayName("A choose-a-creature-or-reveal cost can't be paid when the only creature can't be chosen")
        void chooseCreatureOrRevealSkipsUnchoosable() {
            Card spell = spellWith(new ChooseCreatureOrRevealCreatureCardCost());
            when(gameQueryService.isCreature(gd, permanent)).thenReturn(true);
            when(gameQueryService.cantBeChosen(gd, permanent)).thenReturn(true);

            assertThat(svc.satisfiable(gd, playerId, spell)).isFalse();
        }

        @Test
        @DisplayName("A choose-a-creature-or-warped-card cost can't be paid when the only creature can't be chosen")
        void chooseCreatureOrWarpedSkipsUnchoosable() {
            Card spell = spellWith(new ChooseCreatureOrWarpedCardCost());
            when(gameQueryService.isCreature(gd, permanent)).thenReturn(true);
            when(gameQueryService.cantBeChosen(gd, permanent)).thenReturn(true);

            assertThat(svc.satisfiable(gd, playerId, spell)).isFalse();
        }

        @Test
        @DisplayName("A permanent that can't be chosen can't be returned for a return-any-number cost")
        void returnAnyNumberRefusesUnchoosable() {
            Player player = new Player(playerId, "Player1");
            ReturnPermanentToHandCost anyNumber =
                    ReturnPermanentToHandCost.anyNumberYouControl(new PermanentIsLandPredicate());
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(playerId);
            when(gameQueryService.cantBeChosen(gd, permanent)).thenReturn(true);

            assertThatThrownBy(() -> svc.validateReturnAnyNumberOfPermanentsToHandCost(gd, player, new Card(),
                    anyNumber, List.of(permanent.getId())))
                    .isInstanceOf(GameActionException.class)
                    .hasMessageContaining("can't be chosen");
        }
    }

    @Nested
    @DisplayName("Sacrifice count forms")
    class SacrificeCountForms {

        private final Player player = new Player(UUID.randomUUID(), "Player1");
        private final Card spell = new Card();

        private void controlledMatching(SacrificePermanentCost cost, Permanent... permanents) {
            gd.playerBattlefields.put(player.getId(), new ArrayList<>(List.of(permanents)));
            for (Permanent p : permanents) {
                when(predicateEvaluationService.matchesPermanentPredicate(gd, p, cost.filter())).thenReturn(true);
            }
        }

        private void choosable(SacrificePermanentCost cost, Permanent p) {
            when(gameQueryService.findPermanentById(gd, p.getId())).thenReturn(p);
            when(gameQueryService.findPermanentController(gd, p.getId())).thenReturn(player.getId());
            when(gameQueryService.canSacrificePermanentForCosts(gd, p)).thenReturn(true);
        }

        @Test
        @DisplayName("Half of three matching lands, rounded up, is two to sacrifice")
        void halfRoundsUp() {
            SacrificePermanentCost half = SacrificePermanentCost.halfRoundedUp(new PermanentIsLandPredicate());
            Permanent second = new Permanent(new Card());
            Permanent third = new Permanent(new Card());
            controlledMatching(half, permanent, second, third);
            choosable(half, permanent);
            choosable(half, second);

            assertThatCode(() -> svc.validateSacrificeCost(gd, player, spell, half,
                    List.of(permanent.getId(), second.getId()))).doesNotThrowAnyException();
            assertThatThrownBy(() -> svc.validateSacrificeCost(gd, player, spell, half,
                    List.of(permanent.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Must sacrifice 2");
        }

        @Test
        @DisplayName("An any-number sacrifice takes zero permanents but no more than its maximum")
        void anyNumberHasAMaximum() {
            SacrificePermanentCost upToOne = SacrificePermanentCost.upTo(1, new PermanentIsCreaturePredicate());

            assertThatCode(() -> svc.validateSacrificeCost(gd, player, spell, upToOne, List.of()))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> svc.validateSacrificeCost(gd, player, spell, upToOne,
                    List.of(permanent.getId(), UUID.randomUUID())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Too many");
        }

        @Test
        @DisplayName("An all sacrifice can't be paid while a matching permanent can't be sacrificed")
        void allIsUnpayableWithAnUnsacrificeableMatch() {
            Card soulblast = new Card();
            SacrificePermanentCost all = SacrificePermanentCost.all(new PermanentIsCreaturePredicate());
            soulblast.addCastingCost(all);
            controlledMatching(all, permanent);
            when(gameQueryService.canSacrificePermanentForCosts(gd, permanent)).thenReturn(false);

            assertThat(svc.satisfiable(gd, player.getId(), soulblast)).isFalse();
        }

        @Test
        @DisplayName("A modal spell's mode costs block it only while no mode's costs can be paid")
        void modeCostsBlockOnlyWhenNoModeIsPayable() {
            ChooseOneEffect.ChooseOneOption sacrificing = new ChooseOneEffect.ChooseOneOption("Sacrifice",
                    List.of(SacrificePermanentCost.creature()));
            ChooseOneEffect.ChooseOneOption free = new ChooseOneEffect.ChooseOneOption("Free", List.of());
            Card onlySacrificing = new Card();
            onlySacrificing.addSpellEffect(new ChooseOneEffect(List.of(sacrificing)));
            Card either = new Card();
            either.addSpellEffect(new ChooseOneEffect(List.of(sacrificing, free)));

            assertThat(svc.satisfiable(gd, player.getId(), onlySacrificing)).isFalse();
            assertThat(svc.satisfiable(gd, player.getId(), either)).isTrue();
        }

        @Test
        @DisplayName("A modal double-faced card's front face is blocked by its own unpayable cost, whatever its back face costs")
        void frontFaceCostBlocksModalDoubleFacedCard() {
            Card front = new Card();
            front.setBackFaceCard(new Card());
            front.setModalDoubleFaced(true);
            front.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Front", List.of(SacrificePermanentCost.creature())),
                    new ChooseOneEffect.ChooseOneOption("Back", List.of()))));

            assertThat(svc.satisfiable(gd, player.getId(), front)).isFalse();
        }

        @Test
        @DisplayName("An any-number sacrifice never blocks a cast")
        void anyNumberIsAlwaysSatisfiable() {
            Card greed = new Card();
            greed.addCastingCost(SacrificePermanentCost.anyNumber(new PermanentIsCreaturePredicate()));

            assertThat(svc.satisfiable(gd, player.getId(), greed)).isTrue();
        }
    }

    @Nested
    @DisplayName("removableCostCounters")
    class RemovableCostCounters {

        @Test
        @DisplayName("A cost of any kind counts every removable counter")
        void anyKindCountsEveryRemovableCounter() {
            when(gameQueryService.removableCounterTotal(gd, permanent)).thenReturn(4);

            assertThat(svc.removableCostCounters(gd, permanent, null)).isEqualTo(4);
        }

        @Test
        @DisplayName("A cost of one kind counts only that kind's removable counters")
        void oneKindCountsThatKind() {
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.LOYALTY)).thenReturn(3);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.LOYALTY)).isEqualTo(3);
        }

        @Test
        @DisplayName("A cost of one kind counts no locked stun counter")
        void lockedStunCountersDontCount() {
            permanent.setCounterCount(CounterType.STUN, 2);
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.STUN)).thenReturn(0);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.STUN)).isZero();
        }

        @Test
        @DisplayName("ANY counts the removable +1/+1 and -1/-1 counters")
        void anyCountsPlusOneAndMinusOneCounters() {
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.MINUS_ONE_MINUS_ONE)).thenReturn(1);
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.PLUS_ONE_PLUS_ONE)).thenReturn(2);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.ANY)).isEqualTo(3);
        }
    }
}
