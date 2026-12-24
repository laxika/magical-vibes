package com.github.laxika.magicalvibes.service.combat;

import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.CombatDamageStepEvent;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;

import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CombatDamageState;
import com.github.laxika.magicalvibes.model.CombatDamageTarget;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SourceDamageRedirectShield;
import com.github.laxika.magicalvibes.model.SourcePermanentAndControllerNextDamageRedirectShield;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.AssignCombatDamageAsThoughUnblockedEffect;
import com.github.laxika.magicalvibes.model.effect.AssignCombatDamageToDefendingCreatureWhenUnblockedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CombatDamageAssignmentToDefendingPlayerAndCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.CombatDamageResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.DefendingPlayerAssignsCombatDamageEffect;
import com.github.laxika.magicalvibes.model.effect.FirstestStrikeEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceCombatDamageWithMillEffect;
import com.github.laxika.magicalvibes.model.effect.TakeInitiativeEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.DamagePortion;
import com.github.laxika.magicalvibes.service.effect.replacement.damage.RedirectedDamageRules;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSameNameAsSourcePredicate;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Runs the combat damage steps of a combat (CR 510): which creatures assign damage in each, the assignment with the
 * players' choices, and each recipient's damage event through its replacement and prevention effects. The damage they
 * leave is dealt with its results by {@code DamageSupport}, as noncombat damage is; the abilities that see it trigger
 * on the step's event.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CombatDamageService {

    private static final PermanentHasSameNameAsSourcePredicate SAME_NAME_AS_SOURCE =
            new PermanentHasSameNameAsSourcePredicate();

    private enum DamagePhase {
        FIRSTEST_STRIKE,
        FIRST_STRIKE,
        REGULAR
    }

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameLogService gameLogService;
    private final DamagePreventionService damagePreventionService;
    private final GraveyardService graveyardService;
    private final PermanentRemovalService permanentRemovalService;
    private final PlayerInputService playerInputService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ETBTokenTargetService etbTokenTargetService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final CombatAttackService combatAttackService;
    private final CombatTriggerService combatTriggerService;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport damageSupport;
    private final PermanentCounterSupport permanentCounterSupport;
    private final com.github.laxika.magicalvibes.service.state.StateBasedActionService stateBasedActionService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;

    /**
     * Resolves combat damage for the current combat phase.
     */
    public CombatResult resolveCombatDamage(GameData gameData) {
        if (gameData.pendingCombatDamageState != null
                && gameData.pendingCombatDamageState.awaitingOptionalDamageChoices) {
            if (gameData.pendingCombatDamageState.pendingOptionalDamageChoices > 0
                    || gameData.pendingCombatDamageState.damageDealt && gameData.interaction.isAwaitingInput()) {
                return CombatResult.DONE;
            }
            DamagePhase phase = parkedPhase(gameData);
            if (parkOptionalDamageChoices(gameData, gameData.pendingCombatDamageState, phase)) return CombatResult.DONE;
            return completePendingCombatDamage(gameData);
        }
        UUID activeId = gameData.activePlayerId;
        UUID defenderId = gameQueryService.getOpponentId(gameData, activeId);

        List<Permanent> atkBf = gameData.playerBattlefields.get(activeId);
        List<Permanent> defBf = gameData.playerBattlefields.get(defenderId);

        // Re-entry: if pending damage assignments remain (for either damage step), send the next
        // assignment request. Attacker assignments are collected before blocker divisions (CR 510.1).
        if ((gameData.combatDamagePhase1Complete || gameData.combatDamageFirstStrikeAssignmentPhase)
                && (!gameData.combatDamagePendingIndices.isEmpty()
                        || !gameData.combatDamagePendingBlockerIndices.isEmpty())) {
            sendNextCombatDamageAssignment(gameData, atkBf, defBf, activeId, defenderId);
            return CombatResult.DONE;
        }

        List<Integer> attackingIndices = combatAttackService.getAttackingCreatureIndices(gameData, activeId);

        Map<Integer, List<Integer>> blockerMap = buildBlockerMap(atkBf, defBf, attackingIndices);

        if (askCombatDamageAssignmentModes(gameData, atkBf, defBf, attackingIndices, blockerMap)) {
            return CombatResult.DONE;
        }

        DamagePhase phase = nextDamagePhase(gameData, atkBf, defBf, attackingIndices, blockerMap);
        if (!assignmentsCollected(gameData, phase)
                && collectManualAssignments(gameData, blockerMap, atkBf, defBf, phase)) {
            // CR 510.1c-d: each step's damage assignment has its own choices, made before its damage is dealt; a
            // double striker assigns its regular damage anew.
            gameData.combatDamageBlockerMap = blockerMap;
            switch (phase) {
                case FIRSTEST_STRIKE -> gameData.combatDamageFirstestStrikeAssignmentPhase = true;
                case FIRST_STRIKE -> gameData.combatDamageFirstStrikeAssignmentPhase = true;
                case REGULAR -> gameData.combatDamagePhase1Complete = true;
            }
            sendNextCombatDamageAssignment(gameData, atkBf, defBf, activeId, defenderId);
            return CombatResult.DONE;
        }
        if (prepareSharedCombatPrevention(gameData, atkBf, defBf)) return CombatResult.DONE;

        CombatDamageState state = new CombatDamageState();
        resolveDamagePhase(gameData, state, blockerMap, atkBf, defBf, activeId, defenderId, phase);
        if (parkOptionalDamageChoices(gameData, state, phase)) {
            return CombatResult.DONE;
        }
        if (shouldPutCombatDamageOnStack(gameData)) {
            return putCombatDamageOnStack(gameData, state, phase);
        }
        return finishCombatDamageStep(gameData, state, phase);
    }

    /**
     * The damage step to deal now: the firstest-strike one, whose damage may only be dealt to creatures, then the
     * first-strike one, each while a creature in combat has such a strike and only once a combat, then the regular one.
     */
    private DamagePhase nextDamagePhase(GameData gameData, List<Permanent> attackers, List<Permanent> defenders,
                                        List<Integer> attackingIndices, Map<Integer, List<Integer>> blockerMap) {
        if (gameData.combatDamagePhase1Complete) {
            return DamagePhase.REGULAR;
        }
        return gameQueryService.withQueryScope(gameData, () -> {
            List<Permanent> creatures = new ArrayList<>();
            attackingIndices.forEach(i -> creatures.add(attackers.get(i)));
            blockerMap.values().forEach(blockers -> blockers.forEach(i -> creatures.add(defenders.get(i))));
            if (!gameData.combatDamageFirstestStrikeStepComplete
                    && creatures.stream().anyMatch(creature -> hasFirstestStrike(gameData, creature))) {
                return DamagePhase.FIRSTEST_STRIKE;
            }
            return !gameData.combatDamageFirstStrikeStepComplete
                    && creatures.stream().anyMatch(creature -> hasFirstOrDoubleStrike(gameData, creature))
                    ? DamagePhase.FIRST_STRIKE : DamagePhase.REGULAR;
        });
    }

    /** Whether the damage assignment choices of {@code phase} have been made. */
    private static boolean assignmentsCollected(GameData gameData, DamagePhase phase) {
        return switch (phase) {
            case FIRSTEST_STRIKE -> gameData.combatDamageFirstestStrikeAssignmentPhase;
            case FIRST_STRIKE -> gameData.combatDamageFirstStrikeAssignmentPhase;
            case REGULAR -> gameData.combatDamagePhase1Complete;
        };
    }

    /**
     * Asks the controller of each attacking or blocking creature to which several combat damage assignment effects
     * apply (Narod, the Beige Flower and Doran, the Siege Tower) which one applies to that creature, when they would
     * assign different amounts (Gatherer ruling 2024-11-08 on Narod, the Beige Flower). Answered choices are kept for
     * the damage step; the step starts again once every creature has one.
     */
    private boolean askCombatDamageAssignmentModes(GameData gameData, List<Permanent> attackers,
                                                   List<Permanent> defenders, List<Integer> attackingIndices,
                                                   Map<Integer, List<Integer>> blockerMap) {
        List<Permanent> creatures = new ArrayList<>();
        for (int i : attackingIndices) {
            creatures.add(attackers.get(i));
        }
        for (List<Integer> blockers : blockerMap.values()) {
            for (int i : blockers) {
                if (!creatures.contains(defenders.get(i))) creatures.add(defenders.get(i));
            }
        }
        for (Permanent creature : creatures) {
            if (gameData.combatDamageAssignmentModeChoices.containsKey(creature.getId())
                    || !gameQueryService.hasCompetingCombatDamageAssignmentEffects(gameData, creature)) continue;
            UUID controllerId = gameQueryService.findPermanentController(gameData, creature.getId());
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    controllerId, null, null,
                    new com.github.laxika.magicalvibes.model.ChoiceContext.CombatDamageAssignmentModeChoice(
                            creature.getId(), controllerId),
                    ChoiceOption.plain(List.of(
                            com.github.laxika.magicalvibes.model.ChoiceContext.CombatDamageAssignmentModeChoice.MANA_VALUE,
                            com.github.laxika.magicalvibes.model.ChoiceContext.CombatDamageAssignmentModeChoice.TOUGHNESS)),
                    GameText.builder().text("Choose how ").ref(FaceDownVisibility.ref(gameData, creature))
                            .text(" assigns combat damage.").build()));
            return true;
        }
        return false;
    }

    private boolean prepareSharedCombatPrevention(GameData gameData, List<Permanent> attackers,
                                                  List<Permanent> defenders) {
        for (var assignment : gameData.combatDamagePlayerAssignments.entrySet()) {
            if (assignment.getKey() < attackers.size()
                    && prepareSharedCombatPreventionForSource(
                            gameData, attackers.get(assignment.getKey()), assignment.getValue())) return true;
        }
        for (var assignment : gameData.combatDamageBlockerAssignments.entrySet()) {
            if (assignment.getKey() < defenders.size()
                    && prepareSharedCombatPreventionForSource(
                            gameData, defenders.get(assignment.getKey()), assignment.getValue())) return true;
        }
        return false;
    }

    private boolean prepareSharedCombatPreventionForSource(GameData gameData, Permanent damageSource,
                                                           Map<UUID, Integer> assignedDamage) {
        if (!gameQueryService.isDamagePreventable(gameData, true)
                || gameQueryService.damageCantBePreventedFromSource(gameData, damageSource, true)) return false;
        for (GameQueryService.ActiveStaticEffect<com.github.laxika.magicalvibes.model.effect.PreventXDamagePerSourceToControllerAndCreaturesEffect> active
                : gameQueryService.activeStaticEffects(gameData,
                com.github.laxika.magicalvibes.model.effect.PreventXDamagePerSourceToControllerAndCreaturesEffect.class)) {
            UUID controllerId = active.controllerId();
            Permanent preventionSource = active.source();
            var prevention = active.effect();
            if (prevention.creatureSourcesOnly() && !gameQueryService.isCreature(gameData, damageSource)) continue;
            var preventionSources = gameData.combatSharedDamagePreventionAllocations
                    .computeIfAbsent(damageSource.getId(), ignored -> new LinkedHashMap<>());
            if (preventionSources.containsKey(preventionSource.getId())) continue;
            Map<UUID, Integer> eligible = new LinkedHashMap<>();
            assignedDamage.forEach((recipientId, amount) -> {
                Permanent recipient = gameQueryService.findPermanentById(gameData, recipientId);
                if (amount > 0 && (recipientId.equals(controllerId)
                        || recipient != null && gameQueryService.isCreature(gameData, recipient)
                        && controllerId.equals(gameQueryService.findPermanentController(gameData, recipientId))
                        && !gameData.damageCantBePreventedOrRedirected(recipient.getId()))) {
                    eligible.put(recipientId, amount);
                }
            });
            int total = eligible.values().stream().mapToInt(Integer::intValue).sum();
            int amount = Math.min(total, Math.max(0, amountEvaluationService.evaluate(gameData,
                    prevention.amount(), AmountContext.forStaticEffect(preventionSource, controllerId))));
            if (eligible.size() < 2 || amount <= 0) continue;
            Map<UUID, Integer> allocations = new LinkedHashMap<>();
            preventionSources.put(preventionSource.getId(), allocations);
            if (amount >= total) {
                allocations.putAll(eligible);
            } else {
                beginSharedCombatPreventionChoice(gameData,
                        new com.github.laxika.magicalvibes.model.ChoiceContext.CombatSharedDamagePreventionChoice(
                                preventionSource.getId(), damageSource.getId(), controllerId, amount,
                                new ArrayList<>(eligible.keySet()), eligible));
                return true;
            }
        }
        return false;
    }

    private void beginSharedCombatPreventionChoice(GameData gameData,
            com.github.laxika.magicalvibes.model.ChoiceContext.CombatSharedDamagePreventionChoice choice) {
        Map<UUID, Integer> allocations = gameData.combatSharedDamagePreventionAllocations
                .get(choice.damageSourceId()).get(choice.preventionSourceId());
        List<ChoiceOption> options = choice.recipients().stream()
                .filter(id -> allocations.getOrDefault(id, 0) < choice.damage().get(id))
                .map(id -> new ChoiceOption(id.toString(), sharedPreventionRecipientLabel(gameData, choice, id)))
                .toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                choice.controllerId(), null, null, choice, options,
                GameText.plain("Choose a recipient to prevent 1 damage to (" + choice.remaining() + " remaining).")));
    }

    /**
     * A recipient as the chooser reads it, numbered by its place among the recipients; a face-down creature is named
     * only to who may look at it (CR 708.6). The option is keyed by the recipient's id.
     */
    private GameText sharedPreventionRecipientLabel(GameData gameData,
            com.github.laxika.magicalvibes.model.ChoiceContext.CombatSharedDamagePreventionChoice choice,
            UUID recipientId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, recipientId);
        GameText name = permanent == null ? GameText.plain(gameData.playerIdToName.get(recipientId))
                : GameText.of(FaceDownVisibility.ref(gameData, permanent));
        return GameText.builder().append(name)
                .text(" (" + (choice.recipients().indexOf(recipientId) + 1) + ")").build();
    }

    /**
     * The recipient {@code key} names for one point of a shared prevention effect, refusing (by throwing, changing
     * nothing) a key that names none of the choice's recipients or one already shielded from all the damage it is
     * dealt.
     */
    public UUID checkSharedCombatPreventionChoice(GameData gameData,
            com.github.laxika.magicalvibes.model.ChoiceContext.CombatSharedDamagePreventionChoice choice,
            String key) {
        UUID recipientId = choice.recipients().stream()
                .filter(id -> id.toString().equals(key))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Invalid prevention recipient"));
        if (sharedPreventionAllocations(gameData, choice).getOrDefault(recipientId, 0)
                >= choice.damage().get(recipientId)) {
            throw new IllegalArgumentException("Invalid prevention recipient");
        }
        return recipientId;
    }

    /**
     * Records one point of a shared prevention effect before combat damage is dealt; {@code key} is a recipient id
     * {@link #checkSharedCombatPreventionChoice} accepts. Returns whether every point is recorded, else asks for the
     * next one.
     */
    public boolean completeSharedCombatPreventionChoice(GameData gameData,
            com.github.laxika.magicalvibes.model.ChoiceContext.CombatSharedDamagePreventionChoice choice,
            String key) {
        UUID recipientId = checkSharedCombatPreventionChoice(gameData, choice, key);
        sharedPreventionAllocations(gameData, choice).merge(recipientId, 1, Integer::sum);
        if (choice.remaining() > 1) {
            beginSharedCombatPreventionChoice(gameData,
                    new com.github.laxika.magicalvibes.model.ChoiceContext.CombatSharedDamagePreventionChoice(
                            choice.preventionSourceId(), choice.damageSourceId(), choice.controllerId(),
                            choice.remaining() - 1, choice.recipients(), choice.damage()));
            return false;
        }
        return true;
    }

    private static Map<UUID, Integer> sharedPreventionAllocations(GameData gameData,
            com.github.laxika.magicalvibes.model.ChoiceContext.CombatSharedDamagePreventionChoice choice) {
        return gameData.combatSharedDamagePreventionAllocations
                .get(choice.damageSourceId()).get(choice.preventionSourceId());
    }

    /** Parks the step while a player still has a choice to make about its damage, which is dealt after the last one. */
    private boolean parkOptionalDamageChoices(GameData gameData, CombatDamageState state, DamagePhase phase) {
        if (state.pendingOptionalDamageChoices == 0) return false;
        park(gameData, state, phase);
        playerInputService.processNextMayAbility(gameData);
        return true;
    }

    /** Holds the step until a player has made the choice it waits for. */
    private static void park(GameData gameData, CombatDamageState state, DamagePhase phase) {
        state.awaitingOptionalDamageChoices = true;
        hold(gameData, state, phase);
    }

    private static void hold(GameData gameData, CombatDamageState state, DamagePhase phase) {
        gameData.pendingCombatDamageState = state;
        gameData.pendingCombatDamageFirstestStrikePhase = phase == DamagePhase.FIRSTEST_STRIKE;
        gameData.pendingCombatDamageFirstStrikePhase = phase == DamagePhase.FIRST_STRIKE;
    }

    /** Whether the parked combat damage step has dealt its damage and waits for a choice about its results. */
    public boolean isParkedWithDamageDealt(GameData gameData) {
        return gameData.pendingCombatDamageState != null && gameData.pendingCombatDamageState.damageDealt;
    }

    private boolean shouldPutCombatDamageOnStack(GameData gameData) {
        return gameData.pendingCombatDamageState == null
                && gameQueryService.combatDamageUsesStack(gameData);
    }

    private CombatResult putCombatDamageOnStack(GameData gameData, CombatDamageState state,
                                                 DamagePhase phase) {
        hold(gameData, state, phase);

        Card sourceCard = null;
        UUID sourcePermanentId = null;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (gameQueryService.hasActiveStaticEffect(
                        gameData, permanent,
                        com.github.laxika.magicalvibes.model.effect.CombatDamageUsesStackEffect.class)) {
                    sourceCard = permanent.getCard();
                    sourcePermanentId = permanent.getId();
                    break;
                }
            }
            if (sourceCard != null) break;
        }

        // "Combat damage uses the stack" (Stack of Paperwork): the assigned damage is one object on the stack, which a
        // rule makes as the step begins, not an ability a permanent's trigger event made, so no "triggers an
        // additional time" effect counts it: the door puts it as one object of the rule that made it.
        StackEntry damageEntry = TriggeredAbilityStackService.madeAbility(sourceCard, gameData.activePlayerId,
                "Combat damage", List.of(new CombatDamageResolutionEffect()), 0, sourcePermanentId);
        damageEntry.setNonTargeting(true);
        triggeredAbilityStackService.putMade(gameData, damageEntry);
        gameLogService.append(gameData, GameLog.text("Combat damage is put on the stack."));
        return CombatResult.AUTO_PASS_ONLY;
    }

    /** Resolves the pending combat-damage stack object after both players pass priority. */
    public void resolvePendingCombatDamage(GameData gameData) {
        CombatDamageState state = gameData.pendingCombatDamageState;
        if (state != null && !state.collectedPortions.isEmpty()) {
            DamagePhase phase = parkedPhase(gameData);
            state.collectedPortions.forEach((recipientId, portions) ->
                    portions.replaceAll(portion -> asItIsNow(gameData, portion, recipientId)));
            processCollectedCombatDamage(gameData, state);
            if (parkOptionalDamageChoices(gameData, state, phase)) {
                return;
            }
        }
        completePendingCombatDamage(gameData);
    }

    /** The damage step {@link GameData#pendingCombatDamageState} holds. */
    private static DamagePhase parkedPhase(GameData gameData) {
        return gameData.pendingCombatDamageFirstestStrikePhase ? DamagePhase.FIRSTEST_STRIKE
                : gameData.pendingCombatDamageFirstStrikePhase ? DamagePhase.FIRST_STRIKE
                : DamagePhase.REGULAR;
    }

    /**
     * {@code portion}, assigned before the combat damage was put on the stack, dealt by its source as it is now, or as
     * it last existed if it has left the battlefield (CR 608.2h).
     */
    private DamagePortion asItIsNow(GameData gameData, DamagePortion portion, UUID recipientId) {
        StackEntry assigned = portion.own().entry();
        Permanent source = findOnBattlefield(gameData, portion.sourceId());
        if (source == null) source = ConditionEvaluationService.lastKnownPermanent(gameData, portion.sourceId());
        if (source == null) source = assigned.getSourcePermanentSnapshot();
        UUID controllerId = controllerOnBattlefield(gameData, portion.sourceId());
        return DamagePortion.combat(combatDamageEntry(source,
                controllerId != null ? controllerId : assigned.getControllerId(), recipientId), portion.amount(),
                portion.unblocked(), portion.unpreventable());
    }

    /** What {@code source}, controlled by {@code controllerId}, deals its combat damage to {@code recipientId} through. */
    private static StackEntry combatDamageEntry(Permanent source, UUID controllerId, UUID recipientId) {
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source.getCard(), controllerId,
                "Combat damage", List.of(), recipientId, source.getId());
        entry.setSourcePermanentSnapshot(source);
        return entry;
    }

    private CombatResult completePendingCombatDamage(GameData gameData) {
        CombatDamageState state = gameData.pendingCombatDamageState;
        return state == null ? CombatResult.DONE : finishCombatDamageStep(gameData, state, parkedPhase(gameData));
    }

    private static void emitCombatDamageEvent(GameData gameData, CombatDamageStepEvent.Stage stage,
                                              CombatDamageState state) {
        gameData.rulesEvents.occur(new CombatDamageStepEvent(stage, state.dealt));
    }

    /**
     * Deals the step's damage, whose replacement and prevention effects have applied, with its results, and lets its
     * triggers trigger and state-based actions happen. The step is parked while a player makes a choice about the
     * results; calling this again goes on from there.
     */
    private CombatResult finishCombatDamageStep(GameData gameData, CombatDamageState state, DamagePhase phase) {
        if (!state.damageDealt) {
            dealStepDamage(gameData, state);
        }
        if (!damageSupport.endCombatDamageEvent(gameData)) {
            park(gameData, state, phase);
            return CombatResult.DONE;
        }
        gameData.pendingCombatDamageState = null;
        gameData.pendingCombatDamageFirstestStrikePhase = false;
        gameData.pendingCombatDamageFirstStrikePhase = false;
        CombatResult result = triggerOnStepDamage(gameData, state);
        completeDamagePhase(gameData, phase);
        return result;
    }

    /** Marks {@code phase} dealt in this combat and drops its damage assignment. */
    private static void completeDamagePhase(GameData gameData, DamagePhase phase) {
        if (phase == DamagePhase.REGULAR) {
            gameData.combatDamageFirstestStrikeStepComplete = false;
            gameData.combatDamageFirstStrikeStepComplete = false;
            return;
        }
        if (phase == DamagePhase.FIRSTEST_STRIKE) {
            gameData.combatDamageFirstestStrikeAssignmentPhase = false;
            gameData.combatDamageFirstestStrikeStepComplete = true;
        } else {
            gameData.combatDamageFirstStrikeAssignmentPhase = false;
            gameData.combatDamageFirstStrikeStepComplete = true;
        }
        gameData.combatDamagePlayerAssignments.clear();
        gameData.combatDamageBlockerAssignments.clear();
        gameData.combatDamageBlockerMap = null;
    }

    /**
     * Deals all the step's damage at once (CR 510.2), one event for each recipient: damage redirected to a recipient is
     * dealt with the rest of its damage.
     */
    private void dealStepDamage(GameData gameData, CombatDamageState state) {
        state.damageDealt = true;
        state.stackSizeBeforeDamage = gameData.stack.size();
        Map<UUID, DamageEvent> toPlayers = new LinkedHashMap<>();
        Map<UUID, DamageEvent> toPermanents = new LinkedHashMap<>();
        for (DamageEvent event : state.finishedEvents) {
            if (event.toPermanent()) {
                toPermanents.merge(event.recipientPermanentId(), event, DamageEvent::joinedWith);
            } else {
                toPlayers.merge(event.recipientPlayerId(), event, DamageEvent::joinedWith);
            }
        }
        state.finishedEvents.clear();
        List<DamageEvent> events = new ArrayList<>(toPlayers.values());
        events.addAll(toPermanents.values());
        state.dealt.addAll(damageSupport.dealCombatDamage(gameData, events));
        gameData.combatSharedDamagePreventionAllocations.clear();
        gameData.combatDamageAssignmentModeChoices.clear();
        for (DamageDealtEvent.ToPlayer damage : damageToPlayers(state)) {
            // Each commander among the cards of a melded or merged permanent dealt it (CR 903.3b, 903.3c, 903.10a).
            for (Card commander : gameData.commanderCardsOf(damage.opponentDealer())) {
                gameData.commanderDamageReceived.computeIfAbsent(damage.playerId(), id -> new HashMap<>())
                        .merge(commander.getId(), damage.damage(), Integer::sum);
            }
        }
        applyPendingDralnuReplacements(gameData, state);
        List<Permanent> shuffledIn = List.copyOf(state.permanentsToShuffleAfterDamage.values());
        permanentRemovalService.removeTogether(gameData, shuffledIn, () -> shuffledIn.forEach(permanent ->
                permanentRemovalService.removePermanentToLibraryShuffled(gameData, permanent)));
        state.permanentsToShuffleAfterDamage.clear();
    }

    /** The damage the step dealt to players, one event for each source and player. */
    private static List<DamageDealtEvent.ToPlayer> damageToPlayers(CombatDamageState state) {
        return state.dealt.stream().filter(DamageDealtEvent.ToPlayer.class::isInstance)
                .map(DamageDealtEvent.ToPlayer.class::cast).toList();
    }

    /** Lets the abilities that see the step's damage trigger, before and after the state-based actions it causes. */
    private CombatResult triggerOnStepDamage(GameData gameData, CombatDamageState state) {
        UUID activeId = gameData.activePlayerId;
        UUID defenderId = gameQueryService.getOpponentId(gameData, activeId);
        List<Permanent> atkBf = gameData.playerBattlefields.getOrDefault(activeId, List.of());
        List<Permanent> defBf = gameData.playerBattlefields.getOrDefault(defenderId, List.of());
        // Snapshot attacker IDs so blocking state can be cleaned up for attackers that die.
        Set<UUID> attackerIdsBefore = new HashSet<>();
        for (Permanent p : atkBf) {
            attackerIdsBefore.add(p.getId());
        }
        Map<UUID, String> playerPrefixBefore = new LinkedHashMap<>();
        Map<UUID, Card> cardBefore = new LinkedHashMap<>();
        for (Permanent p : atkBf) {
            playerPrefixBefore.put(p.getId(), gameData.playerIdToName.get(activeId) + "'s ");
            cardBefore.put(p.getId(), p.getCard());
        }
        for (Permanent p : defBf) {
            playerPrefixBefore.put(p.getId(), gameData.playerIdToName.get(defenderId) + "'s ");
            cardBefore.put(p.getId(), p.getCard());
        }

        emitCombatDamageEvent(gameData, CombatDamageStepEvent.Stage.DEALT, state);
        boolean damageEventTriggersQueued = gameData.stack.size() > state.stackSizeBeforeDamage;
        reportCombatDamageCounterRemovals(gameData);
        stateBasedActionService.performStateBasedActions(gameData);

        if (gameData.status == com.github.laxika.magicalvibes.model.GameStatus.FINISHED) {
            return CombatResult.DONE;
        }

        // Diff the battlefields to report casualties and clear orphaned blocking state.
        Set<UUID> survivingIds = new HashSet<>();
        gameData.forEachPermanent((pid, p) -> survivingIds.add(p.getId()));
        List<UUID> deadCreatureIds = new ArrayList<>();
        Set<UUID> deadAttackerIds = new HashSet<>();
        for (UUID id : cardBefore.keySet()) {
            if (!survivingIds.contains(id)) {
                deadCreatureIds.add(id);
                if (attackerIdsBefore.contains(id)) {
                    deadAttackerIds.add(id);
                }
            }
        }
        clearOrphanedBlockingState(defBf, deadAttackerIds);
        if (!deadCreatureIds.isEmpty()) {
            GameLog.Builder logBuilder = GameLog.builder();
            for (int i = 0; i < deadCreatureIds.size(); i++) {
                UUID id = deadCreatureIds.get(i);
                if (i > 0) {
                    logBuilder.text(", ");
                }
                logBuilder.text(playerPrefixBefore.get(id)).card(cardBefore.get(id));
            }
            logBuilder.text(" died in combat.");
            gameLogService.append(gameData, logBuilder.build());
        }

        log.info("Game {} - Combat damage resolved: {} damage to players, {} creatures died", gameData.id,
                damageToPlayers(state).stream().mapToInt(DamageDealtEvent.ToPlayer::damage).sum(),
                deadCreatureIds.size());

        int stackSizeBeforeDamageTriggers = gameData.stack.size();

        // Death triggers were already collected by the SBA pass above. They must remain on the
        // stack for normal priority rather than being folded into the engine's auto-resolved
        // combat-damage trigger batch below.
        updateMonarchFromCombatDamage(gameData, state);
        queueInitiativeTransferFromCombatDamage(gameData, state);
        emitCombatDamageEvent(gameData, CombatDamageStepEvent.Stage.AFTER_STATE_BASED_ACTIONS, state);
        recordCombatDamageBySource(gameData, state);

        combatTriggerService.reorderTriggersAPNAP(gameData, stackSizeBeforeDamageTriggers, activeId);

        // Graveyard combat-damage triggers pick their target while combat is still in the damage
        // step (CR 603.3d) — waiting for the next priority pass would let end of combat clear the
        // attacking flags out from under an "attacking creature" target restriction.
        if (!gameData.interaction.isAwaitingInput()
                && gameData.hasPendingInteraction(PermanentChoiceContext.AttackTriggerTarget.class)) {
            triggeredAbilityQueueService.processNextAttackTriggerTarget(gameData);
        }

        if (!gameData.interaction.isAwaitingInput()
                && gameData.hasPendingInteraction(PermanentChoiceContext.ETBTokenMultiTargetTrigger.class)) {
            etbTokenTargetService.processNextETBTokenMultiTargetTrigger(gameData);
        }

        // "Whenever this creature is dealt damage" triggers with a target choose it as they are put on
        // the stack (CR 603.3d), still in the damage step rather than after the step has advanced.

        if (gameData.interaction.isAwaitingInput()) {
            return CombatResult.DONE;
        }

        if (!gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
            return CombatResult.DONE;
        }

        if (damageEventTriggersQueued || gameData.stack.size() > stackSizeBeforeDamageTriggers) {
            return CombatResult.AUTO_PASS_RESOLVE_COMBAT_TRIGGERS;
        }

        // CR 510.3: the active player gets priority in the step even when the damage triggered nothing.
        return CombatResult.AUTO_PASS_ONLY;
    }

    private void updateMonarchFromCombatDamage(GameData gameData, CombatDamageState state) {
        for (DamageDealtEvent.ToPlayer damage : damageToPlayers(state)) {
            UUID controllerId = damage.sourceControllerId();
            if (damage.playerId().equals(gameData.monarchPlayerId) && !damage.playerId().equals(controllerId)) {
                // "Whenever a creature deals combat damage to the monarch, its controller becomes the monarch": no
                // source, controlled by the monarch (CR 726.2); "its controller" is the entry's non-targeting player.
                triggeredAbilityStackService.putInherent(gameData, gameData.monarchPlayerId,
                        "Combat damage causes a player to become the monarch",
                        List.of(new com.github.laxika.magicalvibes.model.effect.BecomeMonarchEffect(
                                com.github.laxika.magicalvibes.model.effect.Subjects.targetPlayerDeclaredElsewhere())),
                        entry -> {
                            entry.setTargetId(controllerId);
                            entry.setNonTargeting(true);
                        });
            }
        }
    }

    private void queueInitiativeTransferFromCombatDamage(GameData gameData, CombatDamageState state) {
        Set<UUID> controllers = new LinkedHashSet<>();
        for (DamageDealtEvent.ToPlayer damage : damageToPlayers(state)) {
            if (damage.playerId().equals(gameData.initiativePlayerId)
                    && !damage.playerId().equals(damage.sourceControllerId())) {
                controllers.add(damage.sourceControllerId());
            }
        }
        // "Whenever one or more creatures a player controls deal combat damage to the player who has the initiative, the
        // controller of those creatures takes the initiative": no source, controlled by the player who has the
        // initiative (CR 727.2); "the controller of those creatures" is the entry's non-targeting player.
        for (UUID controllerId : controllers) {
            triggeredAbilityStackService.putInherent(gameData, gameData.initiativePlayerId,
                    "Combat damage causes a player to take the initiative", List.of(new TakeInitiativeEffect(true)),
                    entry -> {
                        entry.setTargetId(controllerId);
                        entry.setNonTargeting(true);
                    });
        }
    }

    /**
     * Processes a player's combat damage assignment for a single attacker.
     */
    public void handleCombatDamageAssigned(GameData gameData, Player player, int attackerIndex, Map<UUID, Integer> assignments) {
        if (!gameData.combatDamagePhase1Complete && !gameData.combatDamageFirstStrikeAssignmentPhase) {
            throw new IllegalStateException("Not in combat damage assignment phase");
        }

        UUID activeId = gameData.activePlayerId;
        UUID defenderId = gameQueryService.getOpponentId(gameData, activeId);

        // Route by which pending list owns this index, not by the answering player's role: banding
        // (CR 702.22j/k) can flip which player assigns. Attacker assignments (CR 510.1c) are always
        // drained before blocker divisions (CR 510.1d), so the carried index is unambiguous — the
        // carried index is a blocker's defending-battlefield index once no attacker prompts remain.
        // (Done before reading the defending battlefield so a non-pending index is rejected cleanly.)
        if (!gameData.combatDamagePendingIndices.contains(attackerIndex)) {
            if (gameData.combatDamagePendingBlockerIndices.contains(attackerIndex)) {
                handleBlockerCombatDamageAssigned(gameData, player, attackerIndex, assignments, activeId, defenderId);
                return;
            }
            throw new IllegalStateException("Attacker index " + attackerIndex + " is not pending assignment");
        }

        List<Permanent> atkBf = gameData.playerBattlefields.get(activeId);
        List<Permanent> defBf = defenderId != null ? gameData.playerBattlefields.get(defenderId) : null;
        Permanent atk = atkBf.get(attackerIndex);

        // CR 702.22j — a blocked attacker's combat damage is assigned by the defending player (not
        // the active player) when any of its living blockers has banding.
        List<Integer> blockers = gameData.combatDamageBlockerMap.getOrDefault(attackerIndex, List.of());
        UUID expectedAssigner = attackerDamageAssigner(gameData, atk, blockers, defBf, activeId, defenderId);
        if (!player.getId().equals(expectedAssigner)) {
            throw new IllegalStateException(expectedAssigner.equals(defenderId)
                    ? "Only the defending player can assign this attacker's combat damage"
                    : "Only the active player can assign combat damage");
        }

        int totalDamage = gameQueryService.getEffectiveCombatDamage(gameData, atk);

        // Validate total damage
        int totalAssigned = 0;
        for (int assigned : assignments.values()) {
            if (assigned < 0) throw new IllegalStateException("Assigned damage cannot be negative");
            totalAssigned += assigned;
        }
        if (totalAssigned != totalDamage) {
            throw new IllegalStateException("Total assigned damage (" + totalAssigned
                    + ") must equal attacker's combat damage (" + totalDamage + ")");
        }

        // Validate targets
        // Determine the overflow target: the player or planeswalker being attacked
        UUID overflowTargetId = atk.getAttackTarget() != null ? atk.getAttackTarget() : defenderId;

        // Unblocked attacker that may redirect its whole combat damage to one defending creature
        // (e.g. Cunning Giant): every defending creature (and the defending player) is a legal
        // target, but the entire combat damage must go to a single recipient (CR 510.1c — an
        // unblocked creature's combat damage isn't divided).
        boolean unblockedRedirect = blockers.isEmpty()
                && !atk.isBlockedWithoutBlockers()
                && canRedirectUnblockedDamageToDefendingCreature(gameData, atk, defBf);
        boolean assignsAmongDefendingPlayerAndCreatures =
                assignsCombatDamageAmongDefendingPlayerAndCreatures(gameData, atk);

        Set<UUID> validTargetIds = new HashSet<>();
        for (int blkIdx : blockers) {
            validTargetIds.add(defBf.get(blkIdx).getId());
        }
        if (unblockedRedirect) {
            for (Permanent def : defBf) {
                if (gameQueryService.isCreature(gameData, def)) {
                    validTargetIds.add(def.getId());
                }
            }
        }
        if (assignsAmongDefendingPlayerAndCreatures) {
            validTargetIds.add(defenderId);
            for (Permanent def : defBf) {
                if (gameQueryService.isCreature(gameData, def)) {
                    validTargetIds.add(def.getId());
                }
            }
        }
        boolean canTargetOverflow = gameQueryService.hasKeyword(gameData, atk, Keyword.TRAMPLE)
                || assignsCombatDamageAsThoughUnblocked(gameData, atk)
                || unblockedRedirect
                || (assignsAmongDefendingPlayerAndCreatures
                && (unblockedRedirect || (blockers.isEmpty() && !atk.isBlockedWithoutBlockers())
                || Objects.equals(overflowTargetId, defenderId)));
        if (canTargetOverflow) {
            validTargetIds.add(overflowTargetId);
        }

        for (UUID targetId : assignments.keySet()) {
            if (!validTargetIds.contains(targetId)) {
                throw new IllegalStateException("Invalid damage target: " + targetId);
            }
        }

        if (unblockedRedirect && !assignsAmongDefendingPlayerAndCreatures) {
            int recipients = 0;
            for (int assigned : assignments.values()) {
                if (assigned > 0) recipients++;
            }
            if (recipients > 1) {
                throw new IllegalStateException(
                        "Unblocked combat damage must be assigned to a single recipient");
            }
        }
        if (!blockers.isEmpty() && assignsCombatDamageAsThoughUnblocked(gameData, atk)
                && !assignsAmongDefendingPlayerAndCreatures
                && !gameQueryService.hasKeyword(gameData, atk, Keyword.TRAMPLE)
                && assignments.getOrDefault(overflowTargetId, 0) > 0
                && assignments.entrySet().stream().anyMatch(e -> !e.getKey().equals(overflowTargetId) && e.getValue() > 0)) {
            throw new IllegalStateException("Damage assigned as though unblocked must all be assigned to the defending target");
        }

        // Validate trample (CR 510.1c): lethal damage to each blocker is required only as a
        // precondition for assigning damage to the player or planeswalker the creature is
        // attacking. Among the blockers themselves, damage may be divided freely.
        boolean usesDefendingPlayerOrCreatureAssignment = assignsAmongDefendingPlayerAndCreatures
                && assignments.entrySet().stream().anyMatch(entry -> entry.getValue() > 0
                && (Objects.equals(entry.getKey(), defenderId)
                || defBf.stream().anyMatch(def -> def.getId().equals(entry.getKey())
                && gameQueryService.isCreature(gameData, def))));
        if (gameQueryService.hasKeyword(gameData, atk, Keyword.TRAMPLE)
                && assignments.getOrDefault(overflowTargetId, 0) > 0
                && !usesDefendingPlayerOrCreatureAssignment
                && !(assignsCombatDamageAsThoughUnblocked(gameData, atk)
                && assignments.entrySet().stream().noneMatch(e ->
                        !e.getKey().equals(overflowTargetId) && e.getValue() > 0))) {
            boolean atkHasDeathtouchForValidation = gameQueryService.hasKeyword(gameData, atk, Keyword.DEATHTOUCH);
            for (int blkIdx : blockers) {
                Permanent blk = defBf.get(blkIdx);
                int alreadyTaken = blk.getMarkedDamage();
                int lethal = atkHasDeathtouchForValidation
                        ? Math.max(0, 1 - alreadyTaken)
                        : Math.max(0, gameQueryService.getLethalDamageThreshold(gameData, blk) - alreadyTaken);
                int assigned = assignments.getOrDefault(blk.getId(), 0);
                if (assigned < lethal) {
                    throw new GameActionException(GameText.builder()
                            .text("Trample: must assign at least " + lethal + " damage to ")
                            .ref(FaceDownVisibility.ref(gameData, blk))
                            .text(" before assigning damage to the "
                                    + (gameData.playerIds.contains(overflowTargetId) ? "defending player" : "planeswalker"))
                            .build());
                }
            }
        }

        // Validate non-trample non-unblocked: no damage to overflow target
        if (!canTargetOverflow && assignments.containsKey(overflowTargetId)) {
            throw new IllegalStateException("Cannot assign damage to " +
                    (gameData.playerIds.contains(overflowTargetId) ? "defending player" : "planeswalker"));
        }

        boolean unblocked = blockers.isEmpty() && !atk.isBlockedWithoutBlockers();
        if (assignsAmongDefendingPlayerAndCreatures && unblocked
                && !Objects.equals(overflowTargetId, defenderId)
                && assignments.getOrDefault(overflowTargetId, 0) > 0
                && assignments.entrySet().stream()
                .anyMatch(entry -> !entry.getKey().equals(overflowTargetId) && entry.getValue() > 0)) {
            throw new IllegalStateException(
                    "An unblocked creature cannot split damage between its attack target and defending player or creatures");
        }
        if (assignsAmongDefendingPlayerAndCreatures && !Objects.equals(overflowTargetId, defenderId)
                && assignments.getOrDefault(overflowTargetId, 0) > 0
                && usesDefendingPlayerOrCreatureAssignment) {
            throw new IllegalStateException(
                    "Damage assigned among the defending player and creatures cannot also be assigned to the attack target");
        }

        // Store and remove from pending
        gameData.combatDamagePlayerAssignments.put(attackerIndex, assignments);
        gameData.combatDamagePendingIndices.remove(Integer.valueOf(attackerIndex));
        gameData.interaction.clearAwaitingInput();

        // Log accepted assignment
        List<String> parts = new ArrayList<>();
        for (var entry : assignments.entrySet()) {
            if (entry.getKey().equals(defenderId)) {
                parts.add(entry.getValue() + " to player");
            } else if (entry.getKey().equals(overflowTargetId) && !gameData.playerIds.contains(overflowTargetId)) {
                Permanent pw = gameQueryService.findPermanentById(gameData, overflowTargetId);
                parts.add(entry.getValue() + " to "
                        + (pw != null ? FaceDownVisibility.ref(gameData, pw).renderPublic() : "planeswalker"));
            } else {
                Permanent target = null;
                for (Permanent p : defBf) {
                    if (p.getId().equals(entry.getKey())) {
                        target = p;
                        break;
                    }
                }
                parts.add(entry.getValue() + " to "
                        + (target != null ? FaceDownVisibility.ref(gameData, target).renderPublic() : entry.getKey()));
            }
        }
        log.info("Game {} - Combat damage assigned for [{}]: {} -> {}", gameData.id, attackerIndex,
                atk.getCard().getName(), String.join(", ", parts));
    }

    /**
     * Processes the defending player's damage division for one creature blocking multiple
     * attackers (CR 510.1d). The division is free — the current rules impose no lethal-damage
     * ordering among the attackers — but must total the blocker's combat damage and only name
     * attackers the creature is blocking.
     */
    private void handleBlockerCombatDamageAssigned(GameData gameData, Player player, int blockerIndex,
                                                   Map<UUID, Integer> assignments,
                                                   UUID activeId, UUID defenderId) {
        if (!gameData.combatDamagePendingIndices.isEmpty()) {
            throw new IllegalStateException("Attacker damage assignments must be completed first");
        }
        if (!gameData.combatDamagePendingBlockerIndices.contains(blockerIndex)) {
            throw new IllegalStateException("Blocker index " + blockerIndex + " is not pending assignment");
        }

        List<Permanent> atkBf = gameData.playerBattlefields.get(activeId);
        List<Permanent> defBf = gameData.playerBattlefields.get(defenderId);

        // CR 702.22k — the active player (not the defending player) divides this blocker's damage
        // when the blocker is blocking any attacker with banding.
        UUID expectedAssigner = blockerDamageAssigner(gameData, blockerIndex,
                atkBf, activeId, defenderId);
        if (!player.getId().equals(expectedAssigner)) {
            throw new IllegalStateException(expectedAssigner.equals(activeId)
                    ? "Only the active player can divide this blocker's combat damage"
                    : "Only the defending player can divide this blocker's combat damage");
        }

        Permanent blk = defBf.get(blockerIndex);
        int totalDamage = gameQueryService.getEffectiveCombatDamage(gameData, blk);

        int totalAssigned = 0;
        for (int assigned : assignments.values()) {
            if (assigned < 0) throw new IllegalStateException("Assigned damage cannot be negative");
            totalAssigned += assigned;
        }
        if (totalAssigned != totalDamage) {
            throw new IllegalStateException("Total assigned damage (" + totalAssigned
                    + ") must equal blocker's combat damage (" + totalDamage + ")");
        }

        Set<UUID> validTargetIds = new HashSet<>();
        for (var bEntry : gameData.combatDamageBlockerMap.entrySet()) {
            if (bEntry.getValue().contains(blockerIndex)) {
                validTargetIds.add(atkBf.get(bEntry.getKey()).getId());
            }
        }
        if (assignsCombatDamageAmongDefendingPlayerAndCreatures(gameData, blk)) {
            validTargetIds.add(defenderId);
            defBf.stream().filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                    .map(Permanent::getId).forEach(validTargetIds::add);
            boolean usesAlternative = assignments.entrySet().stream()
                    .anyMatch(assignment -> assignment.getValue() > 0
                            && (assignment.getKey().equals(defenderId)
                            || defBf.stream().anyMatch(permanent -> permanent.getId().equals(assignment.getKey()))));
            if (usesAlternative && assignments.entrySet().stream().anyMatch(assignment -> assignment.getValue() > 0
                    && atkBf.stream().anyMatch(permanent -> permanent.getId().equals(assignment.getKey())))) {
                throw new IllegalStateException("Cannot combine normal and alternative combat damage assignments");
            }
        }
        boolean hasTantrum = gameQueryService.hasKeyword(gameData, blk, Keyword.TANTRUM);
        if (hasTantrum) {
            validTargetIds.add(activeId);
            if (assignments.getOrDefault(activeId, 0) > 0) {
                boolean blockerHasDeathtouch = gameQueryService.hasKeyword(gameData, blk, Keyword.DEATHTOUCH);
                for (var bEntry : gameData.combatDamageBlockerMap.entrySet()) {
                    if (!bEntry.getValue().contains(blockerIndex)) {
                        continue;
                    }
                    Permanent attacker = atkBf.get(bEntry.getKey());
                    int alreadyTaken = attacker.getMarkedDamage();
                    int lethal = blockerHasDeathtouch
                            ? Math.max(0, 1 - alreadyTaken)
                            : Math.max(0, gameQueryService.getLethalDamageThreshold(gameData, attacker) - alreadyTaken);
                    int assigned = assignments.getOrDefault(attacker.getId(), 0);
                    if (assigned < lethal) {
                        throw new GameActionException(GameText.builder().text("Tantrum: must assign lethal damage to ")
                                .ref(FaceDownVisibility.ref(gameData, attacker))
                                .text(" before assigning damage to its controller").build());
                    }
                }
            }
        }
        for (UUID targetId : assignments.keySet()) {
            if (!validTargetIds.contains(targetId)) {
                throw new IllegalStateException("Invalid damage target: " + targetId);
            }
        }

        gameData.combatDamageBlockerAssignments.put(blockerIndex, assignments);
        gameData.combatDamagePendingBlockerIndices.remove(Integer.valueOf(blockerIndex));
        gameData.interaction.clearAwaitingInput();

        List<String> parts = new ArrayList<>();
        for (var entry : assignments.entrySet()) {
            Permanent target = null;
            for (Permanent p : atkBf) {
                if (p.getId().equals(entry.getKey())) {
                    target = p;
                    break;
                }
            }
            parts.add(entry.getValue() + " to "
                    + (target != null ? FaceDownVisibility.ref(gameData, target).renderPublic() : entry.getKey()));
        }
        log.info("Game {} - Blocker damage divided for [{}]: {} -> {}", gameData.id, blockerIndex,
                blk.getCard().getName(), String.join(", ", parts));
    }

    private Map<Integer, List<Integer>> buildBlockerMap(List<Permanent> atkBf, List<Permanent> defBf,
                                                         List<Integer> attackingIndices) {
        Map<Integer, List<Integer>> blockerMap = new LinkedHashMap<>();
        for (int atkIdx : attackingIndices) {
            Permanent attacker = atkBf.get(atkIdx);
            List<Integer> blockers = new ArrayList<>();
            for (int i = 0; i < defBf.size(); i++) {
                Permanent blocker = defBf.get(i);
                if (blocker.isBlocking() && blocker.getBlockingTargetIds().contains(attacker.getId())) {
                    blockers.add(i);
                }
            }
            blockerMap.put(atkIdx, blockers);
        }
        return blockerMap;
    }

    /**
     * Turns face up every face-down creature that would assign combat damage in {@code phase} and
     * turns face up when it assigns damage (Illusionary Mask), unless it can't be turned face up: then
     * it assigns damage as the face-down creature (CR 101.2). The turn-up triggers are collected by
     * the next state-based-action pass. Returns whether any creature was turned face up.
     */
    private boolean turnMaskedCombatantsFaceUp(GameData gameData, DamagePhase phase,
                                               DamagePhaseSnapshot snap,
                                               Map<Integer, List<Integer>> blockerMap,
                                               List<Permanent> atkBf, List<Permanent> defBf) {
        boolean turnedUp = false;
        for (var entry : blockerMap.entrySet()) {
            int atkIdx = entry.getKey();
            turnedUp |= turnMaskedCombatantFaceUp(gameData, atkBf.get(atkIdx), snap.attackerStats().get(atkIdx), phase);
            for (int blkIdx : entry.getValue()) {
                turnedUp |= turnMaskedCombatantFaceUp(gameData, defBf.get(blkIdx), snap.defenderStats().get(blkIdx), phase);
            }
        }
        return turnedUp;
    }

    private boolean turnMaskedCombatantFaceUp(GameData gameData, Permanent combatant, CombatantStats stats,
                                              DamagePhase phase) {
        if (!combatant.isFaceDown() || !combatant.isTurnsFaceUpOnDamageOrTap() || stats == null
                || stats.combatDamage() <= 0 || stats.assignsNoCombatDamage()
                || !stats.participatesInDamagePhase(phase)
                || gameQueryService.isTurnFaceUpPrevented(gameData, combatant)) {
            return false;
        }
        combatant.turnFaceUp();
        combatant.setPendingAutomaticTurnFaceUp(true);
        return true;
    }

    private void resolveDamagePhase(GameData gameData, CombatDamageState state,
                                     Map<Integer, List<Integer>> blockerMap,
                                     List<Permanent> atkBf, List<Permanent> defBf,
                                     UUID activeId, UUID defenderId,
                                     DamagePhase phase) {
        state.sharedRedirectShields = gameData.shieldEffects(SourcePermanentAndControllerNextDamageRedirectShield.class);
        state.usedSourceKeyedRedirects.clear();
        // CR 510.4: all combat damage in this step is dealt simultaneously, so every value used
        // to assign and deal it (P/T, combat keywords, protection, prevention) comes from one
        // pre-damage snapshot captured under a single shared layered pass — mid-step mutations
        // (infect counters, consumed shields) must not feed back into this step's damage math.
        // Casualty determination below stays on live queries: it must see those mutations.
        DamagePhaseSnapshot initialSnap = snapshotDamagePhase(gameData, blockerMap, atkBf, defBf);
        // Illusionary Mask: a masked face-down creature that would assign combat damage is turned
        // face up first and assigns damage as the face-up creature, so re-snapshot after turning up.
        DamagePhaseSnapshot snap = turnMaskedCombatantsFaceUp(
                gameData, phase, initialSnap, blockerMap, atkBf, defBf)
                ? snapshotDamagePhase(gameData, blockerMap, atkBf, defBf)
                : initialSnap;
        if (phase == DamagePhase.FIRSTEST_STRIKE) {
            // CR 510.4 (by analogy): which creatures belong to the firstest-strike step is fixed as the
            // step begins; a creature that gains firstest strike later deals damage in the regular step.
            snap.attackerStats().forEach((idx, stats) -> {
                if (stats.firstestStrike()) gameData.creaturesInFirstestStrikeDamageStepThisCombat.add(atkBf.get(idx).getId());
            });
            snap.defenderStats().forEach((idx, stats) -> {
                if (stats.firstestStrike()) gameData.creaturesInFirstestStrikeDamageStepThisCombat.add(defBf.get(idx).getId());
            });
        }

        if (phase == DamagePhase.FIRST_STRIKE) {
            // CR 510.4, 702.7c: who assigned damage in this step is fixed as it begins. A creature that gains first
            // strike later still assigns damage in the regular step, and one that loses it doesn't assign it again.
            snap.attackerStats().forEach((idx, stats) -> {
                if (stats.participatesInDamagePhase(phase)) {
                    gameData.creaturesInFirstStrikeDamageStepThisCombat.add(atkBf.get(idx).getId());
                }
            });
            snap.defenderStats().forEach((idx, stats) -> {
                if (stats.participatesInDamagePhase(phase)) {
                    gameData.creaturesInFirstStrikeDamageStepThisCombat.add(defBf.get(idx).getId());
                }
            });
        }

        Map<Integer, Integer> blockerDamage = precomputeBlockerDamage(snap, blockerMap, phase);

        // Track remaining damage for multi-blocking creatures (CR 510.1c-d)
        Map<Integer, Integer> blockerRemainingDamage = new HashMap<>(blockerDamage);

        // Living blocked-attacker count per blocker: a blocker whose blocked attackers are down
        // to one has no division to make and assigns all its combat damage to the survivor.
        Map<Integer, Integer> livingAttackersPerBlocker = new HashMap<>();
        for (var countEntry : blockerMap.entrySet()) {
            for (int blkIdx : countEntry.getValue()) {
                livingAttackersPerBlocker.merge(blkIdx, 1, Integer::sum);
            }
        }

        for (var entry : blockerMap.entrySet()) {
            int atkIdx = entry.getKey();
            List<Integer> blkIndices = entry.getValue();

            Permanent atk = atkBf.get(atkIdx);
            CombatantStats atkStats = snap.attackerStats().get(atkIdx);
            boolean atkParticipates = atkStats.participatesInDamagePhase(phase);

            Map<UUID, Integer> playerAssignment = gameData.combatDamagePlayerAssignments.get(atkIdx);

            boolean assignAsUnblocked = assignsCombatDamageAsThoughUnblocked(gameData, atk);

            if (playerAssignment != null) {
                if (atkParticipates && !atkStats.assignsNoCombatDamage()) {
                    if (phase != DamagePhase.FIRSTEST_STRIKE) {
                        applyPlayerAssignedDamage(gameData, state, atk, atkStats, defBf,
                                playerAssignment, defenderId,
                                assignsCombatDamageAmongDefendingPlayerAndCreatures(gameData, atk),
                                blkIndices.isEmpty() && !atk.isBlockedWithoutBlockers());
                    }
                }
            } else if (blkIndices.isEmpty() || assignAsUnblocked) {
                // A creature made blocked without a creature blocking it deals no damage unless it
                // has trample, which can assign all its damage to the defending player.
                if (phase != DamagePhase.FIRSTEST_STRIKE
                        && atkParticipates && !atkStats.assignsNoCombatDamage()
                        && (!atk.isBlockedWithoutBlockers() || atkStats.trample() || assignAsUnblocked)) {
                    int power = atkStats.combatDamage();
                    accumulatePlayerDamage(gameData, atk, power, defenderId,
                            state, !atk.isBlockedWithoutBlockers());
                }
            } else {
                if (atkParticipates && !atkStats.assignsNoCombatDamage()) {
                    distributeAttackerDamageToBlockers(gameData, state, atk, atkStats, blkIndices, defBf,
                            defenderId, phase, snap);
                }
            }

            if (!blkIndices.isEmpty()) {
                for (int blkIdx : blkIndices) {
                    Permanent blk = defBf.get(blkIdx);
                    CombatantStats blkStats = snap.defenderStats().get(blkIdx);
                    boolean blkParticipates = blkStats.participatesInDamagePhase(phase);
                    if (blkParticipates && !blkStats.assignsNoCombatDamage()) {
                        int blkTargetCount = blk.getBlockingTargetIds().size();
                        Map<UUID, Integer> blockerAssignment = gameData.combatDamageBlockerAssignments.get(blkIdx);
                        int assignedDmg;
                        if (blockerAssignment != null) {
                            // CR 510.1d — the defending player's collected division for this
                            // multi-blocking creature.
                            assignedDmg = blockerAssignment.getOrDefault(atk.getId(), 0);
                        } else if (blkTargetCount <= 1) {
                            assignedDmg = blockerDamage.getOrDefault(blkIdx, 0);
                        } else {
                            int blkRemaining = blockerRemainingDamage.getOrDefault(blkIdx, 0);
                            if (livingAttackersPerBlocker.getOrDefault(blkIdx, 0) <= 1) {
                                // Only one blocked attacker remains in combat: all the blocker's
                                // damage is assigned to it — there is no division to make.
                                assignedDmg = blkRemaining;
                            } else {
                                // No collected division (e.g. AI shortcut path): fall back to
                                // lethal-in-order, a legal default division.
                                int atkDamageSoFar = atk.getMarkedDamage();
                                int lethalNeeded = blkStats.deathtouch()
                                        ? Math.max(0, 1 - atkDamageSoFar)
                                        : Math.max(0, atkStats.lethalDamageThreshold() - atkDamageSoFar);
                                assignedDmg = Math.min(blkRemaining, lethalNeeded);
                            }
                            blockerRemainingDamage.put(blkIdx, blkRemaining - assignedDmg);
                        }
                        applyCombatCreatureDamage(gameData, state, blk, atk, assignedDmg);
                    }
                }
            }
        }

        for (var assignmentEntry : gameData.combatDamageBlockerAssignments.entrySet()) {
            int blockerIndex = assignmentEntry.getKey();
            Permanent blocker = defBf.get(blockerIndex);
            CombatantStats stats = snap.defenderStats().get(blockerIndex);
            if (!assignsCombatDamageAmongDefendingPlayerAndCreatures(gameData, blocker)
                    && !gameQueryService.hasKeyword(gameData, blocker, Keyword.TANTRUM)
                    || stats == null || !stats.participatesInDamagePhase(phase)
                    || stats.assignsNoCombatDamage()) continue;
            Map<UUID, Integer> assignments = assignmentEntry.getValue();
            if (gameQueryService.hasKeyword(gameData, blocker, Keyword.TANTRUM)) {
                int playerDamage = assignments.getOrDefault(activeId, 0);
                if (playerDamage > 0 && phase != DamagePhase.FIRSTEST_STRIKE) {
                    accumulatePlayerDamageToPlayer(gameData, blocker, playerDamage, activeId, state, false);
                }
                continue;
            }
            int playerDamage = assignments.getOrDefault(defenderId, 0);
            if (playerDamage > 0 && phase != DamagePhase.FIRSTEST_STRIKE) {
                accumulatePlayerDamageToPlayer(gameData, blocker, playerDamage, defenderId, state, false);
            }
            for (int targetIndex = 0; targetIndex < defBf.size(); targetIndex++) {
                Permanent target = defBf.get(targetIndex);
                int damage = assignments.getOrDefault(target.getId(), 0);
                if (damage <= 0) continue;
                applyCombatCreatureDamage(gameData, state, blocker, target, damage);
            }
        }
        // When combat damage uses the stack, the assignment is final but the damage is dealt (and its
        // replacement and prevention effects apply) only when the stack object resolves.
        if (!shouldPutCombatDamageOnStack(gameData)) {
            processCollectedCombatDamage(gameData, state);
        }
    }

    // Every original combat assignment belongs to the same damage event. Reuse its shields for
    // those assignments only; redirected damage still sees a consumed shield, preventing loops.
    private void restoreSharedRedirectForCombatChunk(GameData gameData, CombatDamageState state,
                                                     UUID targetId, boolean playerTarget) {
        for (FloatingContinuousEffect fe : state.sharedRedirectShields.reversed()) {
            var shield = (SourcePermanentAndControllerNextDamageRedirectShield) fe.effect();
            UUID protectedId = playerTarget ? shield.protectedPlayerId() : shield.protectedPermanentId();
            if (targetId.equals(protectedId)) {
                gameData.reinstateShield(fe);
            }
        }
    }

    /**
     * Pre-damage view of one combat participant, captured before any combat damage of the
     * current damage step is applied (CR 510.4 — damage is dealt simultaneously, so assignment
     * and dealing use the pre-damage board even when earlier loop iterations placed infect
     * counters or removed permanents).
     */
    private record CombatantStats(int combatDamage, int lethalDamageThreshold,
                                  boolean firstestStrike,
                                  boolean tookPartInFirstestStrikeStep,
                                  boolean firstStrike,
                                  boolean tookPartInFirstStrikeStep,
                                  boolean doubleStrike, boolean deathtouch, boolean trample,
                                  boolean assignsNoCombatDamage) {

        boolean participatesInDamagePhase(DamagePhase phase) {
            return switch (phase) {
                case FIRSTEST_STRIKE -> firstestStrike;
                case FIRST_STRIKE -> firstStrike || doubleStrike;
                case REGULAR -> doubleStrike
                        || (!tookPartInFirstStrikeStep && (!firstestStrike || !tookPartInFirstestStrikeStep));
            };
        }
    }

    /**
     * Pre-damage stats for every combat participant. Protection and every other prevention of the damage are
     * options of the recipient's damage pool, ordered by the affected player (CR 616.1), not part of the snapshot.
     */
    private record DamagePhaseSnapshot(Map<Integer, CombatantStats> attackerStats,
                                       Map<Integer, CombatantStats> defenderStats) {
    }

    /** Captures {@link CombatantStats} for every attacker and blocker under one shared layered pass. */
    private DamagePhaseSnapshot snapshotDamagePhase(GameData gameData,
                                                    Map<Integer, List<Integer>> blockerMap,
                                                    List<Permanent> atkBf, List<Permanent> defBf) {
        return gameQueryService.withQueryScope(gameData, () -> {
            Map<Integer, CombatantStats> attackerStats = new HashMap<>();
            Map<Integer, CombatantStats> defenderStats = new HashMap<>();
            for (var entry : blockerMap.entrySet()) {
                int atkIdx = entry.getKey();
                Permanent atk = atkBf.get(atkIdx);
                attackerStats.put(atkIdx, snapshotCombatant(gameData, atk));
                for (int blkIdx : entry.getValue()) {
                    Permanent blk = defBf.get(blkIdx);
                    if (!defenderStats.containsKey(blkIdx)) {
                        defenderStats.put(blkIdx, snapshotCombatant(gameData, blk));
                    }
                }
            }
            return new DamagePhaseSnapshot(attackerStats, defenderStats);
        });
    }

    private CombatantStats snapshotCombatant(GameData gameData, Permanent creature) {
        return new CombatantStats(
                gameQueryService.getEffectiveCombatDamage(gameData, creature),
                gameQueryService.getLethalDamageThreshold(gameData, creature),
                gameQueryService.hasActiveStaticEffect(gameData, creature, FirstestStrikeEffect.class),
                gameData.creaturesInFirstestStrikeDamageStepThisCombat.contains(creature.getId()),
                gameQueryService.hasKeyword(gameData, creature, Keyword.FIRST_STRIKE),
                gameData.creaturesInFirstStrikeDamageStepThisCombat.contains(creature.getId()),
                gameQueryService.hasKeyword(gameData, creature, Keyword.DOUBLE_STRIKE),
                gameQueryService.hasKeyword(gameData, creature, Keyword.DEATHTOUCH),
                gameQueryService.hasKeyword(gameData, creature, Keyword.TRAMPLE),
                gameData.assignsNoCombatDamage(creature.getId()));
    }

    private void distributeAttackerDamageToBlockers(GameData gameData, CombatDamageState state,
                                                     Permanent atk, CombatantStats atkStats,
                                                     List<Integer> blkIndices,
                                                     List<Permanent> defBf,
                                                     UUID defenderId,
                                                     DamagePhase phase, DamagePhaseSnapshot snap) {
        boolean atkHasDeathtouch = atkStats.deathtouch();
        int remaining = atkStats.combatDamage();
        for (int i = 0; i < blkIndices.size(); i++) {
            int blkIdx = blkIndices.get(i);
            Permanent blk = defBf.get(blkIdx);
            int blockerDamageSoFar = blk.getMarkedDamage();
            int lethalNeeded = atkHasDeathtouch
                    ? Math.max(0, 1 - blockerDamageSoFar)
                    : snap.defenderStats().get(blkIdx).lethalDamageThreshold() - blockerDamageSoFar;
            int dmg = i == blkIndices.size() - 1 && !atkStats.trample()
                    ? remaining
                    : Math.min(remaining, Math.max(0, lethalNeeded));
            applyCombatCreatureDamage(gameData, state, atk, blk, dmg);
            remaining -= dmg;
        }
        if (remaining > 0 && atkStats.trample() && phase != DamagePhase.FIRSTEST_STRIKE) {
            accumulatePlayerDamage(gameData, atk, remaining, defenderId, state, false);
        }
    }

    private void applyPlayerAssignedDamage(GameData gameData, CombatDamageState state,
                                            Permanent atk, CombatantStats atkStats,
                                            List<Permanent> defBf,
                                            Map<UUID, Integer> playerAssignment,
                                            UUID defenderId,
                                            boolean assignsAmongDefendingPlayerAndCreatures,
                                            boolean sourceUnblocked) {
        UUID overflowTargetId = atk.getAttackTarget() != null ? atk.getAttackTarget() : defenderId;
        for (var dmgEntry : playerAssignment.entrySet()) {
            UUID targetId = dmgEntry.getKey();
            int dmg = dmgEntry.getValue();
            if (dmg <= 0) continue;
            boolean assignedToDefendingPlayer = assignsAmongDefendingPlayerAndCreatures
                    && targetId.equals(defenderId) && !targetId.equals(overflowTargetId);
            if (targetId.equals(overflowTargetId) || assignedToDefendingPlayer) {
                // Overflow damage to the attack target (player or planeswalker)
                if (assignedToDefendingPlayer) {
                    accumulatePlayerDamageToPlayer(gameData, atk, dmg, defenderId,
                            state, sourceUnblocked);
                } else {
                    accumulatePlayerDamage(gameData, atk, dmg, defenderId,
                            state, sourceUnblocked);
                }
            } else {
                // Damage assigned to a defending creature. For a blocked attacker this is one of
                // its blockers; for an unblocked redirect (e.g. Cunning Giant) it can be any
                // defending creature, so search the whole defending battlefield.
                defBf.stream().filter(permanent -> permanent.getId().equals(targetId)).findFirst().ifPresent(creature ->
                        applyCombatCreatureDamage(gameData, state, atk, creature, dmg));
            }
        }
    }

    /** Records which permanents dealt damage, combat damage, this turn, once the step's abilities have triggered. */
    private static void recordCombatDamageBySource(GameData gameData, CombatDamageState state) {
        for (DamageDealtEvent damage : state.dealt) {
            UUID sourceId = damage instanceof DamageDealtEvent.ToPlayer toPlayer ? toPlayer.sourceId()
                    : ((DamageDealtEvent.ToPermanent) damage).sourceId();
            gameData.permanentsThatHaveDealtDamage.add(sourceId);
            gameData.permanentsThatHaveDealtCombatDamage.add(sourceId);
        }
    }

    private void applyPendingDralnuReplacements(GameData gameData, CombatDamageState state) {
        for (var entry : state.pendingDralnuReplacementTargets.entrySet()) {
            damageSupport.applyDralnuReplacement(gameData, entry.getValue(),
                    state.pendingDralnuReplacementDamage.getOrDefault(entry.getKey(), 0));
        }
        state.pendingDralnuReplacementTargets.clear();
        state.pendingDralnuReplacementDamage.clear();
    }

    private static void queueDralnuReplacement(CombatDamageState state, Permanent target, int damage) {
        state.pendingDralnuReplacementTargets.putIfAbsent(target.getId(), target);
        state.pendingDralnuReplacementDamage.merge(target.getId(), damage, Integer::sum);
    }

    /**
     * Removes dead permanent IDs from surviving blockers' blockingTargetIds. A blocker whose blocked
     * attackers all died stays a blocking creature until it is removed from combat (CR 506.4, CR 509.1h).
     */
    private void clearOrphanedBlockingState(List<Permanent> battlefield, Set<UUID> deadIds) {
        if (deadIds.isEmpty()) return;
        for (Permanent p : battlefield) {
            if (!p.isBlocking()) continue;
            deadIds.forEach(p::removeBlockingTarget);
        }
    }

    /**
     * Processes pending redirect damage entries populated by {@link DamagePreventionService}
     * when damage redirect shields (e.g. Vengeful Archon, Divine Deflection) prevent damage.
     * Delegates to the single implementation in {@code DamageSupport} so player and permanent
     * redirect targets behave identically inside and outside combat.
     */
    private void processPendingRedirectDamage(GameData gameData) {
        damageSupport.processPendingRedirectDamage(gameData);
    }

    /**
     * Reports the counters the step's combat damage removed (loyalty, defense, the counters a replacement removed
     * instead), once the step's damage events are out and before its state-based actions: the step's damage is dealt
     * at once (CR 510.2), so each permanent's counters come off in one removal, which "whenever one or more counters
     * are removed" abilities see once (Chandra, Fire Artisan's ruling).
     */
    private static void reportCombatDamageCounterRemovals(GameData gameData) {
        List<Permanent> permanents = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> permanents.add(permanent));
        permanents.forEach(gameData::reportCountersRemoved);
    }

    /**
     * Queues the damage redirect effects just took over from combat damage (Harm's Way, Saving Grace,
     * the creatures and Auras that absorb damage): the redirected part is still combat damage of
     * this step (CR 510.2), dealt to its new recipient instead (CR 614.9), so it becomes an event of
     * its own that the new recipient's replacement and prevention effects modify (CR 616.1). Effects
     * that already modified {@code origin} don't apply to it again (CR 614.5).
     */
    private void queueRedirectedCombatDamage(GameData gameData, CombatDamageState state, DamageEvent origin) {
        if (gameData.pendingSourceRedirectDamage.isEmpty()) return;

        List<SourceDamageRedirectShield> toProcess = new ArrayList<>(gameData.pendingSourceRedirectDamage);
        gameData.pendingSourceRedirectDamage.clear();

        for (SourceDamageRedirectShield redirect : toProcess) {
            DamageEvent redirected = redirectedCombatEvent(gameData, origin, redirect);
            if (redirected != null) {
                state.pendingDamageEvents.add(redirected);
            }
        }
    }

    private DamageEvent redirectedCombatEvent(GameData gameData, DamageEvent origin,
                                              SourceDamageRedirectShield redirect) {
        UUID targetId = redirect.redirectTargetId();
        int damage = redirect.remainingAmount();
        if (damage <= 0) return null;
        boolean toPlayer = gameData.playerIds.contains(targetId);
        Permanent target = toPlayer ? null : findOnBattlefield(gameData, targetId);
        if (!toPlayer && target == null) return null;

        List<DamagePortion> portions = new ArrayList<>();
        if (redirect.damageSourceId() == null && origin != null && origin.hasPortions()) {
            // A redirect of the whole event (Palisade Giant) takes every source's part of it.
            for (DamagePortion portion : origin.withAmount(damage).portions()) {
                if (portion.amount() > 0) {
                    portions.add(redirectedPortion(gameData, portion.sourceId(), portion.own().entry(),
                            portion.unblocked(), portion.amount(), targetId, target));
                }
            }
        } else {
            // A per-source rule sees one source's part of the event, as damage from that source alone.
            UUID sourceId = redirect.damageSourceId() != null ? redirect.damageSourceId()
                    : origin == null ? null : origin.entry().getSourcePermanentId();
            if (sourceId == null) return null;
            DamagePortion originPortion = origin == null ? null : origin.portions().stream()
                    .filter(portion -> portion.sourceId().equals(sourceId))
                    .findFirst().orElse(null);
            StackEntry originEntry = originPortion != null ? originPortion.own().entry()
                    : origin != null && sourceId.equals(origin.entry().getSourcePermanentId())
                    ? origin.entry() : null;
            portions.add(redirectedPortion(gameData, sourceId, originEntry,
                    originPortion != null && originPortion.unblocked(), damage, targetId, target));
        }
        portions.removeIf(Objects::isNull);
        if (portions.isEmpty()) return null;

        gameLogService.append(gameData, toPlayer
                ? GameLog.text(damage + " damage is redirected to " + gameData.playerIdToName.get(targetId) + ".")
                : GameLog.textCardText(damage + " damage is redirected to ", target.getCard(), "."));
        DamageEvent event = combatDamageEvent(gameData, targetId, portions);
        if (event == null) return null;
        Set<String> spentKeys = new HashSet<>();
        if (origin != null) {
            origin.appliedKeys().stream().filter(RedirectedDamageRules::staysSpent).forEach(spentKeys::add);
        }
        return event.asRedirectedCombat(spentKeys);
    }

    /**
     * {@code amount} of {@code sourceId}'s combat damage, dealt through {@code originEntry} until now, as dealt to its
     * new recipient, or {@code null} when no source is known or the recipient's protection prevents it.
     */
    private DamagePortion redirectedPortion(GameData gameData, UUID sourceId, StackEntry originEntry,
                                            boolean unblocked, int amount, UUID targetId, Permanent target) {
        Permanent live = gameQueryService.findPermanentById(gameData, sourceId);
        Permanent source = live != null || originEntry == null ? live : originEntry.getSourcePermanentSnapshot();
        if (source == null) return null;
        boolean unpreventable = gameQueryService.damageCantBePreventedFromSource(gameData, source, true)
                || target != null && gameData.damageCantBePreventedOrRedirected(target.getId());
        if (target != null && !unpreventable && gameQueryService.isDamagePreventable(gameData, true)
                && gameQueryService.hasProtectionFromDamageSource(gameData, target, source)) {
            // CR 702.16e: protection prevents the redirected damage, but the redirection still happened.
            gameLogService.append(gameData, GameLog.cardThen(source.getCard(), "'s damage is prevented."));
            return null;
        }
        UUID controllerId = live == null ? null : gameQueryService.findPermanentController(gameData, sourceId);
        if (controllerId == null) {
            controllerId = originEntry != null ? originEntry.getControllerId() : gameData.activePlayerId;
        }
        return DamagePortion.combat(combatDamageEntry(source, controllerId, targetId), amount, unblocked, unpreventable);
    }

    private void accumulatePlayerDamage(GameData gameData, Permanent atk,
                                         int damage, UUID defenderId,
                                         CombatDamageState state, boolean sourceUnblocked) {
        withSourceUnpreventableDamage(gameData, atk, () -> accumulatePlayerDamageInternal(
                gameData, atk, damage, defenderId, state, null, sourceUnblocked));
    }

    private void accumulatePlayerDamageToPlayer(GameData gameData, Permanent atk,
                                                int damage, UUID playerId,
                                                CombatDamageState state, boolean sourceUnblocked) {
        withSourceUnpreventableDamage(gameData, atk, () -> accumulatePlayerDamageInternal(
                gameData, atk, damage, playerId, state, playerId, sourceUnblocked));
    }

    private void accumulatePlayerDamageInternal(GameData gameData, Permanent atk,
                                                 int damage, UUID defenderId,
                                                 CombatDamageState state, UUID forcedPlayerTarget,
                                                 boolean sourceUnblocked) {
        UUID playerTarget = forcedPlayerTarget != null ? forcedPlayerTarget : atk.getAttackTarget();
        if (playerTarget != null && gameData.playerIds.contains(playerTarget)
                && !playerTarget.equals(defenderId)) {
            accumulatePlayerDamageInternal(gameData, atk, damage, playerTarget,
                    state, playerTarget, sourceUnblocked);
            return;
        }
        // Check if the attacker is attacking a planeswalker instead of a player
        UUID attackTarget = forcedPlayerTarget != null ? forcedPlayerTarget : atk.getAttackTarget();
        if (attackTarget != null && !gameData.playerIds.contains(attackTarget)) {
            // CR 510.1b: If the planeswalker left the battlefield, the creature assigns no combat damage
            Permanent pw = gameQueryService.findPermanentById(gameData, attackTarget);
            if (pw == null) return;
            if (gameQueryService.isDamagePreventable(gameData, true)
                    && !gameQueryService.damageCantBePreventedFromSource(gameData, atk, true)
                    && !gameData.damageCantBePreventedOrRedirected(pw.getId())
                    && gameQueryService.hasProtectionFromDamageSource(gameData, pw, atk)) {
                return;
            }
            if (pw.getCard().hasType(CardType.PLANESWALKER)
                    && gameQueryService.hasKeyword(gameData, atk, Keyword.TRAMPLE_OVER_PLANESWALKERS)) {
                // CR 702.19c: once damage at least equal to the planeswalker's loyalty (counting damage
                // other creatures assign to it in this step) is assigned to it, the excess is assigned
                // to the planeswalker's controller.
                int alreadyAssigned = state.collectedPortions.getOrDefault(pw.getId(), List.of()).stream()
                        .mapToInt(DamagePortion::amount).sum();
                int toPlaneswalker = Math.min(damage,
                        Math.max(0, pw.getCounterCount(CounterType.LOYALTY) - alreadyAssigned));
                UUID planeswalkerControllerId = gameQueryService.findPermanentController(gameData, pw.getId());
                collectCombatDamage(gameData, state, atk, pw.getId(), pw, toPlaneswalker, sourceUnblocked);
                if (damage > toPlaneswalker && planeswalkerControllerId != null) {
                    collectCombatDamage(gameData, state, atk, planeswalkerControllerId, null,
                            damage - toPlaneswalker, sourceUnblocked);
                }
                return;
            }
            collectCombatDamage(gameData, state, atk, pw.getId(), pw, damage, sourceUnblocked);
            return;
        }

        collectCombatDamage(gameData, state, atk, defenderId, null, damage, sourceUnblocked);
    }

    /** Continues the combat damage event a Cleric's "you may prevent" paused. */
    public void completeClericPreventionChoice(GameData gameData,
            com.github.laxika.magicalvibes.model.PendingMayAbility ability, int remainingDamage) {
        CombatDamageState state = gameData.pendingCombatDamageState;
        if (state == null) return;
        var effect = (com.github.laxika.magicalvibes.model.effect.PreventDamageToControllerPerClericEffect)
                ability.effects().getFirst();
        StackEntry damageEntry = StackEntry.carrier(effect.damageEntryType(), ability.sourceCard(),
                ability.sourceControllerId(), "Combat damage", List.of(), effect.damagedPlayerId(),
                ability.sourcePermanentId());
        damageEntry.setSourcePermanentSnapshot(ability.sourcePermanentSnapshot());
        if (damagePreventionService.queueClericPreventionChoice(gameData, damageEntry,
                effect.damagedPlayerId(), remainingDamage, true, effect.remainingAlchemistIds())) return;
        damageSupport.resumeSuspendedCombatDamage(gameData, ability.sourcePermanentId(), remainingDamage);
        continueCombatDamageAfterDecision(gameData);
    }

    private Map<Integer, Integer> precomputeBlockerDamage(DamagePhaseSnapshot snap,
                                                           Map<Integer, List<Integer>> blockerMap,
                                                           DamagePhase phase) {
        Map<Integer, Integer> blockerDamage = new HashMap<>();
        for (List<Integer> blkList : blockerMap.values()) {
            for (int blkIdx : blkList) {
                CombatantStats blkStats = snap.defenderStats().get(blkIdx);
                if (blkStats.participatesInDamagePhase(phase)) {
                    blockerDamage.putIfAbsent(blkIdx, blkStats.combatDamage());
                }
            }
        }
        return blockerDamage;
    }

    /**
     * Runs a damage-dealing action with every prevention path suppressed when the source permanent's
     * damage can't be prevented (Malignus). Reuses the global preventability gate for the duration of
     * the event — the same shape {@code DealDamageEffectHandler} uses for Banefire — so no
     * prevention site needs to learn about the source.
     */
    private void withSourceUnpreventableDamage(GameData gameData, Permanent source, Runnable action) {
        if (!gameQueryService.damageCantBePreventedFromSource(gameData, source, true)) {
            action.run();
            return;
        }
        boolean previous = gameData.unpreventableDamageInProgress;
        gameData.unpreventableDamageInProgress = true;
        try {
            action.run();
        } finally {
            gameData.unpreventableDamageInProgress = previous;
        }
    }

    /**
     * Collects combat damage {@code source} assigns to the creature {@code target}.
     */
    private void applyCombatCreatureDamage(GameData gameData, CombatDamageState state,
                                           Permanent source, Permanent target, int damage) {
        if (!gameData.damageCantBePreventedOrRedirected(target.getId())
                && isGlobalCreaturePreventionLifeGain(gameData, source)) {
            damagePreventionService.applyAllByCreaturesPreventionLifeGain(gameData,
                    gameQueryService.applyDamageReplacementEffects(gameData, damage),
                    gameQueryService.findPermanentController(gameData, target.getId()), true);
            return;
        }
        collectCombatDamage(gameData, state, source, target.getId(), target, damage, false);
    }

    /**
     * Offers each player redirecting all damage to creatures the choice to be dealt {@code target}'s
     * combat damage instead; the event waits for the answers.
     */
    public void queueCombatCreatureRedirectChoice(GameData gameData, Permanent source, Permanent target,
                                                  int damage, List<UUID> controllers) {
        UUID sourceController = gameQueryService.findPermanentController(gameData, source.getId());
        gameData.pendingMayAbilities.addFirst(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                source.getCard(), controllers.getFirst(), List.of(
                new com.github.laxika.magicalvibes.model.effect.RedirectAllCreatureDamageToControllerEffect(
                        controllers.subList(1, controllers.size()), true, -1, false,
                        false, StackEntryType.ACTIVATED_ABILITY)),
                GameText.plain("Have " + damage + " combat damage dealt to you instead?"), target.getId(), null,
                source.getId(), 0, 0, null, null, null, new Permanent(source), sourceController, null, damage));
    }

    /**
     * Completes one player's answer to the all-creature-damage redirect: the next player is asked,
     * the damage is dealt to the accepting player, or the paused event continues to the creature.
     */
    public void completeCreatureDamageRedirectChoice(GameData gameData,
            com.github.laxika.magicalvibes.model.PendingMayAbility ability, boolean accepted) {
        CombatDamageState state = gameData.pendingCombatDamageState;
        if (state == null) return;
        var effect = (com.github.laxika.magicalvibes.model.effect.RedirectAllCreatureDamageToControllerEffect)
                ability.effects().getFirst();
        Permanent source = gameQueryService.findPermanentById(gameData, ability.sourcePermanentId());
        if (source == null) source = ability.sourcePermanentSnapshot();
        Permanent target = gameQueryService.findPermanentById(gameData, ability.targetCardId());
        if (!accepted && !effect.remainingControllers().isEmpty() && source != null && target != null) {
            queueCombatCreatureRedirectChoice(gameData, source, target, ability.eventValue(),
                    effect.remainingControllers());
            return;
        }
        if (accepted) {
            // The whole paused event is redirected, so each source keeps its own part of the damage.
            DamageEvent paused = gameData.suspendedReplacementEvent instanceof DamageEvent event && event.combat()
                    ? event : null;
            gameData.suspendedReplacementEvent = null;
            if (paused != null && paused.hasPortions()) {
                gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                        ability.controllerId(), null, ability.eventValue(), ability.controllerId()));
                queueRedirectedCombatDamage(gameData, state, paused);
            } else if (source != null) {
                gameData.pendingSourceRedirectDamage.add(new SourceDamageRedirectShield(
                        ability.controllerId(), source.getId(), ability.eventValue(), ability.controllerId()));
                queueRedirectedCombatDamage(gameData, state, paused);
            }
        } else {
            damageSupport.resumeSuspendedCombatDamage(gameData, null, -1);
        }
        continueCombatDamageAfterDecision(gameData);
    }

    /**
     * Collects {@code amount} combat damage {@code source} deals to {@code recipientId} in this
     * step. All of a step's combat damage is dealt at once (CR 510.2), so once every source has
     * assigned its damage each recipient's damage becomes one event (see
     * {@link #processCollectedCombatDamage}).
     */
    private void collectCombatDamage(GameData gameData, CombatDamageState state, Permanent source,
                                     UUID recipientId, Permanent recipient,
                                     int amount, boolean unblocked) {
        if (amount <= 0) return;
        boolean unpreventable = gameQueryService.damageCantBePreventedFromSource(gameData, source, true)
                || (recipient != null && gameData.damageCantBePreventedOrRedirected(recipient.getId()));
        List<DamagePortion> portions = state.collectedPortions.computeIfAbsent(recipientId, ignored -> new ArrayList<>());
        for (int i = 0; i < portions.size(); i++) {
            DamagePortion existing = portions.get(i);
            if (existing.sourceId().equals(source.getId())) {
                portions.set(i, existing.withAmount(existing.amount() + amount));
                return;
            }
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
        portions.add(DamagePortion.combat(combatDamageEntry(source,
                controllerId != null ? controllerId : gameData.activePlayerId, recipientId), amount, unblocked,
                unpreventable));
    }

    /**
     * Turns the damage collected in this step into one event per recipient and applies each one's
     * replacement and prevention effects. Players make those choices in APNAP order (CR 616.1,
     * CR 101.4); an event that waits for a choice parks the step until it is made.
     */
    private void processCollectedCombatDamage(GameData gameData, CombatDamageState state) {
        // The step's damage is one "next time" for Shadowbane's shared shield (CR 510.2), and only this step's.
        gameData.playerSourceShieldsUsedInOpenEvent.clear();
        gameData.nextDamageShieldsUsedInOpenEvent.clear();
        List<DamageEvent> events = new ArrayList<>();
        state.collectedPortions.forEach((recipientId, portions) -> {
            DamageEvent event = combatDamageEvent(gameData, recipientId, portions);
            if (event != null) events.add(event);
        });
        state.collectedPortions.clear();
        List<UUID> apnap = new ArrayList<>();
        int activeIndex = Math.max(0, gameData.orderedPlayerIds.indexOf(gameData.activePlayerId));
        for (int i = 0; i < gameData.orderedPlayerIds.size(); i++) {
            apnap.add(gameData.orderedPlayerIds.get((activeIndex + i) % gameData.orderedPlayerIds.size()));
        }
        events.sort(Comparator.comparingInt(event -> {
            int index = apnap.indexOf(event.chooserId());
            return index < 0 ? apnap.size() : index;
        }));
        state.pendingDamageEvents.addAll(events);
        runPendingCombatDamageEvents(gameData, state);
    }

    private DamageEvent combatDamageEvent(GameData gameData, UUID recipientId, List<DamagePortion> portions) {
        if (portions.isEmpty()) return null;
        boolean playerRecipient = gameData.playerIds.contains(recipientId);
        Permanent recipient = playerRecipient ? null : findOnBattlefield(gameData, recipientId);
        if (!playerRecipient && recipient == null) return null;
        UUID chooserId = playerRecipient ? recipientId : controllerOnBattlefield(gameData, recipientId);
        return DamageEvent.combat(chooserId, playerRecipient ? null : recipientId,
                portions.stream().allMatch(DamagePortion::unpreventable),
                recipient != null && gameData.damageCantBePreventedOrRedirected(recipient.getId()), portions);
    }

    /** Runs the step's waiting damage events until one of them waits for a choice. */
    private void runPendingCombatDamageEvents(GameData gameData, CombatDamageState state) {
        CombatDamageState previous = gameData.combatDamageStateInProgress;
        gameData.combatDamageStateInProgress = state;
        try {
            while (!state.pendingDamageEvents.isEmpty()) {
                DamageEvent event = state.pendingDamageEvents.removeFirst();
                restoreCombatShields(gameData, state, event);
                damageSupport.runCombatDamageEvent(gameData, event);
                processPendingRedirectDamage(gameData);
                if (damageSupport.isReplacementDecisionOutstanding(gameData)) {
                    state.pendingOptionalDamageChoices++;
                    return;
                }
            }
            // The step's damage is prevented as one event, so what a prevention does for it happens once (CR 615.5).
            gameData.nextDamageShieldsUsedInOpenEvent.clear();
            damageSupport.applyPreventionRiders(gameData);
            if (damageSupport.isReplacementDecisionOutstanding(gameData)) {
                state.pendingOptionalDamageChoices++;
            }
        } finally {
            gameData.combatDamageStateInProgress = previous;
        }
    }

    /**
     * Continues the parked combat damage step once the choice one of its events waited for is made
     * and that event is dealt.
     */
    public void continueCombatDamageAfterDecision(GameData gameData) {
        CombatDamageState state = gameData.pendingCombatDamageState;
        if (state == null || damageSupport.isReplacementDecisionOutstanding(gameData)) return;
        if (state.pendingOptionalDamageChoices > 0) {
            state.pendingOptionalDamageChoices--;
        }
        runPendingCombatDamageEvents(gameData, state);
    }

    /**
     * One-shot redirections of "the next damage" to a recipient see every event of the
     * step they apply to: all of a step's combat damage is one simultaneous dealing (CR 510.2).
     */
    private void restoreCombatShields(GameData gameData, CombatDamageState state, DamageEvent event) {
        boolean playerRecipient = !event.toPermanent();
        UUID recipientId = playerRecipient ? event.recipientPlayerId() : event.recipientPermanentId();
        restoreSharedRedirectForCombatChunk(gameData, state, recipientId, playerRecipient);
    }

    private CombatDamageState activeCombatDamageState(GameData gameData) {
        return gameData.combatDamageStateInProgress != null
                ? gameData.combatDamageStateInProgress : gameData.pendingCombatDamageState;
    }

    /**
     * Deals the damage redirect effects just took over from {@code origin}'s combat damage: queued
     * as events of the step in progress, or, without one, as damage of its own.
     */
    public void processCombatRedirects(GameData gameData, DamageEvent origin) {
        CombatDamageState state = activeCombatDamageState(gameData);
        if (state == null) {
            damageSupport.processSourceRedirectDamage(gameData);
            return;
        }
        queueRedirectedCombatDamage(gameData, state, origin);
    }

    /** Dralnu's sacrifices for combat damage happen once the step's damage is dealt. */
    public void queueDralnuReplacement(GameData gameData, Permanent target, int damage) {
        CombatDamageState state = activeCombatDamageState(gameData);
        if (state == null) {
            damageSupport.applyDralnuReplacement(gameData, target, damage);
            return;
        }
        queueDralnuReplacement(state, target, damage);
    }

    /** A creature a prevention effect shuffles away leaves once the step's damage is dealt. */
    public void queueShuffleAfterCombatDamage(GameData gameData, Permanent target) {
        CombatDamageState state = activeCombatDamageState(gameData);
        if (state == null) {
            permanentRemovalService.removePermanentToLibraryShuffled(gameData, target);
            return;
        }
        state.permanentsToShuffleAfterDamage.put(target.getId(), target);
    }

    /** Whether an effect like Undead Alchemist's replaces {@code source}'s combat damage to a player with milling. */
    public boolean hasCombatDamageMillReplacement(GameData gameData, Permanent source) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
        return controllerId != null && findCombatDamageMillReplacement(gameData, controllerId, source) != null;
    }

    /** The player mills that many cards instead of being dealt {@code source}'s combat damage. */
    public void replaceCombatDamageWithMill(GameData gameData, Permanent source, UUID playerId, int damage) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
        ReplaceCombatDamageWithMillEffect replacement = controllerId == null
                ? null : findCombatDamageMillReplacement(gameData, controllerId, source);
        if (replacement == null) return;
        gameLogService.append(gameData, GameLog.cardThen(source.getCard(),
                "'s " + damage + " combat damage is replaced with milling."));
        if (replacement.counterType() != null) {
            permanentCounterSupport.placeCounterOnPermanent(gameData, null, source, replacement.counterType(), damage);
        }
        graveyardService.resolveMillPlayer(gameData, playerId, damage);
    }

    /**
     * Records a combat damage event once its replacement and prevention effects are applied, for
     * the step to deal with the rest of its damage (CR 510.2).
     */
    public void recordCombatDamageEvent(GameData gameData, DamageEvent event) {
        CombatDamageState state = activeCombatDamageState(gameData);
        if (state != null) state.finishedEvents.add(event);
    }

    private static Permanent findOnBattlefield(GameData gameData, UUID permanentId) {
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                if (permanent.getId().equals(permanentId)) return permanent;
            }
        }
        return null;
    }

    private static UUID controllerOnBattlefield(GameData gameData, UUID permanentId) {
        for (var entry : gameData.playerBattlefields.entrySet()) {
            for (Permanent permanent : entry.getValue()) {
                if (permanent.getId().equals(permanentId)) return entry.getKey();
            }
        }
        return null;
    }

    private boolean isGlobalCreaturePreventionLifeGain(GameData gameData, Permanent source) {
        return gameQueryService.hasCreaturePreventionLifeGain(gameData)
                && gameQueryService.isDamagePreventable(gameData, true)
                && gameQueryService.isCreature(gameData, source)
                && !gameQueryService.damageCantBePreventedFromSource(gameData, source);
    }

    private boolean hasFirstOrDoubleStrike(GameData gameData, Permanent creature) {
        return gameQueryService.hasKeyword(gameData, creature, Keyword.FIRST_STRIKE)
                || gameQueryService.hasKeyword(gameData, creature, Keyword.DOUBLE_STRIKE);
    }

    /** Whether the creature had firstest strike as this combat's firstest-strike damage step began. */
    private boolean tookPartInFirstestStrikeStep(GameData gameData, Permanent creature) {
        return hasFirstestStrike(gameData, creature)
                && gameData.creaturesInFirstestStrikeDamageStepThisCombat.contains(creature.getId());
    }

    /** Whether the creature took part in no earlier damage step of this combat (CR 510.4, 702.7c). */
    private boolean assignsInRegularStepWithoutDoubleStrike(GameData gameData, Permanent creature) {
        return !gameData.creaturesInFirstStrikeDamageStepThisCombat.contains(creature.getId())
                && !tookPartInFirstestStrikeStep(gameData, creature);
    }

    private boolean hasFirstestStrike(GameData gameData, Permanent creature) {
        return gameQueryService.hasActiveStaticEffect(gameData, creature, FirstestStrikeEffect.class);
    }

    /**
     * Finds a combat-damage mill replacement on the controller's battlefield whose predicate
     * matches the attacker.
     */
    private ReplaceCombatDamageWithMillEffect findCombatDamageMillReplacement(
            GameData gameData, UUID controllerId, Permanent attacker) {
        List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
        if (bf == null) return null;
        for (Permanent perm : bf) {
            if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) {
                continue;
            }
            for (CardEffect effect : gameQueryService.asTextChanged(gameData, perm, perm.getCard().getStaticEffects())) {
                if (effect instanceof ReplaceCombatDamageWithMillEffect replacement
                        && predicateEvaluationService.matchesPermanentPredicate(
                        attacker,
                        replacement.attackerPredicate(),
                        FilterContext.of(gameData)
                                .withSourceCardId(perm.getOriginalCard().getId())
                                .withSourceControllerId(controllerId)
                                .withSourcePermanentId(perm.getId()))) {
                    return replacement;
                }
            }
        }
        return null;
    }

    private boolean assignsCombatDamageAsThoughUnblocked(GameData gameData, Permanent attacker) {
        return combatDamageAssignmentEffects(gameData, attacker).stream()
                .anyMatch(AssignCombatDamageAsThoughUnblockedEffect.class::isInstance);
    }

    private boolean mustAssignCombatDamageAsThoughUnblocked(GameData gameData, Permanent attacker) {
        return combatDamageAssignmentEffects(gameData, attacker).stream()
                .filter(AssignCombatDamageAsThoughUnblockedEffect.class::isInstance)
                .map(AssignCombatDamageAsThoughUnblockedEffect.class::cast)
                .anyMatch(AssignCombatDamageAsThoughUnblockedEffect::mandatory);
    }

    private boolean assignsCombatDamageAmongDefendingPlayerAndCreatures(GameData gameData,
                                                                         Permanent attacker) {
        return combatDamageAssignmentEffects(gameData, attacker).stream()
                .anyMatch(CombatDamageAssignmentToDefendingPlayerAndCreaturesEffect.class::isInstance);
    }

    private List<CardEffect> combatDamageAssignmentEffects(GameData gameData, Permanent attacker) {
        List<CardEffect> effects = new ArrayList<>(attacker.getCard().getStaticEffects());
        effects.addAll(gameQueryService.getGrantedEffects(gameData, attacker));
        UUID attackerControllerId = gameData.findControllerOf(attacker);
        if (attackerControllerId != null) {
            effects.addAll(gameData.floatingPlayerEffects(attackerControllerId,
                    AssignCombatDamageAsThoughUnblockedEffect.class,
                    CombatDamageAssignmentToDefendingPlayerAndCreaturesEffect.class,
                    AssignCombatDamageToDefendingCreatureWhenUnblockedEffect.class));
        }
        effects.addAll(attachedAssignAsThoughUnblockedEffects(gameData, attacker, attackerControllerId));
        return effects;
    }

    /**
     * The {@link AssignCombatDamageAsThoughUnblockedEffect}s that Auras attached to {@code attacker}
     * carry as their own static abilities (Indomitable Might). They are not abilities of the
     * creature (CR 113.10), so they keep applying after the creature loses all its abilities, but
     * not once the Aura itself has lost its abilities or its effects are ignored for the creature's
     * controller (Volrath's Curse).
     */
    private List<CardEffect> attachedAssignAsThoughUnblockedEffects(GameData gameData, Permanent attacker,
                                                                   UUID attackerControllerId) {
        List<CardEffect> effects = new ArrayList<>();
        gameData.forEachPermanent((controllerId, attachment) -> {
            if (!attachment.isAttached() || !attacker.getId().equals(attachment.getAttachedTo())
                    || gameData.ignoresEffectOf(attachment.getId(), IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class, attackerControllerId)
                    || gameQueryService.hasLostPrintedAbilities(gameData, attachment)) {
                return;
            }
            attachment.getCard().getStaticEffects().stream()
                    .filter(AssignCombatDamageAsThoughUnblockedEffect.class::isInstance)
                    .forEach(effects::add);
        });
        return effects;
    }

    private boolean assignsUnblockedDamageToDefendingCreature(GameData gameData, Permanent attacker) {
        return combatDamageAssignmentEffects(gameData, attacker).stream()
                .anyMatch(AssignCombatDamageToDefendingCreatureWhenUnblockedEffect.class::isInstance);
    }

    /**
     * Returns {@code true} if the unblocked attacker may redirect its combat damage to a
     * defending creature (e.g. Cunning Giant) and the defending player controls at least one
     * creature to redirect to, including when attacking that player's planeswalker.
     */
    private boolean canRedirectUnblockedDamageToDefendingCreature(GameData gameData, Permanent atk, List<Permanent> defBf) {
        if (!assignsUnblockedDamageToDefendingCreature(gameData, atk)) return false;
        if (defBf == null) return false;
        for (Permanent p : defBf) {
            if (gameQueryService.isCreature(gameData, p)) return true;
        }
        return false;
    }

    /**
     * Collects the damage-assignment prompts the given damage step needs (CR 510.1c-d):
     * attackers whose damage division involves a choice (multiple blockers, trample or
     * assign-as-unblocked overflow, unblocked redirect) and defending creatures blocking two or
     * more attackers, whose division belongs to the defending player. Fills the pending-index
     * lists on {@link GameData} and reports whether any prompt is needed.
     */
    private boolean collectManualAssignments(GameData gameData,
                                             Map<Integer, List<Integer>> blockerMap,
                                             List<Permanent> atkBf, List<Permanent> defBf,
                                             DamagePhase phase) {
        record Collected(List<Integer> attackerIndices, List<Integer> blockerIndices) {}
        Collected collected = gameQueryService.withQueryScope(gameData, () -> {
            List<Integer> attackers = new ArrayList<>();
            Map<Integer, Integer> livingAttackersPerBlocker = new LinkedHashMap<>();
            for (var bEntry : blockerMap.entrySet()) {
                int bAtkIdx = bEntry.getKey();
                Permanent bAtk = atkBf.get(bAtkIdx);
                for (int blkIdx : bEntry.getValue()) {
                    livingAttackersPerBlocker.merge(blkIdx, 1, Integer::sum);
                }
                boolean atkFirstStrike = gameQueryService.hasKeyword(gameData, bAtk, Keyword.FIRST_STRIKE);
                boolean atkDoubleStrike = gameQueryService.hasKeyword(gameData, bAtk, Keyword.DOUBLE_STRIKE);
                boolean participates;
                if (phase == DamagePhase.FIRSTEST_STRIKE) {
                    participates = hasFirstestStrike(gameData, bAtk);
                } else {
                    participates = phase == DamagePhase.FIRST_STRIKE
                            ? (atkFirstStrike || atkDoubleStrike)
                            : (assignsInRegularStepWithoutDoubleStrike(gameData, bAtk) || atkDoubleStrike);
                }
                if (!participates) continue;
                if (gameData.assignsNoCombatDamage(bAtk.getId())) continue;
                if ((phase != DamagePhase.FIRSTEST_STRIKE || !bEntry.getValue().isEmpty())
                        && needsManualDamageAssignment(gameData, bAtk, bEntry.getValue(), defBf)) {
                    attackers.add(bAtkIdx);
                }
            }

            // CR 510.1d — a creature blocking 2+ attackers has its combat damage divided by the
            // defending player.
            List<Integer> blockers = new ArrayList<>();
            for (var countEntry : livingAttackersPerBlocker.entrySet()) {
                int blkIdx = countEntry.getKey();
                if (countEntry.getValue() < 2
                        && !assignsCombatDamageAmongDefendingPlayerAndCreatures(gameData, defBf.get(blkIdx))
                        && !gameQueryService.hasKeyword(gameData, defBf.get(blkIdx), Keyword.TANTRUM)) continue;
                Permanent blk = defBf.get(blkIdx);
                boolean blkFirstStrike = gameQueryService.hasKeyword(gameData, blk, Keyword.FIRST_STRIKE);
                boolean blkDoubleStrike = gameQueryService.hasKeyword(gameData, blk, Keyword.DOUBLE_STRIKE);
                boolean participates = phase == DamagePhase.FIRSTEST_STRIKE
                        ? hasFirstestStrike(gameData, blk)
                        : phase == DamagePhase.FIRST_STRIKE
                        ? (blkFirstStrike || blkDoubleStrike)
                        : (assignsInRegularStepWithoutDoubleStrike(gameData, blk) || blkDoubleStrike);
                if (!participates) continue;
                if (gameData.assignsNoCombatDamage(blk.getId())) continue;
                if (gameQueryService.getEffectiveCombatDamage(gameData, blk) <= 0) continue;
                blockers.add(blkIdx);
            }
            return new Collected(attackers, blockers);
        });
        gameData.combatDamagePendingIndices.addAll(collected.attackerIndices());
        gameData.combatDamagePendingBlockerIndices.addAll(collected.blockerIndices());
        return !collected.attackerIndices().isEmpty() || !collected.blockerIndices().isEmpty();
    }

    private boolean needsManualDamageAssignment(GameData gameData, Permanent atk,
                                                List<Integer> livingBlockerIndices,
                                                List<Permanent> defBf) {
        // A creature with 0 or negative power deals no combat damage (CR 510.1a),
        // so there is nothing for the player to distribute.
        if (gameData.assignsNoCombatDamage(atk.getId())
                || gameQueryService.getEffectiveCombatDamage(gameData, atk) <= 0) return false;
        // Blocked with no blockers (CR 510.1c): no damage is assigned, so nothing to divide.
        // A creature that may assign its damage as though it weren't blocked still gets the choice.
        if (livingBlockerIndices.isEmpty() && atk.isBlockedWithoutBlockers()) {
            return assignsCombatDamageAsThoughUnblocked(gameData, atk)
                    && !mustAssignCombatDamageAsThoughUnblocked(gameData, atk);
        }
        if (livingBlockerIndices.isEmpty()) {
            // Unblocked attacker that may assign its combat damage to a defending creature
            // (e.g. Cunning Giant). Prompt only when there is a defending creature to choose.
            boolean attackingPlaneswalker = atk.getAttackTarget() != null
                    && !gameData.playerIds.contains(atk.getAttackTarget());
            return canRedirectUnblockedDamageToDefendingCreature(gameData, atk, defBf)
                    || (!atk.isBlockedWithoutBlockers()
                    && assignsCombatDamageAmongDefendingPlayerAndCreatures(gameData, atk)
                    && (attackingPlaneswalker || defBf.stream()
                    .anyMatch(permanent -> gameQueryService.isCreature(gameData, permanent))));
        }
        if (mustAssignCombatDamageAsThoughUnblocked(gameData, atk)) return false;
        if (assignsCombatDamageAmongDefendingPlayerAndCreatures(gameData, atk)) return true;
        if (livingBlockerIndices.size() >= 2) return true;
        if (gameQueryService.hasKeyword(gameData, atk, Keyword.TRAMPLE)) return true;
        if (assignsCombatDamageAsThoughUnblocked(gameData, atk)) return true;
        return false;
    }

    /**
     * CR 702.22j — the player who assigns a blocked attacker's combat damage among its blockers.
     * Normally the active player (CR 510.1c), but the defending player instead when any of the
     * attacker's living blockers has banding or forms a named bands-with-other pair.
     */
    private UUID attackerDamageAssigner(GameData gameData, Permanent attacker, List<Integer> livingBlockers,
                                        List<Permanent> defBf, UUID activeId, UUID defenderId) {
        if (defBf == null) {
            return activeId;
        }
        if (defendingPlayerAssignsCombatDamage(gameData, attacker, defBf, defenderId)) {
            return defenderId;
        }
        for (int blkIdx : livingBlockers) {
            if (gameQueryService.hasKeyword(gameData, defBf.get(blkIdx), Keyword.BANDING)) {
                return defenderId;
            }
        }
        List<Permanent> blockers = livingBlockers.stream().map(defBf::get).toList();
        if (containsBandsWithOtherPair(gameData, blockers)) {
            return defenderId;
        }
        return activeId;
    }

    private boolean defendingPlayerAssignsCombatDamage(GameData gameData, Permanent attacker, List<Permanent> defBf,
                                                        UUID defenderId) {
        UUID attackTarget = attacker.getAttackTarget();
        if (attackTarget != null && !attackTarget.equals(defenderId)) {
            return false;
        }
        for (Permanent permanent : defBf) {
            if (gameQueryService.hasActiveStaticEffect(gameData, permanent,
                    DefendingPlayerAssignsCombatDamageEffect.class)) {
                return true;
            }
        }
        return false;
    }

    /**
     * CR 702.22k — the player who divides a blocking creature's combat damage among the creatures it
     * blocks. Normally the defending player (CR 510.1d), but the active player instead when the
     * blocker is blocking any attacker with banding or a named bands-with-other pair.
     */
    private UUID blockerDamageAssigner(GameData gameData, int blkIdx,
                                       List<Permanent> atkBf, UUID activeId, UUID defenderId) {
        List<Permanent> blockedAttackers = new ArrayList<>();
        for (var bEntry : gameData.combatDamageBlockerMap.entrySet()) {
            int atkIdx = bEntry.getKey();
            if (!bEntry.getValue().contains(blkIdx)) continue;
            blockedAttackers.add(atkBf.get(atkIdx));
            if (gameQueryService.hasKeyword(gameData, atkBf.get(atkIdx), Keyword.BANDING)) {
                return activeId;
            }
        }
        if (containsBandsWithOtherPair(gameData, blockedAttackers)) {
            return activeId;
        }
        return defenderId;
    }

    private boolean containsBandsWithOtherPair(GameData gameData, List<Permanent> creatures) {
        for (int first = 0; first < creatures.size(); first++) {
            for (int second = first + 1; second < creatures.size(); second++) {
                if (gameQueryService.canUseBandsWithOther(gameData,
                        List.of(creatures.get(first), creatures.get(second)))) return true;
            }
        }
        return false;
    }

    private void sendNextCombatDamageAssignment(GameData gameData, List<Permanent> atkBf,
                                                 List<Permanent> defBf, UUID activeId, UUID defenderId) {
        // Attacker assignments first (CR 510.1c before 510.1d); blocker divisions after.
        if (gameData.combatDamagePendingIndices.isEmpty()) {
            sendNextBlockerDamageAssignment(gameData, atkBf, defBf, activeId, defenderId);
            return;
        }
        int atkIdx = gameData.combatDamagePendingIndices.get(0);
        Permanent atk = atkBf.get(atkIdx);
        List<Integer> blockers = gameData.combatDamageBlockerMap.get(atkIdx);

        List<CombatDamageTarget> domainTargets = new ArrayList<>();
        Set<UUID> domainTargetIds = new HashSet<>();
        for (int blkIdx : blockers) {
            Permanent blk = defBf.get(blkIdx);
            int lethalDamageThreshold = gameQueryService.getLethalDamageThreshold(gameData, blk);
            int damageTaken = blk.getMarkedDamage();
            domainTargets.add(new CombatDamageTarget(blk.getId(), nameOf(gameData, blk), lethalDamageThreshold, damageTaken, false));
            domainTargetIds.add(blk.getId());
        }

        boolean isTrample = gameQueryService.hasKeyword(gameData, atk, Keyword.TRAMPLE);
        boolean isDeathtouch = gameQueryService.hasKeyword(gameData, atk, Keyword.DEATHTOUCH);
        boolean assignsAmongDefendingPlayerAndCreatures =
                assignsCombatDamageAmongDefendingPlayerAndCreatures(gameData, atk);
        // Unblocked attacker that may redirect its whole combat damage to one defending creature
        // (e.g. Cunning Giant): offer every defending creature plus the defending player.
        boolean unblockedRedirect = blockers.isEmpty()
                && !atk.isBlockedWithoutBlockers()
                && canRedirectUnblockedDamageToDefendingCreature(gameData, atk, defBf);
        if (unblockedRedirect) {
            for (Permanent def : defBf) {
                if (gameQueryService.isCreature(gameData, def) && domainTargetIds.add(def.getId())) {
                    domainTargets.add(new CombatDamageTarget(def.getId(), nameOf(gameData, def),
                            gameQueryService.getLethalDamageThreshold(gameData, def), def.getMarkedDamage(), false));
                }
            }
        }
        if (assignsAmongDefendingPlayerAndCreatures) {
            for (Permanent def : defBf) {
                if (gameQueryService.isCreature(gameData, def) && domainTargetIds.add(def.getId())) {
                    domainTargets.add(new CombatDamageTarget(def.getId(), nameOf(gameData, def),
                            gameQueryService.getLethalDamageThreshold(gameData, def),
                            def.getMarkedDamage(), false));
                }
            }
            if (domainTargetIds.add(defenderId)) {
                domainTargets.add(new CombatDamageTarget(
                        defenderId, playerName(gameData, defenderId), 0, 0, true));
            }
        }
        UUID overflowTarget = atk.getAttackTarget() != null ? atk.getAttackTarget() : defenderId;
        boolean unblocked = blockers.isEmpty() && !atk.isBlockedWithoutBlockers();
        boolean addOverflow = isTrample || assignsCombatDamageAsThoughUnblocked(gameData, atk)
                || unblockedRedirect
                || (assignsAmongDefendingPlayerAndCreatures
                && (unblocked || Objects.equals(overflowTarget, defenderId)));
        if (addOverflow) {
            if (gameData.playerIds.contains(overflowTarget)) {
                if (domainTargetIds.add(overflowTarget)) {
                    domainTargets.add(new CombatDamageTarget(
                            overflowTarget, playerName(gameData, overflowTarget), 0, 0, true));
                }
            } else {
                Permanent pw = gameQueryService.findPermanentById(gameData, overflowTarget);
                if (pw != null && domainTargetIds.add(overflowTarget)) {
                    domainTargets.add(new CombatDamageTarget(overflowTarget, nameOf(gameData, pw), 0, 0, true));
                }
            }
        }

        int totalDamage = gameQueryService.getEffectiveCombatDamage(gameData, atk);

        List<String> blockerDescriptions = new ArrayList<>();
        for (int i : blockers) {
            blockerDescriptions.add(FaceDownVisibility.ref(gameData, defBf.get(i)).renderPublic()
                    + " " + gameQueryService.getEffectiveToughness(gameData, defBf.get(i)) + " toughness");
        }
        log.info("Game {} - Requesting combat damage assignment for [{}]: {} (damage={}, trample={}, deathtouch={}, blockers={})",
                gameData.id, atkIdx, atk.getCard().getName(), totalDamage, isTrample, isDeathtouch,
                blockerDescriptions);

        // CR 702.22j — route the prompt to the defending player when a banding blocker is present.
        UUID assigningPlayer = attackerDamageAssigner(gameData, atk, blockers, defBf, activeId, defenderId);
        // Mirrors the handler's all-or-nothing check: without trample, damage assigned as though
        // the creature weren't blocked can't be split between the attack target and blockers.
        boolean asThoughUnblockedAlternative = !blockers.isEmpty()
                && assignsCombatDamageAsThoughUnblocked(gameData, atk)
                && !assignsAmongDefendingPlayerAndCreatures
                && !isTrample;
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.CombatDamageAssignment(
                assigningPlayer, atkIdx, atk.getId(), nameOf(gameData, atk), totalDamage,
                domainTargets, isTrample, isDeathtouch,
                unblockedRedirect && !assignsAmongDefendingPlayerAndCreatures,
                asThoughUnblockedAlternative));
    }

    /**
     * Prompts the defending player to divide a multi-blocking creature's combat damage among the
     * attackers it blocks (CR 510.1d). Reuses the {@code CombatDamageAssignment} interaction; the
     * index carried by the record/answer is the blocker's defending-battlefield index, and
     * {@link #handleCombatDamageAssigned} routes the answer by the answering player.
     */
    private void sendNextBlockerDamageAssignment(GameData gameData, List<Permanent> atkBf,
                                                  List<Permanent> defBf, UUID activeId, UUID defenderId) {
        int blkIdx = gameData.combatDamagePendingBlockerIndices.get(0);
        Permanent blk = defBf.get(blkIdx);

        List<CombatDamageTarget> domainTargets = new ArrayList<>();
        for (var bEntry : gameData.combatDamageBlockerMap.entrySet()) {
            int atkIdx = bEntry.getKey();
            if (!bEntry.getValue().contains(blkIdx)) continue;
            Permanent atk = atkBf.get(atkIdx);
            domainTargets.add(new CombatDamageTarget(atk.getId(), nameOf(gameData, atk),
                    gameQueryService.getLethalDamageThreshold(gameData, atk),
                    atk.getMarkedDamage(), false));
        }

        if (assignsCombatDamageAmongDefendingPlayerAndCreatures(gameData, blk)) {
            domainTargets.add(new CombatDamageTarget(defenderId, playerName(gameData, defenderId), 0, 0, true));
            for (Permanent permanent : defBf) {
                if (gameQueryService.isCreature(gameData, permanent)) {
                    domainTargets.add(new CombatDamageTarget(permanent.getId(), nameOf(gameData, permanent),
                            gameQueryService.getLethalDamageThreshold(gameData, permanent), permanent.getMarkedDamage(), false));
                }
            }
        }
        if (gameQueryService.hasKeyword(gameData, blk, Keyword.TANTRUM)) {
            domainTargets.add(new CombatDamageTarget(activeId, playerName(gameData, activeId), 0, 0, true));
        }

        int totalDamage = gameQueryService.getEffectiveCombatDamage(gameData, blk);
        boolean isDeathtouch = gameQueryService.hasKeyword(gameData, blk, Keyword.DEATHTOUCH);

        log.info("Game {} - Requesting blocker damage division for [{}]: {} (damage={}, attackers={})",
                gameData.id, blkIdx, blk.getCard().getName(), totalDamage,
                domainTargets.stream().map(target -> target.name().renderPublic()).toList());

        // CR 702.22k — route the prompt to the active player when the blocker is blocking a
        // creature with banding.
        UUID assigningPlayer = blockerDamageAssigner(gameData, blkIdx, atkBf, activeId, defenderId);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.CombatDamageAssignment(
                assigningPlayer, blkIdx, blk.getId(), nameOf(gameData, blk), totalDamage,
                domainTargets, false, isDeathtouch, false));
    }

    /** {@code permanent} named in an assignment prompt: a face-down one only to a player who may look at it. */
    private static GameText nameOf(GameData gameData, Permanent permanent) {
        return GameText.of(FaceDownVisibility.ref(gameData, permanent));
    }

    private static GameText playerName(GameData gameData, UUID playerId) {
        return GameText.plain(gameData.playerIdToName.getOrDefault(playerId, ""));
    }
}
