package com.github.laxika.magicalvibes.service.effect.cost;

import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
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
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.GrantOffspringToCreatureSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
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
        com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs.stub(gameQueryService, predicateEvaluationService);
        svc = new AdditionalSpellCostService(gameQueryService, predicateEvaluationService,
                com.github.laxika.magicalvibes.testutil.TestCostHandlers.registry(null, null, null,
                        predicateEvaluationService, gameQueryService));
        gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player1");
        permanent = new Permanent(new Card());
    }

    @Nested
    @DisplayName("The costs taken out of a spell's effects")
    class TakeCosts {

        @Test
        @DisplayName("Every cost is taken out in the order of the effects, two of one kind both, and the rest is left")
        void takesEveryCostInOrder() {
            CostEffect creature = SacrificePermanentCost.creature();
            CostEffect lands = SacrificePermanentCost.of(2, new PermanentIsLandPredicate());
            CostEffect printed = AnyOfCost.lifeOrMana(5, "{2}");
            CostEffect granted = AnyOfCost.lifeOrMana(2, "{W}");
            CardEffect draw = new DrawCardEffect(1);
            List<CardEffect> effects = new ArrayList<>(List.of(printed, creature, draw, lands, granted));

            assertThat(AdditionalSpellCostService.takeCosts(effects))
                    .containsExactly(printed, creature, lands, granted);
            assertThat(effects).containsExactly(draw);
        }

        @Test
        @DisplayName("Sacrificing an announced X permanents is refused as a spell's additional cost")
        void refusesXSacrificeOnASpell() {
            refused(SacrificePermanentCost.x(new PermanentIsLandPredicate()));
        }

        @Test
        @DisplayName("Exiling an exact number of cards from hand is refused as a spell's additional cost")
        void refusesExactHandExileOnASpell() {
            refused(new ExileCardFromHandCost());
        }

        @Test
        @DisplayName("A cost only an ability can have is refused as a spell's additional cost")
        void refusesAbilityCostOnASpell() {
            refused(new CrewCost(2));
        }

        private void refused(CostEffect cost) {
            assertThatThrownBy(() -> AdditionalSpellCostService.takeCosts(new ArrayList<>(List.of(cost))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("No spell has the additional cost");
        }

        @Test
        @DisplayName("An additional mana cost perpetually granted to the card is one of its costs, whichever zone it is in")
        void readsPerpetuallyGrantedAdditionalManaCost() {
            Card card = new Card();
            RepeatableAdditionalManaCost offspring = RepeatableAdditionalManaCost.singlePayment(List.of("{1}"));
            gd.grantPerpetualAbility(card.getId(), new StaticAbility(List.of(offspring), AbilityZones.STACK));

            assertThat(svc.costsOf(gd, UUID.randomUUID(), card)).containsExactly(offspring);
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
            assertThat(AdditionalSpellCostService.chosenAlternative(discardOrMana, 0, card))
                    .isSameAs(discardOrMana.alternatives().get(0));
            assertThat(AdditionalSpellCostService.chosenAlternative(lifeOrSacrifice, 1, card))
                    .isSameAs(lifeOrSacrifice.alternatives().get(1));
        }

        @Test
        @DisplayName("A side taking no object is paid when a payment naming nothing announces it")
        void announcedObjectlessSideIsPaid() {
            assertThat(AdditionalSpellCostService.chosenAlternative(lifeOrSacrifice, 0, card))
                    .isSameAs(lifeOrSacrifice.alternatives().get(0));
            assertThat(AdditionalSpellCostService.chosenAlternative(discardOrMana, 1, card))
                    .isSameAs(discardOrMana.alternatives().get(1));
        }

        @Test
        @DisplayName("With no side announced, the mana side is paid, else the life side")
        void unannouncedPaysManaElseLife() {
            assertThat(AdditionalSpellCostService.chosenAlternative(discardOrMana, null, card))
                    .isSameAs(discardOrMana.alternatives().get(1));
            assertThat(AdditionalSpellCostService.chosenAlternative(lifeOrSacrifice, null, card))
                    .isSameAs(lifeOrSacrifice.alternatives().get(0));
        }

        @Test
        @DisplayName("A side the cost doesn't have is refused")
        void impossibleSideRefused() {
            assertThatThrownBy(() -> AdditionalSpellCostService.chosenAlternative(discardOrMana, 2, card))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("no such alternative");
        }

    }

    @Nested
    @DisplayName("The mana of the announced sides")
    class AnnouncedMana {

        @Test
        @DisplayName("Only a side announced as paid with mana adds its mana to the total cost")
        void announcedManaSidesAreTheirMana() {
            List<CostEffect> costs = List.of(AnyOfCost.lifeOrMana(5, "{2}"), AnyOfCost.lifeOrMana(2, "{W}"));

            assertThat(AdditionalSpellCostService.announcedMana(costs, Map.of())).isEmpty();
            assertThat(AdditionalSpellCostService.announcedMana(costs, Map.of(0, 1, 1, 0))).isEqualTo("{2}");
            assertThat(AdditionalSpellCostService.announcedMana(costs, Map.of(0, 1, 1, 1))).isEqualTo("{2}{W}");
        }
    }

    @Nested
    @DisplayName("The payments of objects and life a cast owes")
    class OwedCosts {

        private final Card spell = new Card();

        private List<AdditionalCosts.Owed> owed(int announcedX, int modesChosen, int evidence,
                                                AdditionalCosts.Part... parts) {
            return svc.owedCosts(gd, spell, new AdditionalCosts(List.of(parts)), announcedX, modesChosen, evidence);
        }

        private AdditionalCosts.Part part(CostEffect cost, CostObjects objects) {
            return new AdditionalCosts.Part(cost, null, objects);
        }

        @Test
        @DisplayName("Mana isn't owed apart from the total cost, and neither is an optional cost its caster declines")
        void manaAndDeclinedCostsArentOwed() {
            PayLifeCost life = new PayLifeCost(3);

            assertThat(owed(0, 0, 0, part(new PayManaCost("{3}"), CostObjects.NONE),
                    part(new TeamworkCost(2), CostObjects.NONE), part(life, CostObjects.NONE)))
                    .containsExactly(new AdditionalCosts.Owed(new ChosenCost(life, CostObjects.NONE), 0));
        }

        @Test
        @DisplayName("Collecting evidence is owed for the mana value the cast settled, other costs for the spell's X")
        void evidenceIsOwedForItsMinimum() {
            CostObjects card = CostObjects.graveyardCards(List.of(new Card()));

            assertThat(owed(2, 0, 6, part(new CollectEvidenceCost(6), card),
                    part(new PayLifeCost(1), CostObjects.NONE)))
                    .extracting(AdditionalCosts.Owed::xValue).containsExactly(6, 2);
        }

        @Test
        @DisplayName("Escalate is owed once for each mode beyond the first, and nothing may be named without one")
        void escalateIsOwedPerModeBeyondTheFirst() {
            EscalateCost tap = EscalateCost.escalate(
                    new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate()));
            spell.addSpellEffect(new ChooseOneEffect(List.of(new ChooseOneEffect.ChooseOneOption("One", List.of()),
                    new ChooseOneEffect.ChooseOneOption("Two", List.of()),
                    new ChooseOneEffect.ChooseOneOption("Three", List.of()))));
            CostObjects two = CostObjects.permanents(List.of(permanent.getId(), UUID.randomUUID()));

            assertThat(owed(0, 3, 0, part(tap, two))).singleElement()
                    .satisfies(cost -> assertThat(cost.chosen().cost()).isEqualTo(tap.objectsOf(2)));
            assertThat(owed(0, 1, 0, part(tap, CostObjects.NONE))).isEmpty();
            assertThatThrownBy(() -> owed(0, 1, 0, part(tap, two))).isInstanceOf(IllegalStateException.class);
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
        }

        @Test
        @DisplayName("A creature spell is offered the granted offspring as a single payment after a perpetual one")
        void offersGrantedOffspringAfterPerpetualOne() {
            zinniaIsActiveForCreature(true);
            gd.grantPerpetualAbility(creature.getId(), new StaticAbility(
                    List.of(RepeatableAdditionalManaCost.singlePayment(List.of("{2}"))), AbilityZones.STACK));

            assertThat(RepeatableAdditionalManaCost.among(svc.costsOf(gd, playerId, creature)).paymentOptions())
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
    @DisplayName("Exiling a permanent")
    class ExilingAPermanent {

        private final ExilePermanentCost exileCreature =
                new ExilePermanentCost(new PermanentIsCreaturePredicate(), "a creature", false);
        private final Player player = new Player(UUID.randomUUID(), "Player1");
        private final Card spell = new Card();

        private void validate(CostEffect cost) {
            svc.validate(gd, player, spell, cost, 0, CostObjects.permanents(List.of(permanent.getId())));
        }

        @Test
        @DisplayName("A spell's exile cost is paid with a matching permanent its caster controls")
        void matchingControlledPermanentPaysIt() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, exileCreature.filter()))
                    .thenReturn(true);

            assertThatCode(() -> validate(exileCreature)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("A permanent that doesn't match the cost's filter can't pay it")
        void nonMatchingPermanentIsRefused() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, exileCreature.filter()))
                    .thenReturn(false);

            assertThatThrownBy(() -> validate(exileCreature))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("a creature");
        }

        @Test
        @DisplayName("A permanent another player controls can't pay it")
        void opponentsPermanentIsRefused() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(UUID.randomUUID());

            assertThatThrownBy(() -> validate(exileCreature))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("you control");
        }
    }

    @Nested
    @DisplayName("Tapping permanents")
    class TappingPermanents {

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

            assertThatThrownBy(() -> svc.validate(gd, player, spell,
                    new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate()), 0,
                    CostObjects.permanents(List.of(faceDown.getId()))))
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
    @DisplayName("Returning any number of permanents")
    class ReturningAnyNumber {

        private final ReturnPermanentToHandCost anyNumber =
                ReturnPermanentToHandCost.anyNumberYouControl(new PermanentIsLandPredicate());
        private final Player player = new Player(UUID.randomUUID(), "Player1");
        private final Card spell = new Card();

        private void validate(List<UUID> permanentIds) {
            svc.validate(gd, player, spell, anyNumber, 0, CostObjects.permanents(permanentIds));
        }

        @Test
        @DisplayName("Returning no permanents is a legal payment")
        void zeroPermanentsIsLegal() {
            assertThatCode(() -> validate(List.of())).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Several matching permanents the caster controls may be returned")
        void matchingControlledPermanentsPayIt() {
            Permanent other = new Permanent(new Card());
            for (Permanent p : List.of(permanent, other)) {
                when(gameQueryService.findPermanentById(gd, p.getId())).thenReturn(p);
                when(gameQueryService.findPermanentController(gd, p.getId())).thenReturn(player.getId());
                when(predicateEvaluationService.matchesPermanentPredicate(gd, p, anyNumber.filter())).thenReturn(true);
            }

            assertThatCode(() -> validate(List.of(other.getId(), permanent.getId()))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("A permanent that doesn't match the cost's filter can't be returned")
        void nonMatchingPermanentIsRefused() {
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent, anyNumber.filter()))
                    .thenReturn(false);

            assertThatThrownBy(() -> validate(List.of(permanent.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("does not match");
        }
    }

    @Nested
    @DisplayName("The permanents a cost could take")
    class Candidates {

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
            when(gameQueryService.canChooseToSacrificeForCosts(gd, permanent, cost.filter())).thenReturn(true);
            when(gameQueryService.canChooseToSacrificeForCosts(gd, other, cost.filter())).thenReturn(false);

            assertThat(svc.candidates(gd, playerId, cost).permanentIds()).containsExactly(permanent.getId());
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

            assertThat(svc.candidates(gd, playerId, cost).permanentIds()).containsExactly(permanent.getId());
        }

        @Test
        @DisplayName("An exile cost offers no permanent that can't be chosen")
        void exileSkipsUnchoosable() {
            Permanent other = onBattlefield();
            ExilePermanentCost cost = new ExilePermanentCost(new PermanentIsCreaturePredicate(), "a creature", false);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), any(Permanent.class),
                    eq(cost.filter()))).thenReturn(true);
            when(gameQueryService.cantBeChosen(gd, permanent)).thenReturn(true);

            assertThat(svc.candidates(gd, playerId, cost).permanentIds()).containsExactly(other.getId());
        }

        @Test
        @DisplayName("Casualty offers the creatures of its power its caster may sacrifice (CR 702.153a)")
        void casualtyOffersSacrificeableCreatures() {
            Permanent other = onBattlefield();
            com.github.laxika.magicalvibes.model.effect.CasualtyCost cost =
                    new com.github.laxika.magicalvibes.model.effect.CasualtyCost(1);
            when(gameQueryService.isCreature(eq(gd), any(Permanent.class))).thenReturn(true);
            when(gameQueryService.getEffectivePower(gd, other)).thenReturn(1);
            when(gameQueryService.canChooseToSacrificeForCosts(gd, permanent, null)).thenReturn(false);
            when(gameQueryService.canChooseToSacrificeForCosts(gd, other, null)).thenReturn(true);

            assertThat(svc.candidates(gd, playerId, cost).permanentIds()).containsExactly(other.getId());
        }

        @Test
        @DisplayName("A waterbend offers untapped artifacts and creatures (CR 701.67a)")
        void waterbendOffersUntappedArtifactsAndCreatures() {
            Permanent other = onBattlefield();
            other.tap();
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(permanent), any()))
                    .thenReturn(true);

            assertThat(svc.candidates(gd, playerId,
                    new com.github.laxika.magicalvibes.model.effect.WaterbendCost(2)).permanentIds()).containsExactly(permanent.getId());
        }

        @Test
        @DisplayName("Teamwork offers untapped creatures")
        void teamworkOffersUntappedCreatures() {
            Permanent other = onBattlefield();
            other.tap();
            com.github.laxika.magicalvibes.model.effect.TeamworkCost cost =
                    new com.github.laxika.magicalvibes.model.effect.TeamworkCost(2);
            when(gameQueryService.isCreature(eq(gd), any(Permanent.class))).thenReturn(true);

            assertThat(svc.candidates(gd, playerId, cost).permanentIds()).containsExactly(permanent.getId());
        }

        @Test
        @DisplayName("A cost that takes no permanent offers none")
        void otherCostsOfferNone() {
            onBattlefield();

            assertThat(svc.candidates(gd, playerId, new PayLifeCost(2)).permanentIds()).isEmpty();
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
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent,
                    new PermanentIsCreaturePredicate())).thenReturn(true);
            when(gameQueryService.cantBeChosen(gd, permanent)).thenReturn(true);

            assertThat(svc.satisfiable(gd, playerId, spell)).isFalse();
        }

        @Test
        @DisplayName("A choose-a-creature-or-warped-card cost can't be paid when the only creature can't be chosen")
        void chooseCreatureOrWarpedSkipsUnchoosable() {
            Card spell = spellWith(new ChooseCreatureOrWarpedCardCost());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, permanent,
                    new PermanentIsCreaturePredicate())).thenReturn(true);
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

            assertThatThrownBy(() -> svc.validate(gd, player, new Card(), anyNumber, 0,
                    CostObjects.permanents(List.of(permanent.getId()))))
                    .isInstanceOf(GameActionException.class)
                    .hasMessageContaining("can't be chosen");
        }
    }

    @Nested
    @DisplayName("Sacrifice count forms")
    class SacrificeCountForms {

        private final Player player = new Player(UUID.randomUUID(), "Player1");
        private final Card spell = new Card();

        private void validate(SacrificePermanentCost cost, List<UUID> permanentIds) {
            svc.validate(gd, player, spell, cost, 0, CostObjects.permanents(permanentIds));
        }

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

            assertThatCode(() -> validate(half, List.of(permanent.getId(), second.getId()))).doesNotThrowAnyException();
            assertThatThrownBy(() -> validate(half, List.of(permanent.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Must sacrifice 2");
        }

        @Test
        @DisplayName("An any-number sacrifice takes zero permanents but no more than its maximum")
        void anyNumberHasAMaximum() {
            SacrificePermanentCost upToOne = SacrificePermanentCost.upTo(1, new PermanentIsCreaturePredicate());

            assertThatCode(() -> validate(upToOne, List.of()))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> validate(upToOne, List.of(permanent.getId(), UUID.randomUUID())))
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
            when(gameQueryService.counterReplacements().removableCounterTotal(gd, permanent)).thenReturn(4);

            assertThat(svc.removableCostCounters(gd, permanent, null)).isEqualTo(4);
        }

        @Test
        @DisplayName("A cost of one kind counts only that kind's removable counters")
        void oneKindCountsThatKind() {
            when(gameQueryService.counterReplacements().removableCounterCount(gd, permanent, CounterType.LOYALTY)).thenReturn(3);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.LOYALTY)).isEqualTo(3);
        }

        @Test
        @DisplayName("A cost of one kind counts no locked stun counter")
        void lockedStunCountersDontCount() {
            permanent.setCounterCount(CounterType.STUN, 2);
            when(gameQueryService.counterReplacements().removableCounterCount(gd, permanent, CounterType.STUN)).thenReturn(0);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.STUN)).isZero();
        }

        @Test
        @DisplayName("ANY counts the removable +1/+1 and -1/-1 counters")
        void anyCountsPlusOneAndMinusOneCounters() {
            when(gameQueryService.counterReplacements().removableCounterCount(gd, permanent, CounterType.MINUS_ONE_MINUS_ONE)).thenReturn(1);
            when(gameQueryService.counterReplacements().removableCounterCount(gd, permanent, CounterType.PLUS_ONE_PLUS_ONE)).thenReturn(2);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.ANY)).isEqualTo(3);
        }
    }
}
