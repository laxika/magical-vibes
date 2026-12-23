package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerOtherThanTriggeringPermanentControllerEffect;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Shared helper for collecting the list of valid UUIDs that can be chosen as the target of a
 * pending triggered ability. Centralises the logic that was previously duplicated across
 * {@code TriggeredAbilityQueueService.processNextDeathTriggerTarget},
 * {@code TriggeredAbilityQueueService.processNextAttackTriggerTarget}, and
 * {@code StepTriggerService.processNextEndStepTriggerTarget}.
 *
 * <p>By going through a single method we guarantee that trigger-slot–specific quirks (such as
 * {@link PlayerRelationPredicate} restricting targets to opponents only) are honoured consistently
 * across every slot that offers targets via the {@code pendingXxxTriggerTargets} queues.
 */
@Service
public class TriggerTargetCollector {

    /** Checks required graveyard and exile targets before a triggered mode can be selected. */
    public boolean hasLegalModeTargets(GameData gameData,
            com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.ChooseOneOption option,
            UUID controllerId, Card sourceCard) {
        if (option.targetFilters() != null) {
            return hasLegalTargetForEachFilter(gameData, option, controllerId, sourceCard, Options.END_STEP, null, null);
        }
        if (option.minTargets() == 0) return true;
        if (!hasLegalGraveyardTarget(gameData, option.targetFilter(), controllerId, sourceCard)) return false;
        List<CardEffect> exileEffects = option.effectsForSelection().stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD)).toList();
        if (!exileEffects.isEmpty() && collect(gameData, exileEffects, option.targetFilter(),
                controllerId, sourceCard, Options.END_STEP).validTargets().isEmpty()) {
            return false;
        }
        if (!hasLegalSpellTarget(gameData, option, controllerId)) return false;
        List<CardEffect> permanentEffects = option.effectsForSelection().stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)).toList();
        return permanentEffects.isEmpty() || !collect(gameData, permanentEffects, option.targetFilter(),
                controllerId, sourceCard, Options.END_STEP).validTargets().isEmpty();
    }

    /**
     * Whether each target of a mode with one filter per target ("target Bear you control fights target creature you
     * don't control", Ayula, Queen Among Bears) has a legal object, so the mode can be chosen (CR 603.3c, 700.2b). As
     * the targets are then chosen, the effect at a filter's position names that filter's target when it targets at all,
     * and the mode's effects together name any other.
     */
    public boolean hasLegalTargetForEachFilter(GameData gameData,
            com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.ChooseOneOption option, UUID controllerId,
            Card sourceCard, Options options, Permanent source, UUID defendingPlayerId) {
        List<TargetFilter> filters = option.targetFilters();
        for (int i = 0; i < filters.size(); i++) {
            TargetFilter filter = filters.get(i);
            if (filter instanceof com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter) {
                if (!hasLegalGraveyardTarget(gameData, filter, controllerId, sourceCard)) {
                    return false;
                }
                continue;
            }
            List<CardEffect> effects = i < option.effects().size()
                    && option.effects().get(i).targetSpec().declaredTarget() != null
                    ? List.of(option.effects().get(i)) : option.effects();
            if (collect(gameData, effects, filter, controllerId, sourceCard, options, source, defendingPlayerId)
                    .validTargets().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether a mode of a triggered modal ability that targets a spell ("return target spell you don't control",
     * Hullbreaker Horror) has a legal target on the stack, so it can be chosen as the ability goes on the stack
     * (CR 603.3c): a spell matching the mode's stack filter ({@link #spellTargetFilter}), or a spell or ability for a
     * filter that admits abilities; {@code true} for a mode that targets no spell.
     */
    public boolean hasLegalSpellTarget(GameData gameData,
            com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.ChooseOneOption option, UUID controllerId) {
        if (option.minTargets() == 0
                || option.effectsForSelection().stream().noneMatch(EffectResolution::targetsSpellOnStack)) {
            return true;
        }
        StackEntryPredicate filter = spellTargetFilter(option);
        boolean includeAbilities = filter != null && predicateContainsHasTarget(filter);
        return gameData.stack.stream().anyMatch(entry -> {
            boolean ability = entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                    || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY;
            return (!ability || includeAbilities) && (filter == null
                    || targetLegalityService.matchesStackEntryPredicate(gameData, entry, filter, controllerId));
        });
    }

    /** The stack filter of a modal ability's mode that targets a spell, or {@code null} when it declares none. */
    public static StackEntryPredicate spellTargetFilter(
            com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.ChooseOneOption option) {
        return option.targetFilter() instanceof StackEntryPredicateTargetFilter stackFilter
                ? stackFilter.predicate() : null;
    }

    /** Whether a modal graveyard target restriction currently has a legal card to select. */
    public boolean hasLegalGraveyardTarget(GameData gameData, TargetFilter filter,
                                           UUID controllerId, Card sourceCard) {
        if (!(filter instanceof com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter graveyard)) {
            return true;
        }
        return graveyard.scope().graveyardOwners(gameData.orderedPlayerIds, controllerId).stream()
                .anyMatch(ownerId -> gameQueryService.targetableGraveyardCards(gameData, ownerId, controllerId).stream()
                        .anyMatch(card -> predicateEvaluationService.matchesCardPredicate(
                                card, graveyard.predicate(), sourceCard.getId(), gameData, controllerId)));
    }

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetLegalityService targetLegalityService;
    private final TargetValidationService targetValidationService;

    @Autowired
    public TriggerTargetCollector(GameQueryService gameQueryService,
                                  PredicateEvaluationService predicateEvaluationService,
                                  TargetLegalityService targetLegalityService,
                                  TargetValidationService targetValidationService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.targetLegalityService = targetLegalityService;
        this.targetValidationService = targetValidationService;
    }

    public TriggerTargetCollector(GameQueryService gameQueryService,
                                  PredicateEvaluationService predicateEvaluationService,
                                  TargetLegalityService targetLegalityService) {
        this(gameQueryService, predicateEvaluationService, targetLegalityService, null);
    }

    /**
     * Result of a target-collection pass.
     *
     * @param validTargets      the UUIDs (player ids and/or permanent ids) the controller may pick.
     * @param canTargetPlayers  whether any effect in the trigger supports targeting a player.
     * @param canTargetPermanents whether any effect in the trigger supports targeting a permanent.
     * @param opponentOnly      {@code true} when the effect's target filter is a
     *                          {@link PlayerPredicateTargetFilter} with a
     *                          {@link PlayerRelationPredicate} of {@link PlayerRelation#OPPONENT}.
     *                          Useful for log/prompt wording.
     */
    public record Result(List<UUID> validTargets,
                         boolean canTargetPlayers,
                         boolean canTargetPermanents,
                         boolean canTargetExiledCards,
                         List<UUID> validGraveyardCardIds,
                         boolean opponentOnly) {
    }

    /**
     * Options controlling trigger-slot–specific differences. Use the predefined constants:
     * {@link #DEATH}, {@link #DELAYED_DEATH}, {@link #ATTACK}, {@link #END_STEP},
     * {@link #UPKEEP}, {@link #DAY_NIGHT}.
     *
     * @param creaturesOnly            when {@code true}, permanent candidates are restricted to
     *                                 creatures. Used by death triggers such as Black Cat.
     * @param supportControlledFilter  when {@code true}, a target filter of type
     *                                 {@link ControlledPermanentPredicateTargetFilter} is consulted
     *                                 via {@link com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService#matchesFilters}. Death, attack,
     *                                 and end-step trigger pipelines support this.
     * @param unwrapConditional        when {@code true}, {@link ConditionalEffect} wrappers are
     *                                 unwrapped before inspecting {@code canTarget*} /
     *                                 {@code targetPredicate}. End-step wraps effects in morbid /
     *                                 metalcraft / etc.
     * @param useEffectTargetPredicate when {@code true}, effects' own targeting predicate (read via
     *                                 {@code EffectResolution.targetPredicateOf}) further filters
     *                                 permanent candidates (in addition to the card-level target
     *                                 filter). Used by end-step and death triggers — a death
     *                                 trigger granted by another card (Showstopper's "creatures you
     *                                 control gain 'when this creature dies, it deals 2 damage to
     *                                 target creature an opponent controls'") has no card-level
     *                                 filter to carry its restriction, since the dying creature's
     *                                 card is not the card that granted the ability.
     */
    public record Options(boolean creaturesOnly,
                          boolean supportControlledFilter,
                          boolean unwrapConditional,
                          boolean useEffectTargetPredicate) {

        public static final Options DEATH = new Options(true, true, false, true);
        public static final Options DELAYED_DEATH = new Options(false, true, false, true);
        public static final Options ATTACK = new Options(false, true, false, true);
        public static final Options EXPLOIT = new Options(false, true, false, true);
        public static final Options END_STEP = new Options(false, true, true, true);
        public static final Options UPKEEP = new Options(false, true, true, true);
        public static final Options DAY_NIGHT = new Options(false, true, true, true);
    }

    /**
     * Collects the UUIDs that are valid targets for the given triggered-ability context.
     *
     * @param gameData     current game state.
     * @param effects      the effects of the triggered ability.
     * @param targetFilter the card-level {@link TargetFilter} (may be {@code null}).
     * @param controllerId the controller of the trigger — used for opponent-only filtering.
     * @param sourceCard   the source card (used for {@link FilterContext}).
     * @param options      trigger-slot–specific behaviour toggles.
     * @return the collected {@link Result}; {@link Result#validTargets} may be empty.
     */
    public Result collect(GameData gameData,
                          List<CardEffect> effects,
                          TargetFilter targetFilter,
                          UUID controllerId,
                          Card sourceCard,
                          Options options) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard, options, null);
    }

    /**
     * Collects targets while optionally supplying a permanent that an enter-trigger effect uses
     * as its comparison source. Ordinary trigger targeting leaves this snapshot null.
     */
    public Result collect(GameData gameData,
                          List<CardEffect> effects,
                          TargetFilter targetFilter,
                          UUID controllerId,
                          Card sourceCard,
                          Options options,
                          Permanent sourcePermanentSnapshot) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard, options,
                sourcePermanentSnapshot, null);
    }

    /**
     * Collects targets with the player that was attacked by the trigger's source, when the
     * trigger captured a combat-damage event. This lets defending-player filters use the event's
     * last known combat target after combat state has been cleared.
     */
    public Result collect(GameData gameData,
                          List<CardEffect> effects,
                          TargetFilter targetFilter,
                          UUID controllerId,
                          Card sourceCard,
                          Options options,
                          Permanent sourcePermanentSnapshot,
                          UUID defendingPlayerId) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard, options,
                sourcePermanentSnapshot, defendingPlayerId, null);
    }

    public Result collect(GameData gameData, List<CardEffect> effects, TargetFilter targetFilter,
                          UUID controllerId, Card sourceCard, Options options,
                          Permanent sourcePermanentSnapshot, UUID defendingPlayerId, Integer xValue) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard, options,
                sourcePermanentSnapshot, defendingPlayerId, xValue, null);
    }

    public Result collect(GameData gameData, List<CardEffect> effects, TargetFilter targetFilter,
                          UUID controllerId, Card sourceCard, Options options,
                          Permanent sourcePermanentSnapshot, UUID defendingPlayerId, Integer xValue,
                          UUID triggeringPermanentId) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard, options,
                sourcePermanentSnapshot, defendingPlayerId, xValue, triggeringPermanentId, null);
    }

    /**
     * Collects targets with {@code triggeringPlayerId}, the player the trigger event was about (the player dealt
     * damage), for the filters that read "that player controls" ({@code PermanentControlledByTriggeringPlayerPredicate}).
     */
    public Result collect(GameData gameData, List<CardEffect> effects, TargetFilter targetFilter,
                          UUID controllerId, Card sourceCard, Options options,
                          Permanent sourcePermanentSnapshot, UUID defendingPlayerId, Integer xValue,
                          UUID triggeringPermanentId, UUID triggeringPlayerId) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard, options, sourcePermanentSnapshot,
                defendingPlayerId, xValue, triggeringPermanentId, triggeringPlayerId, null);
    }

    /**
     * Collects targets with {@code triggeringPermanentControllerId}, the controller the trigger event's permanent had
     * as it last existed on the battlefield, for a filter that reads "its controller" once that permanent has left
     * ({@code PermanentControlledByTriggeringPermanentControllerPredicate}: Necrotic Plague).
     */
    public Result collect(GameData gameData, List<CardEffect> effects, TargetFilter targetFilter,
                          UUID controllerId, Card sourceCard, Options options,
                          Permanent sourcePermanentSnapshot, UUID defendingPlayerId, Integer xValue,
                          UUID triggeringPermanentId, UUID triggeringPlayerId, UUID triggeringPermanentControllerId) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard, options, sourcePermanentSnapshot,
                defendingPlayerId, xValue, triggeringPermanentId, triggeringPlayerId, triggeringPermanentControllerId,
                null);
    }

    /**
     * Collects targets with {@code eventValue}, the value the trigger event carries ("that much", "that many"), for
     * a filter that reads it ({@code PermanentManaValueAtMostEventValuePredicate}: "with mana value less than or equal
     * to the excess damage", Unleash the Inferno).
     */
    public Result collect(GameData gameData, List<CardEffect> effects, TargetFilter targetFilter,
                          UUID controllerId, Card sourceCard, Options options,
                          Permanent sourcePermanentSnapshot, UUID defendingPlayerId, Integer xValue,
                          UUID triggeringPermanentId, UUID triggeringPlayerId, UUID triggeringPermanentControllerId,
                          Integer eventValue) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard, options, sourcePermanentSnapshot,
                defendingPlayerId, xValue, triggeringPermanentId, triggeringPlayerId, triggeringPermanentControllerId,
                eventValue, null);
    }

    /**
     * Collects targets with {@code stepResults}, what the steps of the resolution that made the ability did (its
     * record's carried results, CR 603.12), for an exiled-card target "exiled this way" ({@code CardThisWayPredicate}:
     * "choose up to one target creature card exiled this way", Espers to Magicite).
     */
    public Result collect(GameData gameData, List<CardEffect> effects, TargetFilter targetFilter,
                          UUID controllerId, Card sourceCard, Options options,
                          Permanent sourcePermanentSnapshot, UUID defendingPlayerId, Integer xValue,
                          UUID triggeringPermanentId, UUID triggeringPlayerId, UUID triggeringPermanentControllerId,
                          Integer eventValue, ResolutionResults stepResults) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard, options, sourcePermanentSnapshot,
                defendingPlayerId, xValue, triggeringPermanentId, triggeringPlayerId, triggeringPermanentControllerId,
                eventValue, stepResults, null);
    }

    /**
     * Collects targets for an ability the source gained through {@code gainLink} ({@code null}: one of its own), whose
     * target filters read "the chosen player / name / number" as chosen for that ability's linked abilities, and nothing
     * for a gained ability whose choice wasn't gained with it (CR 607.5a).
     */
    public Result collect(GameData gameData, List<CardEffect> effects, TargetFilter targetFilter,
                          UUID controllerId, Card sourceCard, Options options,
                          Permanent sourcePermanentSnapshot, UUID defendingPlayerId, Integer xValue,
                          UUID triggeringPermanentId, UUID triggeringPlayerId, UUID triggeringPermanentControllerId,
                          Integer eventValue, ResolutionResults stepResults, String gainLink) {

        List<CardEffect> unwrappedEffects = effects.stream()
                .map(e -> unwrap(e, options))
                .toList();
        boolean canTargetPlayers = unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PLAYER));
        boolean canTargetPermanents = unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
        boolean canTargetExiledCards = unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD));
        boolean canTargetGraveyardCards = unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));

        // A declared player filter also makes players targetable for an effect that relies on it
        // instead of declaring a target kind of its own (Merfolk Observer's look at "target
        // player's library").
        // A permanent filter that accepts every permanent is only the placeholder an ETB ability
        // gets when its card declares no filter, so it must not rule out a declared player target.
        if (targetFilter instanceof PermanentPredicateTargetFilter permanentFilter
                && !(permanentFilter.predicate() instanceof PermanentTruePredicate)
                || targetFilter instanceof ControlledPermanentPredicateTargetFilter) {
            canTargetPlayers = false;
            canTargetGraveyardCards = false;
        } else if (targetFilter instanceof PlayerPredicateTargetFilter) {
            canTargetPlayers = true;
            canTargetPermanents = false;
            canTargetGraveyardCards = false;
        } else if (targetFilter instanceof StackEntryPredicateTargetFilter) {
            // A stack filter declares a spell or ability target ("target creature or planeswalker spell", Subtlety),
            // which no permanent, player or card in another zone is.
            canTargetPlayers = false;
            canTargetPermanents = false;
            canTargetExiledCards = false;
            canTargetGraveyardCards = false;
        }

        // An effect narrows the player half on its own only when it says so through
        // CardEffect.targetPlayerRelation() (Scalding Tongs' "target opponent or planeswalker").
        // The declared target cannot express it: playerOrPlaneswalker() is shared with "target
        // player or planeswalker" (Goblin Razerunners), where the controller is a legal choice.
        boolean effectsAreOpponentOnly = !unwrappedEffects.isEmpty()
                && unwrappedEffects.stream()
                .allMatch(e -> e.targetPlayerRelation() == PlayerRelation.OPPONENT);
        boolean excludesTriggeringPermanentController = unwrappedEffects.stream()
                .anyMatch(TargetPlayerOtherThanTriggeringPermanentControllerEffect.class::isInstance);
        UUID excludedPlayerId = excludesTriggeringPermanentController && triggeringPermanentId != null
                ? gameQueryService.findPermanentController(gameData, triggeringPermanentId)
                : null;

        boolean opponentOnly = isOpponentRestricted(targetFilter) || effectsAreOpponentOnly;

        List<UUID> validTargets = new ArrayList<>();

        if (canTargetPlayers) {
            if (opponentOnly) {
                for (UUID pid : gameData.orderedPlayerIds) {
                    if (!pid.equals(controllerId)
                            && (excludedPlayerId == null || !excludedPlayerId.equals(pid))
                            && !targetLegalityService.isPlayerUntargetable(
                            gameData, pid, controllerId, sourceCard)) {
                        validTargets.add(pid);
                    }
                }
            } else {
                for (UUID pid : gameData.orderedPlayerIds) {
                    if ((excludedPlayerId == null || !excludedPlayerId.equals(pid))
                            && !targetLegalityService.isPlayerUntargetable(
                            gameData, pid, controllerId, sourceCard)) {
                        validTargets.add(pid);
                    }
                }
            }
        }

        // The player restriction an effect declares for its target ("target opponent" of an effect that names no
        // player relation of its own, Doom Reigns Supreme's reflexive ability).
        List<PlayerPredicate> declaredPlayerRestrictions = unwrappedEffects.stream()
                .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                        && e.targetSpec().declaredTarget() != null)
                .map(e -> e.targetSpec().declaredTarget().leaf(TargetPredicate.Kind.PLAYER))
                .flatMap(java.util.Optional::stream)
                .map(leaf -> ((TargetPredicate.Players) leaf).inner())
                .filter(java.util.Objects::nonNull)
                .toList();
        if (!declaredPlayerRestrictions.isEmpty()) {
            validTargets.removeIf(id -> gameData.playerIds.contains(id) && declaredPlayerRestrictions.stream()
                    .anyMatch(restriction -> !targetLegalityService.matchesPlayerPredicate(gameData, controllerId,
                            id, restriction, sourcePermanentSnapshot == null ? null : sourcePermanentSnapshot.getId(),
                            triggeringPlayerId, gainLink)));
        }

        if (canTargetPermanents) {
            FilterContext filterCtx = targetFilter != null
                    ? new FilterContext(gameData, sourceCard.getId(), controllerId, xValue, sourcePermanentSnapshot)
                    .withSourcePermanentId(sourcePermanentSnapshot == null
                            ? null : sourcePermanentSnapshot.getId())
                    .withDefendingPlayerId(defendingPlayerId)
                    .withTriggeringPermanentId(triggeringPermanentId)
                    .withTriggeringPermanentControllerId(triggeringPermanentControllerId)
                    .withTriggeringPlayerId(triggeringPlayerId)
                    .withEventValue(eventValue)
                    .withGainLink(gainLink)
                    : null;

            PermanentPredicate effectPredicate = null;
            FilterContext effectFilterCtx = null;
            if (options.useEffectTargetPredicate()) {
                List<CardEffect> targetingEffects = effects.stream()
                        .map(e -> unwrap(e, options))
                        .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                        .toList();
                effectPredicate = EffectResolution.declaredPermanentRestriction(targetingEffects)
                        .orElse(null);
                if (effectPredicate != null) {
                    effectFilterCtx = new FilterContext(gameData, sourceCard.getId(), controllerId, xValue,
                            sourcePermanentSnapshot)
                            .withSourcePermanentId(sourcePermanentSnapshot == null
                                    ? null : sourcePermanentSnapshot.getId())
                            .withDefendingPlayerId(defendingPlayerId)
                            .withTriggeringPermanentId(triggeringPermanentId)
                            .withTriggeringPermanentControllerId(triggeringPermanentControllerId)
                            .withTriggeringPlayerId(triggeringPlayerId)
                            .withEventValue(eventValue)
                            .withGainLink(gainLink);
                }
            }

            // An explicit PermanentPredicateTargetFilter fully governs which permanents are legal
            // targets, so the death pipeline's default "creatures only" narrowing must not intersect
            // it away (e.g. Fire Snake's "destroy target land"). The permanent side of an
            // AnyTargetPredicateTargetFilter governs in the same way (Scuttling Doom Engine's death
            // trigger reaches planeswalkers, not creatures).
            boolean explicitPermanentFilter = targetFilter instanceof PermanentPredicateTargetFilter
                    || targetFilter instanceof ControlledPermanentPredicateTargetFilter
                    || targetFilter instanceof OwnedPermanentPredicateTargetFilter
                    || targetFilter instanceof AnyTargetPredicateTargetFilter;
            boolean creaturesOnly = options.creaturesOnly() && !explicitPermanentFilter;
            if (effectPredicate != null) {
                creaturesOnly = false;
            }

            // Effects that declare a cross-kind target — CR 115.4's anyTarget() (Flameblast Dragon
            // attack trigger, Form of the Dragon upkeep) or playerOrPlaneswalker() (Scalding Tongs)
            // — restrict the permanent half to the permanent kinds that target admits, never a land
            // or other kind. The restriction is *evaluated* from the declared target rather than
            // re-implemented here, so this path cannot drift from the spell path in
            // ValidTargetService / TargetValidationService, and it is layer-aware (CR 613.1d): a
            // planeswalker a type-replacing effect turned into a land is no longer an any target.
            // An explicit PermanentPredicateTargetFilter fully governs instead (e.g. destroy land).
            List<CardEffect> permanentEffects = effects.stream()
                    .map(e -> unwrap(e, options))
                    .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                    .toList();
            TargetPredicate declaredPermanentTarget = null;
            if (!explicitPermanentFilter && !permanentEffects.isEmpty()) {
                for (TargetPredicate candidate : List.of(TargetPredicates.anyTarget(),
                        TargetPredicates.playerOrPlaneswalker())) {
                    if (permanentEffects.stream().allMatch(e -> e.targetSpec().declares(candidate))) {
                        declaredPermanentTarget = candidate;
                        break;
                    }
                }
            }
            if (declaredPermanentTarget != null) {
                creaturesOnly = false;
            }
            PermanentPredicate declaredTargetRestriction = declaredPermanentTarget != null
                    ? declaredPermanentTarget.permanentRestriction().orElseThrow()
                    : null;
            FilterContext declaredTargetFilterCtx = declaredTargetRestriction != null
                    ? new FilterContext(gameData, sourceCard.getId(), controllerId, xValue, null).withGainLink(gainLink)
                    : null;

            for (UUID pid : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
                if (battlefield == null) continue;
                for (Permanent p : battlefield) {
                    if (creaturesOnly && !gameQueryService.isCreature(gameData, p)) continue;
                    if (gameQueryService.cantBeTargetedByWallOnlySources(gameData, p)
                            && targetLegalityService.sourceCanTargetOnlyWalls(sourceCard, effects, targetFilter)) {
                        continue;
                    }

                    if (declaredTargetRestriction != null && !predicateEvaluationService.matchesPermanentPredicate(
                            p, declaredTargetRestriction, declaredTargetFilterCtx)) {
                        continue;
                    }

                    if (options.supportControlledFilter()
                            && targetFilter instanceof ControlledPermanentPredicateTargetFilter cpf) {
                        if (!predicateEvaluationService.matchesFilters(p, Set.of(cpf), filterCtx)) continue;
                    } else if (targetFilter instanceof OwnedPermanentPredicateTargetFilter opf) {
                        if (!predicateEvaluationService.matchesFilters(p, Set.of(opf), filterCtx)) continue;
                    } else if (targetFilter instanceof PermanentPredicateTargetFilter ppf) {
                        if (!predicateEvaluationService.matchesPermanentPredicate(p, ppf.predicate(), filterCtx)) continue;
                    } else if (targetFilter instanceof AnyTargetPredicateTargetFilter anyFilter) {
                        if (!predicateEvaluationService.matchesPermanentPredicate(
                                p, anyFilter.permanentPredicate(), filterCtx)) continue;
                    }

                    if (effectPredicate != null
                            && !predicateEvaluationService.matchesPermanentPredicate(p, effectPredicate, effectFilterCtx)) {
                        continue;
                    }

                    if (targetValidationService != null
                            && targetValidationService.checkEffectTargets(
                                    effects,
                                    new TargetValidationContext(gameData, p.getId(), Zone.BATTLEFIELD,
                                            sourceCard, xValue == null ? 0 : xValue, controllerId,
                                            sourcePermanentSnapshot,
                                            false,
                                            sourcePermanentSnapshot == null ? null : sourcePermanentSnapshot.getId(),
                                            null, defendingPlayerId, triggeringPermanentId)
                                            .withTriggeringPlayerId(triggeringPlayerId)
                                            .withEventValue(eventValue).withGainLink(gainLink)).isPresent()) {
                        continue;
                    }

                    if (targetLegalityService.checkTriggeredPermanentTargetableReason(
                            gameData, p, sourceCard, controllerId,
                            sourcePermanentSnapshot == null ? null : sourcePermanentSnapshot.getId()).isPresent()) {
                        continue;
                    }
                    validTargets.add(p.getId());
                }
            }
        }

        if (canTargetExiledCards && targetValidationService != null) {
            List<CardEffect> exiledEffects = effects.stream()
                    .map(e -> unwrap(e, options))
                    .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                    .toList();
            for (var exiledEntry : gameData.exiledCards) {
                if (exiledEntry.faceDown()) {
                    continue;
                }
                UUID cardId = exiledEntry.card().getId();
                boolean valid = exiledEffects.stream().anyMatch(effect ->
                        targetValidationService.checkEffectTargets(
                                List.of(effect),
                                new TargetValidationContext(gameData, cardId, Zone.EXILE, sourceCard,
                                        0, controllerId, sourcePermanentSnapshot,
                                        sourcePermanentSnapshot == null ? null : sourcePermanentSnapshot.getId(),
                                        null, defendingPlayerId).withTriggeringPlayerId(triggeringPlayerId)
                                        .withStepResults(stepResults).withGainLink(gainLink))
                                .isEmpty());
                if (valid) {
                    validTargets.add(cardId);
                }
            }
        }

        List<UUID> validGraveyardCardIds = new ArrayList<>();
        if (canTargetGraveyardCards && targetValidationService != null) {
            List<CardEffect> graveyardEffects = effects.stream()
                    .map(e -> unwrap(e, options))
                    .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                    .toList();
            for (List<Card> graveyard : gameData.playerGraveyards.values()) {
                for (Card card : graveyard) {
                    boolean valid = graveyardEffects.stream().anyMatch(effect ->
                            targetValidationService.checkEffectTargets(
                                    List.of(effect),
                                    new TargetValidationContext(gameData, card.getId(), Zone.GRAVEYARD,
                                            sourceCard, 0, controllerId, sourcePermanentSnapshot)
                                            .withGainLink(gainLink)).isEmpty());
                    if (valid) {
                        validGraveyardCardIds.add(card.getId());
                    }
                }
            }
        }

        // A spell on the stack ("return up to one target spell to its owner's hand", Obscura Interceptor), or, under
        // a stack target filter, a spell or ability the filter admits ("counter target spell, activated ability, or
        // triggered ability", Overcharged Amalgam; "counter target creature spell", Silumgar Sorcerer).
        if (targetValidationService != null && unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.SPELL))) {
            List<CardEffect> spellEffects = unwrappedEffects.stream()
                    .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.SPELL))
                    .toList();
            for (StackEntry spell : List.copyOf(gameData.stack)) {
                UUID spellId = spell.getTargetableId();
                if (targetFilter instanceof StackEntryPredicateTargetFilter) {
                    if (targetLegalityService.checkSpellTargetOnStack(gameData, spellId, targetFilter, controllerId,
                            sourcePermanentSnapshot, xValue, null, gainLink).isEmpty()) {
                        validTargets.add(spellId);
                    }
                    continue;
                }
                if (spell.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        || spell.getEntryType() == StackEntryType.ACTIVATED_ABILITY) {
                    continue;
                }
                // The spell an effect declares ("target instant or sorcery spell you control", Naru Meha).
                if (spellEffects.stream().anyMatch(effect -> declaredSpellMatches(gameData, effect, spell,
                        controllerId) && targetValidationService.checkEffectTargets(
                        List.of(effect), new TargetValidationContext(gameData, spellId, Zone.STACK, sourceCard, 0,
                                controllerId, sourcePermanentSnapshot).withGainLink(gainLink)).isEmpty())) {
                    validTargets.add(spellId);
                }
            }
        }

        return new Result(validTargets, canTargetPlayers, canTargetPermanents,
                canTargetExiledCards, validGraveyardCardIds, opponentOnly);
    }

    /** Whether {@code spell} is a spell {@code effect}'s declared spell target admits, judged for {@code controllerId}. */
    private boolean declaredSpellMatches(GameData gameData, CardEffect effect, StackEntry spell, UUID controllerId) {
        TargetPredicate declared = effect.targetSpec().declaredTarget();
        TargetPredicate leaf = declared == null ? null : declared.leaf(TargetPredicate.Kind.SPELL).orElse(null);
        return !(leaf instanceof TargetPredicate.Spells spells)
                || targetLegalityService.matchesStackEntryPredicate(gameData, spell, spells.inner(), controllerId);
    }

    /**
     * Whether the card-level filter restricts player targets to opponents. Both a plain
     * {@link PlayerPredicateTargetFilter} ("target opponent") and the player side of an
     * {@link AnyTargetPredicateTargetFilter} ("target opponent or planeswalker") express this.
     */
    private static boolean isOpponentRestricted(TargetFilter targetFilter) {
        PlayerPredicate playerPredicate = switch (targetFilter) {
            case PlayerPredicateTargetFilter ppf -> ppf.predicate();
            case AnyTargetPredicateTargetFilter anyFilter -> anyFilter.playerPredicate();
            case null, default -> null;
        };
        return playerPredicate instanceof PlayerRelationPredicate prp
                && prp.relation() == PlayerRelation.OPPONENT;
    }

    /**
     * Looks through the wrappers that hide an effect's own targeting from this collector.
     *
     * <p>{@link MayEffect} and {@link UnlessPaysEffect} carry the target restriction on the
     * effective wrapped or else effect, while the target of the ability as a whole is still chosen
     * when the trigger is put on the stack. {@link ConditionalEffect} is unwrapped only for the slots whose
     * {@link Options#unwrapConditional()} says so.
     */
    private static CardEffect unwrap(CardEffect effect, Options options) {
        CardEffect unwrapped = switch (effect) {
            case MayEffect may -> effectiveTargetEffect(may.wrapped(), may.elseEffect(), effect);
            case UnlessPaysEffect unless -> effectiveTargetEffect(unless.ifPaid(), unless.ifNotPaid(), effect);
            default -> effect;
        };
        return options.unwrapConditional() && unwrapped instanceof ConditionalEffect ce ? ce.wrapped() : unwrapped;
    }

    private static CardEffect effectiveTargetEffect(CardEffect wrapped, CardEffect elseEffect,
                                                    CardEffect fallback) {
        if (hasTargetingSpec(wrapped)) {
            return wrapped;
        }
        if (hasTargetingSpec(elseEffect)) {
            return elseEffect;
        }
        return fallback;
    }

    private static boolean hasTargetingSpec(CardEffect effect) {
        return effect != null && !TargetSpec.NONE.equals(effect.targetSpec());
    }

    public static boolean predicateContainsHasTarget(com.github.laxika.magicalvibes.model.filter.StackEntryPredicate predicate) {
        if (predicate instanceof com.github.laxika.magicalvibes.model.filter.StackEntryHasTargetPredicate) {
            return true;
        }
        if (predicate instanceof com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate typeIn) {
            return typeIn.spellTypes().stream().anyMatch(StackEntryType::isAbility);
        }
        if (predicate instanceof com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate allOf) {
            return allOf.predicates().stream().anyMatch(TriggerTargetCollector::predicateContainsHasTarget);
        }
        if (predicate instanceof com.github.laxika.magicalvibes.model.filter.StackEntryAnyOfPredicate anyOf) {
            return anyOf.predicates().stream().anyMatch(TriggerTargetCollector::predicateContainsHasTarget);
        }
        if (predicate instanceof com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate not) {
            return predicateContainsHasTarget(not.predicate());
        }
        return false;
    }
}
