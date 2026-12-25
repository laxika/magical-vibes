package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.trigger.SpellTrigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;

import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.CastAbility;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.SagaChapterTargetGroup;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.target.TargetSource;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TriggeredAbilityQueueService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.SagaChapterCounterDistributionSupport
            sagaChapterCounterDistributionSupport;
    private final com.github.laxika.magicalvibes.service.target.TargetLegalityService targetLegalityService;
    private final TargetabilityService targetabilityService;
    private final AmountEvaluationService amountEvaluationService;
    @Lazy private final com.github.laxika.magicalvibes.service.graveyard.GraveyardArrangementService
            graveyardArrangementService;

    private com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService
            triggeredAbilityStackService;

    @Autowired
    void setTriggeredAbilityStackService(
            @Lazy com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService service) {
        this.triggeredAbilityStackService = service;
    }

    public void processNextDayNightTriggerTarget(GameData gameData) {
        while (gameData.hasPendingInteraction(PermanentChoiceContext.DayNightTransformAttachment.class)) {
            PermanentChoiceContext.DayNightTransformAttachment pending =
                    gameData.pollPendingInteraction(PermanentChoiceContext.DayNightTransformAttachment.class);
            Permanent permanent = gameQueryService.findPermanentById(gameData, pending.permanentId());
            if (permanent == null || !permanent.getCard().isAura() || !permanent.getCard().isEnchantPlayer()) {
                continue;
            }

            playerInputService.beginPlayerChoice(gameData, pending.controllerId(), gameData.orderedPlayerIds,
                    pending,
                    GameText.builder().ref(FaceDownVisibility.ref(gameData, permanent))
                            .text(" - Choose a player to enchant.").build());
            return;
        }
    }

    /**
     * Lets players order the triggered abilities that went on the stack together (CR 603.3b): each
     * player, in APNAP order, whose new triggers include two or more non-equivalent abilities chooses
     * their order, unless that player lets the game order triggers automatically. Runs once every
     * trigger of the batch has its choices made ({@code TriggerBatchService}); each is then
     * marked as ordered so it never joins a later batch, which goes above it.
     *
     * <p>First it drains the game's closed rules event batches ({@link GameData#drainRulesEvents}). The trigger
     * pipeline matched each of them as it closed; draining releases them and shows them to a test's shadow
     * recorder. Then each player may arrange the cards put into their graveyard at the same time, where the order
     * can matter (CR 404.3, {@code GraveyardArrangementService}), before any trigger is ordered.
     *
     * @return true when an arrangement or ordering prompt was opened
     */
    public boolean beginTriggerOrder(GameData gameData) {
        if (gameData.isMidResolution() || gameData.interaction.isAwaitingInput() || gameData.hasPendingInteractionBesidesTriggers()
                || !gameData.pendingMayAbilities.isEmpty()) {
            return false;
        }
        if (beginGraveyardArrangement(gameData)) {
            return true;
        }
        putNewTriggersInApnapOrder(gameData);
        for (UUID playerId : apnapOrder(gameData)) {
            List<StackEntry> batch = gameData.stack.stream()
                    .filter(entry -> isOfBatch(entry) && playerId.equals(entry.getControllerId()))
                    .toList();
            batch.forEach(entry -> entry.setTriggerOrderChosen(true));
            if (batch.size() < 2 || gameData.playersAutoOrderingTriggers.contains(playerId)
                    || batch.stream().allMatch(entry -> equivalentTriggers(batch.getFirst(), entry))) {
                continue;
            }
            List<UUID> ids = batch.stream().map(StackEntry::getTargetableId).toList();
            interactionHandlerRegistry.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice(
                    playerId, null, null,
                    new com.github.laxika.magicalvibes.model.ChoiceContext.TriggerOrder(ids, List.of()),
                    java.util.stream.IntStream.range(0, ids.size()).mapToObj(index ->
                            (index + 1) + ": " + triggerOrderLabel(batch.get(index))).toList(),
                    "Choose the trigger to put on the stack first (it will resolve last)."));
            return true;
        }
        return false;
    }

    /**
     * Releases the game's closed rules event batches and lets a player arrange the cards put into their graveyard at the
     * same time, where the order can matter (CR 404.3), before a player receives priority.
     *
     * @return true when an arrangement prompt was opened
     */
    public boolean beginGraveyardArrangement(GameData gameData) {
        if (gameData.isMidResolution() || gameData.interaction.isAwaitingInput()
                || gameData.hasPendingInteractionBesidesTriggers() || !gameData.pendingMayAbilities.isEmpty()) {
            return false;
        }
        gameData.drainRulesEvents();
        return graveyardArrangementService.beginNextArrangement(gameData);
    }

    /**
     * CR 603.3b: triggers that went on the stack together are put there in APNAP order, so the active
     * player's go first (resolving last). The sort is stable, so each controller's own triggers keep
     * the order they were collected in until that player orders them. What triggered on another ability triggering
     * stays above them all until its part of the batch, and what triggered while they were put there for the next batch. They go above a spell cast, or an object copied,
     * during the resolution they triggered in: it was put on the stack at once, they only now (CR 603.3).
     */
    private static void putNewTriggersInApnapOrder(GameData gameData) {
        List<UUID> order = apnapOrder(gameData);
        synchronized (gameData.stack) {
            int size = gameData.stack.size();
            int start = size;
            while (start > 0 && (gameData.stack.get(start - 1).isUnorderedTrigger()
                    || gameData.stack.get(start - 1).isPutDuringResolution())) {
                start--;
            }
            List<StackEntry> sorted = new ArrayList<>(gameData.stack.subList(start, size));
            sorted.forEach(entry -> entry.setPutDuringResolution(false));
            if (sorted.size() < 2) {
                return;
            }
            sorted.sort(java.util.Comparator.comparingInt(entry -> {
                if (!entry.isUnorderedTrigger()) {
                    return -1;
                }
                if (!entry.isInTriggerBatch()) {
                    return entry.isTriggeredByAbilityTriggering() ? order.size() + 1 : order.size() + 2;
                }
                int index = order.indexOf(entry.getControllerId());
                return index < 0 ? order.size() : index;
            }));
            for (int i = 0; i < sorted.size(); i++) {
                gameData.stack.set(start + i, sorted.get(i));
            }
        }
    }

    /** Marks every triggered ability already on the stack as ordered, once a player has had priority. */
    public static void markTriggersOrdered(GameData gameData) {
        gameData.stack.stream().filter(StackEntry::isUnorderedTrigger)
                .forEach(entry -> entry.setTriggerOrderChosen(true));
    }

    private static boolean isOfBatch(StackEntry entry) {
        return entry.isInTriggerBatch() && entry.isUnorderedTrigger();
    }

    /** Triggers whose order can't matter: the same ability of the same source with the same choices. */
    private static boolean equivalentTriggers(StackEntry first, StackEntry other) {
        return java.util.Objects.equals(first.getSourcePermanentId(), other.getSourcePermanentId())
                && first.getCard() != null && other.getCard() != null
                && first.getCard().getId().equals(other.getCard().getId())
                && first.getEffectsToResolve().equals(other.getEffectsToResolve())
                && java.util.Objects.equals(first.getTargetId(), other.getTargetId())
                && java.util.Objects.equals(first.getTargetIds(), other.getTargetIds())
                && java.util.Objects.equals(first.getTriggeringCardId(), other.getTriggeringCardId())
                && first.getXValue() == other.getXValue()
                && sameTriggeringAbility(first, other);
    }

    /** Whether two abilities that triggered on another ability triggering are about the same one ("that ability"). */
    private static boolean sameTriggeringAbility(StackEntry first, StackEntry other) {
        if (!first.isTriggeredByAbilityTriggering() || first.getTriggeringSpellSnapshot() == null
                || other.getTriggeringSpellSnapshot() == null) {
            return true;
        }
        return first.getTriggeringSpellSnapshot().getTargetableId()
                .equals(other.getTriggeringSpellSnapshot().getTargetableId());
    }

    /** The players in turn order from the active player on (CR 101.4). */
    public static List<UUID> apnapOrder(GameData gameData) {
        List<UUID> ordered = new ArrayList<>(gameData.orderedPlayerIds);
        int activeIndex = ordered.indexOf(gameData.activePlayerId);
        if (activeIndex <= 0) {
            return ordered;
        }
        List<UUID> rotated = new ArrayList<>(ordered.subList(activeIndex, ordered.size()));
        rotated.addAll(ordered.subList(0, activeIndex));
        return rotated;
    }

    public static String triggerOrderLabel(StackEntry entry) {
        if (entry.getEffectsToResolve().stream().anyMatch(effect ->
                effect instanceof com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect sacrifice
                        && sacrifice.sacrificesSource())) {
            return entry.getCard().getName() + " - sacrifice this creature";
        }
        if (entry.getEffectsToResolve().size() == 1
                && entry.getEffectsToResolve().getFirst()
                instanceof com.github.laxika.magicalvibes.model.effect.BoostEffect boost
                && boost.amountsRead() == com.github.laxika.magicalvibes.model.effect.BoostEffect.AmountsRead.SOURCE
                && boost.subject().declaresTarget()
                && !boost.targetsPermanent()
                && !boost.isMassBoost()
                && boost.powerBoost() instanceof com.github.laxika.magicalvibes.model.amount.Fixed power
                && boost.toughnessBoost() instanceof com.github.laxika.magicalvibes.model.amount.Fixed toughness) {
            return entry.getCard().getName() + " - target creature gets "
                    + (power.value() >= 0 ? "+" : "") + power.value() + "/"
                    + (toughness.value() >= 0 ? "+" : "") + toughness.value();
        }
        List<CardEffect> resolving = entry.getEffectsToResolve().size() == 1
                && entry.getEffectsToResolve().getFirst() instanceof MayEffect may
                ? List.of(may.wrapped()) : entry.getEffectsToResolve();
        // A "whenever you cast a [color] spell" ability, told apart by its color: the effects its collector put on the
        // stack.
        for (TriggeredAbility ability : entry.getCard().getTriggeredAbilities()) {
            for (TriggerCondition condition : ability.conditions()) {
                if (!(condition.trigger() instanceof SpellTrigger spell) || spell.filter() == null
                        || !spell.unfiltered().equals(Triggers.youCastSpell())
                        || !condition.zones().functionsIn(Zone.BATTLEFIELD)
                        || !(spell.filter().spell() instanceof com.github.laxika.magicalvibes.model.filter.CardColorPredicate color)) {
                    continue;
                }
                List<CardEffect> effects = CastAbility.of(ability, spell.filter()).effects();
                if (effects.equals(entry.getEffectsToResolve()) || effects.equals(resolving)) {
                    return entry.getDescription() + " — cast a "
                            + color.color().name().toLowerCase(java.util.Locale.ROOT) + " spell";
                }
            }
        }
        return entry.getDescription();
    }

    public void processNextSagaChapterTarget(GameData gameData) {
        PermanentChoiceContext.SagaChapterTarget first =
                gameData.peekPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class);
        if (first != null && !first.targetGroups().isEmpty()) {
            processNextSagaChapterMultiTarget(gameData);
            return;
        }

        if (gameData.hasPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class)) {
            PermanentChoiceContext.SagaChapterTarget pending = gameData.peekPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class);
            if (!pending.targetGroups().isEmpty()) {
                processNextSagaChapterMultiTarget(gameData);
                return;
            }

            // Collect valid permanent targets, applying any saga target filter
            List<UUID> validPermanentTargets = gameQueryService.choosablePermanentIds(gameData,
                    collectSagaChapterTargets(gameData, pending));

            gameData.pollPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class);

            if (validPermanentTargets.isEmpty() && sagaChapterTargetRequired(pending)) {
                // CR 603.3d: a required target with no legal choice means the ability is removed from the
                // stack, so the Saga (already at its final chapter) is sacrificed right away.
                gameLogService.append(gameData, GameLog.cardThen(pending.sourceCard(),
                        "'s chapter " + pending.chapterName() + " has no valid targets and is removed from the stack."));
                log.info("Game {} - {} chapter {} has no legal target for its required target, removed",
                        gameData.id, pending.sourceCard().getName(), pending.chapterName());
                return;
            }
            if (validPermanentTargets.isEmpty()) {
                // "Up to one" with no legal target: the ability goes on the stack with none chosen.
                triggeredAbilityStackService.finishParked(gameData, pending.triggerRecord(),
                        entry -> entry.setNonTargeting(false));
                gameLogService.append(gameData, GameLog.cardThen(pending.sourceCard(),
                        "'s chapter " + pending.chapterName() + " has no valid targets."));
                log.info("Game {} - {} chapter {} no valid targets, pushed with null target",
                        gameData.id, pending.sourceCard().getName(), pending.chapterName());
                return;
            }

            // "Up to one" — add controller player ID as a "skip" option
            var counterDistribution = sagaChapterCounterDistributionSupport
                    .findFixedDistribution(pending.effects());
            if (counterDistribution.isPresent()) {
                int maxTargets = Math.min(counterDistribution.get().total(), validPermanentTargets.size());
                playerInputService.beginMultiPermanentChoice(
                        gameData,
                        pending.controllerId(),
                        validPermanentTargets,
                        maxTargets,
                        new com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext
                                .SagaChapterCounterDistribution(
                                pending.sourceCard(), pending.controllerId(), pending.effects(),
                                pending.sourcePermanentId(), pending.chapterName(),
                                counterDistribution.get().counterType(), counterDistribution.get().total(),
                                pending.triggerRecord()),
                        pending.sourceCard().getName() + "'s chapter " + pending.chapterName()
                                + " — Choose one, two, or three target creatures.");

                gameLogService.append(gameData, GameLog.cardThen(pending.sourceCard(),
                        "'s chapter " + pending.chapterName() + " - choose creatures for counter distribution."));
                log.info("Game {} - {} chapter {} awaiting counter distribution targets",
                        gameData.id, pending.sourceCard().getName(), pending.chapterName());
                return;
            }

            List<UUID> allChoices = new ArrayList<>(validPermanentTargets);
            boolean targetRequired = sagaChapterTargetRequired(pending);
            List<UUID> playerChoices = targetRequired ? List.of() : List.of(pending.controllerId());
            boolean creaturesOnly = sagaChapterTargetsCreaturesOnly(pending);
            String targetDescription = creaturesOnly ? "target creature" : "target permanent";

            playerInputService.beginAnyTargetChoice(gameData, pending.controllerId(), allChoices, playerChoices,
                    pending,
                    pending.sourceCard().getName() + "'s chapter " + pending.chapterName()
                            + " — Choose " + targetDescription + (targetRequired ? "." : ", or yourself to skip."));

            gameLogService.append(gameData, GameLog.cardThen(pending.sourceCard(),
                    "'s chapter " + pending.chapterName() + " - choose " + targetDescription + "."));
            log.info("Game {} - {} chapter {} awaiting target selection", gameData.id, pending.sourceCard().getName(), pending.chapterName());
            return;
        }
    }

    public void processNextSagaChapterPlayerTarget(GameData gameData) {
        if (gameData.hasPendingInteraction(PermanentChoiceContext.SagaChapterPlayerTarget.class)) {
            PermanentChoiceContext.SagaChapterPlayerTarget pending =
                    gameData.peekPendingInteraction(PermanentChoiceContext.SagaChapterPlayerTarget.class);
            List<UUID> validPlayerTargets = collectSagaChapterPlayerTargets(gameData, pending);
            gameData.pollPendingInteraction(PermanentChoiceContext.SagaChapterPlayerTarget.class);

            if (validPlayerTargets.isEmpty()) {
                gameLogService.append(gameData, GameLog.cardThen(pending.sourceCard(),
                        "'s chapter " + pending.chapterName() + " has no valid player targets."));
                return;
            }

            playerInputService.beginPlayerChoice(gameData, pending.controllerId(), validPlayerTargets,
                    pending,
                    pending.sourceCard().getName() + "'s chapter " + pending.chapterName()
                            + " - Choose target opponent.");
            gameLogService.append(gameData, GameLog.cardThen(pending.sourceCard(),
                    "'s chapter " + pending.chapterName() + " - choose target opponent."));
            log.info("Game {} - {} chapter {} awaiting player target selection",
                    gameData.id, pending.sourceCard().getName(), pending.chapterName());
            return;
        }
    }

    private List<UUID> collectSagaChapterPlayerTargets(
            GameData gameData, PermanentChoiceContext.SagaChapterPlayerTarget pending) {
        boolean opponentOnly = !pending.effects().isEmpty()
                && pending.effects().stream().allMatch(e -> e.targetPlayerRelation() == PlayerRelation.OPPONENT);
        boolean selfOnly = !pending.effects().isEmpty()
                && pending.effects().stream().allMatch(e -> e.targetPlayerRelation() == PlayerRelation.SELF);

        TargetSource targeting = targetabilityService.triggeredAbility(gameData, pending.sourceCard(),
                pending.sourcePermanentId(), pending.controllerId(), pending.effects(), null);
        List<UUID> validTargets = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (opponentOnly && playerId.equals(pending.controllerId())) {
                continue;
            }
            if (selfOnly && !playerId.equals(pending.controllerId())) {
                continue;
            }
            boolean matchesFilters = pending.targetFilters().stream()
                    .filter(PlayerPredicateTargetFilter.class::isInstance)
                    .map(PlayerPredicateTargetFilter.class::cast)
                    .allMatch(filter -> targetLegalityService.matchesPlayerPredicate(
                            gameData, pending.controllerId(), playerId, filter.predicate()));
            if (!matchesFilters) {
                continue;
            }
            if (targetabilityService.playerReason(gameData, playerId, targeting).isPresent()) {
                continue;
            }
            validTargets.add(playerId);
        }
        return validTargets;
    }

    private void processNextSagaChapterMultiTarget(GameData gameData) {
        if (gameData.hasPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class)) {
            PermanentChoiceContext.SagaChapterTarget pending =
                    gameData.peekPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class);
            if (pending.targetGroups().isEmpty()) {
                processNextSagaChapterTarget(gameData);
                return;
            }

            int groupIndex = pending.currentGroupIndex();
            if (groupIndex >= pending.targetGroups().size()) {
                gameData.pollPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class);
                // Every group chosen: the ability goes on the stack with its targets, each judged by its group's
                // filter as it resolves.
                List<TargetFilter> groupFilters = null;
                if (pending.targetGroups().size() == 1) {
                    groupFilters = java.util.Collections.nCopies(
                            pending.chosenTargetsSoFar().size(), pending.targetGroups().getFirst().filter());
                } else if (pending.completedGroupTargetCounts().size() == pending.targetGroups().size()) {
                    List<TargetFilter> filters = new ArrayList<>();
                    for (int g = 0; g < pending.targetGroups().size(); g++) {
                        TargetFilter filter = pending.targetGroups().get(g).filter();
                        for (int k = 0; k < pending.completedGroupTargetCounts().get(g); k++) {
                            filters.add(filter);
                        }
                    }
                    if (filters.size() == pending.chosenTargetsSoFar().size()) {
                        groupFilters = filters;
                    }
                }
                List<TargetFilter> chosenFilters = groupFilters;
                triggeredAbilityStackService.finishParked(gameData, pending.triggerRecord(), entry -> {
                    entry.setNonTargeting(false);
                    entry.chooseTargetIds(new ArrayList<>(pending.chosenTargetsSoFar()));
                    if (chosenFilters != null) {
                        entry.setTargetFilters(chosenFilters);
                    }
                });
                return;
            }

            SagaChapterTargetGroup group = pending.targetGroups().get(groupIndex);
            List<UUID> validTargets = gameQueryService.choosablePermanentIds(gameData,
                    collectSagaChapterTargetGroup(gameData, pending, group));
            if (validTargets.isEmpty()) {
                gameData.pollPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class);
                if (group.minTargets() > 0) {
                    gameLogService.append(gameData, GameLog.cardThen(pending.sourceCard(),
                            "'s chapter " + pending.chapterName() + " has no valid targets."));
                    return;
                }
                gameData.queueInteractionFirst(pending.withProgress(pending.chosenTargetsSoFar(), groupIndex + 1,
                        pending.closeCurrentGroup(pending.chosenTargetsSoFar().size())));
                return;
            }

            if (group.filter() instanceof PlayerPredicateTargetFilter) {
                int maxTargets = Math.min(group.maxTargets(), validTargets.size());
                gameData.pollPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class);
                playerInputService.beginMultiPermanentOrPlayerChoice(
                        gameData, pending.controllerId(), List.of(), validTargets, maxTargets,
                        new com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext
                                .SagaChapterTargetSelection(
                                pending.sourceCard(), pending.controllerId(), pending.effects(),
                                pending.sourcePermanentId(), pending.chapterName(), group.minTargets(),
                                pending.triggerRecord()),
                        pending.sourceCard().getName() + "'s chapter " + pending.chapterName()
                                + " - Choose any number of target players.");
                return;
            }

            if (group.filter() instanceof AnyTargetPredicateTargetFilter) {
                List<UUID> permanentTargets = validTargets.stream()
                        .filter(id -> !gameData.playerIds.contains(id))
                        .toList();
                List<UUID> playerTargets = validTargets.stream()
                        .filter(gameData.playerIds::contains)
                        .toList();
                playerInputService.beginAnyTargetChoice(
                        gameData, pending.controllerId(), permanentTargets, playerTargets, pending,
                        pending.sourceCard().getName() + "'s chapter " + pending.chapterName()
                                + " - Choose target " + (groupIndex + 1) + ".");
                return;
            }

            boolean onePerControllerIfAble = pending.sourceCard().getMultiTargetConstraint()
                    == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE;
            boolean canSkip = !onePerControllerIfAble && (group.minTargets() == 0
                    || (pending.targetGroups().size() == 1
                    && pending.chosenTargetsSoFar().size() >= group.minTargets()));
            List<UUID> skipChoice = canSkip
                    ? List.of(pending.controllerId()) : List.of();
            playerInputService.beginAnyTargetChoice(gameData, pending.controllerId(), validTargets, skipChoice, pending,
                    pending.sourceCard().getName() + "'s chapter " + pending.chapterName()
                            + " - Choose target " + (groupIndex + 1) + ".");
            return;
        }
    }

    /**
     * Collects valid permanent targets for a saga chapter, applying any target predicate
     * declared by the chapter's effects and any chapter-level target filters.
     */
    private List<UUID> collectSagaChapterTargets(GameData gameData,
                                                  PermanentChoiceContext.SagaChapterTarget pending) {
        // Extract target predicate from the first targeting effect that declares one
        PermanentPredicate targetPredicate = pending.effects().stream()
                .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                        && EffectResolution.targetPredicateOf(e) != null)
                .map(EffectResolution::targetPredicateOf)
                .findFirst().orElse(null);

        // Also check for chapter-level target filters (e.g. "creature an opponent controls")
        Set<TargetFilter> chapterFilters = pending.targetFilters();
        boolean hasChapterFilters = chapterFilters != null && !chapterFilters.isEmpty();

        FilterContext filterContext = (targetPredicate != null || hasChapterFilters)
                ? FilterContext.of(gameData)
                        .withSourceCardId(pending.sourceCard().getId())
                        .withSourceControllerId(pending.controllerId())
                : null;

        boolean creaturesOnly = targetPredicate == null && !hasChapterFilters;
        TargetSource targeting = targetabilityService.triggeredAbility(gameData, pending.sourceCard(),
                pending.sourcePermanentId(), pending.controllerId(), pending.effects(),
                hasChapterFilters && chapterFilters.size() == 1 ? chapterFilters.iterator().next() : null);
        List<UUID> validPermanentTargets = new ArrayList<>();
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent p : battlefield) {
                if (creaturesOnly && !gameQueryService.isCreature(gameData, p)) continue;
                if (targetPredicate != null
                        && !predicateEvaluationService.matchesPermanentPredicate(p, targetPredicate, filterContext)) {
                    continue;
                }
                if (hasChapterFilters
                        && !predicateEvaluationService.matchesFilters(p, chapterFilters, filterContext)) {
                    continue;
                }
                if (targetabilityService.reason(gameData, p, targeting).isPresent()) {
                    continue;
                }
                validPermanentTargets.add(p.getId());
            }
        }
        return validPermanentTargets;
    }

    private boolean sagaChapterTargetRequired(PermanentChoiceContext.SagaChapterTarget pending) {
        int chapter = switch (pending.chapterName()) {
            case "I" -> 1;
            case "II" -> 2;
            case "III" -> 3;
            case "IV" -> 4;
            case "V" -> 5;
            case "VI" -> 6;
            default -> 0;
        };
        return pending.sourceCard().isSagaChapterTargetRequired(chapter);
    }

    private boolean sagaChapterTargetsCreaturesOnly(PermanentChoiceContext.SagaChapterTarget pending) {
        return pending.effects().stream()
                .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                .map(EffectResolution::targetPredicateOf)
                .allMatch(java.util.Objects::isNull);
    }

    /**
     * The card's per-controller constraint describes a single "for each player, up to one target" phrase, so it
     * only applies to chapters with one target group. Chapters with several groups (such as "target Mutant fights
     * target creature named Fenric") target each group independently.
     */
    private static MultiTargetConstraint sagaChapterPerControllerConstraint(PermanentChoiceContext.SagaChapterTarget pending) {
        return pending.targetGroups().size() == 1 ? pending.sourceCard().getMultiTargetConstraint() : null;
    }

    private List<UUID> collectSagaChapterTargetGroup(GameData gameData,
                                                      PermanentChoiceContext.SagaChapterTarget pending,
                                                      SagaChapterTargetGroup group) {
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(pending.sourceCard().getId())
                .withSourceControllerId(pending.controllerId());
        TargetSource targeting = targetabilityService.triggeredAbility(gameData, pending.sourceCard(),
                pending.sourcePermanentId(), pending.controllerId(), pending.effects(), group.filter());
        List<UUID> validTargets = new ArrayList<>();
        if (group.filter() instanceof PlayerPredicateTargetFilter playerFilter) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (pending.chosenTargetsSoFar().contains(playerId)) {
                    continue;
                }
                if (sagaChapterPerControllerConstraint(pending) == MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                        && sagaChapterTargetControllerAlreadyChosen(
                        pending.chosenTargetsSoFar(), playerId, gameData)) {
                    continue;
                }
                if (targetLegalityService.matchesPlayerPredicate(
                        gameData, pending.controllerId(), playerId, playerFilter.predicate())
                        && targetabilityService.playerReason(gameData, playerId, targeting).isEmpty()) {
                    validTargets.add(playerId);
                }
            }
            return validTargets;
        }

        if (group.filter() instanceof AnyTargetPredicateTargetFilter anyFilter) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (!pending.chosenTargetsSoFar().contains(playerId)
                        && targetLegalityService.matchesPlayerPredicate(
                        gameData, pending.controllerId(), playerId, anyFilter.playerPredicate())
                        && targetabilityService.playerReason(gameData, playerId, targeting).isEmpty()) {
                    validTargets.add(playerId);
                }
            }
            for (UUID pid : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
                if (battlefield == null) {
                    continue;
                }
                for (Permanent permanent : battlefield) {
                    if (!pending.chosenTargetsSoFar().contains(permanent.getId())
                            && predicateEvaluationService.matchesPermanentPredicate(
                            permanent, anyFilter.permanentPredicate(), filterContext)
                            && targetabilityService.reason(gameData, permanent, targeting).isEmpty()) {
                        validTargets.add(permanent.getId());
                    }
                }
            }
            return validTargets;
        }

        MultiTargetConstraint perControllerConstraint = sagaChapterPerControllerConstraint(pending);
        Set<UUID> chosenControllers = perControllerConstraint == MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                || perControllerConstraint == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE
                ? pending.chosenTargetsSoFar().stream()
                .map(id -> gameQueryService.findPermanentController(gameData, id))
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet())
                : Set.of();
        List<Permanent> sharedTypeReference = pending.sourceCard().getMultiTargetConstraint()
                == MultiTargetConstraint.SHARE_CARD_TYPE
                ? pending.chosenTargetsSoFar().stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .toList()
                : List.of();

        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (pending.chosenTargetsSoFar().contains(permanent.getId())) {
                    continue;
                }
                if (chosenControllers.contains(pid)) {
                    continue;
                }
                if (!sharedTypeReference.isEmpty() && sharedTypeReference.stream()
                        .noneMatch(sel -> gameQueryService.sharesCardType(gameData, sel, permanent))) {
                    continue;
                }
                if (group.filter() == null && !gameQueryService.isCreature(gameData, permanent)) {
                    continue;
                }
                if (group.filter() != null
                        && !predicateEvaluationService.matchesFilters(permanent, Set.of(group.filter()), filterContext)) {
                    continue;
                }
                if (targetabilityService.reason(gameData, permanent, targeting).isPresent()) {
                    continue;
                }
                if (group.maxTotalManaValue() < Integer.MAX_VALUE
                        && sagaChapterTargetManaValue(gameData, pending) + gameQueryService.getPermanentManaValue(gameData, permanent)
                        > group.maxTotalManaValue()) {
                    continue;
                }
                validTargets.add(permanent.getId());
            }
        }
        return validTargets;
    }

    private boolean sagaChapterTargetControllerAlreadyChosen(List<UUID> chosenTargets,
                                                               UUID controllerId,
                                                               GameData gameData) {
        for (UUID chosenTarget : chosenTargets) {
            UUID chosenController = gameData.playerIdToName.containsKey(chosenTarget)
                    ? chosenTarget
                    : gameQueryService.findPermanentController(gameData, chosenTarget);
            if (controllerId.equals(chosenController)) {
                return true;
            }
        }
        return false;
    }

    private int sagaChapterTargetManaValue(GameData gameData,
                                            PermanentChoiceContext.SagaChapterTarget pending) {
        return pending.chosenTargetsSoFar().stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .mapToInt(permanent -> gameQueryService.getPermanentManaValue(gameData, permanent))
                .sum();
    }
}
