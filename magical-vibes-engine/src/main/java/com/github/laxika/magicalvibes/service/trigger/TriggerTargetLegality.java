package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.OptionalTargetEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GraveyardTargetingSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * What a triggered ability going on the stack may target (CR 603.3d), and which of its modes have legal targets to
 * choose (CR 603.3c, 700.2b). Both are judged by the ability's own entry, which the stack door parked: its controller,
 * its source as it is or last existed, its X, and what its event was about.
 */
@Service
@RequiredArgsConstructor
public class TriggerTargetLegality {

    private final TriggerTargetCollector triggerTargetCollector;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GraveyardTargetingSupport graveyardTargetingSupport;
    private final ValidTargetService validTargetService;

    /**
     * The objects and players an ability may target.
     *
     * @param ids      each of them: players, permanents, spells and abilities, then cards in exile or a graveyard
     * @param collected the kinds of target the ability may have
     */
    public record Candidates(List<UUID> ids, TriggerTargetCollector.Result collected) {

        public Candidates {
            ids = List.copyOf(ids);
        }
    }

    /** What {@code trigger} may target with its own effects and target filter. */
    public Candidates candidates(GameData gameData, StackEntry trigger) {
        return candidates(gameData, trigger, trigger.getEffectsToResolve(), targetFilterOf(trigger));
    }

    /** What {@code trigger} may target with {@code effects}, restricted by {@code targetFilter}. */
    public Candidates candidates(GameData gameData, StackEntry trigger, List<CardEffect> effects,
                                 TargetFilter targetFilter) {
        Permanent source = sourceOf(gameData, trigger);
        // An ability another object grants the permanent, whose card then carries it, is the permanent's own (CR 113.7).
        Card sourceCard = source != null && !source.getCard().getId().equals(trigger.getCard().getId())
                ? source.getCard() : trigger.getCard();
        TriggerTargetCollector.Result collected = triggerTargetCollector.collect(gameData, effects, targetFilter,
                trigger.getControllerId(), sourceCard, source, defendingPlayerId(gameData, trigger),
                trigger.getXValue(), trigger.getTriggeringPermanentId(), trigger.getTriggeringPlayerId(),
                trigger.getTriggeringPermanentControllerId(), trigger.getEventValue(),
                trigger.getResolutionResults(), trigger.getGainLink());
        List<UUID> ids = new ArrayList<>(gameQueryService.choosablePermanentIds(gameData, collected.validTargets()));
        // A player filter of the ability ("target opponent previously dealt damage by it") judges the players, as the
        // player who chooses the target sees them ("target player who controls more creatures than they do and is their
        // opponent" of that player's choice, Oath of Druids).
        if (targetFilter instanceof PlayerPredicateTargetFilter
                || targetFilter instanceof AnyTargetPredicateTargetFilter) {
            List<UUID> legalPlayers = validTargetService.playersMatchingFilter(gameData, targetFilter,
                    ids.stream().filter(gameData.playerIds::contains).toList(), targetChooser(gameData, trigger),
                    trigger.getSourcePermanentId(), trigger.getTriggeringPlayerId());
            ids.removeIf(id -> gameData.playerIds.contains(id) && !legalPlayers.contains(id));
        }
        ids.addAll(collected.validGraveyardCardIds());
        return new Candidates(ids, collected);
    }

    /**
     * Whether {@code mode} of {@code trigger} has enough legal objects or players for the targets it must have, so that it
     * can be chosen (CR 700.2b).
     */
    public boolean hasLegalMode(GameData gameData, StackEntry trigger, ChooseOneEffect.ChooseOneOption mode) {
        List<CardEffect> effects = mode.effectsForSelection();
        if (!hasGraveyardTargets(gameData, trigger, effects)) {
            return false;
        }
        if (mode.targetFilters() != null) {
            return hasTargetForEachFilter(gameData, trigger, effects, mode.targetFilters());
        }
        if (mode.minTargets() == 0) {
            return true;
        }
        if (mode.targetFilter() instanceof GraveyardCardPredicateTargetFilter graveyard) {
            return hasGraveyardTarget(gameData, trigger, graveyard);
        }
        return !choosesTarget(effects)
                || candidates(gameData, trigger, effects, mode.targetFilter()).ids().size() >= mode.minTargets();
    }

