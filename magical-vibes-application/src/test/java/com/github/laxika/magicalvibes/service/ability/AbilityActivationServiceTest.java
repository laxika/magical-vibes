package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.rules.TapEvent.ProducedMana;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.effect.MotivateEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.model.rules.RulesEvent;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLog;

import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterCause;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilitiesOfChosenNameCantBeActivatedEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.CraftMaterialCost;
import com.github.laxika.magicalvibes.model.effect.ExileSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentCantActivateAbilitiesEffect;
import org.mockito.ArgumentMatchers;
import java.util.function.Predicate;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromControlledPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.ReduceActivationCostEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromGrantingPermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService;
import com.github.laxika.magicalvibes.service.cast.AbilityCostReductions;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbilityActivationServiceTest {

    private static final GameQueryService.StaticBonus EMPTY_BONUS = new GameQueryService.StaticBonus(
            0, 0, Set.of(), Set.of(), false, List.of(), List.of(), Set.of(), List.of(), Set.of(), Set.of(), false, false, false, false, Set.of(), false, 0, 0, false, false);

    @Mock private GraveyardService graveyardService;
    @Mock private GameQueryService gameQueryService;
    @Mock private DurationClock durationClock;
    @Mock private GameLogService gameLogService;
    /** The casting cost service adding a reduction of {2} by the ability's own text to the collected ones. */
    private static final org.mockito.stubbing.Answer<Integer> OWN_REDUCTION_OF_TWO = invocation -> {
        invocation.<AbilityCostReductions>getArgument(1).add(2, false);
        return 0;
    };

    @Mock private CastingCostService castingCostService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private ActivatedAbilityExecutionService activatedAbilityExecutionService;
    @Mock private AbilityStackEntryFactory abilityStackEntryFactory;
    @Mock private PlayerInputService playerInputService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private SpellEvents spellEvents;
    @Mock private com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService triggeredAbilityQueueService;
    @Mock private ExileService exileService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private GameMutationCoordinator mutationCoordinator;
    @Mock private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock private LandManaReplacementService landManaReplacementService;
    @Mock private ManaAbilityManaSupport manaAbilityManaSupport;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport permanentCounterSupport;
    @Mock private com.github.laxika.magicalvibes.service.target.ValidTargetService validTargetService;
    @Mock private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;

    @InjectMocks
    private AbilityActivationService service;

    private GameData gameData;
    private Player player1;
    private Player player2;
    private UUID player1Id;
    private UUID player2Id;
    private ActivationLegality activationLegality;

    @Test
    void removedPrintedAbilitiesAreUnavailableForActivation() {
        Card card = createArtifactWithOnceOnlyAbility();
        Permanent permanent = new Permanent(card);
        when(gameQueryService.computeStaticBonus(gameData, permanent)).thenReturn(EMPTY_BONUS);
        when(gameQueryService.hasLostAllAbilities(gameData, permanent)).thenReturn(true);

        assertThat(service.getEffectiveActivatedAbilities(gameData, permanent)).isEmpty();
    }

    @BeforeEach
    void setUp() {
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        PrintedCharacteristics.stubCasts(predicateEvaluationService, gameQueryService);
        lenient().when(manaAbilityManaSupport.provenanceOf(any(), any(Permanent.class)))
                .thenReturn(ManaProvenance.NONE);
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        player1 = new Player(player1Id, "Player1");
        player2 = new Player(player2Id, "Player2");

        gameData = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gameData.playerIds.add(player1Id);
        gameData.playerIds.add(player2Id);
        gameData.orderedPlayerIds.add(player1Id);
        gameData.orderedPlayerIds.add(player2Id);
        gameData.playerBattlefields.put(player1Id, new ArrayList<>());
        gameData.playerBattlefields.put(player2Id, new ArrayList<>());
        gameData.playerManaPools.put(player1Id, new ManaPool());
        gameData.playerManaPools.put(player2Id, new ManaPool());
        gameData.playerHands.put(player1Id, new ArrayList<>());
        gameData.playerHands.put(player2Id, new ArrayList<>());
        gameData.playerGraveyards.put(player1Id, new ArrayList<>());
        gameData.playerGraveyards.put(player2Id, new ArrayList<>());
        gameData.playerIdToName.put(player1Id, "Player1");
        gameData.playerIdToName.put(player2Id, "Player2");
        gameData.activePlayerId = player1Id;
        gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

        // The real cost handlers pay hand and graveyard costs through the mocked zone services.
        com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry costHandlers =
                com.github.laxika.magicalvibes.testutil.TestCostHandlers.registry(graveyardService, exileService,
                        gameLogService, predicateEvaluationService, gameQueryService);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "costHandlerRegistry", costHandlers);
        // The real activation costs ask the same handlers whether a cost can be paid.
        org.springframework.test.util.ReflectionTestUtils.setField(service, "activationCosts",
                new ActivationCosts(costHandlers, null, null, playerInputService, interactionHandlerRegistry,
                        mutationCoordinator, gameQueryService, null,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.cost.CounterPaymentSupport.class)));
        // The real spend rules judge which restricted mana an activation may spend.
        org.springframework.test.util.ReflectionTestUtils.setField(service, "manaSpendRules",
                new com.github.laxika.magicalvibes.service.cast.ManaSpendRules(gameQueryService,
                        predicateEvaluationService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.cast.CastingPermissionService.class)));
        // The real ledger counts activations against use restrictions.
        ActivationUseLedger activationUseLedger = new ActivationUseLedger(gameQueryService, amountEvaluationService);
        // A permanent is controlled by the player whose battlefield it is on, unless a test says otherwise.
        lenient().when(gameQueryService.findPermanentController(any(), any())).thenAnswer(invocation -> {
            GameData game = invocation.getArgument(0);
            UUID permanentId = invocation.getArgument(1);
            return game.playerBattlefields.entrySet().stream()
                    .filter(entry -> entry.getValue().stream().anyMatch(p -> p.getId().equals(permanentId)))
                    .map(java.util.Map.Entry::getKey)
                    .findFirst()
                    .orElse(null);
        });
        // A permanent has no static bonus unless a test says otherwise.
        lenient().when(gameQueryService.computeStaticBonus(any(), any())).thenReturn(EMPTY_BONUS);
        ActivationSources activationSources = new ActivationSources(gameQueryService);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "activationSources", activationSources);
        com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs.stub(gameQueryService, predicateEvaluationService);
        lenient().when(gameQueryService.counterReplacements().removableCounterCount(any(), any(), any())).thenCallRealMethod();
        lenient().when(gameQueryService.counterReplacements().removableCounterKinds(any(), any(), anyInt())).thenCallRealMethod();
        lenient().when(gameQueryService.counterReplacements().removableCounterTotal(any(), any())).thenCallRealMethod();
        lenient().when(gameQueryService.counterReplacements().hasCountersToRemove(any(), any(), any(), anyInt())).thenCallRealMethod();
        // The real legality checks ask the mocked query service about prohibitions.
        activationLegality = new ActivationLegality(gameQueryService, activationUseLedger, activationSources,
                predicateEvaluationService, conditionEvaluationService, castingCostService);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "activationLegality", activationLegality);
        // The real target checks ask the mocked target services.
        org.springframework.test.util.ReflectionTestUtils.setField(service, "activationTargets",
                new ActivationTargets(targetLegalityService, validTargetService, gameQueryService,
                        amountEvaluationService, playerInputService, mutationCoordinator));
        // No land-mana replacements unless a test says otherwise.
        lenient().when(landManaReplacementService.produce(eq(gameData), any(), any(), any(), anyInt(), any()))
                .thenReturn(new LandManaReplacementService.Resolution.Unchanged());
        // No Mana Reflection in these tests — every mana production is 1x.
        lenient().when(gameQueryService.manaProductionMultiplier(eq(gameData), any(UUID.class), any(Permanent.class)))
                .thenReturn(1);
        lenient().when(castingCostService.imposedSacrificeForAbility(
                        eq(gameData), any()))
                .thenReturn(java.util.Optional.empty());
        // No Angel of Jubilation — life payments and creature sacrifices are legal ability costs.
        lenient().when(gameQueryService.canPayLifeForCosts(gameData)).thenReturn(true);
        lenient().when(gameQueryService.canPayLifeForCosts(gameData, false)).thenReturn(true);
        lenient().when(gameQueryService.canPayLifeForCosts(gameData, true)).thenReturn(true);
        lenient().when(gameQueryService.canSacrificeCreaturesForCosts(gameData)).thenReturn(true);
        // Names are the printed ones (no copy or name-changing effects), as Pithing Needle reads them.
        lenient().when(gameQueryService.permanentHasName(eq(gameData), any(Permanent.class), any()))
                .thenAnswer(invocation -> invocation.getArgument(2) != null && invocation.getArgument(2)
                        .equals(invocation.<Permanent>getArgument(1).getCard().getName()));
    }

    @Test
    void beforeAttackersRestrictionDoesNotReopenInLaterCombat() {
        Card card = createArtifactWithTimingRestriction(ActivationTimingRestriction.ONLY_BEFORE_ATTACKERS_DECLARED);
        Permanent permanent = addReadyPermanent(player1Id, card);
        gameData.activePlayerId = player1Id;
        gameData.currentStep = TurnStep.BEGINNING_OF_COMBAT;
        PhaseFixtures.setCombatPhasesBegun(gameData, 2);
        when(gameQueryService.computeStaticBonus(gameData, permanent)).thenReturn(EMPTY_BONUS);

        assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("before attackers");
    }

    @Nested
    @DisplayName("checkManaCostFor — a card's ability judged against a given pool")
    class SourceCardManaAgainstAPool {

        private ActivatedAbility costing(String manaCost) {
            return new ActivatedAbility(false, manaCost, List.of(), "");
        }

        @Test
        @DisplayName("Phyrexian mana the pool can't pay needs 2 life its player can pay (CR 107.4f, 119.4)")
        void phyrexianManaNeedsLife() {
            ManaPaidFor paidFor = new ManaPaidFor.Ability(new Card(), null, ManaPaidFor.AbilityKind.ACTIVATED);
            when(gameQueryService.canPlayerLoseLife(gameData, player1Id)).thenReturn(true);
            when(gameQueryService.canPayLifeForCosts(gameData, false)).thenReturn(true);

            gameData.playerLifeTotals.put(player1Id, 2);
            assertThat(service.checkManaCostFor(gameData, player1Id, paidFor, costing("{B/P}"),
                    "{B/P}", 0, 0, new ManaPool())).isEmpty();

            gameData.playerLifeTotals.put(player1Id, 1);
            assertThat(service.checkManaCostFor(gameData, player1Id, paidFor, costing("{B/P}"),
                    "{B/P}", 0, 0, new ManaPool())).isPresent();
        }

        @Test
        @DisplayName("Life the ability's other costs take can't also pay its Phyrexian mana (CR 119.4)")
        void phyrexianManaNeedsLifeBesidesOtherCosts() {
            ManaPaidFor paidFor = new ManaPaidFor.Ability(new Card(), null, ManaPaidFor.AbilityKind.ACTIVATED);
            when(gameQueryService.canPlayerLoseLife(gameData, player1Id)).thenReturn(true);
            when(gameQueryService.canPayLifeForCosts(gameData, false)).thenReturn(true);
            ActivatedAbility ability = new ActivatedAbility(false, "{B/P}", List.of(new PayLifeCost(2)), "");

            gameData.playerLifeTotals.put(player1Id, 4);
            assertThat(service.checkManaCostFor(gameData, player1Id, paidFor, ability,
                    "{B/P}", 0, 0, new ManaPool())).isEmpty();

            gameData.playerLifeTotals.put(player1Id, 3);
            assertThat(service.checkManaCostFor(gameData, player1Id, paidFor, ability,
                    "{B/P}", 0, 0, new ManaPool())).isPresent();
        }

        @Test
        @DisplayName("Accepts a pool that covers the cost and the cost change, leaving that pool and the player's untouched")
        void acceptsACoveringPoolWithoutSpendingIt() {
            Card card = new Card();
            ManaPool hypothetical = new ManaPool();
            hypothetical.add(ManaColor.GREEN, 1);
            hypothetical.add(ManaColor.COLORLESS, 2);

            assertThat(service.checkManaCostFor(gameData, player1Id,
                    new ManaPaidFor.Ability(card, null, ManaPaidFor.AbilityKind.ACTIVATED),
                    costing("{1}{G}"), "{1}{G}", 0, 1,
                    hypothetical)).isEmpty();
            assertThat(hypothetical.getTotal()).isEqualTo(3);
            assertThat(gameData.playerManaPools.get(player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("A source that makes one mana of either color doesn't pay for two mana")
        void oneSourceOfTwoColorsPaysForOneMana() {
            VirtualManaPool potential = new VirtualManaPool();
            potential.addOneOf(List.of(Map.of(ManaUnit.plain(ManaColor.GREEN), 1),
                    Map.of(ManaUnit.plain(ManaColor.WHITE), 1)));
            ManaPaidFor paidFor = new ManaPaidFor.Ability(new Card(), null, ManaPaidFor.AbilityKind.ACTIVATED);

            assertThat(service.checkManaCostFor(gameData, player1Id, paidFor, costing("{G}"), "{G}", 0, 0, potential))
                    .isEmpty();
            assertThat(service.checkManaCostFor(gameData, player1Id, paidFor, costing("{1}{G}"), "{1}{G}", 0, 0,
                    potential)).isPresent();
        }

        @Test
        @DisplayName("Mana that only activates abilities pays an ability's cost but not a special action's (CR 116.2f)")
        void abilityOnlyManaPaysNoSpecialAction() {
            Card card = new Card();
            ManaPool pool = new ManaPool();
            new com.github.laxika.magicalvibes.model.effect.ManaRestriction.ArtifactSpellsOrAbilities()
                    .applyTo(pool, ManaColor.COLORLESS, 1);

            assertThat(service.checkManaCostFor(gameData, player1Id,
                    new ManaPaidFor.Ability(card, null, ManaPaidFor.AbilityKind.ACTIVATED),
                    costing("{1}"), "{1}", 0, 0, pool)).isEmpty();
            assertThat(service.checkManaCostFor(gameData, player1Id,
                    new ManaPaidFor.SpecialAction(), costing("{1}"), "{1}", 0, 0, pool)).isPresent();
        }

        @Test
        @DisplayName("Refuses a pool that can't cover the cost change, whatever the player's own pool holds")
        void refusesAPoolShortOfTheCostChange() {
            Card card = new Card();
            gameData.playerManaPools.get(player1Id).add(ManaColor.GREEN, 5);
            ManaPool hypothetical = new ManaPool();
            hypothetical.add(ManaColor.GREEN, 2);

            assertThat(service.checkManaCostFor(gameData, player1Id,
                    new ManaPaidFor.Ability(card, null, ManaPaidFor.AbilityKind.ACTIVATED),
                    costing("{1}{G}"), "{1}{G}", 0, 1,
                    hypothetical).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Not enough mana"));
        }
    }

    @Nested
    @DisplayName("activateAbility — source equipment costs")
    class ActivateAbilitySourceEquipmentCosts {

        @Test
        @DisplayName("ExileSourceEquipmentCost requires the granting Equipment on the battlefield")
        void exileSourceEquipmentCostRequiresGrantingEquipment() {
            Permanent creature = addReadyPermanent(player1Id, createCreatureCard("Equipped Creature", 2, 2));
            ActivatedAbility ability = new ActivatedAbility(
                    false, null, List.of(new ExileSourceEquipmentCost()), "Exile the granting Equipment")
                    .withGrantSource(UUID.randomUUID());

            assertThat(service.checkActivationLegality(
                    gameData, player1Id, creature, ability, 0, 0, new ManaPool(), 0).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("granting Equipment"));
        }
    }

    // =========================================================================
    // tapPermanent
    // =========================================================================

    @Nested
    @DisplayName("tapPermanent")
    class TapPermanent {

        @Test
        @DisplayName("Tapping a land awards the correct mana")
        void tappingLandAwardsMana() {
            Card island = createLandWithManaAbility("Island", ManaColor.BLUE);
            Permanent perm = addReadyPermanent(player1Id, island);
            when(gameQueryService.isLand(gameData, perm)).thenReturn(true);

            when(gameQueryService.intrinsicBasicLandManaColors(gameData, perm)).thenReturn(Set.of(ManaColor.BLUE));
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isCreature(gameData, perm)).thenReturn(false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            int blueBefore = pool.get(ManaColor.BLUE);

            service.tapPermanent(gameData, player1, 0);

            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(blueBefore + 1);
            assertThat(perm.isTapped()).isTrue();
            assertThat(rulesEvents(gameData)).contains(new TapEvent.LandTappedForMana(player1Id, perm.getId(),
                    new ProducedMana(Set.of(ManaColor.BLUE), false)));
            assertThat(rulesEvents(gameData)).contains(new TapEvent.BecameTapped(perm, player1Id, false));
            verify(mutationCoordinator).invalidateAllPlayerViews(gameData);
        }

        @Test
        @DisplayName("Tapping a land adds its mana recording what its source is")
        void tappingLandAddsManaWithItsSourcesProvenance() {
            Card island = createLandWithManaAbility("Island", ManaColor.BLUE);
            Permanent perm = addReadyPermanent(player1Id, island);
            when(gameQueryService.isLand(gameData, perm)).thenReturn(true);
            when(gameQueryService.intrinsicBasicLandManaColors(gameData, perm)).thenReturn(Set.of(ManaColor.BLUE));
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(manaAbilityManaSupport.provenanceOf(gameData, perm)).thenReturn(
                    ManaProvenance.of(ManaSourceTrait.LEGENDARY, ManaSourceTrait.BASIC_LAND));

            service.tapPermanent(gameData, player1, 0);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.getSourceMana(ManaSourceTrait.LEGENDARY, ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.BASIC_LAND, ManaColor.BLUE)).isEqualTo(1);
        }

        @Test
        @DisplayName("A replaced land hands the mana of its basic land type to the replacement service instead of adding it")
        void replacedLandManaIsProducedByTheReplacementService() {
            Card land = createLandWithManaAbility("Mountain", ManaColor.RED);
            Permanent perm = addReadyPermanent(player1Id, land);
            when(gameQueryService.isLand(gameData, perm)).thenReturn(true);
            when(gameQueryService.intrinsicBasicLandManaColors(gameData, perm)).thenReturn(Set.of(ManaColor.RED));

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isCreature(gameData, perm)).thenReturn(false);
            when(landManaReplacementService.produce(eq(gameData), eq(player1Id), eq(perm),
                    eq(Set.of(ManaColor.RED)), eq(1), any()))
                    .thenReturn(new LandManaReplacementService.Resolution.Prompted());

            service.tapPermanent(gameData, player1, 0);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.RED)).isZero();
            assertThat(perm.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Cannot tap an already tapped permanent")
        void cannotTapAlreadyTapped() {
            Card island = createLandWithManaAbility("Island", ManaColor.BLUE);
            Permanent perm = addReadyPermanent(player1Id, island);
            perm.tap();

            assertThatThrownBy(() -> service.tapPermanent(gameData, player1, 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("already tapped");
        }

        @Test
        @DisplayName("Cannot tap a permanent with no tap effects")
        void cannotTapWithNoTapEffects() {
            Card card = createCreatureCard("Grizzly Bears", 2, 2);
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> service.tapPermanent(gameData, player1, 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("no tap effects");
        }

        @Test
        @DisplayName("Summoning sick creature with tap-for-mana cannot be tapped")
        void summoningSickCreatureCannotTap() {
            Card elves = createCreatureWithTapAbility("Llanowar Elves", ManaColor.GREEN);
            Permanent perm = new Permanent(elves);
            // summoningSick is true by default
            gameData.playerBattlefields.get(player1Id).add(perm);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isSummoningSickForTapCost(gameData, perm, player1Id)).thenReturn(true);

            assertThatThrownBy(() -> service.tapPermanent(gameData, player1, 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("summoning sickness");
        }

        @Test
        @DisplayName("Summoning sick land can be tapped (lands are not creatures)")
        void summoningSickLandCanBeTapped() {
            Card island = createLandWithManaAbility("Island", ManaColor.BLUE);
            Permanent perm = new Permanent(island);
            // summoningSick is true by default for all permanents, but lands should still be tappable
            gameData.playerBattlefields.get(player1Id).add(perm);

            when(gameQueryService.intrinsicBasicLandManaColors(gameData, perm)).thenReturn(Set.of(ManaColor.BLUE));
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isCreature(gameData, perm)).thenReturn(false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            int blueBefore = pool.get(ManaColor.BLUE);

            service.tapPermanent(gameData, player1, 0);

            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(blueBefore + 1);
        }

        @Test
        @DisplayName("Arrest blocks creature tap abilities")
        void arrestBlocksCreatureTapAbilities() {
            Card elves = createCreatureWithTapAbility("Llanowar Elves", ManaColor.GREEN);
            Permanent perm = addReadyPermanent(player1Id, elves);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.hasAuraWithEffect(eq(gameData), eq(perm),
                    ArgumentMatchers.<Predicate<CardEffect>>argThat(matcher -> matcher != null
                            && matcher.test(EnchantedPermanentCantActivateAbilitiesEffect.includingManaAbilities()))))
                    .thenReturn(true);

            assertThatThrownBy(() -> service.tapPermanent(gameData, player1, 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("can't be activated");
        }

        @Test
        @DisplayName("Invalid permanent index throws")
        void invalidPermanentIndexThrows() {
            assertThatThrownBy(() -> service.tapPermanent(gameData, player1, 999))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid permanent index");
        }

        @Test
        @DisplayName("Tapping a land logs the action")
        void tappingLandLogsAction() {
            Card island = createLandWithManaAbility("Island", ManaColor.BLUE);
            Permanent perm = addReadyPermanent(player1Id, island);

            when(gameQueryService.intrinsicBasicLandManaColors(gameData, perm)).thenReturn(Set.of(ManaColor.BLUE));
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isCreature(gameData, perm)).thenReturn(false);

            service.tapPermanent(gameData, player1, 0);

            verify(gameLogService).append(eq(gameData), eq(GameLog.playerTaps("Player1", island)));
        }
    }

    // =========================================================================
    // activateAbility — tap/mana cost basics
    // =========================================================================

    @Nested
    @DisplayName("activateAbility — tap and mana costs")
    class ActivateAbilityTapAndMana {

        @Test
        @DisplayName("Exile X graveyard cards: insufficient cards are rejected before mana payment")
        void exileXGraveyardCostChecksAvailabilityBeforePayment() {
            Card card = createCreatureCard("Test Fiend", 4, 5);
            card.addActivatedAbility(new ActivatedAbility(
                    false,
                    "{X}",
                    List.of(ExileCardsFromGraveyardCost.x(), new DrawCardEffect()),
                    "{X}, Exile X cards from your graveyard: Draw a card."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 2);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, 2, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("graveyard");

            assertThat(gameData.playerManaPools.get(player1Id).getTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("Exiling a whole graveyard is refused as an activation cost")
        void exileWholeGraveyardIsNoActivationCost() {
            Card card = createCreatureCard("Test Fiend", 4, 5);
            card.addActivatedAbility(new ActivatedAbility(
                    false,
                    null,
                    List.of(ExileCardsFromGraveyardCost.all(), new DrawCardEffect()),
                    "Exile all cards from your graveyard: Draw a card."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("not an activation cost");
        }

        @Test
        @DisplayName("Tap ability: already tapped permanent throws")
        void tapAbilityAlreadyTappedThrows() {
            Card card = createArtifactWithTapAbility("Lux Cannon");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.tap();

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("already tapped");
        }

        @Test
        @DisplayName("Tap ability: summoning sick creature throws")
        void tapAbilitySummoningSickCreatureThrows() {
            Card creature = createCreatureWithActivatedTapAbility();
            Permanent perm = new Permanent(creature);
            // summoningSick is true by default
            gameData.playerBattlefields.get(player1Id).add(perm);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isSummoningSickForTapCost(gameData, perm, player1Id)).thenReturn(true);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("summoning sickness");
        }

        @Test
        @DisplayName("Tap ability waterbend cannot use its source to pay the waterbend cost")
        void tapAbilityWaterbendExcludesSource() {
            Card creature = createCreatureCard("Waterbending Tap Creature", 2, 2);
            creature.addActivatedAbility(new ActivatedAbility(
                    true,
                    null,
                    List.of(new WaterbendCost(1), BoostEffect.self(1, 1)),
                    "Waterbend {1}, {T}: Get bigger."
            ));
            Permanent perm = addReadyPermanent(player1Id, creature);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("waterbend");
            assertThat(perm.isTapped()).isFalse();
        }

        @Test
        @DisplayName("Mana cost: insufficient mana throws")
        void insufficientManaThrows() {
            Card artifact = createArtifactWithManaAbility("{2}");
            Permanent perm = addReadyPermanent(player1Id, artifact);
            // Do NOT add any mana

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("Mana cost: sufficient mana succeeds and is deducted")
        void sufficientManaSucceeds() {
            Card artifact = createArtifactWithManaAbility("{1}");
            Permanent perm = addReadyPermanent(player1Id, artifact);
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            verify(activatedAbilityExecutionService).completeActivation(
                    eq(gameData), eq(player1), eq(perm), any(), any(),
                    org.mockito.ArgumentMatchers.<PaidActivation>argThat(paid -> paid.xValue() == 0
                            && paid.targetId() == null && paid.targetZone() == null && paid.nonTargeting()
                            && paid.exiledCostCardSnapshot() == null));
        }

        @Test
        @DisplayName("Pay X life is checked before an activated ability's mana is paid")
        void payXLifeCostIsCheckedBeforeManaPayment() {
            Card card = createCreatureCard("Krumar Initiate", 2, 2);
            card.addActivatedAbility(new ActivatedAbility(
                    false,
                    "{X}{B}",
                    List.of(PayLifeCost.x()),
                    "{X}{B}: Pay X life."
            ).withXValue());
            Permanent perm = addReadyPermanent(player1Id, card);
            gameData.playerManaPools.get(player1Id).add(ManaColor.BLACK, 1);
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 2);
            gameData.playerLifeTotals.put(player1Id, 1);
            when(gameQueryService.canPlayerLoseLife(gameData, player1Id)).thenReturn(true);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, 2, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough life");

            assertThat(gameData.playerManaPools.get(player1Id).getTotal()).isEqualTo(3);
            verify(activatedAbilityExecutionService, times(0)).completeActivation(
                    any(), any(), any(), any(), any(),
                    any(PaidActivation.class));
        }

        @Test
        @DisplayName("Life-per-card-in-hand cost is checked before an activated ability's mana is paid")
        void payLifeForEachCardInHandIsCheckedBeforeManaPayment() {
            Card card = createCreatureCard("Hand Cost Creature", 2, 2);
            card.addActivatedAbility(new ActivatedAbility(
                    false,
                    "{1}",
                    List.of(new PayLifeCost(new CardsInHand(CountScope.CONTROLLER))),
                    "Pay one life for each card in hand."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);
            gameData.playerHands.get(player1Id).addAll(List.of(new Card(), new Card(), new Card()));
            gameData.playerLifeTotals.put(player1Id, 2);
            when(gameQueryService.canPlayerLoseLife(gameData, player1Id)).thenReturn(true);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, 0, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough life");

            assertThat(gameData.playerManaPools.get(player1Id).getTotal()).isEqualTo(1);
            verify(activatedAbilityExecutionService, times(0)).completeActivation(
                    any(), any(), any(), any(), any(),
                    any(PaidActivation.class));
        }

        @Test
        @DisplayName("Dynamic activation cost reduction lowers the generic mana requirement")
        void dynamicActivationCostReductionLowersManaRequirement() {
            Card artifact = createGenericArtifact("Cost Reducer");
            artifact.addActivatedAbility(new ActivatedAbility(
                    false,
                    "{3}",
                    List.of(new ReduceActivationCostEffect(new Fixed(2)),
                            PutCountersEffect.onSelf(CounterType.CHARGE)),
                    "Pay less mana to add a counter"
            ));
            Permanent perm = addReadyPermanent(player1Id, artifact);
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);

            when(castingCostService.addOwnActivationCostModifiers(eq(gameData), any(), any(), any(), eq(true)))
                    .thenAnswer(OWN_REDUCTION_OF_TWO);
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            assertThat(gameData.playerManaPools.get(player1Id).getTotal()).isZero();
            verify(activatedAbilityExecutionService).completeActivation(
                    eq(gameData), eq(player1), eq(perm), any(), any(),
                    org.mockito.ArgumentMatchers.<PaidActivation>argThat(paid -> paid.xValue() == 0
                            && paid.targetId() == null && paid.targetZone() == null && paid.nonTargeting()
                            && paid.exiledCostCardSnapshot() == null));
        }

        @Test
        @DisplayName("Target-aware activation cost reduction uses the chosen target")
        void targetAwareActivationCostReductionUsesChosenTarget() {
            Card artifact = createGenericArtifact("Target Cost Reducer");
            artifact.addActivatedAbility(new ActivatedAbility(
                    false,
                    "{3}",
                    List.of(new ReduceActivationCostEffect(new FixedIfCondition(new TargetPermanentMatches(new PermanentIsColorlessPredicate()), 2, 0)),
                            PutCountersEffect.onSelf(CounterType.CHARGE)),
                    "Pay less mana to add a counter"
            ));
            Permanent perm = addReadyPermanent(player1Id, artifact);
            UUID targetId = UUID.randomUUID();

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(castingCostService.addOwnActivationCostModifiers(eq(gameData), any(), any(),
                    argThat(context -> targetId.equals(context.targetPermanentId())), eq(true)))
                    .thenAnswer(OWN_REDUCTION_OF_TWO);

            assertThat(service.getActivatedAbilityAdditionalGenericCost(
                    gameData, player1Id, perm, 0, targetId, List.of())).isEqualTo(-2);
        }

        @Test
        @DisplayName("A targeting cost reduction lowers only the ability's generic mana, never below zero")
        void targetingCostReductionIsCappedAtGenericMana() {
            Card artifact = createGenericArtifact("Cheap Targeter");
            artifact.addActivatedAbility(new ActivatedAbility(
                    false, "{1}", List.of(PutCountersEffect.onSelf(CounterType.CHARGE)), "{1}: Add a counter"));
            Permanent perm = addReadyPermanent(player1Id, artifact);
            UUID targetId = UUID.randomUUID();

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(castingCostService.getTargetingAbilityCostReduction(
                    eq(gameData), eq(player1Id), eq(perm), any(), eq(targetId), any())).thenReturn(3);

            assertThat(service.getActivatedAbilityAdditionalGenericCost(
                    gameData, player1Id, perm, 0, targetId, List.of())).isEqualTo(-1);
        }

        @Test
        @DisplayName("No activated abilities on permanent throws")
        void noActivatedAbilitiesThrows() {
            Card card = createCreatureCard("Grizzly Bears", 2, 2);
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("no activated ability");
        }

        @Test
        @DisplayName("Invalid ability index throws")
        void invalidAbilityIndexThrows() {
            Card card = createArtifactWithTapAbility("Lux Cannon");
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, 99, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid ability index");
        }
    }

    @Nested
    @DisplayName("activateAbility — random discard costs")
    class ActivateAbilityRandomDiscardCost {

        /** The completion pays the costs the activation hands it. */
        @BeforeEach
        void payCostsAsTheActivationCompletes() {
            payCostsOnCompletion();
        }

        @Test
        @DisplayName("Pays every card required by a counted random-discard cost")
        void paysEveryRequiredRandomDiscard() {
            Card card = createArtifactWithRandomDiscardAbility(2);
            Permanent perm = addReadyPermanent(player1Id, card);
            Card first = createGenericArtifact("First discard");
            Card second = createGenericArtifact("Second discard");
            gameData.playerHands.get(player1Id).addAll(List.of(first, second));

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            assertThat(gameData.playerHands.get(player1Id)).isEmpty();
            // Each is discarded through the discard action, so madness applies (CR 702.35a).
            verify(graveyardService, times(2)).discardCard(eq(gameData), eq(player1Id), any(Card.class), eq(false));
        }

        @Test
        @DisplayName("Rejects a random-discard cost when the hand is too small")
        void rejectsTooFewRandomDiscardCards() {
            Card card = createArtifactWithRandomDiscardAbility(2);
            Permanent perm = addReadyPermanent(player1Id, card);
            gameData.playerHands.get(player1Id).add(createGenericArtifact("Only discard"));

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("2 cards");
            assertThat(gameData.playerHands.get(player1Id)).hasSize(1);
        }
    }

    // =========================================================================
    // activateAbility — timing restrictions
    // =========================================================================

    @Nested
    @DisplayName("activateAbility — timing restrictions")
    class ActivateAbilityTimingRestrictions {

        @Test
        @DisplayName("A special action paid only with mana can't be taken outside its sorcery timing and pays nothing")
        void manaOnlySpecialActionKeepsSorceryTiming() {
            Permanent perm = addReadyPermanent(player1Id, createCardWithManaOnlySpecialAction(
                    ActivationTimingRestriction.SORCERY_SPEED));
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS);
            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.BEGINNING_OF_COMBAT;
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("sorcery speed");

            assertThat(gameData.playerManaPools.get(player1Id).getTotal()).isEqualTo(1);
            verify(activatedAbilityExecutionService, never()).performSpecialAction(any(), any(), any(), any());
        }

        @Test
        @DisplayName("SORCERY_SPEED: cannot activate on opponent's turn")
        void sorcerySpeedCannotActivateOnOpponentTurn() {
            Card card = createArtifactWithTimingRestriction(ActivationTimingRestriction.SORCERY_SPEED);
            Permanent perm = addReadyPermanent(player1Id, card);

            gameData.activePlayerId = player2Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("sorcery speed");
        }

        @Test
        @DisplayName("SORCERY_SPEED: cannot activate outside main phase")
        void sorcerySpeedCannotActivateOutsideMainPhase() {
            Card card = createArtifactWithTimingRestriction(ActivationTimingRestriction.SORCERY_SPEED);
            Permanent perm = addReadyPermanent(player1Id, card);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.UPKEEP;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("main phase");
        }

        @Test
        @DisplayName("SORCERY_SPEED: cannot activate with non-empty stack")
        void sorcerySpeedCannotActivateWithStack() {
            Card card = createArtifactWithTimingRestriction(ActivationTimingRestriction.SORCERY_SPEED);
            Permanent perm = addReadyPermanent(player1Id, card);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;
            // Put something on the stack
            gameData.stack.add(new com.github.laxika.magicalvibes.model.StackEntry(
                    StackEntryType.CREATURE_SPELL, new Card(), player1Id, "Test spell", List.of()));

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("stack is empty");
        }

        @Test
        @DisplayName("SORCERY_SPEED: succeeds during own main phase with empty stack")
        void sorcerySpeedSucceedsDuringMainPhase() {
            Card card = createArtifactWithTimingRestriction(ActivationTimingRestriction.SORCERY_SPEED);
            Permanent perm = addReadyPermanent(player1Id, card);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            verify(activatedAbilityExecutionService).completeActivation(
                    eq(gameData), eq(player1), eq(perm), any(), any(),
                    org.mockito.ArgumentMatchers.<PaidActivation>argThat(paid -> paid.xValue() == 0
                            && paid.targetId() == null && paid.targetZone() == null && paid.nonTargeting()
                            && paid.exiledCostCardSnapshot() == null));
        }

        @Test
        @DisplayName("ONLY_DURING_YOUR_UPKEEP: wrong step throws")
        void upkeepOnlyWrongStepThrows() {
            Card card = createArtifactWithTimingRestriction(ActivationTimingRestriction.ONLY_DURING_YOUR_UPKEEP);
            Permanent perm = addReadyPermanent(player1Id, card);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("upkeep");
        }

        @Test
        @DisplayName("ONLY_DURING_YOUR_UPKEEP: opponent's upkeep throws")
        void upkeepOnlyOpponentTurnThrows() {
            Card card = createArtifactWithTimingRestriction(ActivationTimingRestriction.ONLY_DURING_YOUR_UPKEEP);
            Permanent perm = addReadyPermanent(player1Id, card);

            gameData.activePlayerId = player2Id;
            gameData.currentStep = TurnStep.UPKEEP;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("upkeep");
        }

        @Test
        @DisplayName("ONLY_DURING_YOUR_TURN_BEFORE_END_STEP: succeeds before the end step")
        void duringYourTurnBeforeEndStepSucceedsBeforeEndStep() {
            Card card = createArtifactWithTimingRestriction(
                    ActivationTimingRestriction.ONLY_DURING_YOUR_TURN_BEFORE_END_STEP);
            Permanent perm = addReadyPermanent(player1Id, card);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.POSTCOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            verify(activatedAbilityExecutionService).completeActivation(
                    eq(gameData), eq(player1), eq(perm), any(), any(),
                    org.mockito.ArgumentMatchers.<PaidActivation>argThat(paid -> paid.xValue() == 0
                            && paid.targetId() == null && paid.targetZone() == null && paid.nonTargeting()
                            && paid.exiledCostCardSnapshot() == null));
        }

        @Test
        @DisplayName("ONLY_DURING_YOUR_TURN_BEFORE_END_STEP: end step throws")
        void duringYourTurnBeforeEndStepThrowsAtEndStep() {
            Card card = createArtifactWithTimingRestriction(
                    ActivationTimingRestriction.ONLY_DURING_YOUR_TURN_BEFORE_END_STEP);
            Permanent perm = addReadyPermanent(player1Id, card);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.END_STEP;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("before the end step");
        }

        @Test
        @DisplayName("COVEN: fewer than three different powers throws")
        void covenInsufficientDifferentPowersThrows() {
            Card card = createCreatureWithTimingRestriction(ActivationTimingRestriction.COVEN, 1, 1);
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isCovenMet(gameData, player1Id)).thenReturn(false);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("different powers");
        }

        @Test
        @DisplayName("COVEN: three different powers succeeds")
        void covenThreeDifferentPowersSucceeds() {
            Card card = createCreatureWithTimingRestriction(ActivationTimingRestriction.COVEN, 1, 1);
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isCovenMet(gameData, player1Id)).thenReturn(true);

            activate(player1, 0, null, null, null, null);

            verify(activatedAbilityExecutionService).completeActivation(
                    eq(gameData), eq(player1), eq(perm), any(), any(),
                    org.mockito.ArgumentMatchers.<PaidActivation>argThat(paid -> paid.xValue() == 0
                            && paid.targetId() == null && paid.targetZone() == null && paid.nonTargeting()
                            && paid.exiledCostCardSnapshot() == null));
        }

        @Test
        @DisplayName("METALCRAFT: fewer than 3 artifacts throws")
        void metalcraftInsufficientArtifactsThrows() {
            Card card = createArtifactWithTimingRestriction(ActivationTimingRestriction.METALCRAFT);
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isMetalcraftMet(gameData, player1Id)).thenReturn(false);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("three or more artifacts");
        }

        @Test
        @DisplayName("METALCRAFT: exactly 3 artifacts succeeds")
        void metalcraftThreeArtifactsSucceeds() {
            Card card = createArtifactWithTimingRestriction(ActivationTimingRestriction.METALCRAFT);
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isMetalcraftMet(gameData, player1Id)).thenReturn(true);

            activate(player1, 0, null, null, null, null);

            verify(activatedAbilityExecutionService).completeActivation(
                    eq(gameData), eq(player1), eq(perm), any(), any(),
                    org.mockito.ArgumentMatchers.<PaidActivation>argThat(paid -> paid.xValue() == 0
                            && paid.targetId() == null && paid.targetZone() == null && paid.nonTargeting()
                            && paid.exiledCostCardSnapshot() == null));
        }

        @Test
        @DisplayName("POWER_4_OR_GREATER: low power creature throws")
        void power4OrGreaterLowPowerThrows() {
            Card card = createCreatureWithTimingRestriction(ActivationTimingRestriction.POWER_4_OR_GREATER, 2, 2);
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.getEffectivePower(gameData, perm)).thenReturn(2);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("power is 4 or greater");
        }

        @Test
        @DisplayName("POWER_4_OR_GREATER: high power creature succeeds")
        void power4OrGreaterHighPowerSucceeds() {
            Card card = createCreatureWithTimingRestriction(ActivationTimingRestriction.POWER_4_OR_GREATER, 5, 5);
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.getEffectivePower(gameData, perm)).thenReturn(5);

            activate(player1, 0, null, null, null, null);

            verify(activatedAbilityExecutionService).completeActivation(
                    eq(gameData), eq(player1), eq(perm), any(), any(),
                    org.mockito.ArgumentMatchers.<PaidActivation>argThat(paid -> paid.xValue() == 0
                            && paid.targetId() == null && paid.targetZone() == null && paid.nonTargeting()
                            && paid.exiledCostCardSnapshot() == null));
        }
    }

    // =========================================================================
    // activateAbility — loyalty abilities
    // =========================================================================

    @Nested
    @DisplayName("activateAbility — loyalty abilities")
    class ActivateAbilityLoyalty {

        @Test
        @DisplayName("Cannot activate loyalty ability on opponent's turn")
        void cannotActivateLoyaltyOnOpponentTurn() {
            Card card = createPlaneswalkerCard("Koth of the Hammer");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.LOYALTY, 3);

            gameData.activePlayerId = player2Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Loyalty abilities");
        }

        @Test
        @DisplayName("Cannot activate loyalty ability while planeswalker loyalty abilities are locked")
        void cannotActivateLoyaltyWhileLocked() {
            Card card = createPlaneswalkerCard("Koth of the Hammer");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.LOYALTY, 3);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isPlaneswalkerLoyaltyAbilityLocked(gameData, perm, player1Id)).thenReturn(true);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("can't be activated");
        }

        @Test
        @DisplayName("Cannot activate loyalty ability outside main phase")
        void cannotActivateLoyaltyOutsideMainPhase() {
            Card card = createPlaneswalkerCard("Koth of the Hammer");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.LOYALTY, 3);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.UPKEEP;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("main phase");
        }

        @Test
        @DisplayName("Cannot activate loyalty ability with non-empty stack")
        void cannotActivateLoyaltyWithStack() {
            Card card = createPlaneswalkerCard("Koth of the Hammer");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.LOYALTY, 3);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;
            gameData.stack.add(new com.github.laxika.magicalvibes.model.StackEntry(
                    StackEntryType.CREATURE_SPELL, new Card(), player1Id, "Test spell", List.of()));

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("stack is empty");
        }

        @Test
        @DisplayName("Cannot activate loyalty ability twice per turn")
        void cannotActivateLoyaltyTwicePerTurn() {
            Card card = createPlaneswalkerCard("Koth of the Hammer");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.LOYALTY, 5);
            CombatHistoryFixtures.activated(gameData, player1Id, perm, card.getActivatedAbilities().getFirst());

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("one loyalty ability");
        }

        @Test
        @DisplayName("Cannot activate negative loyalty ability with insufficient counters")
        void cannotActivateNegativeLoyaltyWithInsufficientCounters() {
            Card card = createPlaneswalkerWithNegativeLoyalty("Koth of the Hammer", -2);
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.LOYALTY, 1); // Need at least 2

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough loyalty counters");
        }

        @Test
        @DisplayName("Illegal target rewinds the activation with no loyalty paid (CR 601.2)")
        void illegalTargetDoesNotPayLoyalty() {
            Card card = createPlaneswalkerCard("Koth of the Hammer");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.LOYALTY, 3);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            doReturn(Optional.of(GameText.plain("Invalid target")))
                    .when(targetLegalityService).checkActivatedAbilityTargeting(
                            any(), any(), any(), any(), any(), any(), any(), anyInt());

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid target");

            assertThat(perm.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
            assertThat(ActivationHistory.loyaltyActivations(gameData.wholeTurnHistory(), perm.getId())).isEqualTo(0);
        }

        @Test
        @DisplayName("Positive loyalty cost adds counters")
        void positiveLoyaltyCostAddsCounters() {
            Card card = createPlaneswalkerCard("Koth of the Hammer");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.LOYALTY, 3);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            // No counter-placement replacement (Vorinclex): the +1 cost places exactly one counter.
            when(gameQueryService.counterReplacements().replaceCounters(gameData, perm, CounterType.LOYALTY, 1, player1Id,
                    CounterCause.COST)).thenReturn(1);

            activate(player1, 0, null, null, null, null);

            // +1 loyalty cost
            assertThat(perm.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
            verify(permanentCounterSupport).announceCountersPut(gameData, perm, Map.of(CounterType.LOYALTY, 1), player1Id);
        }
    }

    // =========================================================================
    // activateAbility — Pithing Needle / Arrest
    // =========================================================================

    @Nested
    @DisplayName("activateAbility — Pithing Needle and Arrest")
    class ActivateAbilityBlockers {

        @Test
        @DisplayName("Pithing Needle blocks non-mana activated abilities")
        void pithingNeedleBlocksNonManaAbilities() {
            Card card = createArtifactWithTapAbility("Lux Cannon");
            Permanent perm = addReadyPermanent(player1Id, card);

            addPithingNeedle(player2Id, "Lux Cannon");

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("can't be activated")
                    .hasMessageContaining("Pithing Needle");
        }

        @Test
        @DisplayName("Pithing Needle does not block mana abilities (tested via tapPermanent)")
        void pithingNeedleDoesNotBlockManaAbilities() {
            Card island = createLandWithManaAbility("Island", ManaColor.BLUE);
            Permanent perm = addReadyPermanent(player1Id, island);

            addPithingNeedle(player2Id, "Island");

            when(gameQueryService.intrinsicBasicLandManaColors(gameData, perm)).thenReturn(Set.of(ManaColor.BLUE));
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isCreature(gameData, perm)).thenReturn(false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            int blueBefore = pool.get(ManaColor.BLUE);

            // tapPermanent does not check Pithing Needle for mana abilities
            service.tapPermanent(gameData, player1, 0);

            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(blueBefore + 1);
        }

        @Test
        @DisplayName("Pithing Needle naming a different card does not block")
        void pithingNeedleDifferentNameDoesNotBlock() {
            Card card = createArtifactWithTapAbility("Lux Cannon");
            Permanent perm = addReadyPermanent(player1Id, card);

            addPithingNeedle(player2Id, "Grizzly Bears");

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            verify(activatedAbilityExecutionService).completeActivation(
                    eq(gameData), eq(player1), eq(perm), any(), any(),
                    org.mockito.ArgumentMatchers.<PaidActivation>argThat(paid -> paid.xValue() == 0
                            && paid.targetId() == null && paid.targetZone() == null && paid.nonTargeting()
                            && paid.exiledCostCardSnapshot() == null));
        }

        @Test
        @DisplayName("Arrest blocks all activated abilities of enchanted creature")
        void arrestBlocksAllAbilities() {
            Card card = createCreatureCard("Nantuko Husk", 2, 2);
            card.addActivatedAbility(new ActivatedAbility(
                    false, null, List.of(SacrificePermanentCost.creature(), BoostEffect.self(2, 2)), "Sacrifice a creature: +2/+2"
            ));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.hasAuraWithEffect(eq(gameData), eq(perm),
                    ArgumentMatchers.<Predicate<CardEffect>>argThat(matcher -> matcher != null
                            && matcher.test(EnchantedPermanentCantActivateAbilitiesEffect.includingManaAbilities()))))
                    .thenReturn(true);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("can't be activated");
        }
    }

    // =========================================================================
    // activateAbility — counter costs
    // =========================================================================

    @Nested
    @DisplayName("activateAbility — counter costs")
    class ActivateAbilityCounterCosts {

        /**
         * The counter cost handlers find the permanents they pay with on the battlefield, and the completion pays the
         * costs the activation hands it.
         */
        @BeforeEach
        void findPermanentsOnTheBattlefield() {
            payCostsOnCompletion();
            lenient().when(gameQueryService.findPermanentById(eq(gameData), any(UUID.class))).thenAnswer(invocation ->
                    gameData.playerBattlefields.values().stream().flatMap(List::stream)
                            .filter(permanent -> permanent.getId().equals(invocation.getArgument(1)))
                            .findFirst().orElse(null));
        }

        @Test
        @DisplayName("RemoveCounterFromSourceCost(CHARGE): insufficient counters throws")
        void removeChargeCountersInsufficientThrows() {
            Card card = createArtifactWithChargeCounterAbility(3);
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.CHARGE, 2);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough counters to remove");
        }

        @Test
        @DisplayName("RemoveCounterFromSourceCost(CHARGE): removes exactly the required count")
        void removeChargeCountersExactCount() {
            Card card = createArtifactWithChargeCounterAbility(3);
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.CHARGE, 5);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            assertThat(perm.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
        }

        @Test
        @DisplayName("RemoveCounterFromSourceCost: no counters throws")
        void removeCounterNoCountersThrows() {
            Card card = createArtifactWithRemoveCounterAbility();
            Permanent perm = addReadyPermanent(player1Id, card);
            // No counters on the permanent

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough counters to remove");
        }

        @Test
        @DisplayName("RemoveCounterFromSourceCost: asks which kind to remove when the source has several kinds")
        void removeCounterAsksForKindWhenSeveralArePresent() {
            Card card = createArtifactWithRemoveCounterAbility();
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            perm.setCounterCount(CounterType.CHARGE, 1);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            verify(interactionHandlerRegistry).begin(eq(gameData), argThat(interaction ->
                    interaction instanceof PendingInteraction.ColorChoice choice
                            && choice.context() instanceof com.github.laxika.magicalvibes.model.ChoiceContext.ActivationCounterKindChoice kinds
                            && kinds.counterTypes().containsAll(List.of(CounterType.PLUS_ONE_PLUS_ONE, CounterType.CHARGE))
                            && kinds.counterTypes().size() == 2));
            assertThat(gameData.pendingActivation).isNotNull();
            assertThat(gameData.pendingActivation.request().chosenCounterTypes()).isEmpty();
            assertThat(perm.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
            assertThat(perm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("Remove X counters of any kind from one permanent: asks the kind of each counter when several kinds are present")
        void removeXCountersFromOnePermanentAsksForEachKind() {
            Card card = new Card();
            card.setName("Test Refinery");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            card.setColor(null);
            card.addActivatedAbility(new ActivatedAbility(
                    false, null, List.of(
                            RemoveOneOrMoreCountersFromControlledPermanentsCost.xFromOnePermanent(CounterType.ANY, null),
                            PutCountersEffect.onSelf(CounterType.CHARGE)),
                    "Remove X counters from a permanent you control: Put a charge counter on this artifact."
            ).withXValue());
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            perm.setCounterCount(CounterType.KI, 1);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.findPermanentById(gameData, perm.getId())).thenReturn(perm);

            activate(player1, 0, null, 2, null, null);

            verify(interactionHandlerRegistry).begin(eq(gameData), argThat(interaction ->
                    interaction instanceof PendingInteraction.ColorChoice choice
                            && choice.context() instanceof com.github.laxika.magicalvibes.model.ChoiceContext.ActivationCounterKindChoice kinds
                            && java.util.Set.copyOf(kinds.counterTypes()).equals(java.util.Set.of(CounterType.PLUS_ONE_PLUS_ONE, CounterType.KI))
                            && choice.prompt().renderPublic().contains("1 of 2")));
            assertThat(gameData.pendingActivation).isNotNull();
            assertThat(perm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(perm.getCounterCount(CounterType.KI)).isEqualTo(1);
        }

        @Test
        @DisplayName("RemoveCounterFromSourceCost: removes +1/+1 if no -1/-1 counters")
        void removeCounterFallsToPlusOnePlusOne() {
            Card card = createArtifactWithRemoveCounterAbility();
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            assertThat(perm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("RemoveCounterFromSourceCost: removes a brick counter")
        void removeBrickCounter() {
            Card card = new Card();
            card.setName("Sunset Pyramid");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            card.setColor(null);
            card.addActivatedAbility(new ActivatedAbility(
                    false, "{2}", List.of(
                            new RemoveCounterFromSourceCost(1, CounterType.BRICK),
                            PutCountersEffect.onSelf(CounterType.CHARGE)),
                    "Remove a brick counter"
            ));
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.BRICK, 3);
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 2);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            assertThat(perm.getCounterCount(CounterType.BRICK)).isEqualTo(2);
        }

        @Test
        @DisplayName("RemoveCounterFromGrantingPermanentCost removes a counter from the granting permanent")
        void removeCounterFromGrantingPermanent() {
            Card card = createCreatureCard("Test Creature", 2, 2);
            Permanent aura = addReadyPermanent(player2Id, createCreatureCard("Test Aura", 0, 0));
            aura.setCounterCount(CounterType.TASK, 2);
            ActivatedAbility ability = new ActivatedAbility(
                    true,
                    null,
                    List.of(new RemoveCounterFromGrantingPermanentCost(1, CounterType.TASK)),
                    "Remove a task counter from the granting Aura"
            ).withGrantSource(aura.getId());
            card.addActivatedAbility(ability);
            Permanent creature = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, creature)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.findPermanentById(gameData, aura.getId())).thenReturn(aura);

            activate(player1, 0, null, null, null, null);

            assertThat(aura.getCounterCount(CounterType.TASK)).isEqualTo(1);
        }
    }

    /**
     * Makes the mocked completion pay the costs the activation hands it through the real activation costs, as
     * {@link ActivatedAbilityExecutionService#completeActivation} does.
     */
    private void payCostsOnCompletion() {
        ActivationCosts activationCosts = (ActivationCosts) org.springframework.test.util.ReflectionTestUtils
                .getField(service, "activationCosts");
        lenient().doAnswer(invocation -> {
            Player player = invocation.getArgument(1);
            Permanent source = invocation.getArgument(2);
            PaidActivation paid = invocation.getArgument(5);
            activationCosts.pay(com.github.laxika.magicalvibes.service.cost.CostContext.activation(gameData, player,
                            source.getCard(), source.getId()).withAbility(invocation.getArgument(3)), paid.costs(),
                    paid.xValue(), paid.costObjects());
            return null;
        }).when(activatedAbilityExecutionService).completeActivation(any(), any(), any(), any(), any(), any());
    }

    private Card createCard(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        card.setManaCost("{0}");
        return card;
    }

    // =========================================================================
    // activateAbility — sacrifice creature cost (permanent-choice handler flow)
    // =========================================================================

    @Nested
    @DisplayName("activateAbility — sacrifice creature cost")
    class ActivateAbilitySacrificeCreature {

        @Test
        @DisplayName("Sacrifice creature cost: auto-pays when only one creature is available")
        void sacrificeCreatureCostAutoPaysSingleCreature() {
            Card huskCard = createCreatureCard("Nantuko Husk", 2, 2);
            huskCard.addActivatedAbility(new ActivatedAbility(
                    false, null, List.of(SacrificePermanentCost.creature(), BoostEffect.self(2, 2)),
                    "Sacrifice a creature: +2/+2"
            ));
            Permanent husk = addReadyPermanent(player1Id, huskCard);

            // Only husk on the battlefield — 1 creature = auto-pay
            when(gameQueryService.computeStaticBonus(gameData, husk)).thenReturn(EMPTY_BONUS);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(husk), any(), any())).thenReturn(true);
            when(gameQueryService.canChooseToSacrificeForCosts(eq(gameData), eq(husk), any())).thenReturn(true);
            when(gameQueryService.findPermanentById(gameData, husk.getId())).thenReturn(husk);

            activate(player1, 0, null, null, null, null);

            // The only creature is chosen without a prompt; the activation's completion sacrifices it.
            verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(), anyString());
            verify(activatedAbilityExecutionService).completeActivation(eq(gameData), eq(player1), eq(husk), any(),
                    any(), org.mockito.ArgumentMatchers.<PaidActivation>argThat(paid ->
                            paid.costs().equals(List.of(SacrificePermanentCost.creature()))
                                    && paid.costObjects().getFirst().permanentIds().equals(List.of(husk.getId()))));
        }

        @Test
        @DisplayName("Sacrifice creature cost: prompts when multiple creatures are available")
        void sacrificeCreatureCostPromptsMultipleCreatures() {
            Card huskCard = createCreatureCard("Nantuko Husk", 2, 2);
            huskCard.addActivatedAbility(new ActivatedAbility(
                    false, null, List.of(SacrificePermanentCost.creature(), BoostEffect.self(2, 2)),
                    "Sacrifice a creature: +2/+2"
            ));
            Permanent husk = addReadyPermanent(player1Id, huskCard);

            Card bearsCard = createCreatureCard("Grizzly Bears", 2, 2);
            Permanent bears = addReadyPermanent(player1Id, bearsCard);

            // 2 creatures on battlefield — prompts for choice
            when(gameQueryService.computeStaticBonus(gameData, husk)).thenReturn(EMPTY_BONUS);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(husk), any(), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(bears), any(), any())).thenReturn(true);
            when(gameQueryService.canChooseToSacrificeForCosts(eq(gameData), eq(husk), any())).thenReturn(true);
            when(gameQueryService.canChooseToSacrificeForCosts(eq(gameData), eq(bears), any())).thenReturn(true);

            activate(player1, 0, null, null, null, null);

            verify(playerInputService).beginPermanentChoice(eq(gameData), eq(player1Id), any(), any(), eq("Choose a permanent to sacrifice (a creature)."));
            verify(mutationCoordinator).invalidateAllPlayerViews(gameData);
        }

        @Test
        @DisplayName("Sacrifice creature cost: validateCanPay throws when no creatures available")
        void validateCanPayThrowsWhenNoCreatures() {
            Card artifactCard = createGenericArtifact("Phyrexian Altar");
            artifactCard.addActivatedAbility(new ActivatedAbility(
                    false, null, List.of(SacrificePermanentCost.creature(), BoostEffect.self(2, 2)),
                    "Sacrifice a creature: +2/+2"
            ));
            Permanent artifact = addReadyPermanent(player1Id, artifactCard);

            // No creatures on P1's battlefield — only a non-creature artifact
            when(gameQueryService.computeStaticBonus(gameData, artifact)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("No permanent to sacrifice matching: a creature");
        }

        @Test
        @DisplayName("Sacrifice creature cost: only considers controller's creatures")
        void onlyConsidersControllerCreatures() {
            Card artifactCard = createGenericArtifact("Phyrexian Altar");
            artifactCard.addActivatedAbility(new ActivatedAbility(
                    false, null, List.of(SacrificePermanentCost.creature(), BoostEffect.self(2, 2)),
                    "Sacrifice a creature: +2/+2"
            ));
            Permanent artifact = addReadyPermanent(player1Id, artifactCard);

            // Opponent has a creature, but player 1 has none
            Card bearsCard = createCreatureCard("Grizzly Bears", 2, 2);
            addReadyPermanent(player2Id, bearsCard);

            when(gameQueryService.computeStaticBonus(gameData, artifact)).thenReturn(EMPTY_BONUS);

            // getValidChoiceIds only checks player1's battlefield, so opponent's creature is invisible
            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("No permanent to sacrifice matching: a creature");
        }

        @Test
        @DisplayName("Sacrifice creature cost: refused while an Angel of Jubilation effect is out")
        void sacrificeCreatureCostRefusedWhenCreaturesCantBeSacrificed() {
            Card huskCard = createCreatureCard("Nantuko Husk", 2, 2);
            huskCard.addActivatedAbility(new ActivatedAbility(
                    false, null, List.of(SacrificePermanentCost.creature(), BoostEffect.self(2, 2)),
                    "Sacrifice a creature: +2/+2"
            ));
            Permanent husk = addReadyPermanent(player1Id, huskCard);

            when(gameQueryService.computeStaticBonus(gameData, husk)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.canSacrificeCreaturesForCosts(gameData)).thenReturn(false);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Players can't sacrifice creatures to activate abilities");
        }
    }

    // =========================================================================
    // activateAbility — per-turn activation limit
    // =========================================================================

    @Nested
    @DisplayName("activateAbility — activation limits")
    class ActivateAbilityLimits {

        @Test
        @DisplayName("A special action paid only with mana counts toward its per-turn activation limit")
        void manaOnlySpecialActionCountsTowardItsLimit() {
            Card card = new Card();
            card.setName("Test Special Action Artifact");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            card.addActivatedAbility(new ActivatedAbility(
                    false, "{1}", List.of(new MotivateEffect()), "Limited special action"
            ).withMaxActivationsPerTurn(1));
            Permanent perm = addReadyPermanent(player1Id, card);
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS);
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS);
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            verify(activatedAbilityExecutionService).performSpecialAction(eq(gameData), eq(player1), eq(perm), any());
            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(gameData.playerManaPools.get(player1Id).getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("Activation limit per turn blocks excess activations")
        void activationLimitBlocksExcess() {
            Card card = createArtifactWithLimitedAbility(1);
            Permanent perm = addReadyPermanent(player1Id, card);

            // Simulate one activation already recorded this turn
            gameData.turnRecords.activatedAbilityUses
                    .computeIfAbsent(perm.getId(), k -> new java.util.concurrent.ConcurrentHashMap<>())
                    .put(0, 1);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
        }

        @Test
        @DisplayName("Activate-only-once blocks a second activation in a later turn")
        void activateOnlyOnceBlocksLaterTurn() {
            Card card = createArtifactWithOnceOnlyAbility();
            Permanent perm = addReadyPermanent(player1Id, card);

            // A previous turn's activation: the per-turn map has been cleared, the per-game one has not.
            gameData.activatedAbilityUsesThisGame
                    .computeIfAbsent(perm.getId(), k -> new java.util.concurrent.ConcurrentHashMap<>())
                    .put(0, 1);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThatThrownBy(() -> activate(player1, 0, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once");
        }

        @Test
        @DisplayName("Activate-only-once allows the first activation and records it for the game")
        void activateOnlyOnceAllowsFirstActivation() {
            Card card = createArtifactWithOnceOnlyAbility();
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            activate(player1, 0, null, null, null, null);

            assertThat(gameData.activatedAbilityUsesThisGame.get(perm.getId()).get(0)).isEqualTo(1);
        }
    }

    // =========================================================================
    // canActivateAbility (pure legality query)
    // =========================================================================

    @Nested
    @DisplayName("who may activate an ability — requireReachableAbility, permitsActivator, getBarredAbilityIndices")
    class WhoMayActivate {

        private Permanent permanentWithAbilities(UUID controllerId, ActivatedAbility... abilities) {
            Card card = createCreatureCard("Flailing Soldier", 2, 2);
            for (ActivatedAbility ability : abilities) {
                card.addActivatedAbility(ability);
            }
            Permanent permanent = addReadyPermanent(controllerId, card);
            lenient().when(gameQueryService.findPermanentController(gameData, permanent.getId()))
                    .thenReturn(controllerId);
            lenient().when(gameQueryService.computeStaticBonus(gameData, permanent)).thenReturn(EMPTY_BONUS);
            return permanent;
        }

        @Test
        @DisplayName("Every ability of a permanent the player controls is reachable")
        void controllerReachesEveryAbility() {
            Permanent permanent = permanentWithAbilities(player1Id,
                    new ActivatedAbility(false, "{1}", List.of(), "{1}: controller-only ability"));

            assertThatCode(() -> service.requireReachableAbility(gameData, player1Id, permanent, 0))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Another player reaches an ability any player may activate")
        void otherPlayerReachesAnyPlayerAbility() {
            Permanent permanent = permanentWithAbilities(player1Id,
                    new ActivatedAbility(false, "{1}", List.of(), "{1}: controller-only ability"),
                    new ActivatedAbility(false, "{W}", List.of(), "{W}: Any player may activate this ability.")
                            .withActivatableByAnyPlayer());

            assertThatCode(() -> service.requireReachableAbility(gameData, player2Id, permanent, 1))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Another player can't reach an ability only its controller may activate")
        void otherPlayerCantReachControllerOnlyAbility() {
            Permanent permanent = permanentWithAbilities(player1Id,
                    new ActivatedAbility(false, "{1}", List.of(), "{1}: controller-only ability"),
                    new ActivatedAbility(false, "{W}", List.of(), "{W}: Any player may activate this ability.")
                            .withActivatableByAnyPlayer());

            assertThatThrownBy(() -> service.requireReachableAbility(gameData, player2Id, permanent, 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("You cannot activate that ability");
        }

        @Test
        @DisplayName("Another player can't name an ability index the permanent doesn't have")
        void otherPlayerCantReachMissingAbility() {
            Permanent permanent = permanentWithAbilities(player1Id,
                    new ActivatedAbility(false, "{W}", List.of(), "{W}: Any player may activate this ability.")
                            .withActivatableByAnyPlayer());

            assertThatThrownBy(() -> service.requireReachableAbility(gameData, player2Id, permanent, 1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("You cannot activate that ability");
        }

        @Test
        @DisplayName("The owner reaches an owner-only ability of a permanent another player controls")
        void ownerReachesOwnerOnlyAbilityOfStolenPermanent() {
            Permanent permanent = permanentWithAbilities(player2Id,
                    new ActivatedAbility(false, null, List.of(), "owner-only ability").withActivatableOnlyByOwner());
            gameData.stolenCreatures.put(permanent.getId(), player1Id);

            assertThatCode(() -> service.requireReachableAbility(gameData, player1Id, permanent, 0))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("An owner-only ability on a permanent another player stole is permitted to its owner, not its controller")
        void ownerOnlyAbilityFollowsOwnership() {
            ActivatedAbility ownerOnly = new ActivatedAbility(false, null, List.of(), "owner-only ability")
                    .withActivatableOnlyByOwner();
            Permanent permanent = permanentWithAbilities(player2Id, ownerOnly);
            gameData.stolenCreatures.put(permanent.getId(), player1Id);

            assertThat(activationLegality.permitsActivator(gameData, player1Id, permanent, ownerOnly)).isTrue();
            assertThat(activationLegality.permitsActivator(gameData, player2Id, permanent, ownerOnly)).isFalse();
        }

        @Test
        @DisplayName("An ability only the enchanted permanent's controller may activate is permitted to that player")
        void enchantedControllerOnlyAbilityFollowsTheEnchantedPermanent() {
            ActivatedAbility curse = new ActivatedAbility(false, null, List.of(), "enchanted controller ability")
                    .withActivatableByAnyPlayer().withActivatableOnlyByEnchantedPermanentController();
            Permanent creature = permanentWithAbilities(player2Id);
            Permanent aura = permanentWithAbilities(player1Id, curse);
            aura.setAttachedTo(creature.getId());

            assertThat(activationLegality.permitsActivator(gameData, player2Id, aura, curse)).isTrue();
            assertThat(activationLegality.permitsActivator(gameData, player1Id, aura, curse)).isFalse();
        }

        @Test
        @DisplayName("The barred abilities are the offered ones a player may not activate, on either battlefield")
        void barredAbilityIndicesListOfferedAbilitiesThePlayerMayNotActivate() {
            Permanent ransom = permanentWithAbilities(player1Id,
                    new ActivatedAbility(false, "{1}", List.of(), "{1}: controller ability"),
                    new ActivatedAbility(false, null, List.of(), "Only your opponents may activate this ability.")
                            .withActivatableByAnyPlayer().withActivatableOnlyByOpponents());
            Permanent relic = permanentWithAbilities(player2Id,
                    new ActivatedAbility(false, "{1}", List.of(), "{1}: controller-only ability"),
                    new ActivatedAbility(false, null, List.of(), "owner-only ability").withActivatableOnlyByOwner(),
                    new ActivatedAbility(false, "{W}", List.of(), "{W}: Any player may activate this ability.")
                            .withActivatableByAnyPlayer());

            assertThat(activationLegality.getBarredAbilityIndices(gameData, player1Id)).containsOnly(
                    java.util.Map.entry(ransom.getId(), List.of(1)),
                    java.util.Map.entry(relic.getId(), List.of(1)));
            assertThat(activationLegality.getBarredAbilityIndices(gameData, player2Id)).isEmpty();
        }
    }

    @Nested
    @DisplayName("canActivateAbility")
    class CanActivateAbility {

        @Test
        @DisplayName("Returns false for an ability the permanent doesn't have")
        void falseForMissingAbility() {
            Permanent perm = addReadyPermanent(player1Id, createArtifactWithTapAbility("Lux Cannon"));
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 7, new ManaPool())).isFalse();
            assertThat(service.canActivateAbility(gameData, player1Id, perm, -1, new ManaPool())).isFalse();
        }

        @Test
        @DisplayName("A defect inside a legality check surfaces instead of reading as an ability that can't be activated")
        void defectInACheckSurfaces() {
            Permanent perm = addReadyPermanent(player1Id, createArtifactWithTapAbility("Lux Cannon"));
            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.isLockedFromActivatingTapAbilities(gameData, perm))
                    .thenThrow(new IllegalStateException("broken check"));

            assertThatThrownBy(() -> service.canActivateAbility(gameData, player1Id, perm, 0, new ManaPool()))
                    .hasMessage("broken check");
        }

        @Test
        @DisplayName("Returns true for a legal activation")
        void trueForLegalActivation() {
            Card card = createArtifactWithTapAbility("Lux Cannon");
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 0,
                    gameData.playerManaPools.get(player1Id))).isTrue();
            assertThat(perm.isTapped()).isFalse();
        }

        @Test
        @DisplayName("Returns false when the permanent is tapped")
        void falseWhenTapped() {
            Card card = createArtifactWithTapAbility("Lux Cannon");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.tap();

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 0,
                    gameData.playerManaPools.get(player1Id))).isFalse();
        }

        @Test
        @DisplayName("Returns false when blocked by Pithing Needle")
        void falseWhenBlockedByPithingNeedle() {
            Card card = createArtifactWithTapAbility("Lux Cannon");
            Permanent perm = addReadyPermanent(player1Id, card);

            addPithingNeedle(player2Id, "Lux Cannon");

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 0,
                    gameData.playerManaPools.get(player1Id))).isFalse();
        }

        @Test
        @DisplayName("Checks mana affordability against the provided pool, not the player's actual pool")
        void checksManaAgainstProvidedPool() {
            Card card = createArtifactWithManaAbility("{2}");
            Permanent perm = addReadyPermanent(player1Id, card);
            // Player's actual pool is empty

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            ManaPool hypotheticalPool = new ManaPool();
            hypotheticalPool.add(ManaColor.COLORLESS, 2);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 0, hypotheticalPool)).isTrue();
            assertThat(service.canActivateAbility(gameData, player1Id, perm, 0,
                    gameData.playerManaPools.get(player1Id))).isFalse();
            // The query never spends from the provided pool
            assertThat(hypotheticalPool.get(ManaColor.COLORLESS)).isEqualTo(2);
        }

        @Test
        @DisplayName("Includes static activation taxes in mana affordability")
        void includesStaticActivationTax() {
            Card card = createArtifactWithManaAbility("{1}");
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(castingCostService.getActivatedAbilityActivationTax(
                    eq(gameData), eq(player1Id), eq(perm), any(), anyBoolean())).thenReturn(3);

            ManaPool insufficientPool = new ManaPool();
            insufficientPool.add(ManaColor.COLORLESS, 1);
            ManaPool sufficientPool = new ManaPool();
            sufficientPool.add(ManaColor.COLORLESS, 4);

            assertThat(service.canActivateAbility(
                    gameData, player1Id, perm, 0, insufficientPool)).isFalse();
            assertThat(service.canActivateAbility(
                    gameData, player1Id, perm, 0, sufficientPool)).isTrue();
        }

        @Test
        @DisplayName("Includes the proposed target's tax in mana affordability")
        void includesTargetingTax() {
            Card card = createArtifactWithManaAbility("{1}");
            Permanent perm = addReadyPermanent(player1Id, card);
            UUID targetId = UUID.randomUUID();

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);
            when(castingCostService.getTargetingSubtypeTax(
                    gameData, player1Id, targetId, null, true)).thenReturn(2);

            ManaPool insufficientPool = new ManaPool();
            insufficientPool.add(ManaColor.COLORLESS, 2);
            ManaPool sufficientPool = new ManaPool();
            sufficientPool.add(ManaColor.COLORLESS, 3);

            assertThat(service.canActivateAbility(
                    gameData, player1Id, perm, 0, insufficientPool, targetId, null)).isFalse();
            assertThat(service.canActivateAbility(
                    gameData, player1Id, perm, 0, sufficientPool, targetId, null)).isTrue();
        }

        @Test
        @DisplayName("With an empty graveyard, an exile cost of one or more cards is unpayable but one of X cards allows X = 0")
        void exileOneOrMoreGraveyardCardsNeedsACard() {
            Card oneOrMore = createCreatureCard("Test Weft", 1, 1);
            oneOrMore.addActivatedAbility(new ActivatedAbility(false, null,
                    List.of(ExileCardsFromGraveyardCost.xAtLeastOne(null), new DrawCardEffect()),
                    "Exile one or more cards from your graveyard: Draw a card."));
            Permanent oneOrMoreSource = addReadyPermanent(player1Id, oneOrMore);
            Card anyX = createCreatureCard("Test Fiend", 1, 1);
            anyX.addActivatedAbility(new ActivatedAbility(false, null,
                    List.of(ExileCardsFromGraveyardCost.x(), new DrawCardEffect()),
                    "Exile X cards from your graveyard: Draw a card."));
            Permanent anyXSource = addReadyPermanent(player1Id, anyX);

            when(gameQueryService.computeStaticBonus(gameData, oneOrMoreSource)).thenReturn(EMPTY_BONUS);
            when(gameQueryService.computeStaticBonus(gameData, anyXSource)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, oneOrMoreSource, 0, new ManaPool())).isFalse();
            assertThat(service.canActivateAbility(gameData, player1Id, anyXSource, 0, new ManaPool())).isTrue();
        }

        @Test
        @DisplayName("Returns false when craft materials do not cover every required subtype")
        void falseWhenCraftMaterialsDoNotCoverRequiredSubtypes() {
            Card card = createArtifactWithCraftAbility();
            Permanent perm = addReadyPermanent(player1Id, card);
            gameData.playerGraveyards.get(player1Id).addAll(List.of(
                    createCraftMaterial(CardSubtype.DINOSAUR),
                    createCraftMaterial(CardSubtype.DINOSAUR),
                    createCraftMaterial(CardSubtype.DINOSAUR),
                    createCraftMaterial(CardSubtype.DINOSAUR)));

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 0,
                    gameData.playerManaPools.get(player1Id))).isFalse();
        }

        @Test
        @DisplayName("Returns true when craft materials cover every required subtype")
        void trueWhenCraftMaterialsCoverRequiredSubtypes() {
            Card card = createArtifactWithCraftAbility();
            Permanent perm = addReadyPermanent(player1Id, card);
            gameData.playerGraveyards.get(player1Id).addAll(List.of(
                    createCraftMaterial(CardSubtype.DINOSAUR),
                    createCraftMaterial(CardSubtype.MERFOLK),
                    createCraftMaterial(CardSubtype.PIRATE),
                    createCraftMaterial(CardSubtype.VAMPIRE)));

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 0,
                    gameData.playerManaPools.get(player1Id))).isTrue();
        }

        @Test
        @DisplayName("Returns false for an invalid ability index")
        void falseForInvalidAbilityIndex() {
            Card card = createArtifactWithTapAbility("Lux Cannon");
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 99,
                    gameData.playerManaPools.get(player1Id))).isFalse();
        }

        @Test
        @DisplayName("Uses the ability minimum X for the dry-run legality query")
        void usesMinimumXForDryRun() {
            Card card = createCreatureCard("X Ability Creature", 2, 2);
            card.addActivatedAbility(new ActivatedAbility(
                    false,
                    null,
                    List.of(),
                    "X: Do nothing."
            ).withXValue().withMinimumXValue(1));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 0,
                    gameData.playerManaPools.get(player1Id))).isTrue();
        }

        @Test
        @DisplayName("Loyalty query never pays the loyalty cost")
        void loyaltyQueryDoesNotPay() {
            Card card = createPlaneswalkerCard("Koth of the Hammer");
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.LOYALTY, 3);

            gameData.activePlayerId = player1Id;
            gameData.currentStep = TurnStep.PRECOMBAT_MAIN;

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(service.canActivateAbility(gameData, player1Id, perm, 0,
                    gameData.playerManaPools.get(player1Id))).isTrue();
            assertThat(perm.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
            assertThat(ActivationHistory.loyaltyActivations(gameData.wholeTurnHistory(), perm.getId())).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("isManaAbilityOf the permanent findActivationSource finds at a battlefield index")
    class IsManaAbilityAt {

        @Test
        @DisplayName("Returns true for activated ability that produces mana")
        void trueForManaProducingAbility() {
            Card card = new Card();
            card.setName("Mana Rock");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.COLORLESS, 1)), "{T}: Add {C}."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(isManaAbilityAt(player1Id, 0, 0)).isTrue();
        }

        @Test
        @DisplayName("Returns false for a mana-producing ability with a library-moving cost")
        void falseForLibraryMovingManaCost() {
            Card card = new Card();
            card.setName("Milling Mana Creature");
            card.setType(CardType.CREATURE);
            card.setManaCost("{2}");
            card.addActivatedAbility(new ActivatedAbility(
                    true, null,
                    List.of(new MillControllerCost(1), new AwardManaEffect(ManaColor.COLORLESS, 1)),
                    "{T}, Mill a card: Add {C}."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(isManaAbilityAt(player1Id, 0, 0)).isFalse();
        }

        @Test
        @DisplayName("Returns true when the ability only schedules a draw for the next upkeep")
        void trueForDelayedDrawRegistration() {
            Card card = new Card();
            card.setName("Delayed Draw Mana Rock");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            card.addActivatedAbility(new ActivatedAbility(
                    true, null,
                    List.of(new AwardManaEffect(ManaColor.COLORLESS, 1),
                            RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1))),
                    "{T}: Add {C}. Draw a card at the beginning of the next turn's upkeep."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(isManaAbilityAt(player1Id, 0, 0)).isTrue();
        }

        @Test
        @DisplayName("Returns false for non-mana activated ability")
        void falseForNonManaAbility() {
            Card card = new Card();
            card.setName("Shock Staff");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(PutCountersEffect.onSelf(CounterType.CHARGE)), "{T}: Put a charge counter."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(isManaAbilityAt(player1Id, 0, 0)).isFalse();
        }

        @Test
        @DisplayName("Returns false for ability that produces mana but also targets (not a mana ability per CR 605.1a)")
        void falseForTargetingManaAbility() {
            Card card = new Card();
            card.setName("Targeting Mana Source");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            // Ability produces mana BUT also targets — targeting disqualifies it as a mana ability
            card.addActivatedAbility(new ActivatedAbility(
                    true, null,
                    List.of(DealDamageEffect.toAnyTarget(1), new AwardManaEffect(ManaColor.RED, 1)),
                    "{T}: Deal 1 damage to any target and add {R}."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(isManaAbilityAt(player1Id, 0, 0)).isFalse();
        }

        @Test
        @DisplayName("Returns false for null battlefield")
        void falseForNullBattlefield() {
            UUID unknownId = UUID.randomUUID();
            assertThat(isManaAbilityAt(unknownId, 0, 0)).isFalse();
        }

        @Test
        @DisplayName("Returns false for negative permanent index")
        void falseForNegativePermanentIndex() {
            assertThat(isManaAbilityAt(player1Id, -1, 0)).isFalse();
        }

        @Test
        @DisplayName("Returns false for out-of-bounds permanent index")
        void falseForOutOfBoundsPermanentIndex() {
            assertThat(isManaAbilityAt(player1Id, 999, 0)).isFalse();
        }

        @Test
        @DisplayName("A null ability index selects the first ability")
        void nullAbilityIndexSelectsFirstAbility() {
            Card card = new Card();
            card.setName("Rock");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.COLORLESS, 1)), "{T}: Add {C}."
            ));
            Permanent permanent = addReadyPermanent(player1Id, card);
            when(gameQueryService.computeStaticBonus(gameData, permanent)).thenReturn(EMPTY_BONUS);

            assertThat(isManaAbilityAt(player1Id, 0, null)).isTrue();
        }

        @Test
        @DisplayName("Returns correct value for multi-ability permanent with mixed abilities")
        void correctForMultiAbilityPermanent() {
            Card card = new Card();
            card.setName("Dual Ability Artifact");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            // Ability 0: non-mana
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(PutCountersEffect.onSelf(CounterType.CHARGE)), "{T}: Put a charge counter."
            ));
            // Ability 1: mana
            card.addActivatedAbility(new ActivatedAbility(
                    false, null, List.of(new AwardManaEffect(ManaColor.GREEN, 1)), "Add {G}."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(isManaAbilityAt(player1Id, 0, 0)).isFalse();
            assertThat(isManaAbilityAt(player1Id, 0, 1)).isTrue();
        }

        @Test
        @DisplayName("Returns false for loyalty ability that produces mana (loyalty abilities are never mana abilities)")
        void falseForLoyaltyManaAbility() {
            Card card = new Card();
            card.setName("Mana Walker");
            card.setType(CardType.PLANESWALKER);
            card.setManaCost("{3}");
            // Loyalty ability with mana production — still not a mana ability per CR 605.1a
            card.addActivatedAbility(new ActivatedAbility(
                    1, List.of(new AwardManaEffect(ManaColor.RED, 1)), "+1: Add {R}."
            ));
            Permanent perm = addReadyPermanent(player1Id, card);

            when(gameQueryService.computeStaticBonus(gameData, perm)).thenReturn(EMPTY_BONUS);

            assertThat(isManaAbilityAt(player1Id, 0, 0)).isFalse();
        }
    }

    // =========================================================================
    // Helper methods
    // =========================================================================

    /**
     * Activates the ability at {@code abilityIndex} of the permanent at {@code permanentIndex} of {@code player}'s
     * battlefield, as GameService does for the client: the index names the permanent, the request names it by id.
     */
    private void activate(Player player, int permanentIndex, Integer abilityIndex, Integer xValue, UUID targetId,
                          Zone targetZone) {
        Permanent source = service.findActivationSource(gameData, player.getId(), permanentIndex, abilityIndex);
        if (source == null) {
            throw new IllegalStateException("Invalid permanent index");
        }
        lenient().when(gameQueryService.findPermanentById(gameData, source.getId())).thenReturn(source);
        service.activateAbility(gameData, player, ActivationRequest.from(
                        new ActivationSource.OnBattlefield(source.getId()))
                .abilityIndex(abilityIndex).xValue(xValue).targetId(targetId).targetZone(targetZone).build());
    }

    /** Whether the ability at {@code abilityIndex} of the permanent the client names at {@code permanentIndex} is a mana ability. */
    private boolean isManaAbilityAt(UUID playerId, int permanentIndex, Integer abilityIndex) {
        return service.isManaAbilityOf(gameData,
                service.findActivationSource(gameData, playerId, permanentIndex, abilityIndex), abilityIndex);
    }

    private Permanent addReadyPermanent(UUID playerId, Card card) {
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gameData.playerBattlefields.get(playerId).add(perm);
        return perm;
    }

    private void addPithingNeedle(UUID playerId, String cardName) {
        Card needleCard = new Card();
        needleCard.setName("Pithing Needle");
        needleCard.setType(CardType.ARTIFACT);
        needleCard.setManaCost("{1}");
        needleCard.addStaticEffect(new ActivatedAbilitiesOfChosenNameCantBeActivatedEffect(false));
        Permanent needle = new Permanent(needleCard);
        needle.setSummoningSick(false);
        needle.setChosenName(cardName);
        gameData.playerBattlefields.get(playerId).add(needle);
    }

    private Card createLandWithManaAbility(String name, ManaColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        card.addActivatedAbility(ManaAbilities.tapFor(color));
        return card;
    }

    private Card createCreatureWithTapAbility(String name, ManaColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{G}");
        card.setColor(CardColor.GREEN);
        card.setPower(1);
        card.setToughness(1);
        card.addActivatedAbility(ManaAbilities.tapFor(color));
        return card;
    }

    private Card createCreatureCard(String name, int power, int toughness) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}{G}");
        card.setColor(CardColor.GREEN);
        card.setPower(power);
        card.setToughness(toughness);
        return card;
    }

    private Card createGenericArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.setColor(null);
        return card;
    }

    private Card createArtifactWithTapAbility(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{4}");
        card.setColor(null);
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(PutCountersEffect.onSelf(CounterType.CHARGE)), "Tap to add counter"
        ));
        return card;
    }

    private Card createCreatureWithActivatedTapAbility() {
        Card card = new Card();
        card.setName("Test Tap Creature");
        card.setType(CardType.CREATURE);
        card.setManaCost("{G}");
        card.setColor(CardColor.GREEN);
        card.setPower(1);
        card.setToughness(1);
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(BoostEffect.self(1, 1)), "Tap to boost"
        ));
        return card;
    }

    private Card createArtifactWithManaAbility(String manaCost) {
        Card card = new Card();
        card.setName("Test Mana Artifact");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.setColor(null);
        card.addActivatedAbility(new ActivatedAbility(
                false, manaCost, List.of(PutCountersEffect.onSelf(CounterType.CHARGE)), "Pay mana to add counter"
        ));
        return card;
    }

    private Card createArtifactWithCraftAbility() {
        Card card = new Card();
        card.setName("Test Craft Artifact");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(CraftMaterialCost.withRequiredSubtypes(
                        CardSubtype.DINOSAUR, CardSubtype.MERFOLK,
                        CardSubtype.PIRATE, CardSubtype.VAMPIRE)),
                "Test craft ability"
        ));
        return card;
    }

    private Card createCraftMaterial(CardSubtype subtype) {
        Card card = new Card();
        card.setName("Test " + subtype.name());
        card.setType(CardType.CREATURE);
        card.setSubtypes(List.of(subtype));
        return card;
    }

    private Card createArtifactWithRandomDiscardAbility(int count) {
        Card card = new Card();
        card.setName("Test Random Discard Artifact");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.setColor(null);
        card.addActivatedAbility(new ActivatedAbility(
                false, null, List.of(new DiscardRandomCardCost(count), PutCountersEffect.onSelf(CounterType.CHARGE)),
                "Discard cards at random"
        ));
        return card;
    }

    private Card createArtifactWithTimingRestriction(ActivationTimingRestriction restriction) {
        Card card = new Card();
        card.setName("Test Timing Artifact");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.setColor(null);
        card.addActivatedAbility(new ActivatedAbility(
                false, null, List.of(PutCountersEffect.onSelf(CounterType.CHARGE)),
                "Test ability", restriction
        ));
        return card;
    }

    private Card createCreatureWithTimingRestriction(ActivationTimingRestriction restriction, int power, int toughness) {
        Card card = new Card();
        card.setName("Test Timing Creature");
        card.setType(CardType.CREATURE);
        card.setManaCost("{G}");
        card.setColor(CardColor.GREEN);
        card.setPower(power);
        card.setToughness(toughness);
        card.addActivatedAbility(new ActivatedAbility(
                false, null, List.of(BoostEffect.self(1, 1)),
                "Test ability", null, null, null, restriction
        ));
        return card;
    }

    private Card createPlaneswalkerCard(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.PLANESWALKER);
        card.setManaCost("{2}{R}{R}");
        card.setColor(CardColor.RED);
        // +1 loyalty ability with a simple effect
        card.addActivatedAbility(new ActivatedAbility(
                1, List.of(BoostEffect.self(1, 1)), "+1: Test"
        ));
        return card;
    }

    private Card createPlaneswalkerWithNegativeLoyalty(String name, int loyaltyCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.PLANESWALKER);
        card.setManaCost("{2}{R}{R}");
        card.setColor(CardColor.RED);
        card.addActivatedAbility(new ActivatedAbility(
                loyaltyCost, List.of(BoostEffect.self(1, 1)), "Negative ability"
        ));
        return card;
    }

    private Card createArtifactWithChargeCounterAbility(int requiredCount) {
        Card card = new Card();
        card.setName("Test Charge Artifact");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.setColor(null);
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(new RemoveCounterFromSourceCost(requiredCount, CounterType.CHARGE), PutCountersEffect.onSelf(CounterType.CHARGE)),
                "Remove charge counters"
        ));
        return card;
    }

    private Card createArtifactWithRemoveCounterAbility() {
        Card card = new Card();
        card.setName("Test Counter Artifact");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.setColor(null);
        card.addActivatedAbility(new ActivatedAbility(
                false, null, List.of(new RemoveCounterFromSourceCost(), PutCountersEffect.onSelf(CounterType.CHARGE)),
                "Remove counter, add charge counter"
        ));
        return card;
    }

    private Card createCardWithManaOnlySpecialAction(ActivationTimingRestriction restriction) {
        Card card = new Card();
        card.setName("Test Special Action Artifact");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.addActivatedAbility(new ActivatedAbility(
                false, "{1}", List.of(new MotivateEffect()), "Test special action", restriction
        ));
        return card;
    }

    private Card createArtifactWithLimitedAbility(int maxPerTurn) {
        Card card = new Card();
        card.setName("Test Limited Artifact");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.setColor(null);
        card.addActivatedAbility(new ActivatedAbility(
                false, null, List.of(PutCountersEffect.onSelf(CounterType.CHARGE)),
                "Limited ability", maxPerTurn
        ));
        return card;
    }

    private Card createArtifactWithOnceOnlyAbility() {
        Card card = new Card();
        card.setName("Test Once Only Artifact");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        card.setColor(null);
        card.addActivatedAbility(new ActivatedAbility(
                false, null, List.of(PutCountersEffect.onSelf(CounterType.CHARGE)),
                "Once-only ability"
        ).withMaxActivationsPerGame(1));
        return card;
    }

    /** The rules events the game emitted so far, in order. */
    private static List<RulesEvent> rulesEvents(GameData gameData) {
        return gameData.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()).toList();
    }
}
