package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.GrantedAlternateCast;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DiscardXCardsCastingCost;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.SpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.MaxSpeed;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.IncreaseCostOfSpellsTargetingThisSpellEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseOpponentCostForTargetingControlledPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseSpellCostEffect;
import com.github.laxika.magicalvibes.model.effect.KeywordCost;
import com.github.laxika.magicalvibes.model.effect.ModifyCastCostPerTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyKeywordCostEffect;
import com.github.laxika.magicalvibes.model.effect.MinimumSpellCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceNonHandSpellCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceActivatedAbilityCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceEquipCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceActivatedAbilityCostForTargetingSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceEquipCostForTargetingAttachedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceAuraCastCostForTargetingAttachedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOpponentCostForTargetingControlledPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceTargetedCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingGraveyardCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingEnchantedPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsPermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CastingCostServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;

    private CastingCostService svc;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        CostModificationSupport support = new CostModificationSupport(gameQueryService, predicateEvaluationService);
        svc = new CastingCostService(
                CostModificationTestRegistry.build(gameQueryService, predicateEvaluationService, support),
                support, gameQueryService, predicateEvaluationService, conditionEvaluationService,
                new com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService(
                        gameQueryService, predicateEvaluationService),
                new com.github.laxika.magicalvibes.service.effect.AmountEvaluationService(
                        predicateEvaluationService, gameQueryService),
                targetLegalityService);

        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerManaPools.put(player1Id, new ManaPool());
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerLifeTotals.put(player1Id, 20);
        gd.playerLifeTotals.put(player2Id, 20);
        gd.status = GameStatus.RUNNING;
        gd.activePlayerId = player1Id;
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        lenient().when(gameQueryService.canPayLifeOrSacrificeCreaturesForCosts(any())).thenReturn(true);
        lenient().when(gameQueryService.canPayLifeForCosts(any())).thenReturn(true);
        lenient().when(gameQueryService.canPayLifeForCosts(any(), any(java.util.UUID.class))).thenReturn(true);
        lenient().when(gameQueryService.canSacrificePermanentForCosts(any(), any())).thenReturn(true);
        lenient().when(gameQueryService.canSacrificeCreaturesForCosts(any())).thenReturn(true);
        lenient().when(gameQueryService.canChooseToSacrificeForCosts(any(), any()))
                .thenAnswer(inv -> gameQueryService.canSacrificePermanentForCosts(
                        inv.getArgument(0), inv.getArgument(1)));
        lenient().when(gameQueryService.canChooseToSacrificeForCosts(any(), any(), any()))
                .thenAnswer(inv -> gameQueryService.canSacrificePermanentForCosts(
                        inv.getArgument(0), inv.getArgument(1)));
        lenient().when(gameQueryService.computeStaticBonus(eq(gd), any(Permanent.class)))
                .thenReturn(new com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator()
                        .toStaticBonus(0, 0, false));
        ActiveStaticEffectStubs.stub(gameQueryService, predicateEvaluationService);
    }

    /**
     * Stubs the mocked predicate service to really evaluate the card-type predicates these tests
     * build, so a scope merge cannot pass by accident of an always-true mock.
     */
    private void evaluateCardTypePredicates() {
        lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any()))
                .thenAnswer(inv -> matchesCardType(inv.getArgument(0), inv.getArgument(1)));
        lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any()))
                .thenAnswer(inv -> matchesCardType(inv.getArgument(0), inv.getArgument(1)));
        lenient().when(predicateEvaluationService.matchesCardPredicate(
                        any(), any(), any(), any(), any(), any(), any(), any()))
                .thenAnswer(inv -> matchesCardType(inv.getArgument(0), inv.getArgument(1)));
    }

    private static CardAnyOfPredicate instantOrSorcery() {
        return new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)));
    }

    private static boolean matchesCardType(Card card, CardPredicate predicate) {
        return switch (predicate) {
            case CardTypePredicate p -> card.hasType(p.cardType());
            case CardAnyOfPredicate p -> p.predicates().stream().anyMatch(inner -> matchesCardType(card, inner));
            case null, default -> false;
        };
    }

    @Test
    @DisplayName("A conditional {0} equip cost needs its condition and the turn's first equip activation")
    void enduringStoryFreeEquipRequiresDesignationAndFirstActivation() {
        Card source = new Card();
        source.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ConditionalEffect(
                new com.github.laxika.magicalvibes.model.condition.ControllerHasEnduringStory(),
                com.github.laxika.magicalvibes.model.effect.PayZeroRatherThanAbilityCostEffect.firstEachTurn(
                        com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind.EQUIP)));
        Permanent permanent = new Permanent(source);
        gd.playerBattlefields.get(player1Id).add(permanent);
        ActivatedAbility equip = new EquipActivatedAbility("{2}");

        assertThat(svc.paysZeroRatherThanAbilityCost(gd, player1Id, equip)).isFalse();
        gd.playersWithEnduringStory.add(player1Id);
        assertThat(svc.paysZeroRatherThanAbilityCost(gd, player1Id, equip)).isTrue();
        gd.playersWhoActivatedEquipAbilityThisTurn.add(player1Id);
        assertThat(svc.paysZeroRatherThanAbilityCost(gd, player1Id, equip)).isFalse();
        gd.playersWhoActivatedEquipAbilityThisTurn.clear();
        when(gameQueryService.hasLostPrintedAbilities(gd, permanent)).thenReturn(true);
        assertThat(svc.paysZeroRatherThanAbilityCost(gd, player1Id, equip)).isFalse();
    }

    @Test
    @DisplayName("A {0} cost for one kind of ability doesn't apply to another kind or to an opponent's activation")
    void freeAbilityCostAppliesOnlyToItsKindAndController() {
        Card source = new Card();
        source.addStaticEffect(com.github.laxika.magicalvibes.model.effect.PayZeroRatherThanAbilityCostEffect
                .always(com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind.CYCLING));
        gd.playerBattlefields.get(player1Id).add(new Permanent(source));
        ActivatedAbility equip = new EquipActivatedAbility("{2}");
        ActivatedAbility cycling = new ActivatedAbility(false, "{2}", List.of(), "Cycling {2}");

        assertThat(svc.paysZeroRatherThanAbilityCost(gd, player1Id, equip)).isFalse();
        assertThat(svc.paysZeroRatherThanAbilityCost(gd, player1Id, cycling)).isTrue();
        gd.cardsCycledThisTurn.put(player1Id, 3);
        assertThat(svc.paysZeroRatherThanAbilityCost(gd, player1Id, cycling)).isTrue();
        assertThat(svc.paysZeroRatherThanAbilityCost(gd, player2Id, cycling)).isFalse();
    }

    @Nested
    @DisplayName("getCastCostModifier — handler-dispatched cost modifiers")
    class GetCastCostModifierTests {

        @Test
        void appliesRoomUnlockReductionToGenericManaOnly() {
            Card reducer = new Card();
            reducer.addStaticEffect(ModifyKeywordCostEffect.reduceYours(KeywordCost.UNLOCK, 1));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));

            Card room = new Card();
            room.setRoomDoorManaCosts(List.of("{4}{U}", "{2}{W}"));

            var cost = svc.getRoomUnlockCost(gd, player1Id, room, 0);

            assertThat(cost.getGenericCost()).isEqualTo(3);
            assertThat(cost.getColoredCosts()).containsEntry(ManaColor.BLUE, 1);
        }

        @Test
        @DisplayName("Applies dash cost reduction only to the controller's dash casts")
        void appliesDashCostReductionOnlyToControllerDashCasts() {
            Card reducer = new Card();
            reducer.addStaticEffect(ModifyKeywordCostEffect.reduceYours(KeywordCost.DASH, 2));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));

            Card dashSpell = new Card();
            dashSpell.setKeywords(Set.of(Keyword.DASH));
            Card ordinarySpell = new Card();
            ordinarySpell.setKeywords(Set.of());

            assertThat(svc.getAlternateHandCastCostModifier(gd, player1Id, dashSpell)).isEqualTo(-2);
            assertThat(svc.getCastCostModifier(gd, player1Id, dashSpell)).isZero();
            assertThat(svc.getAlternateHandCastCostModifier(gd, player1Id, ordinarySpell)).isZero();
            assertThat(svc.getAlternateHandCastCostModifier(gd, player2Id, dashSpell)).isZero();
        }

        @Test
        @DisplayName("Applies opponent cost increase for matching card type")
        void appliesOpponentCostIncreaseForMatchingType() {
            Card taxCard = new Card();
            taxCard.setName("Thalia");
            taxCard.setType(CardType.CREATURE);
            taxCard.addStaticEffect(new IncreaseSpellCostEffect(instantOrSorcery(), 1, CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player2Id).add(new Permanent(taxCard));
            evaluateCardTypePredicates();

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            Card instant = new Card();
            instant.setName("Lightning Bolt");
            instant.setType(CardType.INSTANT);
            instant.setManaCost("{R}");

            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");

            // Instant should be taxed
            assertThat(svc.getCastCostModifier(gd, player1Id, instant, snapshot)).isEqualTo(1);
            // Creature should not be taxed
            assertThat(svc.getCastCostModifier(gd, player1Id, creature, snapshot)).isZero();
        }

        @Test
        @DisplayName("Buyback reduction does not reduce the spell's normal casting cost")
        void buybackReductionUsesSeparateCostChannel() {
            Card crystal = new Card();
            crystal.setName("Memory Crystal");
            crystal.setType(CardType.ARTIFACT);
            crystal.addStaticEffect(new ModifyKeywordCostEffect(KeywordCost.BUYBACK, -2, CostModificationScope.ALL));
            gd.playerBattlefields.get(player1Id).add(new Permanent(crystal));

            Card spell = new Card();
            spell.setName("Anoint");
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{W}");

            assertThat(svc.getCastCostModifier(gd, player1Id, spell)).isZero();
            assertThat(svc.getBuybackCostModifier(gd, player1Id, spell)).isEqualTo(-2);
        }

        @Test
        @DisplayName("Own permanent with opponent-tax effect does not tax own spells")
        void ownPermanentsDoNotTaxOwnSpells() {
            Card taxCard = new Card();
            taxCard.setName("Thalia");
            taxCard.setType(CardType.CREATURE);
            taxCard.addStaticEffect(new IncreaseSpellCostEffect(new CardTypePredicate(CardType.INSTANT), 1,
                            CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player1Id).add(new Permanent(taxCard));
            evaluateCardTypePredicates();

            Card instant = new Card();
            instant.setName("Lightning Bolt");
            instant.setType(CardType.INSTANT);
            instant.setManaCost("{R}");

            assertThat(svc.getCastCostModifier(gd, player1Id, instant)).isZero();
        }

        @Test
        @DisplayName("Spell-cast tax multiplies by spells cast this turn")
        void spellCastTaxMultipliesBySpellsCast() {
            Card taxCard = new Card();
            taxCard.setName("Damping Sphere");
            taxCard.setType(CardType.ARTIFACT);
            taxCard.addStaticEffect(new IncreaseSpellCostEffect(
                    new CardTruePredicate(), new SpellsCastThisTurn(CountScope.CONTROLLER), CostModificationScope.ALL));
            gd.playerBattlefields.get(player1Id).add(new Permanent(taxCard));
            when(predicateEvaluationService.matchesCardPredicate(
                    any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenReturn(true);
            Card dummySpell = new Card();
            dummySpell.setName("Dummy");
            dummySpell.setType(CardType.INSTANT);
            gd.recordSpellCast(player1Id, dummySpell);
            gd.recordSpellCast(player1Id, dummySpell);

            Card instant = new Card();
            instant.setName("Lightning Bolt");
            instant.setType(CardType.INSTANT);
            instant.setManaCost("{R}");

            // 1 per spell × 2 spells cast = 2
            assertThat(svc.getCastCostModifier(gd, player1Id, instant)).isEqualTo(2);
        }

        @Test
        @DisplayName("Spell-cast tax is zero when no spells cast")
        void spellCastTaxZeroWhenNoSpellsCast() {
            Card taxCard = new Card();
            taxCard.setName("Damping Sphere");
            taxCard.setType(CardType.ARTIFACT);
            taxCard.addStaticEffect(new IncreaseSpellCostEffect(
                    new CardTruePredicate(), new SpellsCastThisTurn(CountScope.CONTROLLER), CostModificationScope.ALL));
            gd.playerBattlefields.get(player2Id).add(new Permanent(taxCard));
            when(predicateEvaluationService.matchesCardPredicate(
                    any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenReturn(true);

            Card instant = new Card();
            instant.setName("Lightning Bolt");
            instant.setType(CardType.INSTANT);
            instant.setManaCost("{R}");

            assertThat(svc.getCastCostModifier(gd, player1Id, instant)).isZero();
        }

        @Test
        @DisplayName("Applies own card-type cost reduction for matching type")
        void appliesOwnCardTypeReduction() {
            Card reducer = new Card();
            reducer.setName("Heartless Summoning");
            reducer.setType(CardType.ENCHANTMENT);
            reducer.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(new CardTypePredicate(CardType.CREATURE),
                            new Fixed(2), CostModificationScope.SELF));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));
            evaluateCardTypePredicates();

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");

            Card enchantment = new Card();
            enchantment.setName("Pacifism");
            enchantment.setType(CardType.ENCHANTMENT);
            enchantment.setManaCost("{1}{W}");

            // Creature gets -2 reduction
            assertThat(svc.getCastCostModifier(gd, player1Id, creature, snapshot)).isEqualTo(-2);
            // Enchantment is unaffected
            assertThat(svc.getCastCostModifier(gd, player1Id, enchantment, snapshot)).isZero();
        }

        @Test
        @DisplayName("Applies a face-down-only reduction only while casting face down")
        void appliesFaceDownOnlyReduction() {
            Card reducer = new Card();
            reducer.setName("Dream Chisel");
            reducer.setType(CardType.ARTIFACT);
            reducer.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(new CardTypePredicate(CardType.CREATURE),
                            1, CostModificationScope.SELF, true));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));
            evaluateCardTypePredicates();

            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);

            assertThat(svc.getCastCostModifier(gd, player1Id, creature, 0, false)).isZero();
            assertThat(svc.getCastCostModifier(gd, player1Id, creature, 0, true)).isEqualTo(-1);
        }

        @Test
        @DisplayName("Applies morph cost modifiers with the correct player scope")
        void appliesMorphCostModifiersWithScope() {
            Card globalTax = new Card();
            globalTax.addStaticEffect(new ModifyKeywordCostEffect(KeywordCost.MORPH, 2, CostModificationScope.ALL));
            gd.playerBattlefields.get(player1Id).add(new Permanent(globalTax));

            Card ownReduction = new Card();
            ownReduction.addStaticEffect(new ModifyKeywordCostEffect(KeywordCost.MORPH, -1, CostModificationScope.SELF));
            gd.playerBattlefields.get(player1Id).add(new Permanent(ownReduction));

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);
            Card morphCard = new Card();

            assertThat(svc.getMorphCostModifier(gd, player1Id, morphCard, snapshot)).isEqualTo(1);
            assertThat(svc.getMorphCostModifier(gd, player2Id, morphCard, snapshot)).isEqualTo(2);
            assertThat(svc.getCastCostModifier(gd, player1Id, morphCard, snapshot)).isZero();
        }

        @Test
        @DisplayName("Applies a zone-scoped reduction only to spells cast from that zone")
        void appliesZoneScopedReductionOnlyToMatchingSourceZone() {
            Card reducer = new Card();
            reducer.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                            new CardTruePredicate(), 1, CostModificationScope.SELF, Zone.GRAVEYARD));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));
            when(predicateEvaluationService.matchesCardPredicate(
                    any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenReturn(true);

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);
            Card spell = new Card();
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{1}{R}");

            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot)).isZero();
            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, false, 0, Zone.GRAVEYARD))
                    .isEqualTo(-1);
            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, false, 0, Zone.EXILE))
                    .isZero();
        }

        @Test
        @DisplayName("Reduces spells cast from outside the hand but not spells cast from hand")
        void appliesNonHandReductionOnlyOutsideHand() {
            Card reducer = new Card();
            reducer.addStaticEffect(new ReduceNonHandSpellCastCostEffect(1));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);
            Card spell = new Card();
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{1}{R}");

            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot)).isZero();
            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, false, 0, Zone.GRAVEYARD))
                    .isEqualTo(-1);
            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, false, 0, Zone.EXILE))
                    .isEqualTo(-1);
        }

        @Test
        @DisplayName("Includes active floating cost reductions in the snapshot")
        void appliesFloatingCostReduction() {
            gd.addFloatingEffect(new FloatingContinuousEffect(
                    UUID.randomUUID(), "Temporary reducer", null, player1Id,
                    new ReduceCastCostForMatchingSpellsEffect(
                            new CardTypePredicate(CardType.ARTIFACT), 2, CostModificationScope.SELF),
                    null, null, null, Duration.UNTIL_END_OF_TURN, 0));
            evaluateCardTypePredicates();

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            Card artifact = new Card();
            artifact.setName("Mind Stone");
            artifact.setType(CardType.ARTIFACT);
            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);

            assertThat(svc.getCastCostModifier(gd, player1Id, artifact, snapshot)).isEqualTo(-2);
            assertThat(svc.getCastCostModifier(gd, player1Id, creature, snapshot)).isZero();
        }

        @Test
        @DisplayName("Conditional battlefield cost reduction applies only at max speed")
        void conditionalBattlefieldCostReductionUsesSourceControllerSpeed() {
            Card reducer = new Card();
            reducer.setName("Racers' Scoreboard");
            reducer.setType(CardType.ARTIFACT);
            reducer.addStaticEffect(new ConditionalEffect(
                    new MaxSpeed(),
                    new ReduceCastCostForMatchingSpellsEffect(
                            new CardTypePredicate(CardType.INSTANT), 1, CostModificationScope.SELF)));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));
            evaluateCardTypePredicates();

            Card instant = new Card();
            instant.setName("Lightning Bolt");
            instant.setType(CardType.INSTANT);
            instant.setManaCost("{1}{R}");

            gd.playerSpeeds.put(player1Id, 4);
            assertThat(svc.getCastCostModifier(gd, player1Id, instant)).isEqualTo(-1);

            gd.playerSpeeds.put(player1Id, 3);
            assertThat(svc.getCastCostModifier(gd, player1Id, instant)).isZero();
        }

        @Test
        @DisplayName("Flashback cost modification applies only to flashback costs")
        void flashbackCostModificationAppliesOnlyToFlashbackCosts() {
            Card stone = new Card();
            stone.addStaticEffect(new ModifyKeywordCostEffect(KeywordCost.FLASHBACK, -2, CostModificationScope.SELF));
            gd.playerBattlefields.get(player1Id).add(new Permanent(stone));

            Card spell = new Card();
            spell.setType(CardType.INSTANT);
            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot)).isZero();
            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, true)).isEqualTo(-2);
        }

        @Test
        @DisplayName("Opponent-scoped flashback cost modification applies to the opponent")
        void opponentFlashbackCostModificationAppliesToOpponent() {
            Card stone = new Card();
            stone.addStaticEffect(new ModifyKeywordCostEffect(KeywordCost.FLASHBACK, 2, CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player1Id).add(new Permanent(stone));

            Card spell = new Card();
            spell.setType(CardType.INSTANT);
            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, true)).isZero();
            assertThat(svc.getCastCostModifier(gd, player2Id, spell, snapshot, true)).isEqualTo(2);
        }

        @Test
        @DisplayName("Opponent's own-cast reduction does not reduce this player's spells")
        void opponentCardTypeReductionDoesNotApply() {
            Card reducer = new Card();
            reducer.setName("Heartless Summoning");
            reducer.setType(CardType.ENCHANTMENT);
            reducer.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(new CardTypePredicate(CardType.CREATURE),
                            new Fixed(2), CostModificationScope.SELF));
            gd.playerBattlefields.get(player2Id).add(new Permanent(reducer));
            evaluateCardTypePredicates();

            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");

            assertThat(svc.getCastCostModifier(gd, player1Id, creature)).isZero();
        }

        @Test
        @DisplayName("Chosen subtype reduction applies only to own matching creature spells")
        void chosenSubtypeReductionScopesToMatchingCreatureSpells() {
            Card incubator = new Card();
            incubator.setName("Urza's Incubator");
            incubator.setType(CardType.ARTIFACT);
            incubator.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                    new CardHasSourceChosenSubtypePredicate(), 2, CostModificationScope.SELF));
            Permanent incubatorPermanent = new Permanent(incubator);
            incubatorPermanent.setChosenSubtype(CardSubtype.GIANT);
            gd.playerBattlefields.get(player1Id).add(incubatorPermanent);

            Card giant = new Card();
            giant.setName("Hill Giant");
            giant.setType(CardType.CREATURE);
            giant.setSubtypes(List.of(CardSubtype.GIANT));
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(giant),
                    any(CardHasSourceChosenSubtypePredicate.class), eq(incubator.getId()), eq(gd), eq(player1Id),
                    eq(incubatorPermanent.getId()), any(), any())).thenReturn(true);

            Card bear = new Card();
            bear.setName("Grizzly Bears");
            bear.setType(CardType.CREATURE);
            bear.setSubtypes(List.of(CardSubtype.BEAR));

            assertThat(svc.getCastCostModifier(gd, player1Id, giant)).isEqualTo(-2);
            assertThat(svc.getCastCostModifier(gd, player1Id, bear)).isZero();
            assertThat(svc.getCastCostModifier(gd, player2Id, giant)).isZero();
        }

        @Test
        @DisplayName("Chosen-name cost increase applies only to the enchanted player")
        void chosenNameCostIncreaseScopesToEnchantedPlayer() {
            Card curse = new Card();
            curse.addStaticEffect(new IncreaseSpellCostEffect(
                    new CardHasSourceChosenNamePredicate(), 2, Subjects.enchantedPlayer()));
            Permanent cursePermanent = new Permanent(curse);
            cursePermanent.setAttachedTo(player2Id);
            cursePermanent.setChosenName("Grizzly Bears");
            gd.playerBattlefields.get(player1Id).add(cursePermanent);

            Card matchingSpell = new Card();
            matchingSpell.setName("Grizzly Bears");
            matchingSpell.setManaCost("{1}{G}");
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(matchingSpell),
                    any(CardHasSourceChosenNamePredicate.class), eq(curse.getId()), eq(gd), any(),
                    eq(cursePermanent.getId()), any(), any())).thenReturn(true);

            Card differentSpell = new Card();
            differentSpell.setName("Hill Giant");
            differentSpell.setManaCost("{3}{R}");

            assertThat(svc.getCastCostModifier(gd, player2Id, matchingSpell)).isEqualTo(2);
            assertThat(svc.getCastCostModifier(gd, player1Id, matchingSpell)).isZero();
            assertThat(svc.getCastCostModifier(gd, player2Id, differentSpell)).isZero();
        }

        @Test
        @DisplayName("OPPONENT-scoped match reduction on opponent's battlefield reduces this player's spells")
        void opponentScopedMatchReductionApplies() {
            Card reducer = new Card();
            reducer.setName("Opponent Reducer");
            reducer.setType(CardType.CREATURE);
            reducer.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                            new CardTypePredicate(CardType.CREATURE), 1, CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player2Id).add(new Permanent(reducer));

            when(predicateEvaluationService.matchesCardPredicate(
                    any(), any(), any(), any(), any(), any(), any(), any())).thenAnswer(inv -> {
                Card card = inv.getArgument(0);
                CardTypePredicate pred = inv.getArgument(1);
                return card.hasType(pred.cardType());
            });

            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");

            assertThat(svc.getCastCostModifier(gd, player1Id, creature)).isEqualTo(-1);
        }

        @Test
        @DisplayName("SELF-scoped match reduction on own battlefield does not reduce opponent's spells")
        void selfScopedMatchReductionDoesNotApplyToOpponent() {
            Card reducer = new Card();
            reducer.setName("Jhoira's Familiar");
            reducer.setType(CardType.CREATURE);
            reducer.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                            new CardTypePredicate(CardType.ARTIFACT), 1, CostModificationScope.SELF));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));

            Card artifact = new Card();
            artifact.setName("Mind Stone");
            artifact.setType(CardType.ARTIFACT);
            artifact.setManaCost("{2}");

            // player2 casting: player1's SELF-scoped reducer must not apply
            assertThat(svc.getCastCostModifier(gd, player2Id, artifact)).isZero();
        }

        @Test
        @DisplayName("Predicate-based spell cost increase applies from any battlefield")
        void predicateSpellCostIncreaseApplies() {
            Card taxCard = new Card();
            taxCard.setName("Thorn of Amethyst");
            taxCard.setType(CardType.ARTIFACT);
            taxCard.addStaticEffect(new IncreaseSpellCostEffect(new CardTypePredicate(CardType.INSTANT), 1,
                            CostModificationScope.ALL));
            gd.playerBattlefields.get(player2Id).add(new Permanent(taxCard));
            evaluateCardTypePredicates();

            Card instant = new Card();
            instant.setName("Lightning Bolt");
            instant.setType(CardType.INSTANT);
            instant.setManaCost("{R}");

            assertThat(svc.getCastCostModifier(gd, player1Id, instant)).isEqualTo(1);
        }

        @Test
        @DisplayName("Applies own controlled-permanent predicate reduction")
        void appliesOwnControlledPermanentPredicateReduction() {
            Card wizard = new Card();
            wizard.setName("Aether Adept");
            wizard.setType(CardType.CREATURE);
            Permanent wizardPermanent = new Permanent(wizard);
            gd.playerBattlefields.get(player1Id).add(wizardPermanent);

            Card retort = new Card();
            retort.setName("Wizard's Retort");
            retort.setType(CardType.INSTANT);
            retort.setManaCost("{1}{U}{U}");
            var predicate = new PermanentHasSubtypePredicate(CardSubtype.WIZARD);
            retort.addStaticEffect(new ConditionalEffect(
                    new ControlsPermanent(predicate), new ReduceOwnCastCostEffect(new Fixed(1))));

            // ControlsPermanent conditions evaluate through the FilterContext-aware overload; the battlefield
            // holds only wizardPermanent, so matching the WIZARD predicate against any permanent is correct.
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            assertThat(svc.getCastCostModifier(gd, player1Id, retort, snapshot)).isEqualTo(-1);
        }

        @Test
        @DisplayName("Per-creature-on-battlefield reduction counts creatures of all players")
        void perCreatureReductionCountsAllBattlefields() {
            Card ownCreature = new Card();
            ownCreature.setName("Grizzly Bears");
            ownCreature.setType(CardType.CREATURE);
            gd.playerBattlefields.get(player1Id).add(new Permanent(ownCreature));
            Card opponentCreature = new Card();
            opponentCreature.setName("Hill Giant");
            opponentCreature.setType(CardType.CREATURE);
            gd.playerBattlefields.get(player2Id).add(new Permanent(opponentCreature));

            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            Card blasphemousAct = new Card();
            blasphemousAct.setName("Blasphemous Act");
            blasphemousAct.setType(CardType.SORCERY);
            blasphemousAct.setManaCost("{8}{R}");
            blasphemousAct.addStaticEffect(new ReduceOwnCastCostEffect(
                    new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.ANY_PLAYER)));

            assertThat(svc.getCastCostModifier(gd, player1Id, blasphemousAct)).isEqualTo(-2);
        }

        @Test
        @DisplayName("Combines increase and reduction correctly")
        void combinesIncreaseAndReduction() {
            // Opponent has Thalia: +1 to instants/sorceries
            Card thalia = new Card();
            thalia.setName("Thalia");
            thalia.setType(CardType.CREATURE);
            thalia.addStaticEffect(new IncreaseSpellCostEffect(instantOrSorcery(), 1, CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player2Id).add(new Permanent(thalia));

            // Player has a SELF-scoped reducer for instants: -1
            Card familiar = new Card();
            familiar.setName("Reducer");
            familiar.setType(CardType.ARTIFACT);
            familiar.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                            new CardTypePredicate(CardType.INSTANT), 1, CostModificationScope.SELF));
            gd.playerBattlefields.get(player1Id).add(new Permanent(familiar));

            evaluateCardTypePredicates();

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{R}");

            // +1 from Thalia, -1 from reducer = net 0
            assertThat(svc.getCastCostModifier(gd, player1Id, bolt, snapshot)).isZero();
        }

        @Test
        @DisplayName("Subtype match reduction applies when card has matching subtype")
        void subtypeMatchReductionAppliesForMatchingSubtype() {
            Card warchief = new Card();
            warchief.setName("Goblin Warchief");
            warchief.setType(CardType.CREATURE);
            warchief.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                            new CardSubtypePredicate(CardSubtype.GOBLIN), 1, CostModificationScope.SELF));
            gd.playerBattlefields.get(player1Id).add(new Permanent(warchief));

            when(predicateEvaluationService.matchesCardPredicate(
                    any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenAnswer(inv -> {
                        Card c = inv.getArgument(0);
                        CardSubtypePredicate pred = inv.getArgument(1);
                        return c.getSubtypes().contains(pred.subtype());
                    });

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            Card goblin = new Card();
            goblin.setName("Goblin Piker");
            goblin.setType(CardType.CREATURE);
            goblin.setManaCost("{1}{R}");
            goblin.setSubtypes(List.of(CardSubtype.GOBLIN));

            Card elf = new Card();
            elf.setName("Llanowar Elves");
            elf.setType(CardType.CREATURE);
            elf.setManaCost("{G}");
            elf.setSubtypes(List.of(CardSubtype.ELF));

            assertThat(svc.getCastCostModifier(gd, player1Id, goblin, snapshot)).isEqualTo(-1);
            assertThat(svc.getCastCostModifier(gd, player1Id, elf, snapshot)).isZero();
        }

        @Test
        @DisplayName("Combines increase and reduction to a non-zero net (both modifiers fire)")
        void combinesIncreaseAndReductionToNonZeroNet() {
            // Opponent has Thalia: +2 to instants (asymmetric amount so a mistaken single-apply is visible)
            Card thalia = new Card();
            thalia.setName("Thalia");
            thalia.setType(CardType.CREATURE);
            thalia.addStaticEffect(new IncreaseSpellCostEffect(new CardTypePredicate(CardType.INSTANT), 2,
                            CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player2Id).add(new Permanent(thalia));

            // Player has a SELF-scoped reducer for instants: -3
            Card familiar = new Card();
            familiar.setName("Reducer");
            familiar.setType(CardType.ARTIFACT);
            familiar.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                            new CardTypePredicate(CardType.INSTANT), 3, CostModificationScope.SELF));
            gd.playerBattlefields.get(player1Id).add(new Permanent(familiar));

            evaluateCardTypePredicates();
            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{R}");

            // +2 from Thalia, -3 from reducer = net -1 (a clearly non-zero value both ways)
            assertThat(svc.getCastCostModifier(gd, player1Id, bolt, snapshot)).isEqualTo(-1);
        }

        @Test
        @DisplayName("Reduction larger than the mana cost returns the full negative delta (service does not clamp)")
        void reductionExceedingManaCostReturnsFullNegativeDelta() {
            // Heartless-style: creatures cost {5} less — more than this creature's generic cost.
            Card reducer = new Card();
            reducer.setName("Big Reducer");
            reducer.setType(CardType.ENCHANTMENT);
            reducer.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(new CardTypePredicate(CardType.CREATURE),
                            new Fixed(5), CostModificationScope.SELF));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));
            evaluateCardTypePredicates();

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}"); // mana value 2, generic 1

            // The service reports the raw signed delta of -5; the generic floor / colored-pip
            // protection is applied downstream by ManaCost.canPay, not here.
            assertThat(svc.getCastCostModifier(gd, player1Id, creature, snapshot)).isEqualTo(-5);
        }

        @Test
        @DisplayName("Minimum spell cost is applied after cost reductions")
        void minimumSpellCostIsAppliedAfterCostReductions() {
            Card trinisphere = new Card();
            trinisphere.setName("Trinisphere");
            trinisphere.setType(CardType.ARTIFACT);
            trinisphere.addStaticEffect(new MinimumSpellCostEffect(3));
            gd.playerBattlefields.get(player1Id).add(new Permanent(trinisphere));

            Card spell = new Card();
            spell.setName("Reduced Spell");
            spell.setType(CardType.CREATURE);
            spell.setManaCost("{1}{G}");
            spell.addStaticEffect(new ReduceOwnCastCostEffect(new Fixed(5)));

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot)).isEqualTo(1);
        }

        @Test
        void minimumSpellCostIsAppliedAfterColoredReductions() {
            evaluateCardTypePredicates();
            Card artifact = new Card();
            artifact.addStaticEffect(new MinimumSpellCostEffect(3));
            artifact.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceColoredCastCostForMatchingSpellsEffect(
                            new CardTypePredicate(CardType.CREATURE),
                            new com.github.laxika.magicalvibes.model.ManaCost("{B}"), CostModificationScope.SELF));
            gd.playerBattlefields.get(player1Id).add(new Permanent(artifact));
            Card spell = new Card();
            spell.setType(CardType.CREATURE);
            spell.setManaCost("{1}{B}");

            assertThat(svc.getCastCostModifier(gd, player1Id, spell)).isEqualTo(2);
        }

        @Test
        @DisplayName("Tapped minimum-cost source does not affect spells")
        void tappedMinimumCostSourceDoesNotAffectSpells() {
            Card trinisphere = new Card();
            trinisphere.setName("Trinisphere");
            trinisphere.setType(CardType.ARTIFACT);
            trinisphere.addStaticEffect(new MinimumSpellCostEffect(3));
            Permanent permanent = new Permanent(trinisphere);
            permanent.tap();
            gd.playerBattlefields.get(player1Id).add(permanent);

            Card spell = new Card();
            spell.setName("Lightning Bolt");
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{R}");

            assertThat(svc.getCastCostModifier(gd, player1Id, spell)).isZero();
        }

        @Test
        @DisplayName("Spell-self reduction is applied via the spell, not collected into the battlefield snapshot")
        void spellSelfReductionNotDoubleCountedInSnapshot() {
            // ReduceOwnCastCostEffect is an onSpellItself() effect: it lives on the
            // spell being cast, so it must NOT be picked up as a battlefield modifier (which would
            // double-count it), yet must still reduce the cost through the spell-self path.
            Card ownCreature = new Card();
            ownCreature.setName("Grizzly Bears");
            ownCreature.setType(CardType.CREATURE);
            gd.playerBattlefields.get(player1Id).add(new Permanent(ownCreature));

            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class))).thenReturn(true);

            Card blasphemousAct = new Card();
            blasphemousAct.setName("Blasphemous Act");
            blasphemousAct.setType(CardType.SORCERY);
            blasphemousAct.setManaCost("{8}{R}");
            blasphemousAct.addStaticEffect(new ReduceOwnCastCostEffect(
                    new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.ANY_PLAYER)));

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);

            // The spell's own effect is not a battlefield modifier.
            assertThat(snapshot.modifiers()).isEmpty();
            // But it is applied exactly once through the spell-self path: 1 creature → -1.
            assertThat(svc.getCastCostModifier(gd, player1Id, blasphemousAct, snapshot)).isEqualTo(-1);
        }

        @Test
        @DisplayName("Applies a conditional spell-self cost increase only during another player's turn")
        void conditionalSpellSelfCostIncreaseUsesActiveTurn() {
            Card spell = new Card();
            spell.setName("Hurkyl's Final Meditation");
            spell.setType(CardType.INSTANT);
            spell.addStaticEffect(new ConditionalEffect(
                    new NotControllerTurn(), ReduceOwnCastCostEffect.increase(new Fixed(3))));

            assertThat(svc.getCastCostModifier(gd, player1Id, spell)).isZero();

            gd.activePlayerId = player2Id;

            assertThat(svc.getCastCostModifier(gd, player1Id, spell)).isEqualTo(3);
        }

        @Test
        @DisplayName("One-off and snapshot-based computation agree")
        void oneOffAndSnapshotAgree() {
            Card taxCard = new Card();
            taxCard.setName("Thalia");
            taxCard.setType(CardType.CREATURE);
            taxCard.addStaticEffect(new IncreaseSpellCostEffect(new CardTypePredicate(CardType.INSTANT), 1,
                            CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player2Id).add(new Permanent(taxCard));
            evaluateCardTypePredicates();

            Card instant = new Card();
            instant.setName("Lightning Bolt");
            instant.setType(CardType.INSTANT);
            instant.setManaCost("{R}");

            var snapshot = svc.buildCostModifierSnapshot(gd, player1Id);
            assertThat(svc.getCastCostModifier(gd, player1Id, instant))
                    .isEqualTo(svc.getCastCostModifier(gd, player1Id, instant, snapshot));
        }
    }

    @Nested
    @DisplayName("Activated ability cost reductions")
    class ActivatedAbilityCostReductions {

        @Test
        @DisplayName("Equip cost reduction applies only to equip abilities")
        void equipCostReductionAppliesOnlyToEquipAbilities() {
            Card steelshaper = new Card();
            steelshaper.setName("Auriok Steelshaper");
            steelshaper.addStaticEffect(new ReduceEquipCostEffect(1));
            gd.playerBattlefields.get(player1Id).add(new Permanent(steelshaper));

            Permanent equipment = new Permanent(new Card());
            ActivatedAbility equipAbility = new EquipActivatedAbility("{2}");
            ActivatedAbility otherAbility = new com.github.laxika.magicalvibes.model.ActivatedAbility(
                    false, "{2}", List.of(), "Other ability");
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                    .thenReturn(true);

            assertThat(svc.getActivatedAbilityCostReduction(gd, player1Id, equipment, equipAbility))
                    .isEqualTo(1);
            assertThat(svc.getActivatedAbilityCostReduction(gd, player1Id, equipment, otherAbility))
                    .isZero();
        }

        @Test
        @DisplayName("Conditional equip cost reduction applies only when its condition is met")
        void conditionalEquipCostReductionChecksItsCondition() {
            Card nahiri = new Card();
            nahiri.addStaticEffect(new ConditionalEffect(
                    new ControllerTurn(), new ReduceEquipCostEffect(1)));
            gd.playerBattlefields.get(player1Id).add(new Permanent(nahiri));

            Permanent equipment = new Permanent(new Card());
            ActivatedAbility equipAbility = new EquipActivatedAbility("{2}");
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                    .thenReturn(true);

            assertThat(svc.getActivatedAbilityCostReduction(gd, player1Id, equipment, equipAbility))
                    .isEqualTo(1);

            gd.activePlayerId = player2Id;
            assertThat(svc.getActivatedAbilityCostReduction(gd, player1Id, equipment, equipAbility))
                    .isZero();
        }

        @Test
        @DisplayName("Symmetric activated-ability reductions are not counted as controller-scoped reductions")
        void symmetricReductionIsNotCountedTwice() {
            Card trainingGrounds = new Card();
            trainingGrounds.addStaticEffect(new ReduceActivatedAbilityCostEffect(
                    new PermanentIsCreaturePredicate(), 2));
            gd.playerBattlefields.get(player1Id).add(new Permanent(trainingGrounds));

            Permanent creature = new Permanent(new Card());
            ActivatedAbility ability = new com.github.laxika.magicalvibes.model.ActivatedAbility(
                    false, "{2}", List.of(), "Creature ability");
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                    .thenReturn(true);

            assertThat(svc.getActivatedAbilityCostReduction(gd, player1Id, creature, ability))
                    .isZero();
            assertThat(svc.getActivatedAbilityActivationCostReduction(gd, creature, ability))
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("A symmetric reduction can make an activated ability free")
        void symmetricReductionCanMakeAbilityFree() {
            Card reducer = new Card();
            reducer.addStaticEffect(new ReduceActivatedAbilityCostEffect(
                    new PermanentIsCreaturePredicate(), 2));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));

            Permanent creature = new Permanent(new Card());
            ActivatedAbility ability = new com.github.laxika.magicalvibes.model.ActivatedAbility(
                    false, "{2}", List.of(), "Creature ability");
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                    .thenReturn(true);

            assertThat(svc.getActivatedAbilityActivationCostReduction(gd, creature, ability, 1))
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("A reduction can require one mana to remain")
        void reductionCanRequireOneManaToRemain() {
            Card reducer = new Card();
            reducer.addStaticEffect(new ReduceActivatedAbilityCostEffect(
                    new PermanentIsCreaturePredicate(), 2, true, true));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));

            Permanent creature = new Permanent(new Card());
            ActivatedAbility ability = new com.github.laxika.magicalvibes.model.ActivatedAbility(
                    false, "{2}", List.of(), "Creature ability");
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                    .thenReturn(true);

            assertThat(svc.getActivatedAbilityActivationCostReduction(gd, creature, ability, 1))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("Dynamic symmetric activated-ability reductions use the reducing permanent")
        void dynamicSymmetricReductionUsesReducingPermanent() {
            Card reducer = new Card();
            reducer.addStaticEffect(new ReduceActivatedAbilityCostEffect(
                    new PermanentAllOfPredicate(List.of(
                            new PermanentIsCreaturePredicate(),
                            new PermanentControlledBySourceControllerPredicate())),
                    new SourcePower()));
            Permanent reducingPermanent = new Permanent(reducer);
            gd.playerBattlefields.get(player1Id).add(reducingPermanent);

            Permanent creature = new Permanent(new Card());
            ActivatedAbility ability = new com.github.laxika.magicalvibes.model.ActivatedAbility(
                    false, "{3}", List.of(), "Creature ability");
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                    .thenReturn(true);
            when(gameQueryService.getEffectivePower(gd, reducingPermanent)).thenReturn(2);

            assertThat(svc.getActivatedAbilityActivationCostReduction(gd, creature, ability))
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("Other-only equip cost reduction excludes the source Equipment")
        void otherOnlyEquipCostReductionExcludesSourceEquipment() {
            Card whip = new Card();
            whip.addStaticEffect(new ReduceEquipCostEffect(1, true));
            Permanent reducer = new Permanent(whip);
            gd.playerBattlefields.get(player1Id).add(reducer);

            Permanent otherEquipment = new Permanent(new Card());
            ActivatedAbility equipAbility = new EquipActivatedAbility("{2}");
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                    .thenAnswer(invocation -> {
                        Permanent candidate = invocation.getArgument(0);
                        FilterContext context = invocation.getArgument(2);
                        return candidate.getId().equals(otherEquipment.getId())
                                && reducer.getId().equals(context.sourcePermanentId());
                    });

            assertThat(svc.getActivatedAbilityCostReduction(
                    gd, player1Id, otherEquipment, equipAbility)).isEqualTo(1);
            assertThat(svc.getActivatedAbilityCostReduction(
                    gd, player1Id, reducer, equipAbility)).isZero();
        }

        @Test
        @DisplayName("Targeted Equipment ability reduction applies only to the reducing permanent")
        void targetedEquipmentAbilityCostReductionUsesChosenTarget() {
            Card aspirant = new Card();
            aspirant.addStaticEffect(new ReduceActivatedAbilityCostForTargetingSourceEffect(1));
            Permanent reducer = new Permanent(aspirant);
            gd.playerBattlefields.get(player1Id).add(reducer);

            Permanent equipment = new Permanent(new Card());
            ActivatedAbility ability = new EquipActivatedAbility("{1}");
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                    .thenReturn(true);

            assertThat(svc.getActivatedAbilityCostReduction(
                    gd, player1Id, equipment, ability, reducer.getId(), List.of()))
                    .isEqualTo(1);
            assertThat(svc.getActivatedAbilityCostReduction(
                    gd, player1Id, equipment, ability, UUID.randomUUID(), List.of()))
                    .isZero();
        }

        @Test
        @DisplayName("Attached-target Equip reduction follows the source Aura's attachment")
        void attachedTargetEquipReductionUsesSourceAttachment() {
            Card strongBack = new Card();
            strongBack.addStaticEffect(new ReduceEquipCostForTargetingAttachedPermanentEffect(3));
            Permanent reducer = new Permanent(strongBack);
            Permanent enchantedCreature = new Permanent(new Card());
            reducer.setAttachedTo(enchantedCreature.getId());
            gd.playerBattlefields.get(player1Id).add(reducer);

            Permanent equipment = new Permanent(new Card());
            ActivatedAbility equipAbility = new EquipActivatedAbility("{3}");
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                    .thenReturn(true);

            assertThat(svc.getActivatedAbilityCostReduction(
                    gd, player1Id, equipment, equipAbility, enchantedCreature.getId(), List.of()))
                    .isEqualTo(3);
            assertThat(svc.getActivatedAbilityCostReduction(
                    gd, player1Id, equipment, equipAbility, UUID.randomUUID(), List.of()))
                    .isZero();
        }
    }

    @Nested
    @DisplayName("Cycling ability cost reductions")
    class CyclingAbilityCostReductions {

        @Test
        @DisplayName("Uses only cycling reducers controlled by the activating player")
        void usesOnlyControllerCyclingReducers() {
            Card playerReducer = new Card();
            playerReducer.addStaticEffect(ModifyKeywordCostEffect.reduceYours(KeywordCost.CYCLING, 2));
            gd.playerBattlefields.get(player1Id).add(new Permanent(playerReducer));

            Card opponentReducer = new Card();
            opponentReducer.addStaticEffect(ModifyKeywordCostEffect.reduceYours(KeywordCost.CYCLING, 3));
            gd.playerBattlefields.get(player2Id).add(new Permanent(opponentReducer));

            assertThat(svc.getCyclingAbilityCostReduction(gd, player1Id)).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Ninjutsu ability cost reductions")
    class NinjutsuAbilityCostReductions {

        @Test
        @DisplayName("Uses only ninjutsu reducers controlled by the activating player")
        void usesOnlyControllerNinjutsuReducers() {
            Card playerReducer = new Card();
            playerReducer.addStaticEffect(ModifyKeywordCostEffect.reduceYours(KeywordCost.NINJUTSU, 2));
            gd.playerBattlefields.get(player1Id).add(new Permanent(playerReducer));

            Card opponentReducer = new Card();
            opponentReducer.addStaticEffect(ModifyKeywordCostEffect.reduceYours(KeywordCost.NINJUTSU, 3));
            gd.playerBattlefields.get(player2Id).add(new Permanent(opponentReducer));

            assertThat(svc.getNinjutsuAbilityCostReduction(gd, player1Id)).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("computeTargetBasedCostReduction")
    class TargetBasedCostReduction {

        @Test
        @DisplayName("Controlled-permanent reduction applies when first target is a matching controlled permanent")
        void controlledPermanentReductionApplies() {
            var predicate = new PermanentHasSubtypePredicate(CardSubtype.DINOSAUR);
            Card stomp = new Card();
            stomp.setName("Savage Stomp");
            stomp.setType(CardType.SORCERY);
            stomp.setManaCost("{2}{G}");
            stomp.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingPermanentEffect(predicate, 2, true));

            Card dinoCard = new Card();
            dinoCard.setName("Dinosaur");
            dinoCard.setType(CardType.CREATURE);
            Permanent dinosaur = new Permanent(dinoCard);
            gd.playerBattlefields.get(player1Id).add(dinosaur);

            when(gameQueryService.findPermanentById(gd, dinosaur.getId())).thenReturn(dinosaur);
            when(gameQueryService.findPermanentController(gd, dinosaur.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(dinosaur), eq(predicate), any(FilterContext.class))).thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, stomp, List.of(dinosaur.getId())))
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("Target-based increase applies when the first target matches")
        void targetBasedIncreaseApplies() {
            var predicate = new PermanentIsCreaturePredicate();
            Card spell = new Card();
            spell.addStaticEffect(ReduceOwnCastCostIfTargetingPermanentEffect.increaseIfTargeting(predicate, 3));

            Card creatureCard = new Card();
            creatureCard.setType(CardType.CREATURE);
            Permanent creature = new Permanent(creatureCard);
            gd.playerBattlefields.get(player2Id).add(creature);

            when(gameQueryService.findPermanentById(gd, creature.getId())).thenReturn(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, creature, predicate)).thenReturn(true);

            assertThat(svc.getTargetBasedCostIncrease(gd, spell, creature.getId(), null)).isEqualTo(3);
        }

        @Test
        @DisplayName("Controlled-permanent reduction does not apply when first target is an opponent's permanent")
        void controlledPermanentReductionDoesNotApplyToOpponentTarget() {
            var predicate = new PermanentHasSubtypePredicate(CardSubtype.DINOSAUR);
            Card stomp = new Card();
            stomp.setName("Savage Stomp");
            stomp.setType(CardType.SORCERY);
            stomp.setManaCost("{2}{G}");
            stomp.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingPermanentEffect(predicate, 2, true));

            Card bearCard = new Card();
            bearCard.setName("Bear");
            bearCard.setType(CardType.CREATURE);
            Permanent bear = new Permanent(bearCard);
            gd.playerBattlefields.get(player2Id).add(bear);

            when(gameQueryService.findPermanentById(gd, bear.getId())).thenReturn(bear);
            when(gameQueryService.findPermanentController(gd, bear.getId())).thenReturn(player2Id);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, stomp, List.of(bear.getId())))
                    .isZero();
        }

        @Test
        @DisplayName("Any-permanent reduction applies when first target matches the predicate")
        void anyPermanentReductionApplies() {
            var predicate = new com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate();
            Card response = new Card();
            response.setName("Ajani's Response");
            response.setType(CardType.INSTANT);
            response.setManaCost("{4}{W}");
            response.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingPermanentEffect(predicate, 3));

            Card bearCard = new Card();
            bearCard.setName("Bear");
            bearCard.setType(CardType.CREATURE);
            Permanent tappedBear = new Permanent(bearCard);
            tappedBear.tap();
            gd.playerBattlefields.get(player2Id).add(tappedBear);

            when(gameQueryService.findPermanentById(gd, tappedBear.getId())).thenReturn(tappedBear);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(tappedBear), eq(predicate), any(FilterContext.class))).thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, response, List.of(tappedBear.getId())))
                    .isEqualTo(3);
        }

        @Test
        @DisplayName("Indexed reduction applies when a later target matches")
        void indexedPermanentReductionApplies() {
            var predicate = new PermanentColorInPredicate(Set.of(CardColor.BLUE));
            Card mark = new Card();
            mark.setName("Hunter's Mark");
            mark.setType(CardType.INSTANT);
            mark.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingPermanentEffect(
                            predicate, 3, false, 1));

            Permanent source = new Permanent(new Card());
            Permanent blueTarget = new Permanent(new Card());

            when(gameQueryService.findPermanentById(gd, blueTarget.getId())).thenReturn(blueTarget);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(blueTarget), eq(predicate), any(FilterContext.class))).thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(
                    gd, player1Id, mark, List.of(source.getId(), blueTarget.getId())))
                    .isEqualTo(3);
        }

        @Test
        @DisplayName("Battlefield permanent reduction applies to any spell targeting a matching permanent")
        void battlefieldPermanentReductionApplies() {
            var predicate = new PermanentIsCreaturePredicate();
            Card killian = new Card();
            killian.setName("Killian, Ink Duelist");
            killian.setType(CardType.CREATURE);
            killian.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingPermanentEffect(
                            predicate, 2));
            gd.playerBattlefields.get(player1Id).add(new Permanent(killian));

            Card spell = new Card();
            spell.setName("Target Spell");
            spell.setType(CardType.INSTANT);
            Card bearCard = new Card();
            bearCard.setName("Bear");
            bearCard.setType(CardType.CREATURE);
            Permanent bear = new Permanent(bearCard);
            gd.playerBattlefields.get(player2Id).add(bear);

            when(gameQueryService.findPermanentById(gd, bear.getId())).thenReturn(bear);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(bear), eq(predicate), any(FilterContext.class))).thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, spell, List.of(bear.getId())))
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("Battlefield source-relative reduction applies only to the source permanent")
        void battlefieldSourceRelativeReductionAppliesOnlyToSource() {
            var predicate = new PermanentIsSourcePermanentPredicate();
            Card sourceCard = new Card();
            sourceCard.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingPermanentEffect(
                            predicate, 2, true));
            Permanent source = new Permanent(sourceCard);
            Permanent other = new Permanent(new Card());
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerBattlefields.get(player1Id).add(other);

            Card spell = new Card();
            when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
            when(gameQueryService.findPermanentById(gd, other.getId())).thenReturn(other);
            when(gameQueryService.findPermanentController(gd, source.getId())).thenReturn(player1Id);
            when(gameQueryService.findPermanentController(gd, other.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), eq(predicate), any(FilterContext.class)))
                    .thenAnswer(invocation -> {
                        Permanent candidate = invocation.getArgument(0);
                        FilterContext context = invocation.getArgument(2);
                        return context.sourcePermanentSnapshot() != null
                                && context.sourcePermanentSnapshot().getId().equals(candidate.getId());
                    });

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, spell, List.of(source.getId())))
                    .isEqualTo(2);
            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, spell, List.of(other.getId())))
                    .isZero();
        }

        @Test
        @DisplayName("Stack-entry reduction applies when first target is a matching spell on the stack")
        void stackEntryReductionApplies() {
            var predicate = new com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate(
                    Set.of(com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL,
                            com.github.laxika.magicalvibes.model.StackEntryType.SORCERY_SPELL));
            Card brushOff = new Card();
            brushOff.setName("Brush Off");
            brushOff.setType(CardType.INSTANT);
            brushOff.setManaCost("{2}{U}{U}");
            brushOff.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingStackEntryEffect(predicate, 2));

            Card targetInstant = new Card();
            targetInstant.setName("Target Bolt");
            targetInstant.setType(CardType.INSTANT);
            var targetEntry = new com.github.laxika.magicalvibes.model.StackEntry(
                    com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL,
                    targetInstant, player2Id, "Target Bolt", List.of(), 0, null, null);
            gd.stack.add(targetEntry);

            when(gameQueryService.findStackEntryByCardId(gd, targetInstant.getId())).thenReturn(targetEntry);
            when(targetLegalityService.matchesStackEntryPredicate(gd, targetEntry, predicate, player1Id))
                    .thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, brushOff, List.of(targetInstant.getId())))
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("Stack-entry reduction evaluates predicates against the game state")
        void stackEntryReductionUsesTargetAwarePredicateEvaluation() {
            var predicate = new StackEntryTargetsPermanentPredicate(new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(),
                    new PermanentPowerAtLeastPredicate(7),
                    new PermanentControlledBySourceControllerPredicate())));
            Card notOfThisWorld = new Card();
            notOfThisWorld.setName("Not of This World");
            notOfThisWorld.setType(CardType.INSTANT);
            notOfThisWorld.setManaCost("{7}");
            notOfThisWorld.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingStackEntryEffect(
                            predicate, 7));

            Card targetSpell = new Card();
            targetSpell.setName("Target Spell");
            targetSpell.setType(CardType.INSTANT);
            UUID targetId = UUID.randomUUID();
            var targetEntry = new com.github.laxika.magicalvibes.model.StackEntry(
                    com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL,
                    targetSpell, player2Id, "Target Spell", List.of(), 0, targetId, Map.of());
            gd.stack.add(targetEntry);

            when(gameQueryService.findStackEntryByCardId(gd, targetSpell.getId())).thenReturn(targetEntry);
            when(targetLegalityService.matchesStackEntryPredicate(gd, targetEntry, predicate, player1Id))
                    .thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(
                    gd, player1Id, notOfThisWorld, List.of(targetSpell.getId())))
                    .isEqualTo(7);
        }

        @Test
        @DisplayName("No reduction with empty target list")
        void noReductionWithoutTargets() {
            Card stomp = new Card();
            stomp.setName("Savage Stomp");
            stomp.setType(CardType.SORCERY);
            stomp.setManaCost("{2}{G}");
            stomp.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostIfTargetingPermanentEffect(
                            new PermanentHasSubtypePredicate(CardSubtype.DINOSAUR), 2, true));

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, stomp, List.of())).isZero();
        }

        @Test
        @DisplayName("Per-target reduction counts each targeted creature once, even when targeted more than once")
        void perTargetReductionCountsEachTargetedCreatureOnce() {
            Card thaumaturge = new Card();
            thaumaturge.setName("Battlefield Thaumaturge");
            thaumaturge.setType(CardType.CREATURE);
            thaumaturge.addStaticEffect(new ModifyCastCostPerTargetEffect(
                    -1, CostModificationScope.SELF, new PermanentIsCreaturePredicate(), null));
            gd.playerBattlefields.get(player1Id).add(new Permanent(thaumaturge));

            Card spell = new Card();
            spell.setName("Target Spell");
            spell.setType(CardType.INSTANT);

            Card bearCard = new Card();
            bearCard.setName("Bear");
            bearCard.setType(CardType.CREATURE);
            Permanent bear = new Permanent(bearCard);
            Permanent otherBear = new Permanent(bearCard);

            when(gameQueryService.findPermanentById(gd, bear.getId())).thenReturn(bear);
            when(gameQueryService.findPermanentById(gd, otherBear.getId())).thenReturn(otherBear);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    gd, bear, new PermanentIsCreaturePredicate())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    gd, otherBear, new PermanentIsCreaturePredicate())).thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(
                    gd, player1Id, spell, List.of(bear.getId(), bear.getId())))
                    .isEqualTo(1);
            assertThat(svc.computeTargetBasedCostReduction(
                    gd, player1Id, spell, List.of(bear.getId(), otherBear.getId())))
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("Target-count reduction counts each targeted object once, not each use of the word target")
        void targetCountReductionCountsEachTargetedObjectOnce() {
            Card hinata = new Card();
            hinata.addStaticEffect(new ModifyCastCostPerTargetEffect(-1, CostModificationScope.SELF, null, null));
            gd.playerBattlefields.get(player1Id).add(new Permanent(hinata));

            Card spell = new Card();
            UUID targetId = UUID.randomUUID();

            assertThat(svc.computeTargetBasedCostReduction(
                    gd, player1Id, spell, List.of(targetId, targetId))).isEqualTo(1);
            assertThat(svc.computeTargetBasedCostReduction(
                    gd, player1Id, spell, List.of(targetId, UUID.randomUUID()))).isEqualTo(2);
        }

        @Test
        @DisplayName("Graveyard-card reduction applies when the first target matches")
        void graveyardCardReductionApplies() {
            var predicate = new CardTypePredicate(CardType.CREATURE);
            Card spell = new Card();
            spell.addStaticEffect(new ReduceOwnCastCostIfTargetingGraveyardCardEffect(predicate, 3));

            Card creature = new Card();
            creature.setType(CardType.CREATURE);
            gd.playerGraveyards.get(player1Id).add(creature);

            when(gameQueryService.findCardInGraveyardById(gd, creature.getId())).thenReturn(creature);
            when(gameQueryService.findGraveyardOwnerById(gd, creature.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesCardPredicate(
                    creature, predicate, spell.getId(), gd, player1Id)).thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, spell, List.of(creature.getId())))
                    .isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("getTargetingSubtypeTax")
    class TargetingSubtypeTax {

        @Test
        @DisplayName("Applies tax when opponent targets a matching controlled permanent")
        void appliesTaxForMatchingTarget() {
            var predicate = new PermanentHasSubtypePredicate(CardSubtype.MERFOLK);

            Card kopala = new Card();
            kopala.setName("Kopala, Warden of Waves");
            kopala.setType(CardType.CREATURE);
            kopala.addStaticEffect(new IncreaseOpponentCostForTargetingControlledPermanentEffect(predicate, 2));
            gd.playerBattlefields.get(player1Id).add(new Permanent(kopala));

            Card merfolk = new Card();
            merfolk.setName("Merfolk");
            merfolk.setType(CardType.CREATURE);
            Permanent merfolkPermanent = new Permanent(merfolk);
            gd.playerBattlefields.get(player1Id).add(merfolkPermanent);

            when(gameQueryService.findPermanentById(gd, merfolkPermanent.getId())).thenReturn(merfolkPermanent);
            when(gameQueryService.findPermanentController(gd, merfolkPermanent.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(merfolkPermanent), eq(predicate), any(FilterContext.class))).thenReturn(true);

            assertThat(svc.getTargetingSubtypeTax(gd, player2Id, merfolkPermanent.getId(), null)).isEqualTo(2);
        }

        @Test
        @DisplayName("No tax when target does not match predicate")
        void noTaxWhenTargetDoesNotMatch() {
            var predicate = new PermanentHasSubtypePredicate(CardSubtype.MERFOLK);

            Card kopala = new Card();
            kopala.setName("Kopala, Warden of Waves");
            kopala.setType(CardType.CREATURE);
            kopala.addStaticEffect(new IncreaseOpponentCostForTargetingControlledPermanentEffect(predicate, 2));
            gd.playerBattlefields.get(player1Id).add(new Permanent(kopala));

            Card bear = new Card();
            bear.setName("Grizzly Bears");
            bear.setType(CardType.CREATURE);
            Permanent bearPermanent = new Permanent(bear);
            gd.playerBattlefields.get(player1Id).add(bearPermanent);

            when(gameQueryService.findPermanentById(gd, bearPermanent.getId())).thenReturn(bearPermanent);
            when(gameQueryService.findPermanentController(gd, bearPermanent.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(bearPermanent), eq(predicate), any(FilterContext.class))).thenReturn(false);

            assertThat(svc.getTargetingSubtypeTax(gd, player2Id, bearPermanent.getId(), null)).isZero();
        }

        @Test
        @DisplayName("No tax when caster controls the taxing permanent")
        void noTaxWhenCasterControlsTaxSource() {
            var predicate = new PermanentHasSubtypePredicate(CardSubtype.MERFOLK);

            Card kopala = new Card();
            kopala.setName("Kopala, Warden of Waves");
            kopala.setType(CardType.CREATURE);
            kopala.addStaticEffect(new IncreaseOpponentCostForTargetingControlledPermanentEffect(predicate, 2));
            gd.playerBattlefields.get(player1Id).add(new Permanent(kopala));

            Card merfolk = new Card();
            merfolk.setName("Merfolk");
            merfolk.setType(CardType.CREATURE);
            Permanent merfolkPermanent = new Permanent(merfolk);
            gd.playerBattlefields.get(player1Id).add(merfolkPermanent);

            assertThat(svc.getTargetingSubtypeTax(gd, player1Id, merfolkPermanent.getId(), null)).isZero();
        }

        @Test
        @DisplayName("Source-relative predicate matches only the taxing permanent and only taxes spells when configured")
        void sourceRelativePredicateAndSpellOnlyScope() {
            var predicate = new PermanentIsSourcePermanentPredicate();
            Card boreal = new Card();
            boreal.addStaticEffect(new IncreaseOpponentCostForTargetingControlledPermanentEffect(predicate, 2, false));
            Permanent source = new Permanent(boreal);
            Permanent other = new Permanent(new Card());
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerBattlefields.get(player1Id).add(other);

            when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
            when(gameQueryService.findPermanentById(gd, other.getId())).thenReturn(other);
            when(gameQueryService.findPermanentController(gd, source.getId())).thenReturn(player1Id);
            when(gameQueryService.findPermanentController(gd, other.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), eq(predicate), any(FilterContext.class)))
                    .thenAnswer(invocation -> {
                        Permanent candidate = invocation.getArgument(0);
                        FilterContext context = invocation.getArgument(2);
                        return context.sourcePermanentSnapshot().getId().equals(candidate.getId());
                    });

            assertThat(svc.getTargetingSubtypeTax(gd, player2Id, source.getId(), null, false)).isEqualTo(2);
            assertThat(svc.getTargetingSubtypeTax(gd, player2Id, other.getId(), null, false)).isZero();
            assertThat(svc.getTargetingSubtypeTax(gd, player2Id, source.getId(), null, true)).isZero();
        }
    }

    @Test
    @DisplayName("Spell targeting a source permanent can receive its opponent cost reduction")
    void targetingSpellCostModifierIncludesOpponentReduction() {
        var predicate = new PermanentIsSourcePermanentPredicate();
        Card witch = new Card();
        witch.addStaticEffect(new ReduceOpponentCostForTargetingControlledPermanentEffect(predicate, 1));
        Permanent source = new Permanent(witch);
        gd.playerBattlefields.get(player1Id).add(source);

        when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
        when(gameQueryService.findPermanentController(gd, source.getId())).thenReturn(player1Id);
        when(predicateEvaluationService.matchesPermanentPredicate(
                eq(source), eq(predicate), any(FilterContext.class))).thenReturn(true);

        assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, source.getId(), null)).isEqualTo(-1);
    }

    @Test
    @DisplayName("Opponent target-count tax applies once per target and not to the controller")
    void targetingSpellCostModifierIncludesOpponentTargetCountTax() {
        Card hinata = new Card();
        hinata.addStaticEffect(new ModifyCastCostPerTargetEffect(1, CostModificationScope.OPPONENT, null, null));
        gd.playerBattlefields.get(player1Id).add(new Permanent(hinata));
        List<UUID> targetIds = List.of(UUID.randomUUID(), UUID.randomUUID());

        assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, null, null, targetIds)).isEqualTo(2);
        assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, null, null, targetIds)).isZero();
    }

    @Test
    @DisplayName("Targeted cost reduction applies once to targeted spells")
    void targetingSpellCostModifierIncludesTargetedReduction() {
        Card highTroller = new Card();
        highTroller.addStaticEffect(new ReduceTargetedCostEffect(2));
        gd.playerBattlefields.get(player1Id).add(new Permanent(highTroller));
        List<UUID> targetIds = List.of(UUID.randomUUID(), UUID.randomUUID());

        assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, null, null, targetIds)).isEqualTo(-2);
        assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, null, null, List.of())).isZero();
    }

    @Test
    @DisplayName("Targeted cost reduction applies to targeted activated abilities")
    void activationCostModifierIncludesTargetedReduction() {
        Card highTroller = new Card();
        highTroller.addStaticEffect(new ReduceTargetedCostEffect(2));
        gd.playerBattlefields.get(player1Id).add(new Permanent(highTroller));

        Permanent source = new Permanent(new Card());
        ActivatedAbility ability = new ActivatedAbility(false, "{2}", List.of(), "Targeted ability");

        when(predicateEvaluationService.matchesPermanentPredicate(
                any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                .thenReturn(true);

        assertThat(svc.getActivatedAbilityActivationCostReduction(
                gd, source, ability, player2Id, List.of())).isEqualTo(2);
        assertThat(svc.getActivatedAbilityActivationCostReduction(
                gd, source, ability, null, List.of())).isZero();
    }

    @Test
    @DisplayName("Spell-self targeting cost increase applies to a matching first target")
    void targetingSpellCostModifierIncludesSpellSelfIncrease() {
        var predicate = new PermanentHasSubtypePredicate(CardSubtype.DRAGON);
        Card spell = new Card();
        spell.addStaticEffect(ReduceOwnCastCostIfTargetingPermanentEffect.increaseIfTargeting(predicate, 2));
        Permanent dragon = new Permanent(new Card());

        when(gameQueryService.findPermanentById(gd, dragon.getId())).thenReturn(dragon);
        when(predicateEvaluationService.matchesPermanentPredicate(gd, dragon, predicate)).thenReturn(true);

        assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, spell, dragon.getId(), null)).isEqualTo(2);
    }

    @Test
    @DisplayName("Spell targeting an enchanted player receives the Aura controller's reduction")
    void enchantedPlayerTargetReductionApplies() {
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        Card curse = new Card();
        curse.addStaticEffect(new ReduceOwnCastCostIfTargetingEnchantedPlayerEffect(1));
        Permanent aura = new Permanent(curse);
        aura.setAttachedTo(player2Id);
        gd.playerBattlefields.get(player1Id).add(aura);

        assertThat(svc.computeTargetBasedCostReduction(
                gd, player1Id, new Card(), List.of(player2Id))).isEqualTo(1);
    }

    @Test
    @DisplayName("Aura spell reduction follows the source Aura's attachment")
    void auraSpellTargetReductionUsesSourceAttachment() {
        Card strongBack = new Card();
        strongBack.addStaticEffect(new ReduceAuraCastCostForTargetingAttachedPermanentEffect(3));
        Permanent reducer = new Permanent(strongBack);
        Permanent enchantedCreature = new Permanent(new Card());
        reducer.setAttachedTo(enchantedCreature.getId());
        gd.playerBattlefields.get(player1Id).add(reducer);

        Card aura = new Card();
        aura.setSubtypes(List.of(CardSubtype.AURA));
        Card nonAura = new Card();

        assertThat(svc.computeTargetBasedCostReduction(
                gd, player1Id, aura, List.of(enchantedCreature.getId()))).isEqualTo(3);
        assertThat(svc.computeTargetBasedCostReduction(
                gd, player1Id, aura, List.of(UUID.randomUUID()))).isZero();
        assertThat(svc.computeTargetBasedCostReduction(
                gd, player1Id, nonAura, List.of(enchantedCreature.getId()))).isZero();
    }

    @Nested
    @DisplayName("getTargetingStackEntryTax")
    class TargetingStackEntryTax {

        @Test
        @DisplayName("Applies the tax carried by a targeted spell on the stack")
        void appliesTaxForTargetedSpell() {
            Card torch = new Card();
            torch.setName("Kaervek's Torch");
            torch.setType(CardType.SORCERY);
            torch.addStaticEffect(new IncreaseCostOfSpellsTargetingThisSpellEffect(2));

            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, torch, player1Id,
                    torch.getName(), List.of(), 1, List.of());
            when(gameQueryService.findStackEntryByCardId(gd, torch.getId())).thenReturn(entry);

            assertThat(svc.getTargetingStackEntryTax(gd, torch.getId(), null)).isEqualTo(2);
        }

        @Test
        @DisplayName("No tax when the targeted spell carries no such effect")
        void noTaxWithoutEffect() {
            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);

            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, bolt, player1Id,
                    bolt.getName(), List.of(), 0, List.of());
            when(gameQueryService.findStackEntryByCardId(gd, bolt.getId())).thenReturn(entry);

            assertThat(svc.getTargetingStackEntryTax(gd, bolt.getId(), null)).isZero();
        }

        @Test
        @DisplayName("No tax when the target is not a stack entry")
        void noTaxWhenTargetNotOnStack() {
            UUID someId = UUID.randomUUID();
            when(gameQueryService.findStackEntryByCardId(gd, someId)).thenReturn(null);

            assertThat(svc.getTargetingStackEntryTax(gd, someId, null)).isZero();
        }
    }

    @Test
    @DisplayName("Flashback sacrifice cost is payable only with enough matching permanents")
    void flashbackSacrificeCostIsPayableWithEnoughMatchingPermanents() {
        FlashbackCast flashback = new FlashbackCast(List.of(
                new SacrificePermanentsCost(3, new PermanentIsCreaturePredicate())));
        Permanent first = new Permanent(flashbackCreature("Bear 1"));
        Permanent second = new Permanent(flashbackCreature("Bear 2"));
        Permanent third = new Permanent(flashbackCreature("Bear 3"));
        gd.playerBattlefields.get(player1Id).addAll(List.of(first, second, third));
        when(predicateEvaluationService.matchesPermanentPredicate(
                any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                .thenReturn(true);

        assertThat(svc.canPayFlashbackPermanentCosts(gd, player1Id, flashback)).isTrue();

        gd.playerBattlefields.get(player1Id).remove(third);
        assertThat(svc.canPayFlashbackPermanentCosts(gd, player1Id, flashback)).isFalse();
    }

    @Test
    @DisplayName("Flashback discard-X cost is supported")
    void flashbackDiscardXCostIsSupported() {
        FlashbackCast flashback = new FlashbackCast(List.of(new DiscardXCardsCastingCost()));

        assertThat(svc.canPayFlashbackPermanentCosts(gd, player1Id, flashback)).isTrue();
    }

    private Card flashbackCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return card;
    }

    @Test
    void warpAlternativeSelectionHonorsSourceZone() {
        Card source = new Card();
        source.addStaticEffect(AlternativeCostForSpellsEffect.warp("{2}{R}", new CardTruePredicate()));
        gd.playerBattlefields.get(player1Id).add(new Permanent(source));

        Card spell = new Card();
        spell.setManaCost("{6}");
        ManaPool pool = new ManaPool();
        pool.add(ManaColor.RED);
        pool.add(ManaColor.COLORLESS, 2);
        when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), eq(gd), eq(player1Id))).thenReturn(true);

        var handSelection = svc.findAffordableAlternativeCostSelection(
                gd, player1Id, spell, pool, 0, Zone.HAND);
        assertThat(handSelection).isNotNull();
        assertThat(handSelection.manaCost()).isEqualTo("{2}{R}");
        assertThat(handSelection.castsWithWarp()).isTrue();
        assertThat(svc.findAffordableAlternativeCostSelection(
                gd, player1Id, spell, pool, 0, Zone.EXILE)).isNull();
    }

    @Nested
    @DisplayName("canPayAdditionalSpellCosts — non-mana additional cost satisfiability")
    class CanPayAdditionalSpellCostsTests {

        private Card spellWith(com.github.laxika.magicalvibes.model.effect.CostEffect... costs) {
            Card card = new Card();
            card.setName("Spell");
            card.setType(CardType.SORCERY);
            for (com.github.laxika.magicalvibes.model.effect.CostEffect cost : costs) {
                card.addCastingCost(cost);
            }
            return card;
        }

        private Card graveyardCard(String name, CardType type) {
            Card c = new Card();
            c.setName(name);
            c.setType(type);
            return c;
        }

        @Test
        @DisplayName("No additional costs → always payable")
        void noAdditionalCosts() {
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spellWith())).isTrue();
        }

        @Test
        @DisplayName("Sacrifice-a-creature cost — false with no creature, true with one")
        void sacrificeCreatureCost() {
            Card spell = spellWith(SacrificePermanentCost.creature());
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            Permanent creature = new Permanent(graveyardCard("Bear", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("Sacrifice-a-creature cost — false while players can't sacrifice creatures for costs")
        void sacrificeCreatureCostBlockedByRestriction() {
            Card spell = spellWith(SacrificePermanentCost.creature());
            Permanent creature = new Permanent(graveyardCard("Bear", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);
            when(gameQueryService.canSacrificePermanentForCosts(gd, creature)).thenReturn(false);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();
        }

        @Test
        void sacrificePermanentUsesSpecificRestrictionWhenLifePaymentsAreProhibited() {
            var filter = new PermanentIsCreaturePredicate();
            Card spell = spellWith(new SacrificePermanentCost(filter, "a creature"));
            Permanent creature = new Permanent(graveyardCard("Land creature", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            lenient().when(gameQueryService.canPayLifeForCosts(gd)).thenReturn(false);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, creature, filter)).thenReturn(true);
            when(gameQueryService.canSacrificePermanentForCosts(gd, creature)).thenReturn(true);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();

            when(gameQueryService.canSacrificePermanentForCosts(gd, creature)).thenReturn(false);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();
        }

        @Test
        @DisplayName("Sacrifice a creature or pay {3}{B} — true with creature, or with enough mana for combined cost")
        void sacrificePermanentOrPayManaCost() {
            Card spell = spellWith(com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(
                    new SacrificePermanentCost(new PermanentIsCreaturePredicate(), "a creature"),
                    new com.github.laxika.magicalvibes.model.effect.PayManaCost("{3}{B}")));
            spell.setManaCost("{B}");
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerManaPools.get(player1Id).add(ManaColor.BLACK, 5);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();

            gd.playerManaPools.get(player1Id).clear();
            Permanent creature = new Permanent(graveyardCard("Bear", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(gd), eq(creature), any(PermanentIsCreaturePredicate.class))).thenReturn(true);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("Discard a card or pay {5} — true with another hand card, or with enough mana for combined cost")
        void discardCardOrPayManaCost() {
            Card spell = spellWith(com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(
                    new DiscardCardTypeCost(null, null),
                    new com.github.laxika.magicalvibes.model.effect.PayManaCost("{5}")));
            spell.setManaCost("{R}");
            gd.playerHands.get(player1Id).add(spell);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
            gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 5);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();

            gd.playerManaPools.get(player1Id).clear();
            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("Discard a card or pay 3 life — true with enough life or another hand card")
        void discardCardOrPayLifeCost() {
            Card spell = spellWith(com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(
                    new DiscardCardTypeCost(null, null), new PayLifeCost(3)));
            gd.playerHands.get(player1Id).add(spell);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();

            gd.playerLifeTotals.put(player1Id, 2);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("Sacrifice a creature, discard a card, or pay 4 life — true for any of its three options")
        void sacrificeCreatureOrDiscardCardOrPayLifeCost() {
            Card spell = spellWith(com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(SacrificePermanentCost.creature(),
                    new DiscardCardTypeCost(null, null), new PayLifeCost(4)));
            gd.playerHands.get(player1Id).add(spell);
            gd.playerLifeTotals.put(player1Id, 3);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerLifeTotals.put(player1Id, 4);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();

            gd.playerLifeTotals.put(player1Id, 3);
            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();

            gd.playerHands.get(player1Id).clear();
            Permanent creature = new Permanent(graveyardCard("Fodder", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("SacrificePermanentCost (artifact) — false with no artifact, true with one")
        void sacrificeArtifactCost() {
            var filter = new com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate();
            Card spell = spellWith(new SacrificePermanentCost(filter, "an artifact", false));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            Permanent artifact = new Permanent(graveyardCard("Trinket", CardType.ARTIFACT));
            gd.playerBattlefields.get(player1Id).add(artifact);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, artifact, filter)).thenReturn(true);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("Sacrifice two lands — false with one sacrificeable land, true with two")
        void sacrificeSeveralPermanentsCost() {
            var filter = new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate();
            Card spell = spellWith(SacrificePermanentCost.of(2, filter));
            Permanent first = new Permanent(graveyardCard("Forest", CardType.LAND));
            gd.playerBattlefields.get(player1Id).add(first);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, first, filter)).thenReturn(true);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            Permanent second = new Permanent(graveyardCard("Island", CardType.LAND));
            gd.playerBattlefields.get(player1Id).add(second);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, second, filter)).thenReturn(true);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("SacrificePermanentCost — uses the predicate to find a matching sacrifice")
        void sacrificePermanentCost() {
            var filter = new com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate();
            Card spell = spellWith(new SacrificePermanentCost(filter, "a creature"));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            Permanent perm = new Permanent(graveyardCard("Bear", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(perm);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, perm, filter)).thenReturn(true);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("ExileCardsFromGraveyardCost — needs N cards of the required type")
        void exileNCardsFromGraveyardCost() {
            Card spell = spellWith(new ExileCardsFromGraveyardCost(2, CardType.CREATURE));
            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bolt", CardType.INSTANT));
            // Only one creature card — not enough
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerGraveyards.get(player1Id).add(graveyardCard("Elf", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("ExileCardFromGraveyardCost — needs a matching card in graveyard")
        void exileCardFromGraveyardCost() {
            Card spell = spellWith(new ExileCardFromGraveyardCost(CardType.CREATURE));
            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bolt", CardType.INSTANT));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("An X graveyard exile cost needs a non-empty graveyard")
        void exileXCardsFromGraveyardCost() {
            Card spell = spellWith(ExileCardsFromGraveyardCost.x());
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bolt", CardType.INSTANT));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("An any-number graveyard exile cost is payable with an empty graveyard")
        void exileAnyNumberOfCardsFromGraveyardCost() {
            Card spell = spellWith(ExileCardsFromGraveyardCost.anyNumber(
                    new com.github.laxika.magicalvibes.model.filter.CardTypePredicate(CardType.CREATURE), 2));

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("DelveCost is payable with zero cards and capped by generic mana")
        void delveCost() {
            Card spell = spellWith(new DelveCost());
            spell.setManaCost("{6}{U}{U}");
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();

            for (int i = 0; i < 8; i++) {
                gd.playerGraveyards.get(player1Id).add(graveyardCard("Card " + i, CardType.INSTANT));
            }
            assertThat(svc.maximumDelveReduction(gd, player1Id, spell, 0, 0)).isEqualTo(6);
        }

        @Test
        @DisplayName("DiscardCardTypeCost — needs a card in hand other than the spell itself")
        void discardCardTypeCost() {
            Card spell = spellWith(new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null));
            gd.playerHands.get(player1Id).add(spell);
            // Only the spell itself in hand — it is on the stack when costs are paid, so it
            // can never be its own discard.
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("DiscardRandomCardCost — needs another card in hand")
        void discardRandomCardCost() {
            Card spell = spellWith(new com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost());
            gd.playerHands.get(player1Id).add(spell);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("DiscardCardTypeCost — predicate must match some other hand card")
        void discardCardTypeCostPredicate() {
            var predicate = new CardTypePredicate(CardType.LAND);
            Card spell = spellWith(new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(predicate, "land"));
            gd.playerHands.get(player1Id).add(spell);
            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));

            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any()))
                    .thenAnswer(inv -> ((Card) inv.getArgument(0)).hasType(CardType.LAND));

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerHands.get(player1Id).add(graveyardCard("Mountain", CardType.LAND));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }

        @Test
        @DisplayName("validDiscardCostIndices excludes the spell itself and non-matching cards")
        void validDiscardCostIndicesExcludesSpellAndNonMatching() {
            var predicate = new CardTypePredicate(CardType.LAND);
            var cost = new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(predicate, "land");
            Card spell = spellWith(cost);
            gd.playerHands.get(player1Id).add(graveyardCard("Mountain", CardType.LAND));
            gd.playerHands.get(player1Id).add(spell);
            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            gd.playerHands.get(player1Id).add(graveyardCard("Island", CardType.LAND));

            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any()))
                    .thenAnswer(inv -> ((Card) inv.getArgument(0)).hasType(CardType.LAND));

            assertThat(svc.validDiscardCostIndices(gd, player1Id, spell)).containsExactly(0, 3);
        }

        @Test
        @DisplayName("validDiscardCostIndices is null for a spell with no discard cost")
        void validDiscardCostIndicesNullWithoutCost() {
            Card spell = spellWith();
            gd.playerHands.get(player1Id).add(spell);
            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));

            assertThat(svc.validDiscardCostIndices(gd, player1Id, spell)).isNull();
        }

        @Test
        @DisplayName("Every additional cost must be satisfiable — one unmet fails the whole check")
        void allCostsMustBeMet() {
            Card spell = spellWith(SacrificePermanentCost.creature(), ExileCardsFromGraveyardCost.x());
            Permanent creature = new Permanent(graveyardCard("Bear", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);
            // Sacrifice is payable but the graveyard is empty → overall false
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isFalse();

            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bolt", CardType.INSTANT));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell)).isTrue();
        }
    }

    @Nested
    @DisplayName("canPayAlternateHandCast")
    class CanPayAlternateHandCast {

        private final Card card = new Card();
        private final HandAlternativeCost printedFive = HandAlternativeCost.printed(
                new AlternateHandCast(List.of(new ManaCastingCost("{5}"))));
        private final HandAlternativeCost perpetualRed = HandAlternativeCost.perpetual(0, new GrantedAlternateCast(
                new AlternateHandCast(List.of(new ManaCastingCost("{R}"))), false));

        @Test
        @DisplayName("A card can be cast for an alternative cost when any one of its alternative costs can be paid")
        void payableWhenAnyAlternativeCostIs() {
            when(gameQueryService.handAlternativeCosts(gd, player1Id, card, null))
                    .thenReturn(List.of(printedFive, perpetualRed));
            gd.playerManaPools.get(player1Id).add(ManaColor.RED);

            assertThat(svc.canPayAlternateHandCast(gd, player1Id, card)).isTrue();
            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, printedFive)).isFalse();
            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, perpetualRed)).isTrue();
        }

        @Test
        @DisplayName("A card can't be cast for an alternative cost when none of its alternative costs can be paid")
        void notPayableWhenNoAlternativeCostIs() {
            when(gameQueryService.handAlternativeCosts(gd, player1Id, card, null))
                    .thenReturn(List.of(printedFive, perpetualRed));
            gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 4);

            assertThat(svc.canPayAlternateHandCast(gd, player1Id, card)).isFalse();
        }
    }
}
