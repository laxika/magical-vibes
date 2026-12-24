package com.github.laxika.magicalvibes.service.combat;

import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterCause;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.ControllerHandEmpty;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PlayerCounterType;

@ExtendWith(MockitoExtension.class)
// Prevention stubs guard paths the combat damage events now take through the replacement pool.
@MockitoSettings(strictness = Strictness.LENIENT)
class CombatDamageServiceTest {

    private static final GameQueryService.StaticBonus EMPTY_BONUS = new GameQueryService.StaticBonus(
            0, 0, Set.of(), Set.of(), false, List.of(), List.of(), Set.of(),
            List.of(), Set.of(), Set.of(), false, false, false, false, Set.of(),
            false, 0, 0, false, false);

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private GameOutcomeService gameOutcomeService;
    @Mock private DamagePreventionService damagePreventionService;
    @Mock private GraveyardService graveyardService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private PlayerInputService playerInputService;
    @Mock private GameMutationCoordinator mutationCoordinator;
    @Mock private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;
    @Mock private LifeSupport lifeSupport;
    @Mock private CombatAttackService combatAttackService;
    @Mock private CombatTriggerService combatTriggerService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport;

    private CombatDamageService combatDamageService;
    /** Runs the replacement and prevention effects on each combat damage event; none apply unless a test says so. */
    private com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport damageSupport;
    private com.github.laxika.magicalvibes.service.trigger.pipeline.RulesEventPipeline triggerPipeline;

