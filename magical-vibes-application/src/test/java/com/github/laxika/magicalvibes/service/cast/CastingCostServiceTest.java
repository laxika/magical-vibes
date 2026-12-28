package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.GrantedAlternateCast;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DiscardXCardsCastingCost;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LifeCastingCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.SpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ReduceActivationCostEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseActivationCostEffect;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.MaxSpeed;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.IncreaseCostOfSpellsTargetingThisSpellEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseOpponentCostForTargetingControlledPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseSpellCostEffect;
import com.github.laxika.magicalvibes.model.effect.KeywordCost;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.filter.PlayerEnchantedBySourcePredicate;
import com.github.laxika.magicalvibes.model.effect.ModifyKeywordCostEffect;
import com.github.laxika.magicalvibes.model.effect.MinimumSpellCostEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyCastCostForCardsDrawnThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceNonHandSpellCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceActivatedAbilityCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceEquipCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyOwnCastCostForTargetingEffect;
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
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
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
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@ExtendWith(MockitoExtension.class)
class CastingCostServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private CastingPermissionService castingPermissionService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;

    private CastingCostService svc;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        PrintedCharacteristics.stubCasts(predicateEvaluationService, gameQueryService);
        org.mockito.Mockito.lenient().when(gameQueryService.asTextChanged(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.<List<CardEffect>>any()))
                .thenAnswer(invocation -> invocation.getArgument(2));
        svc = new CastingCostService(
                CostModificationTestRegistry.build(gameQueryService, predicateEvaluationService),
                gameQueryService, predicateEvaluationService, conditionEvaluationService,
                new com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService(
                        gameQueryService, predicateEvaluationService,
                        com.github.laxika.magicalvibes.testutil.TestCostHandlers.registry(null, null, null,
                                predicateEvaluationService, gameQueryService)),
                new com.github.laxika.magicalvibes.service.effect.AmountEvaluationService(
                        predicateEvaluationService, gameQueryService),
                new com.github.laxika.magicalvibes.service.target.TargetPredicateEvaluationService(
                        predicateEvaluationService, targetLegalityService),
                new com.github.laxika.magicalvibes.service.cast.ManaSpendRules(
                        gameQueryService, predicateEvaluationService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.cast.CastingPermissionService.class)),
                castingPermissionService);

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
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<java.util.function.Supplier<?>>getArgument(1).get());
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
                .thenReturn(GameQueryService.StaticBonus.NONE);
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
            case com.github.laxika.magicalvibes.model.filter.CardTruePredicate p -> true;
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
        when(gameQueryService.hasLostPrintedAbilities(gd, permanent)).thenReturn(true);
        assertThat(svc.paysZeroRatherThanAbilityCost(gd, player1Id, equip)).isFalse();
        when(gameQueryService.hasLostPrintedAbilities(gd, permanent)).thenReturn(false);
        CombatHistoryFixtures.activated(gd, player1Id, equip, false);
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
        LibraryHistoryFixtures.cycled(gd, player1Id, 3);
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

            assertThat(svc.getAlternateHandCastCostModifier(gd, player1Id, dashSpell, false)).isEqualTo(-2);
            assertThat(svc.getCastCostModifier(gd, player1Id, dashSpell)).isZero();
            assertThat(svc.getAlternateHandCastCostModifier(gd, player1Id, ordinarySpell, false)).isZero();
            assertThat(svc.getAlternateHandCastCostModifier(gd, player2Id, dashSpell, false)).isZero();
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
            assertThat(svc.getCastCostModifier(gd, player1Id, instant, snapshot, false)).isEqualTo(1);
            // Creature should not be taxed
            assertThat(svc.getCastCostModifier(gd, player1Id, creature, snapshot, false)).isZero();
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
            assertThat(svc.buybackManaCost(gd, player1Id, spell, new BuybackEffect("{3}"))).isEqualTo("{1}");
            assertThat(new ManaCost(svc.buybackManaCost(gd, player1Id, spell, new BuybackEffect("{1}{W}")))
                    .getManaValue()).isEqualTo(1);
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
            castEarlierThisTurn(gd, player1Id, dummySpell);
            castEarlierThisTurn(gd, player1Id, dummySpell);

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
            assertThat(svc.getCastCostModifier(gd, player1Id, creature, snapshot, false)).isEqualTo(-2);
            // Enchantment is unaffected
            assertThat(svc.getCastCostModifier(gd, player1Id, enchantment, snapshot, false)).isZero();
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

            assertThat(svc.getCastCostModifier(gd, player1Id, creature)).isZero();
            assertThat(svc.getFaceDownTotalCostChange(gd, player1Id, creature, Zone.HAND, "{3}", 0))
                    .isEqualTo(-1);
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
            assertThat(svc.getCastCostModifier(gd, player1Id, morphCard, snapshot, false)).isZero();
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

            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, false)).isZero();
            assertThat(svc.getCastCostModifier(gd, player1Id, spell, false, 0, Zone.GRAVEYARD))
                    .isEqualTo(-1);
            assertThat(svc.getCastCostModifier(gd, player1Id, spell, false, 0, Zone.EXILE))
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

            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, false)).isZero();
            assertThat(svc.getCastCostModifier(gd, player1Id, spell, false, 0, Zone.GRAVEYARD))
                    .isEqualTo(-1);
            assertThat(svc.getCastCostModifier(gd, player1Id, spell, false, 0, Zone.EXILE))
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

            assertThat(svc.getCastCostModifier(gd, player1Id, artifact, snapshot, false)).isEqualTo(-2);
            assertThat(svc.getCastCostModifier(gd, player1Id, creature, snapshot, false)).isZero();
        }

        @Test
        @DisplayName("A cost reduction floated on a player is judged from that player, not the effect's controller")
        void floatingCostReductionOnAPlayerIsThatPlayers() {
            gd.addFloatingEffect(new FloatingContinuousEffect(
                    UUID.randomUUID(), "Granted reducer", null, player1Id,
                    new ReduceCastCostForMatchingSpellsEffect(
                            new CardTypePredicate(CardType.ARTIFACT), 2, CostModificationScope.SELF),
                    null, player2Id, null, Duration.UNTIL_END_OF_TURN, 0));
            evaluateCardTypePredicates();

            Card artifact = new Card();
            artifact.setName("Mind Stone");
            artifact.setType(CardType.ARTIFACT);

            assertThat(svc.getCastCostModifier(gd, player2Id, artifact, svc.buildCostModifierSnapshot(gd, player2Id), false))
                    .isEqualTo(-2);
            assertThat(svc.getCastCostModifier(gd, player1Id, artifact, svc.buildCostModifierSnapshot(gd, player1Id), false))
                    .isZero();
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

            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, false)).isZero();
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

            assertThat(svc.getCastCostModifier(gd, player1Id, retort, snapshot, false)).isEqualTo(-1);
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
            assertThat(svc.getCastCostModifier(gd, player1Id, bolt, snapshot, false)).isZero();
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

            assertThat(svc.getCastCostModifier(gd, player1Id, goblin, snapshot, false)).isEqualTo(-1);
            assertThat(svc.getCastCostModifier(gd, player1Id, elf, snapshot, false)).isZero();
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
            assertThat(svc.getCastCostModifier(gd, player1Id, bolt, snapshot, false)).isEqualTo(-1);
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
            assertThat(svc.getCastCostModifier(gd, player1Id, creature, snapshot, false)).isEqualTo(-5);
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

            assertThat(svc.getCastCostModifier(gd, player1Id, spell, snapshot, false)).isEqualTo(1);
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
            assertThat(svc.getCastCostModifier(gd, player1Id, blasphemousAct, snapshot, false)).isEqualTo(-1);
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
                    .isEqualTo(svc.getCastCostModifier(gd, player1Id, instant, snapshot, false));
        }
    }

    @Nested
    @DisplayName("Activated ability cost reductions")
    class ActivatedAbilityCostReductions {

        private int controllerReduction(UUID playerId, Permanent source, ActivatedAbility ability) {
            AbilityCostReductions reductions = new AbilityCostReductions();
            svc.addControllerAbilityCostReductions(reductions, gd, playerId, source, ability, null, List.of());
            return reductions.amountOff(Integer.MAX_VALUE, Integer.MAX_VALUE);
        }

        private int symmetricReduction(Permanent source, ActivatedAbility ability, int totalCost) {
            AbilityCostReductions reductions = new AbilityCostReductions();
            svc.addSymmetricAbilityCostReductions(reductions, gd, source, ability, null, List.of());
            return reductions.amountOff(totalCost, totalCost);
        }

        @Test
        @DisplayName("A reduction that leaves one mana is applied before an unlimited one")
        void limitedReductionIsAppliedFirst() {
            AbilityCostReductions reductions = new AbilityCostReductions();
            reductions.add(2, false);
            reductions.add(1, true);

            assertThat(reductions.amountOff(3, 3)).isEqualTo(3);
            assertThat(reductions.amountOff(1, 1)).isEqualTo(1);
            assertThat(reductions.amountOff(1, 3)).isEqualTo(1);
        }

        @Test
        @DisplayName("A reduction that leaves one mana counts the colored mana left in the cost")
        void limitedReductionCountsColoredMana() {
            AbilityCostReductions reductions = new AbilityCostReductions();
            reductions.add(5, true);

            assertThat(reductions.amountOff(2, 3)).isEqualTo(2);
            assertThat(reductions.amountOff(2, 2)).isEqualTo(1);
            assertThat(reductions.amountOff(0, 0)).isZero();
        }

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

            assertThat(controllerReduction(player1Id, equipment, equipAbility))
                    .isEqualTo(1);
            assertThat(controllerReduction(player1Id, equipment, otherAbility))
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

            assertThat(controllerReduction(player1Id, equipment, equipAbility))
                    .isEqualTo(1);

            gd.activePlayerId = player2Id;
            assertThat(controllerReduction(player1Id, equipment, equipAbility))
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

            assertThat(controllerReduction(player1Id, creature, ability))
                    .isZero();
            assertThat(symmetricReduction(creature, ability, Integer.MAX_VALUE))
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

            assertThat(symmetricReduction(creature, ability, 2))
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

            assertThat(symmetricReduction(creature, ability, 2))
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

            assertThat(symmetricReduction(creature, ability, Integer.MAX_VALUE))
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

            assertThat(controllerReduction(player1Id, otherEquipment, equipAbility)).isEqualTo(1);
            assertThat(controllerReduction(player1Id, reducer, equipAbility)).isZero();
        }

    }

    @Nested
    @DisplayName("Cost changes of an activated ability's own text")
    class OwnActivationCostModifiers {

        private final com.github.laxika.magicalvibes.service.effect.AmountContext context =
                new com.github.laxika.magicalvibes.service.effect.AmountContext(null, null, null, 0, 0);

        @Test
        @DisplayName("Returns the increases and collects the reductions, which come off the increases too")
        void separatesIncreasesFromReductions() {
            ActivatedAbility ability = new ActivatedAbility(false, "{0}", List.of(
                    IncreaseActivationCostEffect.definingX(new Fixed(3)),
                    new ReduceActivationCostEffect(new Fixed(2))), "test");
            AbilityCostReductions reductions = new AbilityCostReductions();

            assertThat(svc.addOwnActivationCostModifiers(gd, reductions, ability, context, true)).isEqualTo(3);
            assertThat(reductions.amountOff(3, 3)).isEqualTo(2);
        }

        @Test
        @DisplayName("An {X} the text defines isn't added when the activation cost isn't paid, but a tax of the text is")
        void definedXIsPartOfTheUnpaidCost() {
            ActivatedAbility ability = new ActivatedAbility(false, "{0}", List.of(
                    IncreaseActivationCostEffect.definingX(new Fixed(3)),
                    new IncreaseActivationCostEffect(new Fixed(1))), "test");

            assertThat(svc.addOwnActivationCostModifiers(
                    gd, new AbilityCostReductions(), ability, context, false)).isEqualTo(1);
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
    @DisplayName("ModifyOwnCastCostForTargetingEffect")
    class OwnTargetingCostModifiers {

        private Permanent permanentOf(UUID controllerId) {
            Permanent permanent = new Permanent(new Card());
            gd.playerBattlefields.get(controllerId).add(permanent);
            lenient().when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            return permanent;
        }

        @Test
        @DisplayName("A reduction applies once when a chosen permanent target matches")
        void reductionAppliesForMatchingPermanent() {
            var tappedCreature = new PermanentIsCreaturePredicate();
            Card response = new Card();
            response.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.permanents(tappedCreature), 3));
            Permanent first = permanentOf(player2Id);
            Permanent second = permanentOf(player2Id);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), eq(tappedCreature), any(FilterContext.class))).thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, response, List.of(first.getId())))
                    .isEqualTo(3);
            assertThat(svc.computeTargetBasedCostReduction(
                    gd, player1Id, response, List.of(first.getId(), second.getId()))).isEqualTo(3);
            assertThat(svc.hasTargetBasedCastCostReduction(response)).isTrue();
            assertThat(svc.hasTargetBasedCostIncrease(response)).isFalse();
        }

        @Test
        @DisplayName("No reduction when no chosen target matches")
        void noReductionForNonMatchingTarget() {
            Card stomp = new Card();
            stomp.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.permanents(new PermanentHasSubtypePredicate(CardSubtype.DINOSAUR)), 2));
            Permanent bear = permanentOf(player2Id);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, stomp, List.of(bear.getId()))).isZero();
            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, stomp, List.of())).isZero();
        }

        @Test
        @DisplayName("The filter is judged with the spell as source and its caster as the source's controller")
        void filterJudgedFromTheSpellAndItsCaster() {
            var yours = new PermanentControlledBySourceControllerPredicate();
            Card stomp = new Card();
            stomp.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.permanents(yours), 2));
            Permanent dinosaur = permanentOf(player1Id);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(dinosaur), eq(yours), any(FilterContext.class)))
                    .thenAnswer(invocation -> {
                        FilterContext context = invocation.getArgument(2);
                        return player1Id.equals(context.sourceControllerId())
                                && stomp.getId().equals(context.sourceCardId());
                    });

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, stomp, List.of(dinosaur.getId())))
                    .isEqualTo(2);
            assertThat(svc.computeTargetBasedCostReduction(gd, player2Id, stomp, List.of(dinosaur.getId())))
                    .isZero();
        }

        @Test
        @DisplayName("Any chosen target counts, not only the first (Hunter's Mark)")
        void laterTargetCounts() {
            var blue = new PermanentColorInPredicate(Set.of(CardColor.BLUE));
            Card mark = new Card();
            mark.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.permanents(blue), 3));
            Permanent yours = permanentOf(player1Id);
            Permanent blueTarget = permanentOf(player2Id);
            when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class), eq(blue), any(FilterContext.class)))
                    .thenAnswer(invocation -> blueTarget.equals(invocation.getArgument(0)));

            assertThat(svc.computeTargetBasedCostReduction(
                    gd, player1Id, mark, List.of(yours.getId(), blueTarget.getId()))).isEqualTo(3);
        }

        @Test
        @DisplayName("An increase adds to the targeting cost and is no reduction")
        void increaseAppliesForMatchingTarget() {
            var creature = new PermanentIsCreaturePredicate();
            Card vanish = new Card();
            vanish.addStaticEffect(ModifyOwnCastCostForTargetingEffect.moreIfTargeting(
                    TargetPredicates.permanents(creature), 3));
            Permanent target = permanentOf(player2Id);
            Permanent other = permanentOf(player2Id);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(target), eq(creature), any(FilterContext.class)))
                    .thenReturn(true);

            assertThat(svc.getTargetBasedCostIncrease(gd, player1Id, vanish, List.of(target.getId()))).isEqualTo(3);
            assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, vanish, target.getId(), null)).isEqualTo(3);
            assertThat(svc.getMinimumTargetBasedCostIncrease(
                    gd, player1Id, vanish, List.of(target.getId(), other.getId()))).isZero();
            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, vanish, List.of(target.getId()))).isZero();
            assertThat(svc.hasTargetBasedCostIncrease(vanish)).isTrue();
            assertThat(svc.hasTargetBasedCastCostReduction(vanish)).isFalse();
        }

        @Test
        @DisplayName("A spell target counts, with its colored reduction (Brush Off)")
        void spellTargetCountsWithColoredReduction() {
            var instantOrSorcery = new com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate(
                    Set.of(com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL,
                            com.github.laxika.magicalvibes.model.StackEntryType.SORCERY_SPELL));
            Card brushOff = new Card();
            brushOff.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.spells(instantOrSorcery), 1).alsoLessColored("{U}"));
            Card targetInstant = new Card();
            var targetEntry = new com.github.laxika.magicalvibes.model.StackEntry(
                    com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL,
                    targetInstant, player2Id, "Target Bolt", List.of(), 0, null, null);
            gd.stack.add(targetEntry);
            when(gameQueryService.findStackEntryByCardId(gd, targetInstant.getId())).thenReturn(targetEntry);
            when(targetLegalityService.matchesStackEntryPredicate(
                    gd, targetEntry, instantOrSorcery, player1Id, null, null)).thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, brushOff, List.of(targetInstant.getId())))
                    .isEqualTo(1);
            assertThat(svc.getOwnTargetingColoredReduction(gd, player1Id, brushOff, List.of(targetInstant.getId()))
                    .toManaCostString()).isEqualTo("{U}");
        }

        @Test
        @DisplayName("No colored reduction when the spell target does not match")
        void noColoredReductionForNonMatchingSpell() {
            Card brushOff = new Card();
            brushOff.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.spells(new com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate(
                            Set.of(com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL))), 1)
                    .alsoLessColored("{U}"));
            Card creatureSpell = new Card();
            var entry = new com.github.laxika.magicalvibes.model.StackEntry(
                    com.github.laxika.magicalvibes.model.StackEntryType.CREATURE_SPELL,
                    creatureSpell, player2Id, "Bear", List.of(), 0, null, null);
            gd.stack.add(entry);
            when(gameQueryService.findStackEntryByCardId(gd, creatureSpell.getId())).thenReturn(entry);

            assertThat(svc.getOwnTargetingColoredReduction(gd, player1Id, brushOff, List.of(creatureSpell.getId())))
                    .isNull();
            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, brushOff, List.of(creatureSpell.getId())))
                    .isZero();
        }

        @Test
        @DisplayName("A graveyard card target counts (No One Left Behind)")
        void graveyardCardTargetCounts() {
            var creatureCard = new CardTypePredicate(CardType.CREATURE);
            Card spell = new Card();
            spell.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.graveyardCards(creatureCard,
                            com.github.laxika.magicalvibes.model.GraveyardSearchScope.ALL_GRAVEYARDS), 3));
            Card creature = new Card();
            gd.playerGraveyards.get(player1Id).add(creature);
            when(gameQueryService.findCardInGraveyardById(gd, creature.getId())).thenReturn(creature);
            when(gameQueryService.findGraveyardOwnerById(gd, creature.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesCardPredicate(creature, creatureCard, spell.getId(), gd))
                    .thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, spell, List.of(creature.getId())))
                    .isEqualTo(3);
        }

        @Test
        @DisplayName("A player target counts")
        void playerTargetCounts() {
            var opponent = new com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate(
                    com.github.laxika.magicalvibes.model.filter.PlayerRelation.OPPONENT);
            Card spell = new Card();
            spell.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.players(opponent), 2));
            when(targetLegalityService.matchesPlayerPredicate(gd, player1Id, player2Id, opponent, null))
                    .thenReturn(true);

            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, spell, List.of(player2Id))).isEqualTo(2);
            assertThat(svc.computeTargetBasedCostReduction(gd, player1Id, spell, List.of(player1Id))).isZero();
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

            assertThat(svc.getTargetingSubtypeTax(gd, player2Id, merfolkPermanent.getId(), null, true)).isEqualTo(2);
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

            assertThat(svc.getTargetingSubtypeTax(gd, player2Id, bearPermanent.getId(), null, true)).isZero();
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

            assertThat(svc.getTargetingSubtypeTax(gd, player1Id, merfolkPermanent.getId(), null, true)).isZero();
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

    @Nested
    @DisplayName("ModifyCostForTargetingEffect")
    class TargetingCostModifiers {

        @BeforeEach
        void evaluateSpellFilters() {
            evaluateCardTypePredicates();
        }

        private Permanent addModifier(UUID controllerId, ModifyCostForTargetingEffect modifier) {
            Card card = new Card();
            card.addStaticEffect(modifier);
            Permanent source = new Permanent(card);
            gd.playerBattlefields.get(controllerId).add(source);
            return source;
        }

        private void permanentsAre(Permanent... permanents) {
            for (Permanent permanent : permanents) {
                lenient().when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            }
        }

        private void sourcePredicateMatchesSource() {
            lenient().when(predicateEvaluationService.matchesPermanentPredicate(
                            any(Permanent.class), eq(new PermanentIsSourcePermanentPredicate()), any(FilterContext.class)))
                    .thenAnswer(inv -> {
                        Permanent candidate = inv.getArgument(0);
                        FilterContext context = inv.getArgument(2);
                        return candidate.getId().equals(context.sourcePermanentId());
                    });
        }

        @Test
        @DisplayName("A source-targeting reduction applies to the scope's spells that target its permanent")
        void sourceTargetingReductionFollowsScope() {
            Permanent witch = addModifier(player1Id, ModifyCostForTargetingEffect.spellsTargeting(
                    TargetPredicates.permanents(new PermanentIsSourcePermanentPredicate()), -1,
                    CostModificationScope.OPPONENT));
            Permanent other = new Permanent(new Card());
            permanentsAre(witch, other);
            sourcePredicateMatchesSource();

            assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, new Card(), witch.getId(), null))
                    .isEqualTo(-1);
            assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, new Card(), other.getId(), null)).isZero();
            assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, new Card(), witch.getId(), null)).isZero();
        }

        @Test
        @DisplayName("A once-per-spell reduction applies once however many targets match")
        void oncePerSpellReductionAppliesOnce() {
            addModifier(player1Id, ModifyCostForTargetingEffect.spellsTargeting(null, -2, CostModificationScope.ALL));
            List<UUID> targetIds = List.of(UUID.randomUUID(), UUID.randomUUID());

            assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, new Card(), null, targetIds)).isEqualTo(-2);
            assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, new Card(), null, List.of())).isZero();
        }

        @Test
        @DisplayName("A per-target modifier counts each distinct target once; the preview reading leaves increases out")
        void perTargetModifierCountsDistinctTargets() {
            addModifier(player1Id, ModifyCostForTargetingEffect.spellsTargeting(null, -1, CostModificationScope.SELF)
                    .forEachTarget());
            UUID targetId = UUID.randomUUID();
            List<UUID> twoTargets = List.of(targetId, UUID.randomUUID());

            assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, new Card(), null, List.of(targetId, targetId)))
                    .isEqualTo(-1);
            assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, new Card(), null, twoTargets)).isEqualTo(-2);

            addModifier(player2Id, ModifyCostForTargetingEffect.spellsTargeting(null, 1, CostModificationScope.OPPONENT)
                    .forEachTarget());

            assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, new Card(), null, twoTargets)).isZero();
            assertThat(svc.getTargetingSpellCostReduction(gd, player1Id, new Card(), twoTargets)).isEqualTo(2);
        }

        @Test
        @DisplayName("A per-target filter counts only the matching target permanents of matching spells")
        void perTargetFilterCountsMatchingPermanentsOfMatchingSpells() {
            evaluateCardTypePredicates();
            addModifier(player1Id, ModifyCostForTargetingEffect.spellsTargeting(
                            TargetPredicates.permanents(new PermanentIsCreaturePredicate()), -1,
                            CostModificationScope.SELF)
                    .forEachTarget()
                    .ofSpells(new CardTypePredicate(CardType.INSTANT)));
            Permanent bear = new Permanent(new Card());
            Permanent otherBear = new Permanent(new Card());
            Permanent land = new Permanent(new Card());
            permanentsAre(bear, otherBear, land);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), eq(new PermanentIsCreaturePredicate()), any(FilterContext.class)))
                    .thenAnswer(inv -> inv.getArgument(0) != land);
            Card instant = new Card();
            instant.setType(CardType.INSTANT);
            Card sorcery = new Card();
            sorcery.setType(CardType.SORCERY);

            assertThat(svc.getTargetingSpellCostModifier(
                    gd, player1Id, instant, null, List.of(bear.getId(), otherBear.getId(), land.getId())))
                    .isEqualTo(-2);
            assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, sorcery, null, List.of(bear.getId())))
                    .isZero();
        }

        @Test
        @DisplayName("An enchanted-player reduction applies to spells that target the player the source enchants")
        void enchantedPlayerReductionApplies() {
            gd.playerIds.add(player1Id);
            gd.playerIds.add(player2Id);
            Permanent curse = addModifier(player1Id, ModifyCostForTargetingEffect.spellsTargeting(
                    TargetPredicates.players(new PlayerEnchantedBySourcePredicate()), -1, CostModificationScope.SELF));
            curse.setAttachedTo(player2Id);
            when(targetLegalityService.matchesPlayerPredicate(eq(gd), eq(player1Id), any(UUID.class),
                    eq(new PlayerEnchantedBySourcePredicate()), eq(curse.getId())))
                    .thenAnswer(inv -> player2Id.equals(inv.getArgument(2)));

            assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, new Card(), player2Id, null)).isEqualTo(-1);
            assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, new Card(), player1Id, null)).isZero();
        }

        @Test
        @DisplayName("Ability reductions read the ability's kind, source and target")
        void abilityReductionReadsKindSourceAndTarget() {
            Permanent creature = addModifier(player1Id, ModifyCostForTargetingEffect.abilitiesTargeting(
                    TargetPredicates.permanents(new PermanentIsSourcePermanentPredicate()), ActivatedAbilityKind.EQUIP,
                    -2, CostModificationScope.SELF));
            Permanent other = new Permanent(new Card());
            permanentsAre(creature, other);
            sourcePredicateMatchesSource();
            Permanent equipment = new Permanent(new Card());
            ActivatedAbility equip = new EquipActivatedAbility("{3}");
            ActivatedAbility otherAbility = new ActivatedAbility(false, "{3}", List.of(), "Targeted ability");

            assertThat(svc.getTargetingAbilityCostReduction(
                    gd, player1Id, equipment, equip, creature.getId(), List.of())).isEqualTo(2);
            assertThat(svc.getTargetingAbilityCostReduction(
                    gd, player1Id, equipment, equip, other.getId(), List.of())).isZero();
            assertThat(svc.getTargetingAbilityCostReduction(
                    gd, player1Id, equipment, otherAbility, creature.getId(), List.of())).isZero();
            assertThat(svc.getTargetingAbilityCostReduction(
                    gd, player2Id, equipment, equip, creature.getId(), List.of())).isZero();
        }

        @Test
        @DisplayName("Spell and ability modifiers are read only by their own kind of payment")
        void spellAndAbilityModifiersStaySeparate() {
            addModifier(player1Id, ModifyCostForTargetingEffect.spellsTargeting(null, -2, CostModificationScope.ALL));
            addModifier(player1Id, ModifyCostForTargetingEffect.abilitiesTargeting(
                    null, ActivatedAbilityKind.ANY, -1, CostModificationScope.ALL));
            List<UUID> targets = List.of(UUID.randomUUID());
            ActivatedAbility ability = new ActivatedAbility(false, "{3}", List.of(), "Targeted ability");

            assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, new Card(), null, targets)).isEqualTo(-2);
            assertThat(svc.getTargetingAbilityCostReduction(
                    gd, player2Id, new Permanent(new Card()), ability, null, targets)).isEqualTo(1);
        }

        @Test
        @DisplayName("Ability source filter limits the reduction to abilities of matching permanents")
        void abilitySourceFilterLimitsReduction() {
            var equipmentPredicate = new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT);
            addModifier(player1Id, ModifyCostForTargetingEffect.abilitiesTargeting(
                    null, ActivatedAbilityKind.ANY, -1, CostModificationScope.SELF).ofAbilitySources(equipmentPredicate));
            Permanent equipment = new Permanent(new Card());
            Permanent creature = new Permanent(new Card());
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), eq(equipmentPredicate), any(FilterContext.class)))
                    .thenAnswer(inv -> inv.getArgument(0) == equipment);
            ActivatedAbility ability = new ActivatedAbility(false, "{2}", List.of(), "Targeted ability");
            List<UUID> targets = List.of(UUID.randomUUID());

            assertThat(svc.getTargetingAbilityCostReduction(gd, player1Id, equipment, ability, null, targets))
                    .isEqualTo(1);
            assertThat(svc.getTargetingAbilityCostReduction(gd, player1Id, creature, ability, null, targets))
                    .isZero();
        }

        @Test
        @DisplayName("Only reductions that name the player count as a targeting reduction")
        void hasTargetingSpellCostReductionFollowsScope() {
            addModifier(player1Id, ModifyCostForTargetingEffect.spellsTargeting(null, -1, CostModificationScope.SELF));
            addModifier(player2Id, ModifyCostForTargetingEffect.spellsTargeting(null, 1, CostModificationScope.OPPONENT)
                    .forEachTarget());

            assertThat(svc.hasTargetingSpellCostReduction(gd, player1Id)).isTrue();
            assertThat(svc.hasTargetingSpellCostReduction(gd, player2Id)).isFalse();
            assertThat(svc.hasPerTargetCastCostIncrease(gd, player1Id)).isTrue();
            assertThat(svc.getMinimumPerTargetCastCostIncrease(gd, player1Id, 1)).isEqualTo(1);
            assertThat(svc.getMinimumPerTargetCastCostIncrease(gd, player1Id, 0)).isZero();
        }

        @Test
        @DisplayName("Targets raise a spell's cost only with an increase that names its caster")
        void spellCostIncreaseForTargetsFollowsScope() {
            addModifier(player1Id,
                    ModifyCostForTargetingEffect.spellsTargeting(null, 1, CostModificationScope.OPPONENT));

            List<UUID> targets = List.of(UUID.randomUUID());
            assertThat(svc.getTargetingSpellCostModifier(gd, player2Id, new Card(), null, targets)).isEqualTo(1);
            assertThat(svc.getTargetingSpellCostModifier(gd, player1Id, new Card(), null, targets)).isZero();
        }

        @Test
        @DisplayName("An ability modifier must reduce, and a modifier must change spells or abilities")
        void rejectsUnreadModifiers() {
            assertThatThrownBy(() -> ModifyCostForTargetingEffect.abilitiesTargeting(
                    null, ActivatedAbilityKind.ANY, 1, CostModificationScope.ALL))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new ModifyCostForTargetingEffect(
                    -1, CostModificationScope.ALL, null, false, null, null, null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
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

    @Test
    @DisplayName("Flashback discard-a-card cost needs a card in hand")
    void flashbackFixedDiscardCostNeedsCardInHand() {
        FlashbackCast flashback = new FlashbackCast(List.of(new DiscardCardCastingCost()));
        gd.playerHands.put(player1Id, new java.util.ArrayList<>());

        assertThat(svc.canPayFlashbackPermanentCosts(gd, player1Id, flashback)).isFalse();

        gd.playerHands.get(player1Id).add(flashbackCreature("Discard Fodder"));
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
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spellWith(), gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("Sacrifice-a-creature cost — false with no creature, true with one")
        void sacrificeCreatureCost() {
            Card spell = spellWith(SacrificePermanentCost.creature());
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            Permanent creature = new Permanent(graveyardCard("Bear", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("Sacrifice-a-creature cost — false while players can't sacrifice creatures for costs")
        void sacrificeCreatureCostBlockedByRestriction() {
            Card spell = spellWith(SacrificePermanentCost.creature());
            Permanent creature = new Permanent(graveyardCard("Bear", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);
            when(gameQueryService.canSacrificePermanentForCosts(gd, creature)).thenReturn(false);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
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

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();

            when(gameQueryService.canSacrificePermanentForCosts(gd, creature)).thenReturn(false);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
        }

        @Test
        @DisplayName("Sacrifice a creature or pay {3}{B} — true with creature, or with enough mana for combined cost")
        void sacrificePermanentOrPayManaCost() {
            Card spell = spellWith(com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(
                    new SacrificePermanentCost(new PermanentIsCreaturePredicate(), "a creature"),
                    new com.github.laxika.magicalvibes.model.effect.PayManaCost("{3}{B}")));
            spell.setManaCost("{B}");
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerManaPools.get(player1Id).add(ManaColor.BLACK, 5);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();

            gd.playerManaPools.get(player1Id).clear();
            Permanent creature = new Permanent(graveyardCard("Bear", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(gd), eq(creature), any(PermanentIsCreaturePredicate.class))).thenReturn(true);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("Discard a card or pay {5} — true with another hand card, or with enough mana for combined cost")
        void discardCardOrPayManaCost() {
            Card spell = spellWith(com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(
                    new DiscardCardTypeCost(null, null),
                    new com.github.laxika.magicalvibes.model.effect.PayManaCost("{5}")));
            spell.setManaCost("{R}");
            gd.playerHands.get(player1Id).add(spell);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
            gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 5);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();

            gd.playerManaPools.get(player1Id).clear();
            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("Discard a card or pay 3 life — true with enough life or another hand card")
        void discardCardOrPayLifeCost() {
            Card spell = spellWith(com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(
                    new DiscardCardTypeCost(null, null), new PayLifeCost(3)));
            gd.playerHands.get(player1Id).add(spell);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();

            gd.playerLifeTotals.put(player1Id, 2);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("Sacrifice a creature, discard a card, or pay 4 life — true for any of its three options")
        void sacrificeCreatureOrDiscardCardOrPayLifeCost() {
            Card spell = spellWith(com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(SacrificePermanentCost.creature(),
                    new DiscardCardTypeCost(null, null), new PayLifeCost(4)));
            gd.playerHands.get(player1Id).add(spell);
            gd.playerLifeTotals.put(player1Id, 3);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerLifeTotals.put(player1Id, 4);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();

            gd.playerLifeTotals.put(player1Id, 3);
            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();

            gd.playerHands.get(player1Id).clear();
            Permanent creature = new Permanent(graveyardCard("Fodder", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("SacrificePermanentCost (artifact) — false with no artifact, true with one")
        void sacrificeArtifactCost() {
            var filter = new com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate();
            Card spell = spellWith(new SacrificePermanentCost(filter, "an artifact", false));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            Permanent artifact = new Permanent(graveyardCard("Trinket", CardType.ARTIFACT));
            gd.playerBattlefields.get(player1Id).add(artifact);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, artifact, filter)).thenReturn(true);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("Sacrifice two lands — false with one sacrificeable land, true with two")
        void sacrificeSeveralPermanentsCost() {
            var filter = new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate();
            Card spell = spellWith(SacrificePermanentCost.of(2, filter));
            Permanent first = new Permanent(graveyardCard("Forest", CardType.LAND));
            gd.playerBattlefields.get(player1Id).add(first);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, first, filter)).thenReturn(true);
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            Permanent second = new Permanent(graveyardCard("Island", CardType.LAND));
            gd.playerBattlefields.get(player1Id).add(second);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, second, filter)).thenReturn(true);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("SacrificePermanentCost — uses the predicate to find a matching sacrifice")
        void sacrificePermanentCost() {
            var filter = new com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate();
            Card spell = spellWith(new SacrificePermanentCost(filter, "a creature"));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            Permanent perm = new Permanent(graveyardCard("Bear", CardType.CREATURE));
            gd.playerBattlefields.get(player1Id).add(perm);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, perm, filter)).thenReturn(true);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("ExileCardsFromGraveyardCost — needs N cards of the required type")
        void exileNCardsFromGraveyardCost() {
            Card spell = spellWith(new ExileCardsFromGraveyardCost(2, CardType.CREATURE));
            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bolt", CardType.INSTANT));
            // Only one creature card — not enough
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerGraveyards.get(player1Id).add(graveyardCard("Elf", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("Exiling one card from the graveyard needs a matching card there")
        void exileOneCardFromGraveyardCost() {
            Card spell = spellWith(ExileCardsFromGraveyardCost.one(CardType.CREATURE));
            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bolt", CardType.INSTANT));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("An X graveyard exile cost needs a non-empty graveyard")
        void exileXCardsFromGraveyardCost() {
            Card spell = spellWith(ExileCardsFromGraveyardCost.x());
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bolt", CardType.INSTANT));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("An any-number graveyard exile cost is payable with an empty graveyard")
        void exileAnyNumberOfCardsFromGraveyardCost() {
            Card spell = spellWith(ExileCardsFromGraveyardCost.anyNumber(
                    new com.github.laxika.magicalvibes.model.filter.CardTypePredicate(CardType.CREATURE), 2));

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("DelveCost is payable with zero cards and capped by generic mana")
        void delveCost() {
            Card spell = spellWith(new DelveCost());
            spell.setManaCost("{6}{U}{U}");
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();

            for (int i = 0; i < 8; i++) {
                gd.playerGraveyards.get(player1Id).add(graveyardCard("Card " + i, CardType.INSTANT));
            }
            assertThat(svc.maximumDelveReduction(gd, player1Id, spell, 0, 0)).isEqualTo(6);
        }

        @Test
        @DisplayName("Delve pays the generic mana of the total cost, X, additional costs and reductions counted")
        void delvePaysTheTotalCost() {
            Card spell = spellWith(new DelveCost());
            spell.setManaCost("{X}{1}{U}");
            for (int i = 0; i < 20; i++) {
                gd.playerGraveyards.get(player1Id).add(graveyardCard("Card " + i, CardType.INSTANT));
            }

            assertThat(svc.maximumDelveReduction(gd, player1Id, spell, 3, 2)).isEqualTo(6);
            assertThat(svc.maximumDelveReduction(gd, player1Id, spell, new ManaCost("{X}{1}{U}{4}"), 3)).isEqualTo(8);
            assertThat(svc.maximumDelveReduction(gd, player1Id, spell, new ManaCost("{1}{U}{4}"), -7)).isZero();
        }

        @Test
        @DisplayName("Delve can't exile the spell itself from the graveyard it is cast from, and pays nothing for no cost")
        void delveLeavesTheSpellItself() {
            Card spell = spellWith(new DelveCost());
            spell.setManaCost("{6}{U}");
            gd.playerGraveyards.get(player1Id).add(spell);
            gd.playerGraveyards.get(player1Id).add(graveyardCard("Other", CardType.INSTANT));

            assertThat(svc.maximumDelveReduction(gd, player1Id, spell, 0, 0)).isEqualTo(1);
            assertThat(svc.maximumDelveReduction(gd, player1Id, spell, null, 5)).isZero();
        }

        @Test
        @DisplayName("DiscardCardTypeCost — needs a card in hand other than the spell itself")
        void discardCardTypeCost() {
            Card spell = spellWith(new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null));
            gd.playerHands.get(player1Id).add(spell);
            // Only the spell itself in hand — it is on the stack when costs are paid, so it
            // can never be its own discard.
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("DiscardRandomCardCost — needs another card in hand")
        void discardRandomCardCost() {
            Card spell = spellWith(new com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost());
            gd.playerHands.get(player1Id).add(spell);

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("DiscardCardTypeCost — predicate must match some other hand card")
        void discardCardTypeCostPredicate() {
            var predicate = new CardTypePredicate(CardType.LAND);
            Card spell = spellWith(new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(predicate, "land"));
            gd.playerHands.get(player1Id).add(spell);
            gd.playerHands.get(player1Id).add(graveyardCard("Bear", CardType.CREATURE));

            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any()))
                    .thenAnswer(inv -> ((Card) inv.getArgument(0)).hasType(CardType.LAND));

            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerHands.get(player1Id).add(graveyardCard("Mountain", CardType.LAND));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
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

            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any()))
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
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();

            gd.playerGraveyards.get(player1Id).add(graveyardCard("Bolt", CardType.INSTANT));
            assertThat(svc.canPayAdditionalSpellCosts(gd, player1Id, spell, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }
    }

    @Nested
    @DisplayName("Discard alternative cost a permanent offers")
    class DiscardAlternativeCost {

        private final Card spell = new Card();
        private final Card instant = cardOfType(CardType.INSTANT);
        private final Card land = cardOfType(CardType.LAND);
        private final AlternateHandCast discardInstant = new AlternateHandCast(List.of(
                new DiscardCardCastingCost(new CardTypePredicate(CardType.INSTANT), "an instant card")));

        @BeforeEach
        void offerTheDiscard() {
            evaluateCardTypePredicates();
            lenient().when(gameQueryService.findGrantedDiscardAlternateCast(gd, player1Id, spell))
                    .thenReturn(Optional.of(discardInstant));
            lenient().when(gameQueryService.withHand(eq(gd), any(), any(), any()))
                    .thenAnswer(inv -> inv.<java.util.function.Supplier<?>>getArgument(3).get());
            gd.playerHands.get(player1Id).addAll(List.of(spell, land, instant));
        }

        private static Card cardOfType(CardType type) {
            Card card = new Card();
            card.setType(type);
            return card;
        }

        @Test
        @DisplayName("Is payable only with another card in hand it accepts, and with the spell's cost increases")
        void payableWithAcceptedCardAndIncreases() {
            assertThat(svc.canPayHandDiscardAlternativeCost(gd, player1Id, spell,
                    gd.playerManaPools.get(player1Id), Zone.HAND)).isTrue();

            Card tax = new Card();
            tax.addStaticEffect(new IncreaseSpellCostEffect(new CardTruePredicate(), 1, CostModificationScope.ALL));
            gd.playerBattlefields.get(player2Id).add(new Permanent(tax));
            assertThat(svc.canPayHandDiscardAlternativeCost(gd, player1Id, spell,
                    gd.playerManaPools.get(player1Id), Zone.HAND)).isFalse();
            gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS);
            assertThat(svc.canPayHandDiscardAlternativeCost(gd, player1Id, spell,
                    gd.playerManaPools.get(player1Id), Zone.HAND)).isTrue();

            gd.playerHands.get(player1Id).remove(instant);
            assertThat(svc.canPayHandDiscardAlternativeCost(gd, player1Id, spell,
                    gd.playerManaPools.get(player1Id), Zone.HAND)).isFalse();
        }

        @Test
        @DisplayName("Isn't payable when no permanent offers it")
        void notPayableWhenNotOffered() {
            Card other = new Card();
            when(gameQueryService.findGrantedDiscardAlternateCast(gd, player1Id, other)).thenReturn(Optional.empty());

            assertThat(svc.canPayHandDiscardAlternativeCost(gd, player1Id, other,
                    gd.playerManaPools.get(player1Id), Zone.HAND)).isFalse();
            assertThat(svc.findDiscardAlternativeCost(gd, player1Id, other) != null).isFalse();
        }

        @Test
        @DisplayName("Validates the chosen card by its index before the spell left the hand")
        void validatesChosenCard() {
            assertThat(svc.validateDiscardAlternativeCost(gd, player1Id, spell, 2, 0)).isEqualTo(2);
            assertThatThrownBy(() -> svc.validateDiscardAlternativeCost(gd, player1Id, spell, 1, 0))
                    .isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> svc.validateDiscardAlternativeCost(gd, player1Id, spell, 0, 0))
                    .isInstanceOf(IllegalStateException.class);

            gd.playerHands.get(player1Id).remove(spell);
            assertThat(svc.validateDiscardAlternativeCost(gd, player1Id, spell, 2, 0)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Web-slinging a permanent gives a spell")
    class GrantedWebSlingingCost {

        private final Card spell = new Card();
        private final PermanentPredicate tappedCreature = new PermanentIsTappedPredicate();
        private final AlternateHandCast webSlinging = new AlternateHandCast(List.of(
                new ManaCastingCost("{G}{W}{U}"), new ReturnPermanentsCost(1, tappedCreature)));
        private Permanent creature;

        @BeforeEach
        void giveWebSlinging() {
            lenient().when(gameQueryService.findGrantedWebSlingingAlternateCast(gd, player1Id, spell))
                    .thenReturn(Optional.of(webSlinging));
            creature = new Permanent(new Card());
            gd.playerBattlefields.get(player1Id).add(creature);
            lenient().when(predicateEvaluationService.matchesPermanentPredicate(gd, creature, tappedCreature))
                    .thenAnswer(inv -> creature.isTapped());
            ManaPool pool = gd.playerManaPools.get(player1Id);
            pool.add(ManaColor.GREEN);
            pool.add(ManaColor.WHITE);
            pool.add(ManaColor.BLUE);
        }

        @Test
        @DisplayName("Is payable only with a tapped creature to return")
        void needsATappedCreature() {
            ManaPool pool = gd.playerManaPools.get(player1Id);
            assertThat(svc.canPayGrantedWebSlingingCost(gd, player1Id, spell, pool, 0, Zone.HAND)).isFalse();

            creature.tap();
            assertThat(svc.canPayGrantedWebSlingingCost(gd, player1Id, spell, pool, 0, Zone.HAND)).isTrue();
        }

        @Test
        @DisplayName("Pays the extra generic mana the spell's cost changes add on top of the grant's mana")
        void paysExtraGenericMana() {
            creature.tap();
            ManaPool pool = gd.playerManaPools.get(player1Id);
            assertThat(svc.canPayGrantedWebSlingingCost(gd, player1Id, spell, pool, 1, Zone.HAND)).isFalse();

            pool.add(ManaColor.COLORLESS);
            assertThat(svc.canPayGrantedWebSlingingCost(gd, player1Id, spell, pool, 1, Zone.HAND)).isTrue();
        }

        @Test
        @DisplayName("Isn't payable when no permanent gives the spell web-slinging")
        void notPayableWhenNotGiven() {
            creature.tap();
            Card other = new Card();
            when(gameQueryService.findGrantedWebSlingingAlternateCast(gd, player1Id, other))
                    .thenReturn(Optional.empty());

            assertThat(svc.canPayGrantedWebSlingingCost(gd, player1Id, other, gd.playerManaPools.get(player1Id), 0,
                    Zone.HAND)).isFalse();
        }
    }

    @Nested
    @DisplayName("The mana of a total cost")
    class TotalManaCost {

        private final ManaPool pool = new ManaPool();

        private boolean canPay(Card spell, String cost, int additionalCost) {
            return svc.canPayTotalMana(gd, player1Id, spell, new ManaCost(cost), additionalCost, pool, Zone.HAND);
        }

        @Test
        @DisplayName("The pool pays the cost and what is added to it")
        void costAndAddition() {
            pool.add(ManaColor.RED, 1);
            pool.add(ManaColor.COLORLESS, 2);

            assertThat(canPay(new Card(), "{1}{R}", 1)).isTrue();
            assertThat(canPay(new Card(), "{1}{R}", 2)).isFalse();
            assertThat(canPay(new Card(), "{1}{U}", 0)).isFalse();
        }

        @Test
        @DisplayName("Mana of any type pays it when a permission says so")
        void anyType() {
            Card spell = new Card();
            pool.add(ManaColor.COLORLESS, 2);
            assertThat(canPay(spell, "{U}{U}", 0)).isFalse();

            when(castingPermissionService.canSpendAnyManaTypeToCast(gd, player1Id, spell)).thenReturn(true);

            assertThat(canPay(spell, "{U}{U}", 0)).isTrue();
            assertThat(canPay(spell, "{U}{U}", 1)).isFalse();
        }

        @Test
        @DisplayName("Cards exiled for delve pay its generic mana only")
        void delve() {
            Card spell = new Card();
            spell.addCastingCost(new DelveCost());
            pool.add(ManaColor.BLACK, 1);
            for (int i = 0; i < 3; i++) {
                gd.playerGraveyards.get(player1Id).add(new Card());
            }

            assertThat(canPay(spell, "{2}{B}", 1)).isTrue();
            assertThat(canPay(spell, "{2}{B}", 2)).isFalse();
            assertThat(canPay(spell, "{2}{B}{B}", 0)).isFalse();
        }

        @Test
        @DisplayName("No mana pays it for a spell no mana can be spent on")
        void noMana() {
            Card spell = new Card();
            spell.setRequiresNoMana(true);
            pool.add(ManaColor.RED, 3);

            assertThat(canPay(spell, "{R}", 0)).isFalse();
            assertThat(canPay(spell, "{0}", 0)).isTrue();
        }
    }

    @Nested
    @DisplayName("Face-down spell cost changes")
    class FaceDownSpellCostChanges {

        @Test
        @DisplayName("A cost change applies to a face-down spell by its face-down characteristics")
        void judgedByFaceDownCharacteristics() {
            Card enchantmentTax = new Card();
            enchantmentTax.addStaticEffect(new IncreaseSpellCostEffect(
                    new CardTypePredicate(CardType.ENCHANTMENT), 2, CostModificationScope.OPPONENT));
            Card spellTax = new Card();
            spellTax.addStaticEffect(new IncreaseSpellCostEffect(
                    new CardTruePredicate(), 1, CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player2Id).add(new Permanent(enchantmentTax));
            gd.playerBattlefields.get(player2Id).add(new Permanent(spellTax));
            evaluateCardTypePredicates();
            Card enchantmentCreature = new Card();
            enchantmentCreature.setType(CardType.ENCHANTMENT);
            enchantmentCreature.setAdditionalTypes(Set.of(CardType.CREATURE));
            enchantmentCreature.setManaCost("{3}{G}");

            assertThat(svc.getCastCostModifier(gd, player1Id, enchantmentCreature)).isEqualTo(3);
            assertThat(svc.getFaceDownTotalCostChange(gd, player1Id, enchantmentCreature, Zone.HAND, "{3}", 0)).isEqualTo(1);
        }

        @Test
        @DisplayName("A colored cost increase for its face-up characteristics doesn't apply to a card cast face down for {3}")
        void coloredIncreaseJudgedByFaceDownCharacteristics() {
            Card enchantmentTax = new Card();
            enchantmentTax.addStaticEffect(new IncreaseSpellCostEffect(
                    new CardTypePredicate(CardType.ENCHANTMENT), "{W}", CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player2Id).add(new Permanent(enchantmentTax));
            evaluateCardTypePredicates();
            Card enchantmentCreature = new Card();
            enchantmentCreature.setType(CardType.ENCHANTMENT);
            enchantmentCreature.setAdditionalTypes(Set.of(CardType.CREATURE));
            enchantmentCreature.addMorph("{3}{G}");
            when(gameQueryService.handAlternativeCosts(gd, player1Id, enchantmentCreature, null, Zone.HAND))
                    .thenReturn(List.of(HandAlternativeCost.printed(
                            new AlternateHandCast(List.of(new ManaCastingCost("{3}"))))));
            gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 3);

            assertThat(svc.canPayAlternateHandCast(gd, player1Id, enchantmentCreature,
                    gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }
    }

    @Nested
    @DisplayName("Total cost change from the cost a cast pays")
    class TotalCostChange {

        private Permanent addSource(UUID controllerId, CardEffect effect) {
            Card source = new Card();
            source.addStaticEffect(effect);
            Permanent permanent = new Permanent(source);
            gd.playerBattlefields.get(controllerId).add(permanent);
            return permanent;
        }

        @Test
        @DisplayName("A minimum total cost judges the cost paid, with the changes priced outside the modifiers before it")
        void minimumJudgesPaidCostAfterOutsideChanges() {
            addSource(player2Id, new MinimumSpellCostEffect(3));
            Card bolt = new Card();
            bolt.setManaCost("{R}");

            assertThat(svc.getTotalCostChange(gd, player1Id, bolt, 0, null, null, 0)).isEqualTo(2);
            assertThat(svc.getTotalCostChange(gd, player1Id, bolt, 0, null, null, 2)).isEqualTo(2);
            assertThat(svc.getTotalCostChange(gd, player1Id, bolt, 0, null, null, 3)).isEqualTo(3);
            assertThat(svc.getTotalCostChange(gd, player1Id, bolt, 0, null, "", 0)).isEqualTo(3);
            assertThat(svc.getTotalCostChange(gd, player1Id, bolt, 0, null, "{4}", 0)).isZero();
        }

        @Test
        @DisplayName("An alternative cost with mana reads every cast cost change once, and dash's own change on a dash card")
        void alternativeManaCostReadsEveryChangeOnce() {
            addSource(player2Id, new IncreaseSpellCostEffect(new CardTruePredicate(), 1, CostModificationScope.OPPONENT));
            addSource(player2Id, new ModifyCastCostForCardsDrawnThisTurnEffect(1, true));
            addSource(player1Id, ModifyKeywordCostEffect.reduceYours(KeywordCost.DASH, 2));
            evaluateCardTypePredicates();
            Card spell = new Card();
            spell.setManaCost("{4}{R}");
            spell.setKeywords(Set.of());
            LibraryHistoryFixtures.drewCard(gd, player1Id, spell);
            AlternateHandCast evoke = new AlternateHandCast(List.of(new ManaCastingCost("{1}{R}")));

            assertThat(svc.alternativeManaCostChange(gd, player1Id, spell, evoke, "{1}{R}", 0, Zone.HAND, 0)).isEqualTo(2);
            assertThat(svc.alternativeManaCostChange(gd, player1Id, spell, evoke, "{1}{R}", 0, Zone.HAND, 1)).isEqualTo(3);

            spell.setKeywords(Set.of(Keyword.DASH));
            assertThat(svc.alternativeManaCostChange(gd, player1Id, spell, evoke, "{1}{R}", 0, Zone.HAND, 0)).isZero();
        }

        @Test
        @DisplayName("A permanent's alternative cost is priced from its own mana, not the spell's mana cost")
        void permanentAlternativeCostPricedFromItsOwnMana() {
            addSource(player1Id, new AlternativeCostForSpellsEffect("{1}", new CardTruePredicate()));
            addSource(player2Id, new MinimumSpellCostEffect(3));
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), eq(gd), eq(player1Id)))
                    .thenReturn(true);
            Card spell = new Card();
            spell.setManaCost("{6}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS);

            assertThat(svc.findAffordableAlternativeCostSelection(gd, player1Id, spell, pool,
                    paid -> svc.getTotalCostChange(gd, player1Id, spell, 0, Zone.HAND, paid, 0), Zone.HAND)).isNull();

            pool.add(ManaColor.COLORLESS, 2);
            var selection = svc.findAffordableAlternativeCostSelection(gd, player1Id, spell, pool,
                    paid -> svc.getTotalCostChange(gd, player1Id, spell, 0, Zone.HAND, paid, 0), Zone.HAND);
            assertThat(selection).isNotNull();
            assertThat(selection.paidManaCost()).isEqualTo("{1}");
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
            when(gameQueryService.handAlternativeCosts(gd, player1Id, card, null, Zone.HAND))
                    .thenReturn(List.of(printedFive, perpetualRed));
            gd.playerManaPools.get(player1Id).add(ManaColor.RED);

            assertThat(svc.canPayAlternateHandCast(gd, player1Id, card, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, printedFive, 0,
                    gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, perpetualRed, 0,
                    gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("A card can't be cast for an alternative cost when none of its alternative costs can be paid")
        void notPayableWhenNoAlternativeCostIs() {
            when(gameQueryService.handAlternativeCosts(gd, player1Id, card, null, Zone.HAND))
                    .thenReturn(List.of(printedFive, perpetualRed));
            gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 4);

            assertThat(svc.canPayAlternateHandCast(gd, player1Id, card, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
        }

        @Test
        @DisplayName("A generic change such as a chosen target's reduction or tax applies to the alternative cost")
        void genericChangeAppliesToAlternativeCost() {
            gd.playerManaPools.get(player1Id).add(ManaColor.RED, 4);

            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, printedFive, 0,
                    gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, printedFive, -1,
                    gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, perpetualRed, 3,
                    gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, perpetualRed, 4,
                    gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
        }

        @Test
        @DisplayName("An alternative cost without mana pays an increase that only reads the spell's cast cost")
        void alternativeCostWithoutManaPaysEveryCastCostIncrease() {
            Card captain = new Card();
            captain.addStaticEffect(new ModifyCastCostForCardsDrawnThisTurnEffect(1, true));
            gd.playerBattlefields.get(player2Id).add(new Permanent(captain));
            LibraryHistoryFixtures.drewCard(gd, player1Id, card);
            lenient().when(gameQueryService.canPlayerLoseLife(gd, player1Id)).thenReturn(true);
            AlternateHandCast payLife = new AlternateHandCast(List.of(new LifeCastingCost(2)));
            HandAlternativeCost printedLife = HandAlternativeCost.printed(payLife);

            assertThat(svc.handAlternativeCostWithoutManaIncrease(gd, player1Id, card, 0, Zone.HAND, 0)).isEqualTo(1);
            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, printedLife, 0,
                    gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
            gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS);
            assertThat(svc.canPayHandAlternativeCost(gd, player1Id, card, printedLife, 0,
                    gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }

        @Test
        @DisplayName("A minimum total cost judges an alternative cost without mana as costing nothing")
        void minimumCostJudgesAlternativeCostWithoutManaAsZero() {
            Card trinisphere = new Card();
            trinisphere.addStaticEffect(new MinimumSpellCostEffect(3));
            gd.playerBattlefields.get(player2Id).add(new Permanent(trinisphere));
            Card spell = new Card();
            spell.setManaCost("{4}{R}{R}");

            assertThat(svc.getCastCostModifier(gd, player1Id, spell)).isZero();
            assertThat(svc.handAlternativeCostWithoutManaIncrease(gd, player1Id, spell, 0, Zone.HAND, 0)).isEqualTo(3);
        }

        @Test
        @DisplayName("A generic change applies to a bestow cost, and a card without one can't pay it")
        void genericChangeAppliesToBestowCost() {
            Card bestowCard = new Card();
            bestowCard.addCastingOption(new BestowCast("{2}{W}"));
            gd.playerManaPools.get(player1Id).add(ManaColor.WHITE);

            assertThat(svc.canPayBestowCost(gd, player1Id, bestowCard, 0, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
            assertThat(svc.canPayBestowCost(gd, player1Id, bestowCard, -2, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
            assertThat(svc.canPayBestowCost(gd, player1Id, card, -2, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
        }

        @Test
        @DisplayName("A bestow cost's cost changes are judged by the Aura enchantment spell, not the creature card")
        void bestowCostJudgedAsAuraSpell() {
            Card enchantmentTax = new Card();
            enchantmentTax.addStaticEffect(new IncreaseSpellCostEffect(
                    new CardTypePredicate(CardType.ENCHANTMENT), 1, CostModificationScope.OPPONENT));
            Card creatureTax = new Card();
            creatureTax.addStaticEffect(new IncreaseSpellCostEffect(
                    new CardTypePredicate(CardType.CREATURE), 5, CostModificationScope.OPPONENT));
            gd.playerBattlefields.get(player2Id).add(new Permanent(enchantmentTax));
            gd.playerBattlefields.get(player2Id).add(new Permanent(creatureTax));
            evaluateCardTypePredicates();
            Card bestowCard = new Card();
            bestowCard.setType(CardType.CREATURE);
            bestowCard.addCastingOption(new BestowCast("{2}{W}"));
            gd.playerManaPools.get(player1Id).add(ManaColor.WHITE, 3);

            assertThat(svc.canPayBestowCost(gd, player1Id, bestowCard, 0, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isFalse();
            gd.playerManaPools.get(player1Id).add(ManaColor.WHITE);
            assertThat(svc.canPayBestowCost(gd, player1Id, bestowCard, 0, gd.playerManaPools.get(player1Id), gd.castingSourceZone(player1Id))).isTrue();
        }
    }

    @Nested
    @DisplayName("spellCastingAbilityGrantValues — casualty and conspire granted to a spell")
    class SpellCastingAbilityGrantValues {

        /** A grant of {@code ability} with {@code value} to every spell cast from {@code zone} (any when null). */
        private record Grant(Keyword grantedAbility, int abilityValue, Zone sourceZone)
                implements SpellCastingAbilityGrantingEffect {
            @Override
            public CardPredicate filter() {
                return null;
            }
        }

        @Test
        @DisplayName("Lists the card's perpetual grants, then each permanent's, of the asked ability and zone only")
        void listsMatchingGrantsInOrder() {
            Card spell = new Card();
            gd.perpetualCardSpellCastingAbilityGrants.put(spell.getId(),
                    new ArrayList<>(List.of(new Grant(Keyword.CASUALTY, 2, Zone.HAND))));
            Card granter = new Card();
            granter.addStaticEffect(new Grant(Keyword.CASUALTY, 1, null));
            granter.addStaticEffect(new Grant(Keyword.CONSPIRE, 0, null));
            granter.addStaticEffect(new Grant(Keyword.CASUALTY, 5, Zone.GRAVEYARD));
            gd.playerBattlefields.get(player1Id).add(new Permanent(granter));
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), any(), any(), eq(gd), eq(player1Id)))
                    .thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), any(), any(), eq(gd))).thenReturn(true);

            assertThat(svc.spellCastingAbilityGrantValues(gd, player1Id, spell, Keyword.CASUALTY, Zone.HAND))
                    .containsExactly(2, 1);
            assertThat(svc.spellCastingAbilityGrantValues(gd, player1Id, spell, Keyword.CONSPIRE, Zone.HAND))
                    .containsExactly(0);
        }

        @Test
        @DisplayName("A permanent that lost its abilities grants nothing")
        void lostAbilitiesGrantNothing() {
            Card spell = new Card();
            Card granter = new Card();
            granter.addStaticEffect(new Grant(Keyword.CASUALTY, 1, null));
            Permanent permanent = new Permanent(granter);
            gd.playerBattlefields.get(player1Id).add(permanent);
            when(gameQueryService.hasLostAllAbilities(gd, permanent)).thenReturn(true);

            assertThat(svc.spellCastingAbilityGrantValues(gd, player1Id, spell, Keyword.CASUALTY, Zone.HAND))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("Alternative costs a resolution cast pays through its mana payment")
    class ManaPaymentAlternativeCosts {

        private final Card spell = new Card();
        private Permanent jodah;
        private HandAlternativeCost jodahsCost;

        @org.junit.jupiter.api.BeforeEach
        void addJodah() {
            spell.setManaCost("{4}{G}{G}");
            Card source = new Card();
            source.addStaticEffect(new AlternativeCostForSpellsEffect("{W}{U}{B}{R}{G}", new CardTruePredicate()));
            jodah = new Permanent(source);
            gd.playerBattlefields.get(player1Id).add(jodah);
            jodahsCost = HandAlternativeCost.byPermanent(jodah.getId(),
                    new AlternateHandCast(List.of(new ManaCastingCost("{W}{U}{B}{R}{G}"))), null, false);
            lenient().when(gameQueryService.manaPaymentAlternativeCosts(gd, player1Id, spell, Zone.GRAVEYARD))
                    .thenReturn(List.of(jodahsCost));
            lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), eq(gd), eq(player1Id)))
                    .thenReturn(true);
        }

        private ManaPool pool(ManaColor... colors) {
            ManaPool pool = new ManaPool();
            for (ManaColor color : colors) {
                pool.add(color);
            }
            return pool;
        }

        @Test
        @DisplayName("Offers a permanent's alternative cost the mana pays")
        void offersAPayableAlternativeCost() {
            assertThat(svc.payableManaPaymentAlternativeCosts(gd, player1Id, spell, Zone.GRAVEYARD,
                    pool(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK, ManaColor.RED, ManaColor.GREEN)))
                    .containsExactly(jodahsCost);
        }

        @Test
        @DisplayName("Leaves out a permanent's alternative cost the mana doesn't pay")
        void leavesOutAnUnpayableAlternativeCost() {
            assertThat(svc.payableManaPaymentAlternativeCosts(gd, player1Id, spell, Zone.GRAVEYARD,
                    pool(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK, ManaColor.RED, ManaColor.RED)))
                    .isEmpty();
        }

        @Test
        @DisplayName("Selects only the alternative cost the cast names")
        void selectsOnlyTheNamedAlternativeCost() {
            ManaPool wubrg = pool(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK, ManaColor.RED, ManaColor.GREEN);

            assertThat(svc.alternativeCostSelection(gd, player1Id, spell, wubrg, paid -> 0, Zone.GRAVEYARD, null))
                    .isNull();
            assertThat(svc.alternativeCostSelection(gd, player1Id, spell, wubrg, paid -> 0, Zone.GRAVEYARD,
                    HandAlternativeCost.MANA_COST_ID)).isNull();
            var selection = svc.alternativeCostSelection(gd, player1Id, spell, wubrg, paid -> 0, Zone.GRAVEYARD,
                    jodahsCost.id());
            assertThat(selection).isNotNull();
            assertThat(selection.paidManaCost()).isEqualTo("{W}{U}{B}{R}{G}");
            assertThat(selection.sourcePermanentId()).isEqualTo(jodah.getId());
        }

        @Test
        @DisplayName("Names the permanent whose {0} a cast would pay by itself, and none when no free cast applies")
        void namesTheFreeCastsPermanent() {
            assertThat(svc.freeCastSourcePermanent(gd, player1Id, spell, Zone.GRAVEYARD)).isNull();
            Card rooftopStorm = new Card();
            rooftopStorm.addStaticEffect(new AlternativeCostForSpellsEffect("{0}", null));
            Permanent storm = new Permanent(rooftopStorm);
            gd.playerBattlefields.get(player1Id).add(storm);

            assertThat(svc.freeCastSourcePermanent(gd, player1Id, spell, Zone.GRAVEYARD)).isSameAs(storm);
            gd.announcedAlternativeCostId = HandAlternativeCost.MANA_COST_ID;
            assertThat(svc.freeCastSourcePermanent(gd, player1Id, spell, Zone.GRAVEYARD)).isNull();
        }

        private Permanent onceEachTurnFreeCast(int manaValueCap) {
            Card source = new Card();
            source.addStaticEffect(new AlternativeCostForSpellsEffect("{0}", null, CounterType.TIME, true));
            Permanent permanent = new Permanent(source);
            permanent.setCounterCount(CounterType.TIME, manaValueCap);
            gd.playerBattlefields.get(player1Id).add(permanent);
            return permanent;
        }

        @Test
        @DisplayName("Of several once-each-turn free casts the cast uses the one it names, else the one with the lowest limit")
        void choosesAmongOnceEachTurnFreeCasts() {
            Permanent larger = onceEachTurnFreeCast(9);
            Permanent smaller = onceEachTurnFreeCast(6);
            onceEachTurnFreeCast(5);

            assertThat(svc.freeCastSourceChoices(gd, player1Id, spell, Zone.HAND)).containsExactly(larger, smaller);
            assertThat(svc.freeCastSourcePermanent(gd, player1Id, spell, Zone.HAND)).isSameAs(smaller);

            gd.announcedAlternativeCostId = HandAlternativeCost.freeCastId(larger.getId());
            assertThat(svc.freeCastSourcePermanent(gd, player1Id, spell, Zone.HAND)).isSameAs(larger);

            gd.announcedAlternativeCostId = HandAlternativeCost.freeCastId(jodah.getId());
            assertThat(svc.hasAlternativeZeroCostFromBattlefield(gd, player1Id, spell)).isFalse();
        }

        @Test
        @DisplayName("There is no free cast to choose while one source applies, or an unlimited one does")
        void nothingToChooseBesideAnUnlimitedFreeCast() {
            onceEachTurnFreeCast(6);
            assertThat(svc.freeCastSourceChoices(gd, player1Id, spell, Zone.HAND)).isEmpty();

            onceEachTurnFreeCast(6);
            Card rooftopStorm = new Card();
            rooftopStorm.addStaticEffect(new AlternativeCostForSpellsEffect("{0}", null));
            Permanent storm = new Permanent(rooftopStorm);
            gd.playerBattlefields.get(player1Id).add(storm);

            assertThat(svc.freeCastSourceChoices(gd, player1Id, spell, Zone.HAND)).isEmpty();
            assertThat(svc.freeCastSourcePermanent(gd, player1Id, spell, Zone.HAND)).isSameAs(storm);
        }

        @Test
        @DisplayName("Gives the mana the named alternative cost pays, none for life or a free cast, and nothing for a cost that doesn't apply")
        void givesTheNamedAlternativeCostsMana() {
            HandAlternativeCost life = HandAlternativeCost.nextSpellLife(
                    new AlternateHandCast(List.of(new LifeCastingCost(6))),
                    new com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost());
            when(gameQueryService.manaPaymentAlternativeCosts(gd, player1Id, spell, Zone.GRAVEYARD))
                    .thenReturn(List.of(jodahsCost, life));

            assertThat(svc.alternativeManaCost(gd, player1Id, spell, Zone.GRAVEYARD, jodahsCost.id()))
                    .isEqualTo("{W}{U}{B}{R}{G}");
            assertThat(svc.alternativeManaCost(gd, player1Id, spell, Zone.GRAVEYARD, life.id()))
                    .isEmpty();
            assertThat(svc.alternativeManaCost(gd, player1Id, spell, Zone.GRAVEYARD,
                    HandAlternativeCost.FREE_CAST_ID)).isEmpty();
            assertThat(svc.alternativeManaCost(gd, player1Id, spell, Zone.GRAVEYARD,
                    HandAlternativeCost.permanentCostId(UUID.randomUUID()))).isNull();

            HandAlternativeCost blitz = HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_BLITZ,
                    new AlternateHandCast(List.of(new ManaCastingCost("{1}{R}"))));
            when(gameQueryService.handAlternativeCosts(gd, player1Id, spell, null, Zone.HAND)).thenReturn(List.of(blitz));
            assertThat(svc.alternativeManaCost(gd, player1Id, spell, Zone.HAND, blitz.id())).isEqualTo("{1}{R}");
        }
    }
}