    /** Whether one of {@code effects} targets a player, a permanent, a card in exile or an object on the stack. */
    static boolean choosesTarget(List<CardEffect> effects) {
        return effects.stream().anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                || effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                || effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD)
                || EffectResolution.targetsSpellOnStack(effect));
    }

    /**
     * Whether each target of a mode with one filter per target ("target Bear you control fights target creature you
     * don't control", Ayula, Queen Among Bears) has a legal object. As the targets are then chosen, the effect at a
     * filter's position names that filter's target when it targets at all, and the mode's effects together name any
     * other.
     */
    private boolean hasTargetForEachFilter(GameData gameData, StackEntry trigger, List<CardEffect> effects,
                                           List<TargetFilter> filters) {
        for (int i = 0; i < filters.size(); i++) {
            boolean legal;
            if (filters.get(i) instanceof GraveyardCardPredicateTargetFilter graveyard) {
                legal = hasGraveyardTarget(gameData, trigger, graveyard);
            } else {
                List<CardEffect> targeting = i < effects.size()
                        && effects.get(i).targetSpec().declaredTarget() != null ? List.of(effects.get(i)) : effects;
                legal = !candidates(gameData, trigger, targeting, filters.get(i)).ids().isEmpty();
            }
            if (!legal) {
                return false;
            }
        }
        return true;
    }

    /** Whether graveyards hold the cards one of {@code effects} must target, when it describes such cards. */
    private boolean hasGraveyardTargets(GameData gameData, StackEntry trigger, List<CardEffect> effects) {
        GraveyardTargetingSupport.Target target = graveyardTargetingSupport.findTarget(effects);
        if (target == null || target.minTargets() == 0) {
            return true;
        }
        long legalCards = target.scope().graveyardOwners(gameData.orderedPlayerIds, trigger.getControllerId()).stream()
                .mapToLong(ownerId -> gameQueryService.targetableGraveyardCards(gameData, ownerId,
                                trigger.getControllerId()).stream()
                        .filter(card -> target.filter() == null || predicateEvaluationService.matchesCardPredicate(card,
                                target.filter(), sourceObjectCardId(trigger), gameData, ownerId))
                        .count())
                .sum();
        return legalCards >= target.minTargets();
    }

    private boolean hasGraveyardTarget(GameData gameData, StackEntry trigger,
                                       GraveyardCardPredicateTargetFilter filter) {
        return filter.scope().graveyardOwners(gameData.orderedPlayerIds, trigger.getControllerId()).stream()
                .anyMatch(ownerId -> gameQueryService.targetableGraveyardCards(gameData, ownerId,
                                trigger.getControllerId()).stream()
                        .anyMatch(card -> predicateEvaluationService.matchesCardPredicate(card, filter.predicate(),
                                sourceObjectCardId(trigger), gameData, trigger.getControllerId())));
    }

    /**
     * The card "another target card" is judged against: the source's own physical card, which for a copy that left the
     * battlefield (Phantasmal Image copying Gixian Puppeteer) isn't the card it showed there.
     */
    public static UUID sourceObjectCardId(StackEntry trigger) {
        Permanent source = trigger.getSourcePermanentSnapshot();
        return source != null && source.getOriginalCard() != null ? source.getOriginalCard().getId()
                : trigger.getCard().getId();
    }

    /** The player who chooses {@code trigger}'s target: its controller, unless its text or its card names another. */
    public static UUID targetChooser(GameData gameData, StackEntry trigger) {
        UUID chosen = TriggerChoices.of(trigger).chooserId();
        if (chosen != null) {
            return chosen;
        }
        List<CardEffect> effects = trigger.getEffectsToResolve().stream()
                .filter(effect -> !effect.targetsChosenByReflexiveAbility()).toList();
        if (trigger.getTriggeringPermanentControllerId() != null
                && effects.stream().anyMatch(CardEffect::targetChosenByTriggeringPermanentController)) {
            return trigger.getTriggeringPermanentControllerId();
        }
        if (trigger.getCard().isCombatTriggerTargetChosenByDefendingPlayer()) {
            UUID defender = trigger.getTriggeringPlayerId() != null ? trigger.getTriggeringPlayerId()
                    : trigger.getDefendingPlayerId();
            if (defender != null) {
                return defender;
            }
        }
        TargetFilter targetFilter = trigger.getTargetFilter() != null ? trigger.getTargetFilter()
                : trigger.getCard().getTargetFilter();
        if (gameData.activePlayerId != null && (effects.stream().anyMatch(CardEffect::targetChosenByActivePlayer)
                || targetFilter != null && targetFilter.activePlayerChoosesTarget())) {
            return gameData.activePlayerId;
        }
        return trigger.getControllerId();
    }

    /** The permanent whose ability {@code trigger} is, as it last existed once it left the battlefield (CR 113.7a). */
    private Permanent sourceOf(GameData gameData, StackEntry trigger) {
        Permanent source = trigger.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, trigger.getSourcePermanentId());
        return source != null ? source : trigger.getSourcePermanentSnapshot();
    }

    /** The defending player of the attack {@code trigger} is about, or {@code null}. */
    private UUID defendingPlayerId(GameData gameData, StackEntry trigger) {
        UUID attackedId = trigger.getAttackedTargetId();
        if (attackedId == null || gameData.playerIds.contains(attackedId)) {
            return attackedId;
        }
        // For a battle being attacked, "defending player" refers to its protector (CR 310.9d).
        Permanent attacked = gameQueryService.findPermanentById(gameData, attackedId);
        if (attacked != null && gameQueryService.isBattle(gameData, attacked)) {
            return attacked.getProtectorPlayerId();
        }
        return gameQueryService.findPermanentController(gameData, attackedId);
    }

    /**
     * Whether the one target of {@code trigger} is "up to one": an optional target of its effects', or its target group
     * of up to one.
     */
    public static boolean isOptionalSingleTarget(StackEntry trigger) {
        if (trigger.getEffectsToResolve().stream().anyMatch(effect -> effect instanceof OptionalTargetEffect
                || effect.hasOptionalTarget())) {
            return true;
        }
        TargetGroup group = targetGroupOf(trigger);
        return group != null && group.getMinTargets() == 0 && group.getMaxTargets() == 1
                && group.getDynamicMinTargets() == null && group.getDynamicMaxTargets() == null;
    }

    /** The target group of its card that {@code trigger} chooses, or {@code null} when its effects declare its target. */
    static TargetGroup targetGroupOf(StackEntry trigger) {
        return targetGroupOf(trigger.getCard(), trigger.getEffectsToResolve());
    }

    /** The target group of {@code card} that its triggered ability with {@code effects} chooses, or {@code null}. */
    public static TargetGroup targetGroupOf(Card card, List<CardEffect> effects) {
        List<TargetGroup> groups = card.getTargetGroups();
        int bound = boundGroup(card, effects);
        if (bound >= 0) {
            return groups.get(bound);
        }
        // A card's one bare group, bound to no effect, is the target of each of its abilities (Protector of the Wastes'
        // "up to two target artifacts and/or enchantments" as it enters and as it becomes monstrous); an Aura's first
        // group is what it enchants.
        return groups.size() == 1 && !card.isAura() && !card.bindsEffectToTargetGroup(groups.getFirst().getIndex())
                ? groups.getFirst() : null;
    }

    /** The index of the first of {@code card}'s target groups one of {@code effects} is bound to, or -1. */
    private static int boundGroup(Card card, List<CardEffect> effects) {
        return effects.stream().mapToInt(card::getEffectTargetIndex)
                .filter(index -> index >= 0 && index < card.getTargetGroups().size())
                .findFirst().orElse(-1);
    }

    /**
     * The target filter of {@code trigger}: its own ({@code TriggeredAbility.targetFilter()}, which the stack door stamps
     * on the entry: a granted ability's "target opponent"), else the one its card declares for its effects.
     */
    public static TargetFilter targetFilterOf(StackEntry trigger) {
        if (trigger.getTargetFilter() != null) {
            return trigger.getTargetFilter();
        }
        Card card = trigger.getCard();
        if (trigger.isMadeByResolution()) {
            // An ability a resolution made is no other ability's: only a group its own effects are bound to is its.
            int bound = boundGroup(card, trigger.getEffectsToResolve());
            return bound < 0 ? null : card.getTargetGroups().get(bound).getFilter();
        }
        return declaredTargetFilter(card, trigger.getEffectsToResolve());
    }

    /** The target filter {@code card} declares for {@code effects}, those of one of its triggered abilities. */
    public static TargetFilter declaredTargetFilter(Card card, List<CardEffect> effects) {
        int groupIndex = boundGroup(card, effects);
        if (groupIndex < 0) {
            Set<Integer> compatibleGroups = new LinkedHashSet<>();
            Stream.of(card.getCastingCostsAndSpellEffects(), card.getStaticEffects(), card.getTriggeredEffects())
                    .flatMap(List::stream)
                    .filter(authored -> effects.stream()
                            .anyMatch(queued -> authored.getClass().equals(queued.getClass())))
                    .map(card::getEffectTargetIndex)
                    .filter(index -> index >= 0 && index < card.getTargetGroups().size())
                    .forEach(compatibleGroups::add);
            if (compatibleGroups.size() == 1) {
                groupIndex = compatibleGroups.iterator().next();
            }
        }
        boolean targets = effects.stream().anyMatch(effect -> !TargetSpec.NONE.equals(effect.targetSpec()));
        if (card.isAura() && groupIndex < 0 && targets) {
            // An Aura's declared target is its enchantment target, not the target of an unbound granted trigger, whose
            // own target specification decides whether it can target players or permanents.
            return null;
        }
        if (groupIndex < 0 && targets && !card.getTargetGroups().isEmpty()
                && card.getTargetGroups().stream().allMatch(group -> card.bindsEffectToTargetGroup(group.getIndex())
                && card.getEffectsBoundToTargetGroup(group.getIndex()).stream()
                .allMatch(bound -> TargetSpec.NONE.equals(bound.targetSpec())
                        || effects.stream().noneMatch(queued -> queued.getClass().equals(bound.getClass()))))) {
            // Every declared group belongs to some other ability of the card (a temporary copy that kept Hulkling's own
            // cast trigger): the ability's own target specification decides.
            return null;
        }
        return groupIndex >= 0 ? card.getTargetGroups().get(groupIndex).getFilter() : card.getTargetFilter();
    }
}
