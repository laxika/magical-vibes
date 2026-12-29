package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.AggregateManaValueTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardCardChoosingEffect;
import com.github.laxika.magicalvibes.model.effect.OptionalTargetEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
    private final ValidTargetService validTargetService;
    private final TargetLegalityService targetLegalityService;
    private final AmountEvaluationService amountEvaluationService;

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

    /** What {@code trigger} may target with {@code effects}, restricted by {@code targetFilter}. */
    public Candidates candidates(GameData gameData, StackEntry trigger, List<CardEffect> effects,
                                 TargetFilter targetFilter) {
        return candidates(gameData, trigger, TargetInstruction.of(null, effects, targetFilter));
    }

    private Candidates candidates(GameData gameData, StackEntry trigger, TargetInstruction instruction) {
        if (instruction.graveyardCards() != null) {
            List<UUID> cards = graveyardCandidates(gameData, trigger, instruction);
            return new Candidates(cards, new TriggerTargetCollector.Result(List.of(), false, false, false, cards,
                    false));
        }
        List<CardEffect> effects = instruction.effects();
        TargetFilter targetFilter = instruction.targetFilter();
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
        if (mode.targetFilters() != null) {
            return hasTargetForEachFilter(gameData, trigger, effects, mode.targetFilters());
        }
        TargetInstruction instruction = TargetInstruction.of(mode, effects);
        int minTargets = instruction.minTargets(mode);
        return minTargets == 0 || instruction.graveyardCards() == null && !choosesTarget(effects)
                || choosableTogether(gameData, instruction, candidates(gameData, trigger, instruction).ids(), minTargets)
                .size() >= minTargets;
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
            List<CardEffect> targeting = i < effects.size()
                    && effects.get(i).targetSpec().declaredTarget() != null ? List.of(effects.get(i)) : effects;
            if (candidates(gameData, trigger, targeting, filters.get(i)).ids().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** The cards in graveyards {@code instruction} of {@code trigger} may target. */
    private List<UUID> graveyardCandidates(GameData gameData, StackEntry trigger, TargetInstruction instruction) {
        TriggerGraveyardTargets targets = instruction.graveyardCards();
        List<CardPredicate> predicates = targets.predicates().stream()
                .map(predicate -> AmountEvaluationService.bindTriggeringCard(AmountEvaluationService
                        .bindTriggeringSpellName(gameData, predicate, trigger), trigger.getTriggeringCardId()))
                .toList();
        UUID namedOwner = graveyardOwner(gameData, trigger, instruction);
        List<UUID> owners = namedOwner != null ? List.of(namedOwner)
                : targets.scope().graveyardOwners(gameData.orderedPlayerIds, trigger.getControllerId());
        UUID sourceCardId = sourceObjectCardId(trigger);
        List<UUID> cards = new ArrayList<>();
        for (UUID ownerId : owners) {
            for (Card card : gameQueryService.targetableGraveyardCards(gameData, ownerId, trigger.getControllerId())) {
                if (predicates.stream().allMatch(predicate -> predicateEvaluationService.matchesCardPredicate(card,
                        predicate, sourceCardId, gameData, ownerId, trigger.getSourcePermanentId(),
                        trigger.getTriggeringPermanentPowerAtTrigger(), trigger.getXValue(),
                        trigger.getSourcePermanentSnapshot(), trigger.getEventValue(), trigger.getGainLink()))
                        && targetLegalityService.isTargetCardLegal(gameData, trigger, card.getId(),
                        instruction.effects())) {
                    cards.add(card.getId());
                }
            }
        }
        return cards;
    }

    /**
     * The player whose graveyard the target cards of {@code instruction} are in: the player {@code trigger} targets,
     * the defending player or the player its event was about ("that player's graveyard"); {@code null} when its scope
     * says whose they are.
     */
    public static UUID graveyardOwner(GameData gameData, StackEntry trigger, TargetInstruction instruction) {
        if (instruction.graveyardCards().ofTargetPlayer()) {
            return TriggerChoices.of(trigger).allTargets().stream().filter(gameData.playerIds::contains)
                    .findFirst().orElse(null);
        }
        if (instruction.graveyardCards().scope() == GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD) {
            return trigger.eventPlayerId();
        }
        UUID player = null;
        for (CardEffect effect : instruction.effects()) {
            GraveyardSearchScope scope = effect.targetSpec().graveyardScope().orElse(null);
            GraveyardCardChoosingEffect choice = effect.graveyardCardChoice();
            if (choice != null && choice.choosesFromEventPlayersGraveyard()) {
                player = trigger.getDefendingPlayerId() != null ? trigger.getDefendingPlayerId()
                        : trigger.getTriggeringPlayerId();
                break;
            }
            if (scope == GraveyardSearchScope.OPPONENT_GRAVEYARD && trigger.getTriggeringPlayerId() != null) {
                player = trigger.getTriggeringPlayerId();
            }
        }
        return player != null && gameData.playerIds.contains(player) && !player.equals(trigger.getControllerId())
                ? player : null;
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
        List<CardEffect> effects = effectsWithTargetsNow(trigger);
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
        if (gameData.activePlayerId != null && (effects.stream().anyMatch(CardEffect::targetChosenByActivePlayer)
                || instructionsOf(trigger).stream().map(TargetInstruction::targetFilter)
                .anyMatch(targetFilter -> targetFilter != null && targetFilter.activePlayerChoosesTarget()))) {
            return gameData.activePlayerId;
        }
        return trigger.getControllerId();
    }

    /**
     * One instruction of a triggered ability to choose targets ("target creature you control", "up to two target
     * lands"), which are chosen together (CR 601.2c via CR 603.3d).
     *
     * @param group          the target group of its card that declares it, or {@code null} when its effects do
     * @param effects        the effects that act on its targets; none when the filter alone says what they are
     * @param targetFilter   what restricts its targets beside those effects, or {@code null}
     * @param graveyardCards the cards in graveyards it targets, or {@code null} when it may target anything else
     */
    public record TargetInstruction(TargetGroup group, List<CardEffect> effects, TargetFilter targetFilter,
                                    TriggerGraveyardTargets graveyardCards) {

        static TargetInstruction of(TargetGroup group, List<CardEffect> effects, TargetFilter targetFilter) {
            return new TargetInstruction(group, effects, targetFilter,
                    TriggerGraveyardTargets.of(effects, targetFilter));
        }

        /** The instruction of {@code mode}, which has no filter for each of its targets. */
        static TargetInstruction of(ChooseOneEffect.ChooseOneOption mode, List<CardEffect> effects) {
            return of(null, effects, mode.targetFilter());
        }

        /** How many targets {@code mode}, whose instruction this is, needs: unless it says so, what its effects say. */
        int minTargets(ChooseOneEffect.ChooseOneOption mode) {
            return countedByEffects(mode) ? graveyardCards.minTargets() : mode.minTargets();
        }

        /** How many targets {@code mode}, whose instruction this is, can have. */
        int maxTargets(ChooseOneEffect.ChooseOneOption mode) {
            return countedByEffects(mode) ? graveyardCards.maxTargets() : mode.maxTargets();
        }

        private boolean countedByEffects(ChooseOneEffect.ChooseOneOption mode) {
            return graveyardCards != null && mode.minTargets() == 1 && mode.maxTargets() == 1;
        }
    }

    /** The effects of {@code trigger} but those whose targets a reflexive ability chooses later. */
    private static List<CardEffect> effectsWithTargetsNow(StackEntry trigger) {
        return trigger.getEffectsToResolve().stream()
                .filter(effect -> !effect.targetsChosenByReflexiveAbility()).toList();
    }

    /** The instructions of {@code trigger} to choose targets, in the order written. */
    public static List<TargetInstruction> instructionsOf(StackEntry trigger) {
        Card card = trigger.getCard();
        List<CardEffect> effects = effectsWithTargetsNow(trigger);
        List<TargetGroup> groups = targetGroupsOf(card, effects);
        if (groups.size() < 2) {
            TargetGroup group = groups.isEmpty() ? null : groups.getFirst();
            // The ability's own filter comes first: a granted ability's "target opponent" is on no card.
            TargetFilter targetFilter = trigger.getTargetFilter() != null || group == null ? trigger.getTargetFilter()
                    : group.getFilter();
            TargetInstruction instruction = TargetInstruction.of(group, effects, targetFilter);
            // "Target player shuffles any number of target cards from their graveyard into their library" (Loaming
            // Shaman): the player, then the cards.
            return effects.stream().filter(effect -> TriggerGraveyardTargets.ofTargetPlayer(effect) != null).findFirst()
                    .map(effect -> List.of(instruction, new TargetInstruction(null, List.of(effect), null,
                            TriggerGraveyardTargets.ofTargetPlayer(effect))))
                    .orElse(List.of(instruction));
        }
        return groups.stream().map(group -> TargetInstruction.of(group, effectsOf(card, group, effects),
                group.getFilter())).toList();
    }

    /** The instruction whose targets are chosen next for {@code trigger}. */
    public static TargetInstruction nextInstructionOf(StackEntry trigger) {
        return instructionsOf(trigger).get(TriggerChoices.of(trigger).targets().size());
    }

    /**
     * The effects among {@code effects} that act on the targets of {@code group}, one of several. A group no effect is
     * bound to is read by its position ("target creature you control fights ..."): its filter says what it may target,
     * or without one the effects together do.
     */
    private static List<CardEffect> effectsOf(Card card, TargetGroup group, List<CardEffect> effects) {
        if (card.bindsEffectToTargetGroup(group.getIndex())) {
            return effects.stream().filter(effect -> card.isEffectBoundToTargetGroup(effect, group.getIndex()))
                    .toList();
        }
        return group.getFilter() == null ? effects : List.of();
    }

    /**
     * What the next instruction of a triggered ability asks for.
     *
     * @param instruction the instruction
     * @param ids         what can be chosen for it, beside the targets chosen for the ones before
     * @param collected   the kinds of target it may have
     * @param one         whether it asks for exactly one target
     * @param minTargets  how many targets must be chosen; when {@code ids} are fewer the ability is removed
     * @param maxTargets  how many targets can be chosen
     * @param maxTotalManaValue the most mana value they may have together, or {@code null} for no limit
     */
    public record TargetChoice(TargetInstruction instruction, List<UUID> ids, TriggerTargetCollector.Result collected,
                               boolean one, int minTargets, int maxTargets, Integer maxTotalManaValue) {
    }

    /** The choice of targets {@code trigger} is at, the first of its {@code instructions} without any chosen yet. */
    public TargetChoice nextTargetChoice(GameData gameData, StackEntry trigger, List<TargetInstruction> instructions) {
        return gameQueryService.withQueryScope(gameData, () -> {
            List<List<UUID>> chosen = TriggerChoices.of(trigger).targets();
            TargetInstruction instruction = instructions.get(chosen.size());
            Candidates candidates = candidates(gameData, trigger, instruction);
            List<UUID> ids = candidates.ids();
            if (!chosen.isEmpty()) {
                ids = ids.stream().filter(id -> canJoin(gameData, trigger, chosen, id)).toList();
            }
            Integer limit = manaValueLimit(gameData, trigger, instruction);
            if (limit != null) {
                ids = ids.stream().filter(id -> totalManaValue(gameData, List.of(id)) <= limit).toList();
            }
            List<RequiredTargets> later = laterRequirements(gameData, trigger, instructions, chosen.size() + 1);
            if (!later.isEmpty()) {
                ids = ids.stream().filter(id -> leavesTargets(gameData, trigger, later,
                        TriggerChoices.of(trigger).withTargets(List.of(id)).targets())).toList();
            }
            int minTargets = minTargets(gameData, trigger, instruction);
            int maxTargets = maxTargets(gameData, trigger, instruction);
            boolean one = minTargets == 1 && maxTargets == 1;
            Set<UUID> players = playersToTarget(gameData, trigger, ids);
            if (players != null && maxTargets > 1) {
                // One for each of these players, so each of them needs one.
                boolean each = ids.stream().map(id -> targetLegalityService.controllerOfTarget(gameData, id))
                        .collect(Collectors.toSet()).containsAll(players);
                ids = each ? ids : List.of();
                minTargets = players.size();
                maxTargets = players.size();
            }
            ids = choosableTogether(gameData, instruction, ids, minTargets);
            if (minTargets > 1 && !leavesTargets(gameData, trigger, List.of(new RequiredTargets(ids, minTargets)),
                    chosen)) {
                ids = List.of();
            }
            return new TargetChoice(instruction, ids, candidates.collected(), one, minTargets, maxTargets,
                    limit);
        });
    }

    /**
     * Those of {@code ids} that can be among the {@code minTargets} targets {@code instruction} needs: when all of them
     * come from a single graveyard, a card in a graveyard with fewer candidates can't be one, and without any graveyard
     * that has enough the ability has no legal choice of targets (CR 603.3d).
     */
    private List<UUID> choosableTogether(GameData gameData, TargetInstruction instruction, List<UUID> ids,
                                         int minTargets) {
        if (minTargets <= 1 || instruction.graveyardCards() == null
                || !instruction.graveyardCards().singleGraveyard()) {
            return ids;
        }
        Map<UUID, List<UUID>> byOwner = ids.stream()
                .collect(Collectors.groupingBy(id -> gameQueryService.findGraveyardOwnerById(gameData, id)));
        return ids.stream()
                .filter(id -> byOwner.get(gameQueryService.findGraveyardOwnerById(gameData, id)).size() >= minTargets)
                .toList();
    }

    /** What an instruction of the ability may target, and how many targets it needs. */
    private record RequiredTargets(List<UUID> ids, int count) {
    }

    private List<RequiredTargets> laterRequirements(GameData gameData, StackEntry trigger,
                                                    List<TargetInstruction> instructions, int from) {
        List<RequiredTargets> later = new ArrayList<>();
        for (TargetInstruction instruction : instructions.subList(from, instructions.size())) {
            int count = Math.min(minTargets(gameData, trigger, instruction), maxTargets(gameData, trigger, instruction));
            if (count > 0) {
                later.add(new RequiredTargets(choosableTogether(gameData, instruction,
                        candidates(gameData, trigger, instruction).ids(), count), count));
            }
        }
        return later;
    }

    /**
     * Whether each of the {@code later} instructions can still have its targets once {@code chosen} are the targets of
     * the ones before: every target must be chosen (CR 601.2c), so targets that leave none for a later one can't be.
     */
    private boolean leavesTargets(GameData gameData, StackEntry trigger, List<RequiredTargets> later,
                                  List<List<UUID>> chosen) {
        // Each on its own first, which refuses almost every hopeless choice without trying the others together.
        if (!later.stream().allMatch(required -> required.ids().stream()
                .filter(id -> canJoin(gameData, trigger, chosen, id)).limit(required.count()).count()
                == required.count())) {
            return false;
        }
        if (later.isEmpty() || later.size() == 1 && later.getFirst().count() == 1) {
            return true;
        }
        RequiredTargets next = later.getFirst();
        for (int i = 0; i < next.ids().size(); i++) {
            UUID id = next.ids().get(i);
            if (canJoin(gameData, trigger, chosen, id)) {
                List<RequiredTargets> rest = new ArrayList<>(later.subList(1, later.size()));
                if (next.count() > 1) {
                    rest.addFirst(new RequiredTargets(next.ids().subList(i + 1, next.ids().size()), next.count() - 1));
                }
                List<List<UUID>> with = new ArrayList<>(chosen);
                with.add(List.of(id));
                if (leavesTargets(gameData, trigger, rest, with)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether {@code id} can be a target beside {@code chosen}, those of the instructions before: another object or
     * player, unless the card lets its instructions share them (CR 115.3), and one the card's restriction between its
     * targets allows.
     */
    private boolean canJoin(GameData gameData, StackEntry trigger, List<List<UUID>> chosen, UUID id) {
        Card card = trigger.getCard();
        List<UUID> together = new ArrayList<>(chosen.stream().flatMap(List::stream).toList());
        if (!card.isAllowSharedTargets() && together.contains(id)) {
            return false;
        }
        together.add(id);
        return targetLegalityService.checkMultiTargetConstraint(gameData,
                card.getMultiTargetConstraint(trigger.getEffectsToResolve()), together)
                .isEmpty();
    }

    /**
     * Why {@code targetIds}, each of them offered by {@link #nextTargetChoice}, can't be chosen together as the next
     * targets of {@code trigger}, or empty when they can.
     */
    public Optional<GameText> refusal(GameData gameData, StackEntry trigger, List<UUID> targetIds) {
        TriggerChoices choices = TriggerChoices.of(trigger);
        List<TargetInstruction> instructions = instructionsOf(trigger);
        TriggerChoices with = choices.withTargets(targetIds);
        Optional<GameText> refusal = targetLegalityService.checkMultiTargetConstraint(gameData,
                trigger.getCard().getMultiTargetConstraint(trigger.getEffectsToResolve()), with.allTargets());
        if (refusal.isPresent()) {
            return refusal;
        }
        TargetInstruction instruction = nextInstructionOf(trigger);
        Integer limit = manaValueLimit(gameData, trigger, instruction);
        if (limit != null && totalManaValue(gameData, targetIds) > limit) {
            return Optional.of(GameText.plain("The total mana value of the targets cannot exceed " + limit));
        }
        TriggerGraveyardTargets graveyard = instruction.graveyardCards();
        if (graveyard != null && graveyard.maxTotalPower() != null
                && totalPower(gameData, targetIds) > graveyard.maxTotalPower()) {
            return Optional.of(GameText.plain("The total power of the targets cannot exceed "
                    + graveyard.maxTotalPower()));
        }
        if (graveyard != null && graveyard.singleGraveyard() && targetIds.stream()
                .map(id -> gameQueryService.findGraveyardOwnerById(gameData, id)).distinct().count() > 1) {
            return Optional.of(GameText.plain("All targets must be in a single graveyard"));
        }
        return leavesTargets(gameData, trigger, laterRequirements(gameData, trigger, instructions,
                with.targets().size()), with.targets()) ? Optional.empty()
                : Optional.of(GameText.plain("These targets leave no legal target for the rest of the ability"));
    }

    /**
     * The players {@code trigger} chooses one target for each of ("for each player, choose target permanent that player
     * controls"), as its card says; those with one of {@code ids} when it says so. {@code null} when it doesn't.
     */
    private Set<UUID> playersToTarget(GameData gameData, StackEntry trigger, List<UUID> ids) {
        return switch (trigger.getCard().getMultiTargetConstraint(trigger.getEffectsToResolve())) {
            case ONE_PER_PLAYER -> Set.copyOf(gameData.orderedPlayerIds);
            case ONE_PER_OPPONENT -> gameData.orderedPlayerIds.stream()
                    .filter(id -> !id.equals(trigger.getControllerId())).collect(Collectors.toSet());
            case ONE_PER_CONTROLLER_IF_ABLE, ONE_PER_OPPONENT_IF_ABLE -> ids.stream()
                    .map(id -> targetLegalityService.controllerOfTarget(gameData, id)).collect(Collectors.toSet());
            case null, default -> null;
        };
    }

    private int minTargets(GameData gameData, StackEntry trigger, TargetInstruction instruction) {
        TargetGroup group = instruction.group();
        int maximum = maxTargets(gameData, trigger, instruction);
        boolean optional = instruction.graveyardCards() != null ? instruction.graveyardCards().minTargets() == 0
                : instruction.effects().stream().anyMatch(effect -> effect instanceof OptionalTargetEffect
                        || effect.hasOptionalTarget());
        if (maximum <= 1 && optional) {
            return 0;
        }
        if (group == null) {
            return instruction.graveyardCards() == null ? 1 : instruction.graveyardCards().minTargets();
        }
        int minimum = isKicked(gameData, trigger) ? group.getKickedMinTargets() : group.getMinTargets();
        if (group.isXScaled()) {
            minimum = Math.min(trigger.getXValue(), minimum);
        }
        return group.getDynamicMinTargets() == null ? minimum
                : Math.max(minimum, amountOf(gameData, trigger, group.getDynamicMinTargets()));
    }

    private int maxTargets(GameData gameData, StackEntry trigger, TargetInstruction instruction) {
        TargetGroup group = instruction.group();
        TriggerGraveyardTargets graveyard = instruction.graveyardCards();
        if (graveyard != null && graveyard.dynamicMaxTargets() != null) {
            return Math.max(0, amountOf(gameData, trigger, graveyard.dynamicMaxTargets()));
        }
        if (group == null) {
            return graveyard == null ? 1 : graveyard.maxTargets();
        }
        int maximum = isKicked(gameData, trigger) ? group.getKickedMaxTargets() : group.getMaxTargets();
        if (group.isXScaled()) {
            maximum = Math.min(trigger.getXValue(), maximum);
        }
        if (group.getDynamicMaxTargets() != null) {
            maximum = Math.min(maximum, Math.max(0, amountOf(gameData, trigger, group.getDynamicMaxTargets())));
        }
        Division division = divisionOf(gameData, trigger);
        // Each target gets at least one of what is divided among them (CR 601.2d).
        return division != null && division.total() > 0
                && (division.group() == null || division.group().equals(group))
                ? Math.min(maximum, division.total()) : maximum;
    }

    /** Whether the permanent whose ability {@code trigger} is was kicked. */
    private boolean isKicked(GameData gameData, StackEntry trigger) {
        Permanent source = sourceOf(gameData, trigger);
        return source != null && source.isKicked();
    }

    /** {@code amount} as {@code trigger} goes on the stack, read from its own record. */
    private int amountOf(GameData gameData, StackEntry trigger, DynamicAmount amount) {
        return amountEvaluationService.evaluate(gameData, amount,
                AmountContext.forStackEntry(trigger, sourceOf(gameData, trigger)));
    }

    /** The most mana value the targets of {@code instruction} may have together, or {@code null} for no limit. */
    private Integer manaValueLimit(GameData gameData, StackEntry trigger, TargetInstruction instruction) {
        if (instruction.graveyardCards() != null) {
            // The limit fixed as the ability triggered, that of an object as it last existed (Soulshift X), or the one
            // its maker set; else the one its effects say, as it goes on the stack.
            DynamicAmount limit = instruction.graveyardCards().maxTotalManaValue();
            if (trigger.getGraveyardTargetMaxManaValue() != null || limit == null) {
                return trigger.getGraveyardTargetMaxManaValue();
            }
            return amountOf(gameData, trigger, limit);
        }
        return instruction.effects().stream()
                .filter(AggregateManaValueTargetEffect.class::isInstance)
                .map(AggregateManaValueTargetEffect.class::cast)
                .filter(effect -> effect.hasAggregateManaValueLimit()
                        && effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                .map(effect -> effect.dynamicMaxTotalManaValue() == null ? effect.maxTotalManaValue()
                        : amountOf(gameData, trigger, effect.dynamicMaxTotalManaValue()))
                .min(Integer::compare).orElse(null);
    }

    private int totalManaValue(GameData gameData, List<UUID> targetIds) {
        return targetIds.stream().mapToInt(id -> {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null) {
                return gameQueryService.getPermanentManaValue(gameData, permanent);
            }
            Card card = gameQueryService.findCardInGraveyardById(gameData, id);
            return card == null ? 0 : gameData.manaValueOf(card);
        }).sum();
    }

    private int totalPower(GameData gameData, List<UUID> cardIds) {
        return cardIds.stream().map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                .filter(Objects::nonNull)
                .map(card -> gameQueryService.getEffectiveCardPower(gameData, card)).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).sum();
    }

    /**
     * What a triggered ability divides among its targets as it goes on the stack (CR 601.2d via CR 603.3d).
     *
     * @param group       the target group it is divided among, or {@code null} for all of the ability's targets
     * @param counterType the counters distributed, or {@code null} for damage
     * @param total       how much is divided
     * @param partial     whether some of it may be left out
     */
    public record Division(TargetGroup group, CounterType counterType, int total, boolean partial) {
    }

    /** What {@code trigger} divides among its targets as it goes on the stack, or {@code null}. */
    public Division divisionOf(GameData gameData, StackEntry trigger) {
        Card card = trigger.getCard();
        for (CardEffect effect : trigger.getEffectsToResolve()) {
            CardEffect divided = effect;
            while (divided instanceof ConditionalEffect conditional) {
                divided = conditional.wrapped();
            }
            if (!divided.dividesAmongTargetsAsItGoesOnTheStack()) {
                continue;
            }
            TargetGroup group = card.getTargetGroups().stream()
                    .filter(candidate -> card.isEffectBoundToTargetGroup(effect, candidate.getIndex()))
                    .findFirst().orElse(null);
            if (divided instanceof DistributeCountersAmongTargetsEffect counters) {
                return new Division(group, counters.counterType(), amountOf(gameData, trigger, counters.total()),
                        counters.allowsPartialDistribution());
            }
            if (divided instanceof DealDividedDamageEffect damage) {
                return new Division(group, null, amountOf(gameData, trigger, damage.totalDamage()), false);
            }
        }
        return null;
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
     * The card's target groups {@code effects} choose, in order: those bound to them and the bare groups (no effect
     * bound) that belong to them, a bare group belonging to the ability of the next bound group after it ("target
     * attacking creature you control fights up to one target creature you don't control", Gimli's Reckless Might, whose
     * fight reads the first group by index). None when none is bound: the ability's targets are then what its effects
     * and its own filter say, whatever its card declares for another ability.
     */
    public static List<TargetGroup> targetGroupsOf(Card card, List<CardEffect> effects) {
        return card.getTargetGroups().stream()
                .filter(group -> card.bindsEffectToTargetGroup(group.getIndex())
                        ? effects.stream().anyMatch(effect -> card.isEffectBoundToTargetGroup(effect, group.getIndex()))
                        // What an Aura enchants (CR 303.4a) is no ability's target.
                        : !(card.isAura() && group.getIndex() == 0)
                        && nextBoundGroupIsOf(card, group.getIndex(), effects))
                .toList();
    }

    /**
     * Whether the bound group a bare group at {@code groupIndex} belongs to is bound to one of {@code effects}: the first
     * bound group after it, else, with none after it, the last one before it ("have target opponent gain control of
     * target permanent you control", Iroh, Tea Master, whose effect is bound to the player's group). False with none.
     */
    private static boolean nextBoundGroupIsOf(Card card, int groupIndex, List<CardEffect> effects) {
        TargetGroup previous = null;
        for (TargetGroup group : card.getTargetGroups()) {
            if (!card.bindsEffectToTargetGroup(group.getIndex())) {
                continue;
            }
            if (group.getIndex() > groupIndex) {
                return effects.stream().anyMatch(effect -> card.isEffectBoundToTargetGroup(effect, group.getIndex()));
            }
            previous = group;
        }
        // An Aura's bare group is what it enchants (a bestowed creature's), no ability's target.
        TargetGroup owner = previous;
        return owner != null && !card.isAura()
                && effects.stream().anyMatch(effect -> card.isEffectBoundToTargetGroup(effect, owner.getIndex()));
    }
}
