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
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerOtherThanTriggeringPermanentControllerEffect;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.TargetSource;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Collects what a triggered ability may target as it is put on the stack (CR 603.3d), the same for every kind of trigger.
 */
@Service
public class TriggerTargetCollector {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetLegalityService targetLegalityService;
    private final TargetabilityService targetabilityService;
    private final TargetValidationService targetValidationService;

    public TriggerTargetCollector(GameQueryService gameQueryService,
                                  PredicateEvaluationService predicateEvaluationService,
                                  TargetLegalityService targetLegalityService,
                                  TargetabilityService targetabilityService,
                                  TargetValidationService targetValidationService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.targetLegalityService = targetLegalityService;
        this.targetabilityService = targetabilityService;
        this.targetValidationService = targetValidationService;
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

    /** Collects targets for an ability that reads nothing of its trigger event but {@code sourcePermanentSnapshot}. */
    public Result collect(GameData gameData,
                          List<CardEffect> effects,
                          TargetFilter targetFilter,
                          UUID controllerId,
                          Card sourceCard,
                          Permanent sourcePermanentSnapshot) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard,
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
                          Permanent sourcePermanentSnapshot,
                          UUID defendingPlayerId) {
        return collect(gameData, effects, targetFilter, controllerId, sourceCard,
                sourcePermanentSnapshot, defendingPlayerId, null, null, null, null, null, null, null);
    }