    private GameData gameData;
    private UUID player1Id;
    private UUID player2Id;
    private Player player1;
    private Player player2;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry registry =
                new com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry(
                        () -> org.mockito.Mockito.mock(GameMutationCoordinator.class));
        registry.register(new com.github.laxika.magicalvibes.service.interaction.CombatDamageAssignmentInteractionHandler(
                org.mockito.Mockito.mock(CombatService.class),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.turn.TurnProgressionService.class)));
        // Real SBA service wired from the same mocks: combat deaths are decided by the
        // state-based action check now, so the unit tests exercise the real lethality logic.
        com.github.laxika.magicalvibes.service.state.StateBasedActionService stateBasedActionService =
                new com.github.laxika.magicalvibes.service.state.StateBasedActionService(
                        gameOutcomeService, gameQueryService, gameLogService,
                        permanentRemovalService, graveyardService,
                        new com.github.laxika.magicalvibes.service.battlefield.CreatureControlService(
                                gameLogService, gameQueryService),
                        new com.github.laxika.magicalvibes.service.state.StateTriggerService(gameLogService,
                                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService.class),
                                null, null, org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService.class),
                                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.TriggerIndex.class)),
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.battlefield.LegendRuleService.class),
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.battle.BattleDefeatSupport.class),
                        new com.github.laxika.magicalvibes.service.battlefield.DepartureService(gameQueryService,
                                permanentRemovalService, graveyardService, org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport.class), gameLogService));
        // Field-injected (@Lazy) collaborator the SBA check calls on every pass (CR 702.195a storied check).
        org.springframework.test.util.ReflectionTestUtils.setField(stateBasedActionService, "storiedEffectHandler",
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.normalfx.StoriedEffectHandler.class));
        org.springframework.test.util.ReflectionTestUtils.setField(stateBasedActionService, "ascendEffectHandler",
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.normalfx.AscendEffectHandler.class));
        org.springframework.test.util.ReflectionTestUtils.setField(stateBasedActionService, "dayNightService",
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.turn.DayNightService.class));
        damageSupport = org.mockito.Mockito.spy(newDamageSupport());
        com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService stackService =
                new com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService(conditionEvaluationService, gameQueryService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.GraveyardTargetingSupport.class),
                        gameLogService, org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.ZoneChangeRequests.class), org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers.class), org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService.class),
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class),
                        predicateEvaluationService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector.class));
        combatDamageService = new CombatDamageService(gameQueryService,
                predicateEvaluationService,
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class),
                gameLogService, damagePreventionService, graveyardService,
                permanentRemovalService, playerInputService, registry,
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService.class),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService.class),
                combatAttackService, combatTriggerService,
                damageSupport,
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport.class),
                stateBasedActionService,
                stackService);
        // Combat damage triggers are matched by the trigger pipeline from the rules events the step emits.
        triggerPipeline = newTriggerPipeline(stackService);
        // Abilities without an event condition trigger; the collectors judge only the event condition.
        org.mockito.Mockito.lenient().when(conditionEvaluationService.eventConditionMet(any(), any(com.github.laxika.magicalvibes.model.trigger.TriggerOptions.class),
                        any()))
                .thenAnswer(inv -> ((com.github.laxika.magicalvibes.model.trigger.TriggerOptions) inv.getArgument(1))
                        .eventCondition() == null);
        org.mockito.Mockito.lenient().when(conditionEvaluationService.eventConditionMet(any(), any(com.github.laxika.magicalvibes.model.TriggeredAbility.class),
                        any()))
                .thenAnswer(inv -> inv.<com.github.laxika.magicalvibes.model.TriggeredAbility>getArgument(1).options().eventCondition() == null);
        // No replacement or prevention effects apply: each combat damage event is dealt as collected.
        org.mockito.Mockito.lenient().doAnswer(inv -> {
            combatDamageService.recordCombatDamageEvent(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(damageSupport).runCombatDamageEvent(any(), any());

        UUID gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        player1 = new Player(player1Id, "Player1");
        player2 = new Player(player2Id, "Player2");

        gameData = new GameData(gameId, "test-game", player1Id, "Player1");
        gameData.playerIds.add(player1Id);
        gameData.playerIds.add(player2Id);
        gameData.orderedPlayerIds.add(player1Id);
        gameData.orderedPlayerIds.add(player2Id);
        gameData.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gameData.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gameData.playerLifeTotals.put(player1Id, 20);
        gameData.playerLifeTotals.put(player2Id, 20);
        gameData.activePlayerId = player1Id;
        gameData.setRulesEventListener(triggerPipeline::process);
        gameData.playerIdToName.put(player1Id, "Player1");
        gameData.playerIdToName.put(player2Id, "Player2");

        // withQueryScope is a passthrough on the mock: run the supplied queries directly
        lenient().when(gameQueryService.withQueryScope(any(GameData.class), any()))
                .thenAnswer(inv -> inv.getArgument(1, java.util.function.Supplier.class).get());
        lenient().when(gameQueryService.opponentLifeLossMultiplier(eq(gameData), any(UUID.class))).thenReturn(1);
    }

    /**
     * The real service that deals the damage with its results, over this test's mocks: a source's keywords are those
     * printed on its card, and no replacement applies to the counters damage results in.
     */
    private com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport newDamageSupport() {
        var permanentCounterSupport = org.mockito.Mockito.mock(
                com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport.class);
        lenient().doAnswer(inv -> {
            for (ChoiceContext.PlannedCounters counters : inv.<List<ChoiceContext.PlannedCounters>>getArgument(1)) {
                Permanent permanent = counters.type() == null ? null
                        : gameQueryService.findPermanentById(gameData, counters.recipientId());
                if (permanent != null) {
                    permanent.setCounterCount(counters.type(),
                            permanent.getCounterCount(counters.type()) + counters.count());
                }
            }
            return null;
        }).when(permanentCounterSupport).putPlannedCounters(any(), any());
        var plannedCounterReplacementSupport = org.mockito.Mockito.mock(
                com.github.laxika.magicalvibes.service.effect.normalfx.PlannedCounterReplacementSupport.class);
        lenient().when(plannedCounterReplacementSupport.applyReplacements(any(), any(), any()))
                .thenAnswer(inv -> java.util.Optional.of(inv.getArgument(1)));
        lenient().when(gameQueryService.sourceHasKeyword(any(), any(StackEntry.class), any(), any(Keyword.class)))
                .thenAnswer(inv -> inv.<StackEntry>getArgument(1).getCard().getKeywords().contains(
                        inv.<Keyword>getArgument(3)));
        lenient().when(gameQueryService.shouldControllerSpellHaveLifelink(any(), any(StackEntry.class)))
                .thenAnswer(inv -> inv.<StackEntry>getArgument(1).getCard().getKeywords().contains(Keyword.LIFELINK));
        lenient().when(gameQueryService.sourceDealsCounterDamageToCreatures(any(), any(StackEntry.class), any()))
                .thenAnswer(inv -> inv.<StackEntry>getArgument(1).getCard().getKeywords().stream()
                        .anyMatch(keyword -> keyword == Keyword.INFECT || keyword == Keyword.WITHER));
        lenient().when(gameQueryService.findDamageSourceController(any(), any(StackEntry.class), any()))
                .thenAnswer(inv -> inv.<StackEntry>getArgument(1).getControllerId());
        return new com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport(graveyardService,
                damagePreventionService, gameOutcomeService, gameQueryService, predicateEvaluationService,
                gameLogService, lifeSupport, permanentCounterSupport, provider(null),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.normalfx.TapUntapSupport.class),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService.class),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.replacement.DamageJournalService.class),
                provider(null), provider(playerInputService),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.event.VisualCueService.class),
                provider(null), provider(null),
                provider(new com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport(
                        plannedCounterReplacementSupport, permanentCounterSupport, lifeSupport, gameLogService,
                        gameQueryService)));
    }

    @SuppressWarnings("unchecked")
    private static <T> org.springframework.beans.factory.ObjectProvider<T> provider(T service) {
        org.springframework.beans.factory.ObjectProvider<T> provider =
                org.mockito.Mockito.mock(org.springframework.beans.factory.ObjectProvider.class);
        lenient().when(provider.getObject()).thenReturn(service);
        return provider;
    }

    /**
     * The trigger pipeline over this test's mocks with the real damage and combat-damage matchers, so the abilities a
     * combat damage step triggers reach the stack as in a game. The pipeline's other matchers are mocks.
     */
    private com.github.laxika.magicalvibes.service.trigger.pipeline.RulesEventPipeline newTriggerPipeline(
            com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService stackService)
            throws ReflectiveOperationException {
        var triggerIndex = new com.github.laxika.magicalvibes.service.trigger.pipeline.TriggerIndex(
                gameQueryService, grantedTriggeredAbilitySupport, predicateEvaluationService);
        var eventAbilitySupportConstructor = Class.forName(
                        "com.github.laxika.magicalvibes.service.trigger.pipeline.EventAbilitySupport")
                .getDeclaredConstructor(com.github.laxika.magicalvibes.service.trigger.pipeline.TriggerIndex.class,
                        com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService.class,
                        com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService.class,
                        GameLogService.class);
        eventAbilitySupportConstructor.setAccessible(true);
        Object eventAbilitySupport = eventAbilitySupportConstructor.newInstance(
                triggerIndex, stackService, conditionEvaluationService, gameLogService);
        var damageTriggers = new com.github.laxika.magicalvibes.service.trigger.pipeline.DamageTriggers();
        var combatDamageTriggers = new com.github.laxika.magicalvibes.service.trigger.pipeline.CombatDamageTriggers();
        for (Object matcher : List.of(damageTriggers, combatDamageTriggers)) {
            org.springframework.test.util.ReflectionTestUtils.setField(matcher, "triggeredAbilityStackService", stackService);
            org.springframework.test.util.ReflectionTestUtils.setField(matcher, "gameQueryService", gameQueryService);
            org.springframework.test.util.ReflectionTestUtils.setField(matcher, "predicateEvaluationService",
                    predicateEvaluationService);
            org.springframework.test.util.ReflectionTestUtils.setField(matcher, "conditionEvaluationService",
                    conditionEvaluationService);
            org.springframework.test.util.ReflectionTestUtils.setField(matcher, "gameLogService", gameLogService);
            org.springframework.test.util.ReflectionTestUtils.setField(matcher, "triggerIndex", triggerIndex);
            org.springframework.test.util.ReflectionTestUtils.setField(matcher, "eventAbilitySupport", eventAbilitySupport);
        }
        org.springframework.test.util.ReflectionTestUtils.setField(damageTriggers, "targetLegalityService",
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.target.TargetLegalityService.class));
        org.springframework.test.util.ReflectionTestUtils.setField(combatDamageTriggers, "damageTriggers", damageTriggers);
        var pipeline = new com.github.laxika.magicalvibes.service.trigger.pipeline.RulesEventPipeline(triggerIndex,
                stackService, predicateEvaluationService, permanentRemovalService, gameQueryService,
                conditionEvaluationService, gameLogService,
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.AttackTriggers.class),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.BlockTriggers.class),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.SpellTriggers.class),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers.class));
        org.springframework.test.util.ReflectionTestUtils.setField(pipeline, "damageTriggers", damageTriggers);
        org.springframework.test.util.ReflectionTestUtils.setField(pipeline, "combatDamageTriggers", combatDamageTriggers);
        for (java.lang.reflect.Field field : pipeline.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            if (field.get(pipeline) == null && field.getType().getSimpleName().endsWith("Triggers")) {
                field.set(pipeline, org.mockito.Mockito.mock(field.getType()));
            }
        }
        return pipeline;
    }

    /**
     * Core stubs for combat setup: opponent lookup, attacking creature indices,
     * keyword delegation, effective stats, and prevented-from-dealing-damage check.
     */
    private void stubCombatSetup() {
        when(gameQueryService.getOpponentId(gameData, player1Id)).thenReturn(player2Id);
        when(combatAttackService.getAttackingCreatureIndices(gameData, player1Id))
                .thenAnswer(inv -> {
                    List<Permanent> bf = gameData.playerBattlefields.get(player1Id);
                    List<Integer> indices = new ArrayList<>();
                    for (int i = 0; i < bf.size(); i++) {
                        if (bf.get(i).isAttacking()) indices.add(i);
                    }
                    return indices;
                });
        when(gameQueryService.hasKeyword(eq(gameData), any(Permanent.class), any(Keyword.class)))
                .thenAnswer(inv -> {
                    Permanent perm = inv.getArgument(1);
                    Keyword kw = inv.getArgument(2);
                    return perm.getCard().getKeywords().contains(kw);
                });
        when(gameQueryService.getEffectiveCombatDamage(eq(gameData), any(Permanent.class)))
                .thenAnswer(inv -> ((Permanent) inv.getArgument(1)).getCard().getPower());
        when(gameQueryService.getEffectiveToughness(eq(gameData), any(Permanent.class)))
                .thenAnswer(inv -> {
                    Permanent perm = inv.getArgument(1);
                    return perm.getCard().getToughness() - perm.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE);
                });
        lenient().when(gameQueryService.getLethalDamageThreshold(eq(gameData), any(Permanent.class)))
                .thenAnswer(inv -> {
                    Permanent perm = inv.getArgument(1);
                    return perm.getCard().getToughness() - perm.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE);
                });
        when(gameQueryService.isPreventedFromDealingDamage(eq(gameData), any(Permanent.class), anyBoolean()))
                .thenReturn(false);
        // The state-based action check (which now performs all combat casualties) asks whether
        // each permanent is a creature; every test permanent with a toughness is one.
        lenient().when(gameQueryService.isCreature(eq(gameData), any(Permanent.class)))
                .thenAnswer(inv -> ((Permanent) inv.getArgument(1)).getCard().getToughness() != null);
        // Lethal-damage SBA reads losesAllAbilities via computeStaticBonus (Ogre Enforcer path).
        lenient().when(gameQueryService.computeStaticBonus(eq(gameData), any(Permanent.class)))
                .thenReturn(EMPTY_BONUS);
    }

    /**
     * Stubs for full damage resolution: lethality, multipliers, prevention shields,
     * controller lookups, redirect, and win condition. Requires stubCombatSetup().
     */
    private void stubDamageResolution() {
        lenient().when(damagePreventionService.applyPlayerNextSourceDamageShield(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt(), eq(true), any(), anyBoolean()))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(gameQueryService.applyDamageReplacementEffects(eq(gameData), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(1));
        lenient().when(gameQueryService.getEnchantedPlayerDamageMultiplier(eq(gameData), any(UUID.class)))
                .thenReturn(1);
        lenient().when(gameQueryService.getDamageToRecipientMultiplier(eq(gameData), any(UUID.class)))
                .thenReturn(1);
        lenient().when(gameQueryService.getDamageToRecipientMultiplier(
                eq(gameData), any(UUID.class), any()))
                .thenReturn(1);
        lenient().when(gameQueryService.getDamageToRecipientMultiplier(
                eq(gameData), any(UUID.class), any(), anyBoolean()))
                .thenReturn(1);
        lenient().when(gameQueryService.getDamageToRecipientMultiplier(
                eq(gameData), any(UUID.class), org.mockito.ArgumentMatchers.nullable(UUID.class), any(UUID.class)))
                .thenReturn(1);
        lenient().when(damagePreventionService.applySelfDamagePreventionShield(
                        eq(gameData), any(Permanent.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(2));
        // The SBA check decides deaths from the live battlefield, so the removal mock must
        // actually remove — otherwise the casualty diff and the SBA repeat passes see ghosts.
        lenient().doAnswer(inv -> {
            Permanent dead = inv.getArgument(1);
            gameData.playerBattlefields.values().forEach(bf -> bf.remove(dead));
            return null;
        }).when(permanentRemovalService).removePermanentToGraveyard(eq(gameData), any(Permanent.class));
        lenient().when(permanentRemovalService.departToGraveyard(
                eq(gameData), any(Permanent.class), any(), any())).thenAnswer(inv -> {
            Permanent dead = inv.getArgument(1);
            gameData.playerBattlefields.values().forEach(bf -> bf.remove(dead));
            return true;
        });
        lenient().when(damagePreventionService.applyTargetSourcePreventionShield(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt(), eq(true)))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        when(gameQueryService.findPermanentController(eq(gameData), any(UUID.class)))
                .thenAnswer(inv -> {
                    UUID permId = inv.getArgument(1);
                    for (var entry : gameData.playerBattlefields.entrySet()) {
                        for (Permanent p : entry.getValue()) {
                            if (p.getId().equals(permId)) return entry.getKey();
                        }
                    }
                    return null;
                });
        lenient().when(damagePreventionService.applySourceRedirectShields(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applyChannelHarmPrevention(
                        eq(gameData), any(UUID.class), any(UUID.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applyComeuppancePrevention(
                        eq(gameData), any(), anyInt(), any(), any(), any(), anyBoolean()))
                .thenAnswer(inv -> inv.getArgument(2));
        lenient().when(damagePreventionService.applyChannelHarmPreventionToPermanent(
                        eq(gameData), any(Permanent.class), any(UUID.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applySourcePermanentAndControllerNextDamageRedirectToPlayer(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applySourcePermanentAndControllerNextDamageRedirectToPermanent(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applyAllCreatureDamageRedirectToController(
                eq(gameData), any(Permanent.class), any(UUID.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applyEnchantedCreatureDamageRedirectToController(
                eq(gameData), any(Permanent.class), any(UUID.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        // Martyrdom redirect is likewise a pass-through here — no player redirect shields are set up.
        lenient().when(damagePreventionService.applyPlayerNextDamageRedirectShields(
                eq(gameData), any(UUID.class), any(), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applyCreatureRedirectShields(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt(), eq(true)))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applyControllerCreaturesNextSourceDamageShield(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt(), eq(true)))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applyPlayerNextSourceDamageShield(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt(), eq(true)))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        when(gameOutcomeService.checkWinCondition(gameData)).thenReturn(false);
    }

    /** Stubs for blocked combat: isDamagePreventable and findPermanentById for triggers. */
    private void stubBlockedCombat() {
        when(gameQueryService.isDamagePreventable(gameData, true)).thenReturn(false);
        when(gameQueryService.findPermanentById(eq(gameData), any(UUID.class)))
                .thenAnswer(inv -> {
                    UUID permId = inv.getArgument(1);
                    for (var entry : gameData.playerBattlefields.entrySet()) {
                        for (Permanent p : entry.getValue()) {
                            if (p.getId().equals(permId)) return p;
                        }
                    }
                    return null;
                });
    }

    /** Stubs for unblocked regular (non-infect) damage reaching the player. */
    private void stubRegularPlayerDamage() {
        when(damagePreventionService.isSourceDamagePreventedForPlayer(
                eq(gameData), any(UUID.class), any(UUID.class), eq(true))).thenReturn(false);
        when(damagePreventionService.applyOpponentSourceDamageReduction(
                eq(gameData), any(UUID.class), any(), anyInt(), eq(true)))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applyTargetSourcePreventionShield(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt(), eq(true)))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        when(gameQueryService.shouldDamageBeDealtAsInfect(eq(gameData), any(UUID.class)))
                .thenReturn(false);
        when(gameQueryService.canPlayerLoseLife(eq(gameData), any(UUID.class))).thenReturn(true);
    }

    /** Stubs for infect damage to creatures (-1/-1 counters). */
    private void stubInfectOnCreature() {
        // Mirrors the production query: infect and wither both deal counter damage.
        when(gameQueryService.dealsCounterDamageToCreatures(eq(gameData), any(Permanent.class)))
                .thenAnswer(inv -> {
                    Permanent perm = inv.getArgument(1);
                    return perm.getCard().getKeywords().contains(Keyword.INFECT)
                            || perm.getCard().getKeywords().contains(Keyword.WITHER);
                });
    }

    /** Stubs for infect damage to player (poison counters via accumulatePlayerDamage path). */
    private void stubInfectToPlayer() {
        when(damagePreventionService.isSourceDamagePreventedForPlayer(
                eq(gameData), any(UUID.class), any(UUID.class), eq(true))).thenReturn(false);
        when(damagePreventionService.applyOpponentSourceDamageReduction(
                eq(gameData), any(UUID.class), any(), anyInt(), eq(true)))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        lenient().when(damagePreventionService.applyTargetSourcePreventionShield(
                eq(gameData), any(UUID.class), any(UUID.class), anyInt(), eq(true)))
                .thenAnswer(inv -> (int) inv.getArgument(3));
        when(gameQueryService.canPlayerGetPoisonCounters(eq(gameData), any(UUID.class)))
                .thenReturn(true);
        when(gameQueryService.applyPoisonCounterReplacement(eq(gameData), any(UUID.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(2));
        when(gameQueryService.replacePoisonCounters(eq(gameData), any(UUID.class), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(2));
    }

    // ===== Creature helpers =====

    private Card createCard(String name, int power, int toughness, Keyword... keywords) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setPower(power);
        card.setToughness(toughness);
        if (keywords.length > 0) {
            card.setKeywords(Set.of(keywords));
        }
        return card;
    }

    private Permanent addAttacker(String name, int power, int toughness, Keyword... keywords) {
        Card card = createCard(name, power, toughness, keywords);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        perm.setAttacking(true);
        gameData.playerBattlefields.get(player1Id).add(perm);
        return perm;
    }

    private Permanent addBlocker(String name, int power, int toughness, int attackerIndex,
                                  Keyword... keywords) {
        Card card = createCard(name, power, toughness, keywords);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        perm.setBlocking(true);
        List<Permanent> attackers = gameData.playerBattlefields.get(player1Id);
        if (attackerIndex >= 0 && attackerIndex < attackers.size()) {
            perm.addBlockingTargetId(attackers.get(attackerIndex).getId());
        }
        gameData.playerBattlefields.get(player2Id).add(perm);
        return perm;
    }

    // ===== Unblocked Damage =====

    @Nested
    @DisplayName("Shared prevention recipient pick")
    class SharedPreventionRecipientPickTest {

        private UUID damageSourceId;
        private UUID preventionSourceId;
        private UUID recipientA;
        private UUID recipientB;
        private Map<UUID, Integer> allocations;
        private com.github.laxika.magicalvibes.model.ChoiceContext.CombatSharedDamagePreventionChoice choice;

        @BeforeEach
        void setUpChoice() {
            damageSourceId = UUID.randomUUID();
            preventionSourceId = UUID.randomUUID();
            recipientA = UUID.randomUUID();
            recipientB = UUID.randomUUID();
            allocations = new java.util.HashMap<>();
            allocations.put(recipientA, 1);
            gameData.combatSharedDamagePreventionAllocations.put(damageSourceId,
                    new java.util.HashMap<>(Map.of(preventionSourceId, allocations)));
            choice = new com.github.laxika.magicalvibes.model.ChoiceContext.CombatSharedDamagePreventionChoice(
                    preventionSourceId, damageSourceId, player1Id, 1, List.of(recipientA, recipientB),
                    Map.of(recipientA, 1, recipientB, 2));
        }

        @Test
        @DisplayName("A recipient still dealt more damage than it is shielded from is accepted, changing nothing")
        void acceptsRecipientWithDamageLeft() {
            assertThat(combatDamageService.checkSharedCombatPreventionChoice(gameData, choice, recipientB.toString()))
                    .isEqualTo(recipientB);
            assertThat(allocations).containsOnly(Map.entry(recipientA, 1));
        }

        @Test
        @DisplayName("A key that names none of the recipients is refused")
        void refusesKeyThatIsNoRecipient() {
            assertThatThrownBy(() -> combatDamageService.checkSharedCombatPreventionChoice(
                    gameData, choice, UUID.randomUUID().toString()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Invalid prevention recipient");
        }

        @Test
        @DisplayName("A recipient already shielded from all the damage it is dealt is refused")
        void refusesFullyShieldedRecipient() {
            assertThatThrownBy(() -> combatDamageService.checkSharedCombatPreventionChoice(
                    gameData, choice, recipientA.toString()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Invalid prevention recipient");
            assertThat(allocations).containsOnly(Map.entry(recipientA, 1));
        }

        @Test
        @DisplayName("The last point recorded completes the pick")
        void lastPointCompletesThePick() {
            assertThat(combatDamageService.completeSharedCombatPreventionChoice(
                    gameData, choice, recipientB.toString())).isTrue();
            assertThat(allocations).containsEntry(recipientB, 1);
        }
    }

    @Nested
    @DisplayName("Unblocked Damage")
    class UnblockedDamageTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
            stubDamageResolution();
            stubRegularPlayerDamage();
        }

        @Test
        @DisplayName("Unblocked attacker deals damage to defending player")
        void unblockedAttackerDealsDamage() {
            addAttacker("Bear", 2, 2);

            CombatResult result = combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(18);
            assertThat(result).isEqualTo(CombatResult.AUTO_PASS_ONLY);
        }

        @Test
        @DisplayName("Multiple unblocked attackers deal combined damage")
        void multipleUnblockedAttackersDealCombinedDamage() {
            addAttacker("Bear", 2, 2);
            addAttacker("Elf", 1, 1);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(17);
        }
    }

    // ===== Blocked Combat =====

    @Nested
    @DisplayName("Blocked Combat")
    class BlockedCombatTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();
        }

        @Test
        void grantedDamageTriggerSurvivesItsSourceDyingInCombat() {
            Permanent attacker = addAttacker("Small attacker", 1, 1);
            Permanent blocker = addBlocker("Large blocker", 2, 4, 0);
            var effect = new com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect(true);
            var granted = new com.github.laxika.magicalvibes.model.TriggeredAbility(
                    Triggers.dealsCombatDamageToCreature(), effect);
            // The trigger index reads the abilities granted to each permanent, as it is when asked.
            when(grantedTriggeredAbilitySupport.grantedTriggeredAbilities(
                    eq(gameData), any(Permanent.class), any(), any()))
                    .thenAnswer(invocation -> invocation.getArgument(1) == attacker
                            && invocation.<java.util.function.Predicate<com.github.laxika.magicalvibes.model.TriggeredAbility>>getArgument(3).test(granted)
                            && gameData.playerBattlefields.get(player1Id).contains(attacker)
                            ? List.of(granted) : List.of());
            // "That creature" is the blocker the damage names: it fits the destroy effect's "permanent", so the
            // ability acts on it without targeting.
            when(predicateEvaluationService.matchesPermanentPredicate(eq(blocker), any(), any(FilterContext.class)))
                    .thenReturn(true);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.playerBattlefields.get(player1Id)).doesNotContain(attacker);
            assertThat(gameData.stack).anySatisfy(entry -> {
                assertThat(entry.getSourcePermanentId()).isEqualTo(attacker.getId());
                assertThat(entry.getTargetId()).isEqualTo(blocker.getId());
                assertThat(entry.getEffectsToResolve()).containsExactly(effect);
                assertThat(entry.isNonTargeting()).isTrue();
            });
        }

        @Test
        @DisplayName("Equal creatures trade in combat")
        void equalCreaturesTrade() {
            Permanent attacker = addAttacker("Bear", 2, 2);
            Permanent blocker = addBlocker("Bear", 2, 2, 0);

            combatDamageService.resolveCombatDamage(gameData);

            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(attacker), any(), any());
            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(blocker), any(), any());
            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(20);
        }

        @Test
        @DisplayName("Larger blocker survives and kills smaller attacker")
        void largerBlockerSurvives() {
            Permanent attacker = addAttacker("Bear", 2, 2);
            Permanent blocker = addBlocker("Spider", 2, 4, 0);

            combatDamageService.resolveCombatDamage(gameData);

            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(attacker), any(), any());
            verify(permanentRemovalService, never()).departToGraveyard(eq(gameData), eq(blocker), any(), any());
        }
    }

    // ===== CR 510.4 simultaneity =====

    @Nested
    @DisplayName("CR 510.4 Simultaneity")
    class SimultaneityTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();
            stubInfectOnCreature();
        }

        @Test
        @DisplayName("Multi-blocker division uses pre-damage toughness, not mid-step infect counters")
        void multiBlockerLethalAssignmentUsesPreDamageToughness() {
            // Attacker A (0/4) is blocked by an infect blocker and by a 5-power blocker that
            // also blocks attacker C (2/2). The defending player divides the multi-blocker's
            // damage (CR 510.1d): 4 to A (lethal against A's pre-damage toughness) and 1 to C.
            // The infect blocker's -1/-1 counters land on A during the same damage step, but
            // all combat damage is assigned and dealt simultaneously (CR 510.4): the division
            // made against pre-damage stats stands, so C takes only 1 — not 3.
            Permanent attackerA = addAttacker("Wall", 0, 4);
            Permanent attackerC = addAttacker("Bear", 2, 2);
            addBlocker("Infector", 2, 2, 0, Keyword.INFECT);
            Permanent multiBlocker = addBlocker("Giant", 5, 5, 0);
            multiBlocker.addBlockingTargetId(attackerC.getId());

            // First call pauses for the defending player's division of the Giant's 5 damage.
            combatDamageService.resolveCombatDamage(gameData);
            assertThat(gameData.combatDamagePendingBlockerIndices).containsExactly(1);

            combatDamageService.handleCombatDamageAssigned(gameData, player2, 1,
                    Map.of(attackerA.getId(), 4, attackerC.getId(), 1));
            combatDamageService.resolveCombatDamage(gameData);

            assertThat(attackerA.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(2);
            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(attackerA), any(), any());
            // C took only the division's leftover damage (5 - 4 lethal to A = 1) and survives
            verify(permanentRemovalService, never()).departToGraveyard(eq(gameData), eq(attackerC), any(), any());
            assertThat(attackerC.getMarkedDamage()).isEqualTo(1);
        }
    }

    // ===== Mixed Combat =====

    @Nested
    @DisplayName("Mixed Combat Scenarios")
    class MixedCombatTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();
            stubRegularPlayerDamage();
        }

        @Test
        @DisplayName("One blocked attacker trades, one unblocked attacker deals player damage")
        void mixedBlockedAndUnblockedAttackers() {
            Permanent atk1 = addAttacker("Bear1", 2, 2);
            addAttacker("Bear2", 2, 2);
            Permanent blocker = addBlocker("Bear3", 2, 2, 0);

            combatDamageService.resolveCombatDamage(gameData);

            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(atk1), any(), any());
            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(blocker), any(), any());
            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(18);
        }

        @Test
        @DisplayName("Three attackers: one blocked trades, two unblocked deal full damage")
        void threeAttackersTwoUnblocked() {
            addAttacker("Bear1", 2, 2);
            addAttacker("Elf", 1, 1);
            addAttacker("Bear2", 2, 2);
            addBlocker("Bear3", 2, 2, 0);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(17);
        }
    }

    // ===== First Strike =====

    @Nested
    @DisplayName("First Strike Phase Interactions")
    class FirstStrikePhaseTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();
        }

        @Test
        @DisplayName("Blocker with first strike kills attacker before it can deal damage")
        void firstStrikeBlockerKillsAttackerBeforeDamage() {
            Permanent attacker = addAttacker("Bear", 2, 2);
            Permanent blocker = addBlocker("Knight", 2, 1, 0, Keyword.FIRST_STRIKE);

            combatDamageService.resolveCombatDamage(gameData);

            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(attacker), any(), any());
            verify(permanentRemovalService, never()).departToGraveyard(eq(gameData), eq(blocker), any(), any());
        }

        @Test
        @DisplayName("First strike attacker that doesn't kill blocker still takes damage in regular phase")
        void firstStrikeAttackerTakesDamageInRegularPhase() {
            Permanent attacker = addAttacker("Knight", 2, 1, Keyword.FIRST_STRIKE);
            Permanent blocker = addBlocker("Spider", 2, 4, 0);

            combatDamageService.resolveCombatDamage(gameData);
            combatDamageService.resolveCombatDamage(gameData);

            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(attacker), any(), any());
            verify(permanentRemovalService, never()).departToGraveyard(eq(gameData), eq(blocker), any(), any());
        }

        @Test
        @DisplayName("First strike attacker kills blocker before it can deal damage")
        void firstStrikeAttackerKillsBlockerBeforeDamage() {
            Permanent attacker = addAttacker("Knight", 2, 2, Keyword.FIRST_STRIKE);
            Permanent blocker = addBlocker("Bear", 2, 2, 0);

            combatDamageService.resolveCombatDamage(gameData);

            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(blocker), any(), any());
            verify(permanentRemovalService, never()).departToGraveyard(eq(gameData), eq(attacker), any(), any());
        }
    }

    // ===== Double Strike =====

    @Nested
    @DisplayName("Double Strike")
    class DoubleStrikeTest {

        @Test
        @DisplayName("Double strike creature deals damage in both first-strike and regular phases")
        void doubleStrikeDealsDamageInBothPhases() {
            stubCombatSetup();
            stubDamageResolution();
            stubRegularPlayerDamage();

            addAttacker("Knight", 2, 2, Keyword.DOUBLE_STRIKE);

            combatDamageService.resolveCombatDamage(gameData);
            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(16);
        }

        @Test
        @DisplayName("Double strike vs first strike: both deal damage in first-strike phase")
        void doubleStrikeVsFirstStrike() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();

            Permanent attacker = addAttacker("DS Knight", 2, 1, Keyword.DOUBLE_STRIKE);
            Permanent blocker = addBlocker("FS Knight", 2, 1, 0, Keyword.FIRST_STRIKE);

            combatDamageService.resolveCombatDamage(gameData);

            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(attacker), any(), any());
            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(blocker), any(), any());
        }
    }

    // ===== Lifelink =====

    @Nested
    @DisplayName("Lifelink")
    class LifelinkTest {

        @Test
        @DisplayName("Lifelink creature gains life equal to combat damage dealt to player")
        void lifelinkGainsLifeOnPlayerDamage() {
            stubCombatSetup();
            stubDamageResolution();
            stubRegularPlayerDamage();

            addAttacker("Bear", 2, 2, Keyword.LIFELINK);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(18);
            verify(lifeSupport).applyGainLife(eq(gameData), eq(player1Id), eq(2),
                    eq("lifelink"), any(Card.class), isNull(), isNull());
        }

        @Test
        @DisplayName("Lifelink creature gains life equal to combat damage dealt to blocker")
        void lifelinkGainsLifeOnCreatureDamage() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();

            addAttacker("Bear", 2, 2, Keyword.LIFELINK);
            addBlocker("Bear", 2, 2, 0);

            combatDamageService.resolveCombatDamage(gameData);

            verify(lifeSupport).applyGainLife(eq(gameData), eq(player1Id), eq(2),
                    eq("lifelink"), any(Card.class), isNull(), isNull());
        }

        @Test
        @DisplayName("Lifelink + double strike gains life from both damage phases")
        void lifelinkDoubleStrikeGainsTwice() {
            stubCombatSetup();
            stubDamageResolution();
            stubRegularPlayerDamage();

            addAttacker("Bear", 2, 2, Keyword.LIFELINK, Keyword.DOUBLE_STRIKE);

            combatDamageService.resolveCombatDamage(gameData);
            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(16);
            verify(lifeSupport, times(2)).applyGainLife(eq(gameData), eq(player1Id), eq(2),
                    eq("lifelink"), any(Card.class), isNull(), isNull());
        }

        @Test
        @DisplayName("Lifelink on blocker gains life for its controller")
        void lifelinkBlockerGainsLife() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();

            addAttacker("Bear", 2, 2);
            addBlocker("Bear", 2, 2, 0, Keyword.LIFELINK);

            combatDamageService.resolveCombatDamage(gameData);

            verify(lifeSupport).applyGainLife(eq(gameData), eq(player2Id), eq(2),
                    eq("lifelink"), any(Card.class), isNull(), isNull());
        }
    }

    // ===== Marked Damage =====

    @Nested
    @DisplayName("Marked Damage")
    class MarkedDamageTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();
        }

        @Test
        @DisplayName("Surviving creature has marked damage after combat")
        void survivingCreatureHasMarkedDamage() {
            addAttacker("Bear", 2, 2);
            Permanent blocker = addBlocker("Spider", 2, 4, 0);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(blocker.getMarkedDamage()).isEqualTo(2);
        }

        @Test
        @DisplayName("Combat damage records both attacker and blocker as dealt damage this turn")
        void combatDamageTracksPermanentsDealtDamageThisTurn() {
            Permanent attacker = addAttacker("Bear", 2, 2);
            Permanent blocker = addBlocker("Spider", 2, 4, 0);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(DamageHistory.permanentsDealtDamage(DamageHistory.records(gameData.turnHistory()))).contains(attacker.getId());
            assertThat(DamageHistory.permanentsDealtDamage(DamageHistory.records(gameData.turnHistory()))).contains(blocker.getId());
        }

        @Test
        @DisplayName("Dead creature has marked damage equal to attacker power before removal")
        void deadCreatureHasMarkedDamage() {
            Permanent attacker = addAttacker("Bear", 2, 2);
            Permanent blocker = addBlocker("Bear", 2, 2, 0);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(attacker.getMarkedDamage()).isEqualTo(2);
            assertThat(blocker.getMarkedDamage()).isEqualTo(2);
            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(attacker), any(), any());
            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(blocker), any(), any());
        }
    }

    // ===== Indestructible =====

    @Nested
    @DisplayName("Indestructible in Combat")
    class IndestructibleTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();
        }

        @Test
        @DisplayName("Indestructible creature survives lethal combat damage")
        void indestructibleSurvivesLethalDamage() {
            Permanent attacker = addAttacker("Bear", 2, 2);
            Permanent blocker = addBlocker("Bear", 2, 2, 0, Keyword.INDESTRUCTIBLE);

            combatDamageService.resolveCombatDamage(gameData);

            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(attacker), any(), any());
            verify(permanentRemovalService, never()).departToGraveyard(eq(gameData), eq(blocker), any(), any());
        }

        @Test
        @DisplayName("Indestructible creature still accumulates marked damage")
        void indestructibleStillAccumulatesMarkedDamage() {
            addAttacker("Bear", 2, 2);
            Permanent blocker = addBlocker("Bear", 2, 2, 0, Keyword.INDESTRUCTIBLE);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(blocker.getMarkedDamage()).isEqualTo(2);
        }
    }

    // ===== Infect =====

    @Nested
    @DisplayName("Infect Combat Interactions")
    class InfectCombatTest {

        @Test
        @DisplayName("Infect damage to creature applies -1/-1 counters, not marked damage")
        void infectDamageAppliesCountersNotMarkedDamage() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();
            stubInfectOnCreature();

            addAttacker("Mamba", 1, 1, Keyword.INFECT);
            Permanent blocker = addBlocker("Spider", 2, 4, 0);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(blocker.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
            assertThat(blocker.getMarkedDamage()).isEqualTo(0);
        }

        @Test
        @DisplayName("Infect damage to player gives poison counters instead of life loss")
        void infectDamageGivesPoisonCounters() {
            stubCombatSetup();
            stubDamageResolution();
            stubInfectToPlayer();

            addAttacker("Mamba", 1, 1, Keyword.INFECT);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(20);
            verify(lifeSupport).putPlannedPlayerCounters(gameData, List.of(ChoiceContext.PlannedCounters
                    .onPlayer(player2Id, PlayerCounterType.POISON, 1, player1Id).putBy(CounterCause.COMBAT_DAMAGE)),
                    com.github.laxika.magicalvibes.model.text.GameText.plain("Combat damage"));
        }
    }

    // ===== Orphaned Blocking State =====

    @Nested
    @DisplayName("Orphaned Blocking State Cleanup")
    class OrphanedBlockingStateTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
            stubDamageResolution();
            stubBlockedCombat();
        }

        @Test
        @DisplayName("Surviving blocker whose blocked attacker died forgets that attacker but stays a blocking creature")
        void survivingBlockerClearedWhenAttackerDies() {
            Permanent attacker = addAttacker("Elf", 1, 1);
            Permanent blocker = addBlocker("Spider", 2, 4, 0);

            combatDamageService.resolveCombatDamage(gameData);

            verify(permanentRemovalService).departToGraveyard(eq(gameData), eq(attacker), any(), any());
            // CR 506.4: only the blocker's own removal from combat stops it from being a blocking creature.
            assertThat(blocker.isBlocking()).isTrue();
            assertThat(blocker.getBlockingTargetIds()).isEmpty();
        }
    }

    // ===== Damage Tracking =====

    @Nested
    @DisplayName("Combat Damage Tracking")
    class CombatDamageTrackingTest {

        @Test
        @DisplayName("Defending player is recorded as dealt damage this turn after combat damage")
        void defenderTrackedInDamagedPlayers() {
            stubCombatSetup();
            stubDamageResolution();
            stubRegularPlayerDamage();

            addAttacker("Bear", 2, 2);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(DamageHistory.playersDealtDamage(gameData.turnHistory(), damage -> true)).contains(player2Id);
        }

        @Test
        @DisplayName("Defending player not tracked when all combat damage is prevented")
        void defenderNotTrackedWhenDamagePrevented() {
            stubCombatSetup();
            stubDamageResolution();
            addAttacker("Bear", 2, 2);
            // Prevention is a replacement-pool step of the damage event (CR 615): a "prevent all combat damage"
            // effect gives the event back with nothing left of each portion.
            doAnswer(inv -> {
                com.github.laxika.magicalvibes.model.replacement.DamageEvent prevented = inv.getArgument(1);
                for (int i = 0; i < prevented.portions().size(); i++) {
                    prevented = prevented.withPortionAmount(i, 0);
                }
                combatDamageService.recordCombatDamageEvent(inv.getArgument(0), prevented);
                return null;
            }).when(damageSupport).runCombatDamageEvent(any(), any());

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(DamageHistory.playersDealtDamage(gameData.turnHistory(), damage -> true)).doesNotContain(player2Id);
        }

        @Test
        @DisplayName("Infect damage to player tracks damage dealt")
        void infectDamageTracksPlayer() {
            stubCombatSetup();
            stubDamageResolution();
            stubInfectToPlayer();

            addAttacker("Mamba", 1, 1, Keyword.INFECT);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(DamageHistory.playersDealtDamage(gameData.turnHistory(), damage -> true)).contains(player2Id);
        }
    }

    // ===== Trample Validation =====

    @Nested
    @DisplayName("Trample Damage Assignment Validation")
    class TrampleValidationTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
        }

        @Test
        @DisplayName("Trample: must assign at least lethal damage to each blocker before trampling")
        void trampleMustAssignLethalToBlocker() {
            Permanent attacker = addAttacker("Avatar", 8, 8, Keyword.TRAMPLE);
            Permanent blocker = addBlocker("Bear", 2, 2, 0);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.interaction.activeInteraction())
                    .isInstanceOf(PendingInteraction.CombatDamageAssignment.class);

            assertThatThrownBy(() -> combatDamageService.handleCombatDamageAssigned(
                    gameData, player1, 0, Map.of(
                            blocker.getId(), 1,
                            player2Id, 7
                    )))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Trample");
        }

        @Test
        @DisplayName("Trample: cannot assign damage to player if not enough to kill all blockers")
        void trampleCannotOverflowWhenNotEnoughForLethal() {
            Permanent attacker = addAttacker("Bear", 2, 2, Keyword.TRAMPLE);
            Permanent blocker1 = addBlocker("Bear1", 2, 2, 0);
            Permanent blocker2 = addBlocker("Bear2", 2, 2, 0);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.interaction.activeInteraction())
                    .isInstanceOf(PendingInteraction.CombatDamageAssignment.class);

            assertThatThrownBy(() -> combatDamageService.handleCombatDamageAssigned(
                    gameData, player1, 0, Map.of(
                            blocker1.getId(), 1,
                            player2Id, 1
                    )))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Trample");
        }

        @Test
        @DisplayName("Trample deals damage when the creature that blocked it has left combat")
        void trampleDealsDamageWhenBlockerHasLeftCombat() {
            stubDamageResolution();
            stubRegularPlayerDamage();

            Permanent attacker = addAttacker("Trampler", 4, 4, Keyword.TRAMPLE);
            attacker.setBlockedWithoutBlockers(true);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.playerLifeTotals.get(player2Id)).isEqualTo(16);
        }

        @Test
        @DisplayName("Trample with deathtouch: only 1 damage needed per blocker to be lethal")
        void trampleDeathtouchOnlyNeedsOnePerBlocker() {
            Permanent attacker = addAttacker("Avatar", 8, 8, Keyword.TRAMPLE, Keyword.DEATHTOUCH);
            Permanent blocker1 = addBlocker("Bear1", 2, 2, 0);
            Permanent blocker2 = addBlocker("Bear2", 2, 2, 0);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.interaction.activeInteraction())
                    .isInstanceOf(PendingInteraction.CombatDamageAssignment.class);

            combatDamageService.handleCombatDamageAssigned(gameData, player1, 0, Map.of(
                    blocker1.getId(), 1,
                    blocker2.getId(), 1,
                    player2Id, 6
            ));

            assertThat(gameData.combatDamagePlayerAssignments).containsKey(0);
        }
    }

    // ===== handleCombatDamageAssigned Validation =====

    @Nested
    @DisplayName("Damage Assignment Validation")
    class DamageAssignmentValidationTest {

        @Test
        @DisplayName("Rejects damage assignment when not in combat damage phase")
        void rejectsWhenNotInCombatDamagePhase() {
            assertThatThrownBy(() -> combatDamageService.handleCombatDamageAssigned(
                    gameData, player1, 0, Map.of()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not in combat damage assignment phase");
        }

        @Test
        @DisplayName("Rejects damage assignment from non-active player")
        void rejectsFromNonActivePlayer() {
            setupPendingAssignment();

            assertThatThrownBy(() -> combatDamageService.handleCombatDamageAssigned(
                    gameData, player2, 0, Map.of()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Only the active player");
        }

        @Test
        @DisplayName("Rejects negative assignments even when the total equals the creature's power")
        void rejectsNegativeAssignmentWithCorrectTotal() {
            Permanent blocker1 = setupPendingAssignment();
            Permanent blocker2 = gameData.playerBattlefields.get(player2Id).get(1);
            when(gameQueryService.getOpponentId(gameData, player1Id)).thenReturn(player2Id);
            when(gameQueryService.getEffectiveCombatDamage(eq(gameData), any(Permanent.class)))
                    .thenAnswer(inv -> ((Permanent) inv.getArgument(1)).getCard().getPower());
            int power = gameData.playerBattlefields.get(player1Id).getFirst().getCard().getPower();

            assertThatThrownBy(() -> combatDamageService.handleCombatDamageAssigned(
                    gameData, player1, 0, Map.of(blocker1.getId(), power + 1, blocker2.getId(), -1)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("negative");
            assertThat(gameData.combatDamagePlayerAssignments).isEmpty();
        }

        @Test
        @DisplayName("Rejects assignment with wrong total damage")
        void rejectsWrongTotalDamage() {
            Permanent blocker1 = setupPendingAssignment();
            Permanent blocker2 = gameData.playerBattlefields.get(player2Id).get(1);

            when(gameQueryService.getOpponentId(gameData, player1Id)).thenReturn(player2Id);
            when(gameQueryService.getEffectiveCombatDamage(eq(gameData), any(Permanent.class)))
                    .thenAnswer(inv -> ((Permanent) inv.getArgument(1)).getCard().getPower());

            assertThatThrownBy(() -> combatDamageService.handleCombatDamageAssigned(
                    gameData, player1, 0, Map.of(
                            blocker1.getId(), 2,
                            blocker2.getId(), 1
                    )))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Total assigned damage");
        }

        @Test
        @DisplayName("Rejects assignment to invalid target")
        void rejectsInvalidTarget() {
            setupPendingAssignment();

            when(gameQueryService.getOpponentId(gameData, player1Id)).thenReturn(player2Id);
            when(gameQueryService.getEffectiveCombatDamage(eq(gameData), any(Permanent.class)))
                    .thenAnswer(inv -> ((Permanent) inv.getArgument(1)).getCard().getPower());
            when(gameQueryService.hasKeyword(eq(gameData), any(Permanent.class), any(Keyword.class)))
                    .thenAnswer(inv -> ((Permanent) inv.getArgument(1)).getCard().getKeywords()
                            .contains(inv.getArgument(2)));

            UUID bogusTarget = UUID.randomUUID();
            assertThatThrownBy(() -> combatDamageService.handleCombatDamageAssigned(
                    gameData, player1, 0, Map.of(bogusTarget, 2)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid damage target");
        }

        @Test
        @DisplayName("Non-trample creature cannot assign damage to defending player")
        void nonTrampleCannotAssignToPlayer() {
            setupPendingAssignment();

            when(gameQueryService.getOpponentId(gameData, player1Id)).thenReturn(player2Id);
            when(gameQueryService.getEffectiveCombatDamage(eq(gameData), any(Permanent.class)))
                    .thenAnswer(inv -> ((Permanent) inv.getArgument(1)).getCard().getPower());
            when(gameQueryService.hasKeyword(eq(gameData), any(Permanent.class), any(Keyword.class)))
                    .thenAnswer(inv -> ((Permanent) inv.getArgument(1)).getCard().getKeywords()
                            .contains(inv.getArgument(2)));

            assertThatThrownBy(() -> combatDamageService.handleCombatDamageAssigned(
                    gameData, player1, 0, Map.of(player2Id, 2)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid damage target");
        }

        @Test
        @DisplayName("Rejects assignment for attacker index that is not pending")
        void rejectsNonPendingAttackerIndex() {
            setupPendingAssignment();

            assertThatThrownBy(() -> combatDamageService.handleCombatDamageAssigned(
                    gameData, player1, 5, Map.of()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("not pending");
        }

        private Permanent setupPendingAssignment() {
            Permanent attacker = addAttacker("Bear", 2, 2);
            Permanent blocker1 = addBlocker("Elf1", 1, 1, 0);
            Permanent blocker2 = addBlocker("Elf2", 1, 1, 0);

            gameData.combatDamagePhase1Complete = true;
            gameData.combatDamagePendingIndices.add(0);
            gameData.combatDamageBlockerMap = Map.of(0, List.of(0, 1));

            return blocker1;
        }
    }

    // ===== Combat Damage To Player Triggers =====

    @Nested
    @DisplayName("Combat Damage To Player Trigger Targeting")
    class CombatDamageToPlayerTriggerTest {

        @BeforeEach
        void setUpStubs() {
            stubCombatSetup();
            stubDamageResolution();
            stubRegularPlayerDamage();
        }

        private Permanent addAttackerWithEffect(String name, int power, int toughness,
                                                 Trigger trigger, com.github.laxika.magicalvibes.model.effect.CardEffect effect) {
            Card card = createCard(name, power, toughness);
            card.addTrigger(trigger, effect);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            perm.setAttacking(true);
            gameData.playerBattlefields.get(player1Id).add(perm);
            return perm;
        }

        @Test
        @DisplayName("Choose-unused combat-damage modes queue a triggered modal interaction")
        void chooseUnusedCombatDamageModesQueueModalInteraction() {
            ChooseOneEffect.ChooseOneOption option = new ChooseOneEffect.ChooseOneOption(
                    "Draw a card", new DrawCardEffect());
            addAttackerWithEffect("Silent Hallcreeper", 1, 1,
                    Triggers.dealsCombatDamageToPlayer(),
                    ChooseOneEffect.notYetChosen(List.of(option)));

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.hasPendingInteraction(PermanentChoiceContext.TriggeredModalTrigger.class)).isTrue();
            assertThat(gameData.peekPendingInteraction(PermanentChoiceContext.TriggeredModalTrigger.class).consumeModes())
                    .isTrue();
            assertThat(gameData.stack).isEmpty();
        }

        @Test
        @DisplayName("TargetPlayerDiscardsEffect stack entry has defenderId as targetId")
        void targetPlayerDiscardsEffectSetsDefenderAsTarget() {
            addAttackerWithEffect("Animated Sword", 3, 3,
                    Triggers.dealsCombatDamageToPlayer(),
                    new DiscardEffect(1, Subjects.targetPlayer()));

            combatDamageService.resolveCombatDamage(gameData);

            List<StackEntry> triggerEntries = gameData.stack.stream()
                    .filter(se -> se.getEffectsToResolve().stream().anyMatch(e -> e instanceof DiscardEffect))
                    .toList();
            assertThat(triggerEntries).hasSize(1);
            assertThat(triggerEntries.getFirst().getTargetId()).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("Conditional combat damage discard effect snapshots the damage amount")
        void conditionalCombatDamageDiscardEffectSnapshotsDamageAmount() {
            ControllerHandEmpty condition = new ControllerHandEmpty();
            addAttackerWithEffect("Jagged Poppet", 3, 3,
                    Triggers.dealsCombatDamageToPlayer(),
                    new ConditionalEffect(condition,
                            new DiscardEffect(new EventValue(), Subjects.targetPlayer())));
            when(conditionEvaluationService.isMet(eq(gameData), eq(condition), any())).thenReturn(true);

            combatDamageService.resolveCombatDamage(gameData);

            StackEntry triggerEntry = gameData.stack.stream()
                    .filter(se -> se.getEffectsToResolve().stream()
                            .anyMatch(e -> e instanceof ConditionalEffect))
                    .findFirst()
                    .orElseThrow();
            assertThat(triggerEntry.getEventValue()).isEqualTo(3);
        }

        @Test
        @DisplayName("Sequence combat damage trigger snapshots the damage amount for nested steps")
        void sequenceCombatDamageTriggerSnapshotsDamageAmount() {
            addAttackerWithEffect("April", 3, 3,
                    Triggers.dealsCombatDamageToPlayer(),
                    SequenceEffect.of(
                            new DrawCardEffect(new EventValue()),
                            new DiscardEffect(1, Subjects.you())));

            combatDamageService.resolveCombatDamage(gameData);

            StackEntry triggerEntry = gameData.stack.stream()
                    .filter(se -> se.getEffectsToResolve().stream().anyMatch(SequenceEffect.class::isInstance))
                    .findFirst()
                    .orElseThrow();
            assertThat(triggerEntry.getEventValue()).isEqualTo(3);
        }

        @Test
        @DisplayName("MillEffect (target player) stack entry has defenderId as targetId")
        void millTargetPlayerEffectSetsDefenderAsTarget() {
            addAttackerWithEffect("Animated Sword", 3, 3,
                    Triggers.dealsCombatDamageToPlayer(), new MillEffect(10, Subjects.targetPlayer()));

            combatDamageService.resolveCombatDamage(gameData);

            List<StackEntry> triggerEntries = gameData.stack.stream()
                    .filter(se -> se.getEffectsToResolve().stream().anyMatch(e -> e instanceof MillEffect))
                    .toList();
            assertThat(triggerEntries).hasSize(1);
            assertThat(triggerEntries.getFirst().getTargetId()).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("Target-player damage's stack entry has the defender as its target")
        void dealDamageByHandSizeEffectSetsDefenderAsTarget() {
            addAttackerWithEffect("Animated Sword", 3, 3,
                    Triggers.dealsCombatDamageToPlayer(),
                    DealDamageEffect.to(Subjects.targetPlayer(), new CardsInHand(CountScope.TARGET_PLAYER)));

            combatDamageService.resolveCombatDamage(gameData);

            List<StackEntry> triggerEntries = gameData.stack.stream()
                    .filter(se -> se.getEffectsToResolve().stream()
                            .anyMatch(e -> e instanceof DealDamageEffect d && Subjects.targetPlayer().equals(d.players())))
                    .toList();
            assertThat(triggerEntries).hasSize(1);
            assertThat(triggerEntries.getFirst().getTargetId()).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("Attached triggering-player token effect uses the enchanted creature controller")
        void attachedTriggeringPlayerTokenEffectUsesEnchantedCreatureController() {
            Permanent creature = addAttacker("Enchanted creature", 3, 3);
            Card auraCard = createCard("Curious Inquiry", 1, 1);
            auraCard.setType(CardType.ENCHANTMENT);
            auraCard.setSubtypes(List.of(CardSubtype.AURA));
            auraCard.addTrigger(Triggers.dealsCombatDamageToPlayer(),
                    CreateTokenEffect.ofClueToken(1).forController(Subjects.controllerOf(Subjects.triggering())));
            Permanent aura = new Permanent(auraCard);
            aura.setAttachedTo(creature.getId());
            gameData.playerBattlefields.get(player2Id).add(aura);

            combatDamageService.resolveCombatDamage(gameData);

            List<StackEntry> triggerEntries = gameData.stack.stream()
                    .filter(se -> se.getEffectsToResolve().stream()
                            .anyMatch(CreateTokenEffect.class::isInstance))
                    .toList();
            assertThat(triggerEntries).hasSize(1);
            // "Its controller creates": the triggering permanent's controller, the enchanted creature's.
            assertThat(triggerEntries.getFirst().getTriggeringPermanentControllerId()).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("Attached multi-target combat trigger queues slot-by-slot target selection")
        void attachedMultiTargetTriggerQueuesSlotBySlotSelection() {
            Permanent creature = addAttacker("Equipped creature", 3, 3);
            Card equipmentCard = createCard("Two-target Equipment", 0, 0);
            equipmentCard.setType(CardType.ARTIFACT);
            equipmentCard.setSubtypes(List.of(CardSubtype.EQUIPMENT));
            // One ability with two target groups, each bound to its own effect (Sword of Sinew and Steel).
            DestroyTargetPermanentEffect destroyPlaneswalker = new DestroyTargetPermanentEffect();
            DestroyTargetPermanentEffect destroyArtifact = new DestroyTargetPermanentEffect();
            equipmentCard.addTrigger(Triggers.dealsCombatDamageToPlayer(), destroyPlaneswalker, destroyArtifact);
            equipmentCard.target(new PermanentPredicateTargetFilter(
                            new PermanentIsPlaneswalkerPredicate(), "Target must be a planeswalker"), 0, 1)
                    .bindEffect(destroyPlaneswalker);
            equipmentCard.target(TargetFilters.artifact(), 0, 1).bindEffect(destroyArtifact);
            Permanent equipment = new Permanent(equipmentCard);
            equipment.setAttachedTo(creature.getId());
            gameData.playerBattlefields.get(player2Id).add(equipment);

            combatDamageService.resolveCombatDamage(gameData);

            assertThat(gameData.hasPendingInteraction(PermanentChoiceContext.ETBTokenMultiTargetTrigger.class))
                    .isTrue();
        }

        @Test
        @DisplayName("Delayed combat-damage draw checks the source predicate and player-only damage")
        void delayedDrawFiltersDamageSources() {
            stubbedDelayedDrawPredicate();
            addAttacker("Small creature", 2, 2);
            addAttacker("Large creature", 3, 3);
            gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.thisTurn(
                    player1Id, createCard("Subira", 2, 3), new TriggeredAbility(
                            Triggers.creatureYouControlDealsCombatDamageToPlayer()
                                    .withFilter(new PermanentPowerAtMostPredicate(2)), new DrawCardEffect(1)), null));

            combatDamageService.resolveCombatDamage(gameData);

            List<StackEntry> triggerEntries = gameData.stack.stream()
                    .filter(se -> se.getEffectsToResolve().stream().anyMatch(DrawCardEffect.class::isInstance))
                    .toList();
            assertThat(triggerEntries).hasSize(1);
        }

        @Test
        @DisplayName("Batched ally creature player-or-battle trigger fires once and keeps its watcher as source")
        void batchedAllyCreaturePlayerOrBattleTriggerFiresOnce() {
            Card watcherCard = createCard("Dragon watcher", 2, 2);
            watcherCard.addTrigger(Triggers.creatureYouControlDealsCombatDamageToPlayerOrBattle(),
                    TriggerOptions.ONE_OR_MORE, new DrawCardEffect(1));
            Permanent watcher = new Permanent(watcherCard);
            gameData.playerBattlefields.get(player1Id).add(watcher);
            addAttacker("Dragon one", 2, 2);
            addAttacker("Dragon two", 2, 2);

            combatDamageService.resolveCombatDamage(gameData);

            List<StackEntry> triggerEntries = gameData.stack.stream()
                    .filter(se -> se.getEffectsToResolve().stream().anyMatch(DrawCardEffect.class::isInstance))
                    .toList();
            assertThat(triggerEntries).hasSize(1);
            assertThat(triggerEntries.getFirst().getSourcePermanentId()).isEqualTo(watcher.getId());
        }

        @Test
        @DisplayName("Batched ally creature trigger snapshots matching damage total")
        void batchedAllyCreatureTriggerSnapshotsMatchingDamageTotal() {
            Card watcherCard = createCard("Quartzwood watcher", 2, 2);
            watcherCard.addTrigger(Triggers.creatureYouControlDealsCombatDamageToPlayer(), TriggerOptions.ONE_OR_MORE,
                    new CreateTokenEffect("Dinosaur Beast", new EventValue(), new EventValue(), null,
                            List.of(), Set.of(), Set.of()));
            Permanent watcher = new Permanent(watcherCard);
            gameData.playerBattlefields.get(player1Id).add(watcher);
            addAttacker("Trampler one", 2, 2, Keyword.TRAMPLE);
            addAttacker("Trampler two", 3, 3, Keyword.TRAMPLE);

            combatDamageService.resolveCombatDamage(gameData);

            List<StackEntry> triggerEntries = gameData.stack.stream()
                    .filter(se -> se.getEffectsToResolve().stream().anyMatch(CreateTokenEffect.class::isInstance))
                    .toList();
            assertThat(triggerEntries).hasSize(1);
            assertThat(triggerEntries.getFirst().getEventValue()).isEqualTo(5);
        }

        private void stubbedDelayedDrawPredicate() {
            when(predicateEvaluationService.matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPowerAtMostPredicate.class), any(FilterContext.class)))
                    .thenAnswer(invocation -> {
                        Permanent source = invocation.getArgument(0);
                        return source.getCard().getPower() <= 2;
                    });
        }
    }
}