    /**
     * Collects the UUIDs that are valid targets for the given triggered-ability context. What the trigger event was
     * about is {@code null} when the filters read nothing of it.
     *
     * @param gameData                current game state.
     * @param effects                 the effects of the triggered ability.
     * @param targetFilter            the card-level {@link TargetFilter} (may be {@code null}).
     * @param controllerId            the controller of the trigger, for whom its filters are judged.
     * @param sourceCard              the source card (used for {@link FilterContext}).
     * @param sourcePermanentSnapshot the source as a permanent, which the filters and effects compare with.
     * @param defendingPlayerId       the player attacked, for the filters that read "defending player" once combat is over.
     * @param xValue                  the ability's X.
     * @param triggeringPermanentId   the permanent the trigger event was about.
     * @param triggeringPlayerId      the player the trigger event was about (the player dealt damage), for "that player
     *                                controls" ({@code PermanentControlledByTriggeringPlayerPredicate}).
     * @param triggeringPermanentControllerId the controller the event's permanent had as it last existed on the
     *                                battlefield, for "its controller" once that permanent has left
     *                                ({@code PermanentControlledByTriggeringPermanentControllerPredicate}: Necrotic
     *                                Plague).
     * @param eventValue              the value the event carries ("that much", "that many"; Unleash the Inferno's "mana
     *                                value less than or equal to the excess damage").
     * @param stepResults             what the steps of the resolution that made the ability did (its record's carried
     *                                results, CR 603.12), for an exiled-card target "exiled this way" (Espers to
     *                                Magicite).
     * @param gainLink                what the source gained the ability through ({@code null}: it is one of its own): its
     *                                filters read "the chosen player / name / number" as chosen for that ability's linked
     *                                abilities, and nothing when the choice wasn't gained with it (CR 607.5a).
     * @return the collected {@link Result}; {@link Result#validTargets} may be empty.
     */
    public Result collect(GameData gameData, List<CardEffect> effects, TargetFilter targetFilter,
                          UUID controllerId, Card sourceCard,
                          Permanent sourcePermanentSnapshot, UUID defendingPlayerId, Integer xValue,
                          UUID triggeringPermanentId, UUID triggeringPlayerId, UUID triggeringPermanentControllerId,
                          Integer eventValue, ResolutionResults stepResults, String gainLink) {

        List<CardEffect> unwrappedEffects = effects.stream()
                .map(TriggerTargetCollector::unwrap)
                .toList();
        boolean canTargetPlayers = unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PLAYER));
        boolean canTargetPermanents = unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
        boolean canTargetExiledCards = unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD));
        boolean canTargetGraveyardCards = unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));

        boolean canTargetSpells = unwrappedEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.SPELL));

        // A declared filter also makes the kind it restricts targetable for an effect that relies on it instead of
        // declaring a target kind of its own (Merfolk Observer's look at "target player's library"), or for a target
        // no effect says itself (the creature another one fights).
        boolean permanentFiltered = targetFilter instanceof PermanentPredicateTargetFilter
                || targetFilter instanceof ControlledPermanentPredicateTargetFilter
                || targetFilter instanceof OwnedPermanentPredicateTargetFilter;
        if (permanentFiltered) {
            canTargetPermanents |= !canTargetSpells;
            canTargetPlayers = false;
            canTargetGraveyardCards = false;
        } else if (effects.isEmpty() && targetFilter instanceof AnyTargetPredicateTargetFilter) {
            canTargetPlayers = true;
            canTargetPermanents = true;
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
        TargetSource targeting = targetabilityService.triggeredAbility(gameData, sourceCard, sourcePermanentSnapshot,
                controllerId, effects, targetFilter);

        if (canTargetPlayers) {
            for (UUID pid : gameData.orderedPlayerIds) {
                if (!(opponentOnly && pid.equals(controllerId))
                        && !pid.equals(excludedPlayerId)
                        && targetabilityService.playerReason(gameData, pid, targeting).isEmpty()) {
                    validTargets.add(pid);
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
            List<CardEffect> targetingEffects = effects.stream()
                    .map(TriggerTargetCollector::unwrap)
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

            // A permanent filter of the ability fully governs which permanents are legal targets (Fire Snake's "destroy
            // target land"), as the permanent side of an AnyTargetPredicateTargetFilter does (Scuttling Doom Engine's
            // death trigger reaches planeswalkers, not creatures).
            boolean explicitPermanentFilter = targetFilter instanceof PermanentPredicateTargetFilter
                    || targetFilter instanceof ControlledPermanentPredicateTargetFilter
                    || targetFilter instanceof OwnedPermanentPredicateTargetFilter
                    || targetFilter instanceof AnyTargetPredicateTargetFilter;

            // Effects that declare a cross-kind target — CR 115.4's anyTarget() (Flameblast Dragon
            // attack trigger, Form of the Dragon upkeep) or playerOrPlaneswalker() (Scalding Tongs)
            // — restrict the permanent half to the permanent kinds that target admits, never a land
            // or other kind. The restriction is *evaluated* from the declared target rather than
            // re-implemented here, so this path cannot drift from the spell path in
            // ValidTargetService / TargetValidationService, and it is layer-aware (CR 613.1d): a
            // planeswalker a type-replacing effect turned into a land is no longer an any target.
            // An explicit PermanentPredicateTargetFilter fully governs instead (e.g. destroy land).
            List<CardEffect> permanentEffects = effects.stream()
                    .map(TriggerTargetCollector::unwrap)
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
            PermanentPredicate declaredTargetRestriction = declaredPermanentTarget != null
                    ? declaredPermanentTarget.permanentRestriction().orElseThrow()
                    : null;
            FilterContext declaredTargetFilterCtx = declaredTargetRestriction != null
                    ? new FilterContext(gameData, sourceCard.getId(), controllerId, xValue, null).withGainLink(gainLink)
                    : null;

            // An effect whose declared target is of another kind says nothing about the permanents (the "target player"
            // Yosei's untap skip names before the permanents it taps).
            List<CardEffect> judgingEffects = effects.stream()
                    .filter(e -> unwrap(e).targetSpec().declaredTarget() == null
                            || unwrap(e).targetSpec().admits(TargetPredicate.Kind.PERMANENT)).toList();

            for (UUID pid : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
                if (battlefield == null) continue;
                for (Permanent p : battlefield) {
                    if (declaredTargetRestriction != null && !predicateEvaluationService.matchesPermanentPredicate(
                            p, declaredTargetRestriction, declaredTargetFilterCtx)) {
                        continue;
                    }

                    if (targetFilter instanceof ControlledPermanentPredicateTargetFilter cpf) {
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

                    if (targetValidationService.checkEffectTargets(
                                    judgingEffects,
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

                    if (targetabilityService.reason(gameData, p, targeting).isPresent()) {
                        continue;
                    }
                    validTargets.add(p.getId());
                }
            }
        }

        if (canTargetExiledCards) {
            List<CardEffect> exiledEffects = effects.stream()
                    .map(TriggerTargetCollector::unwrap)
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
        if (canTargetGraveyardCards) {
            List<CardEffect> graveyardEffects = effects.stream()
                    .map(TriggerTargetCollector::unwrap)
                    .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                    .toList();
            for (UUID ownerId : gameData.orderedPlayerIds) {
                for (Card card : gameQueryService.targetableGraveyardCards(gameData, ownerId, controllerId)) {
                    boolean valid = graveyardEffects.stream().anyMatch(effect ->
                            targetValidationService.checkEffectTargets(
                                    List.of(effect),
                                    new TargetValidationContext(gameData, card.getId(), Zone.GRAVEYARD,
                                            sourceCard, xValue == null ? 0 : xValue, controllerId,
                                            sourcePermanentSnapshot).withEventValue(eventValue)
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
        if (canTargetSpells) {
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
     * when the trigger is put on the stack. A {@link ConditionalEffect} hides
     * nothing but the class of the effect it wraps.
     */
    private static CardEffect unwrap(CardEffect effect) {
        CardEffect unwrapped = switch (effect) {
            case MayEffect may -> effectiveTargetEffect(may.wrapped(), may.elseEffect(), effect);
            case UnlessPaysEffect unless -> effectiveTargetEffect(unless.ifPaid(), unless.ifNotPaid(), effect);
            default -> effect;
        };
        return unwrapped instanceof ConditionalEffect ce ? ce.wrapped() : unwrapped;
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
}
