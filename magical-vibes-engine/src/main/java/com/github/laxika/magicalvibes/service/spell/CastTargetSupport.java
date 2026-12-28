package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TargetType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceSpellHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService.TargetGroupBounds;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Chooses the targets of a spell the cast session casts (CR 601.2c, {@link CastSessionService}), and tells whether it
 * has any. A spell that takes one target is asked with the session's own one-target choice; one that takes more is
 * asked group by group, in its target groups' order ({@link PermanentChoiceContext.FreeCastTargets}). A group of a
 * fixed number of targets is asked one target at a time; a group whose number may vary ("one or two target
 * creatures", "up to N") is asked as one choice of between its minimum and maximum, which announces how many it takes
 * with them ({@link MultiPermanentChoiceContext.FreeCastTargetGroup}). Once every group is chosen, the session's
 * target choice is completed with the whole list and the size of each group
 * ({@link PermanentChoiceSpellHandlerService#completeFreeCastTargets}).
 *
 * <p>A target is offered only when the targets chosen so far stay legal with it, judged as a hand cast's target list
 * is ({@link TargetLegalityService#allowsTargetsChosenSoFar}).
 */
@Component
public class CastTargetSupport {


    private final GameQueryService gameQueryService;
    private final TargetLegalityService targetLegalityService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ValidTargetService validTargetService;
    @Autowired
    @Lazy
    private PlayerInputService playerInputService;
    @Autowired
    @Lazy
    private PermanentChoiceSpellHandlerService permanentChoiceSpellHandlerService;

    public CastTargetSupport(GameQueryService gameQueryService, TargetLegalityService targetLegalityService,
                             PredicateEvaluationService predicateEvaluationService,
                             ValidTargetService validTargetService) {
        this.gameQueryService = gameQueryService;
        this.targetLegalityService = targetLegalityService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.validTargetService = validTargetService;
    }

    /**
     * Whether {@code card}, an instant or sorcery spell cast with {@code xValue} and {@code kicked}, may take more than
     * one target. A permanent spell's target groups are its abilities' (an Aura spell takes one target), so it is
     * asked with its cast's own choice.
     */
    public boolean takesSeveralTargets(GameData gameData, Card card, UUID controllerId, int xValue, boolean kicked) {
        if (!card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY)) {
            return false;
        }
        return targetLegalityService.spellTargetGroupBounds(gameData, card, controllerId, xValue, kicked).stream()
                .mapToLong(TargetGroupBounds::max).sum() > 1;
    }

    /**
     * The targets a cast's flow checks before it asks: {@code oneTargetCandidates}, its own one-target list, for a
     * spell that takes one target; for one that takes more, its first target's candidates when every group can be
     * given its least number of targets (CR 601.2c), else none, so the flow ends as it does for a spell with no legal
     * target. The card being cast is never among them: it is a spell on the stack as its targets are chosen
     * (CR 601.2a), an illegal target for itself (CR 115.5), though its flow may judge them while it is still in the
     * graveyard it is cast from.
     */
    public List<UUID> castableTargets(GameData gameData, Card card, List<CardEffect> spellEffects, UUID controllerId,
                                      int xValue, boolean kicked, List<UUID> oneTargetCandidates) {
        if (!takesSeveralTargets(gameData, card, controllerId, xValue, kicked)) {
            return oneTargetCandidates.contains(card.getId())
                    ? oneTargetCandidates.stream().filter(id -> !id.equals(card.getId())).toList()
                    : oneTargetCandidates;
        }
        return hasLegalGroupTargetSet(gameData, card, spellEffects, controllerId, xValue, kicked)
                ? firstCandidates(gameData, card, spellEffects, controllerId, xValue, kicked)
                : List.of();
    }

    /**
     * Whether {@code card} may be cast with {@code xValue} and {@code kicked} choosing no target at all, as every
     * target it could take is optional ("up to one target creature", X target creatures with X 0; CR 601.2c, 115.6).
     */
    public boolean mayTakeNoTargets(GameData gameData, Card card, List<CardEffect> spellEffects, UUID controllerId,
                                    int xValue, boolean kicked) {
        if (card.isAura()) {
            return false;
        }
        if (card.getTargetGroups().isEmpty()) {
            return EffectResolution.declaresOnlyOptionalTargets(spellEffects)
                    && (xValue == 0 || spellEffects.stream().noneMatch(CastTargetSupport::returnsExactlyXCards));
        }
        return targetLegalityService.spellTargetGroupBounds(gameData, card, controllerId, xValue, kicked).stream()
                .allMatch(group -> group.min() == 0)
                && card.getTargetGroups().stream().allMatch(group -> group.getDynamicMinTargets() == null);
    }

    private static boolean returnsExactlyXCards(CardEffect effect) {
        return effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect toBattlefield
                && toBattlefield.xScaled()
                || effect instanceof ReturnTargetCardsFromGraveyardToHandEffect toHand && toHand.xScaled();
    }

    /**
     * Whether {@code card} is cast with no target without asking its caster: every target it could take is optional
     * and none can be chosen, as no object is legal for any of them ({@code oneTargetCandidates}, its flow's own list,
     * for a spell that takes one) or it takes none at all (X target creatures with X 0).
     */
    public boolean choosesNoTargets(GameData gameData, Card card, List<CardEffect> spellEffects, UUID controllerId,
                                    int xValue, boolean kicked, List<UUID> oneTargetCandidates) {
        if (!mayTakeNoTargets(gameData, card, spellEffects, controllerId, xValue, kicked)) {
            return false;
        }
        PermanentChoiceContext.FreeCastTargets progress = new PermanentChoiceContext.FreeCastTargets(null, card,
                controllerId, spellEffects, xValue, kicked, List.of(), List.of());
        List<TargetGroupBounds> bounds = bounds(gameData, progress);
        if (!takesSeveralTargets(gameData, card, controllerId, xValue, kicked)) {
            return oneTargetCandidates.isEmpty()
                    || !bounds.isEmpty() && bounds.stream().allMatch(group -> group.max() == 0);
        }
        for (TargetGroupBounds group : bounds) {
            if (group.max() > 0 && !candidates(gameData, progress).isEmpty()) {
                return false;
            }
            progress = progress.withGroupFinished(0);
        }
        return true;
    }

    /**
     * Whether {@code card}, a spell that has targets, can be given a legal set of them (CR 601.2c): every target group
     * its least number of targets for a spell that takes more than one; for any other, one of
     * {@code oneTargetCandidates}, its flow's own one-target list, or none when it may take none.
     */
    public boolean hasLegalTargets(GameData gameData, Card card, List<CardEffect> spellEffects, UUID controllerId,
                                   int xValue, boolean kicked, Supplier<List<UUID>> oneTargetCandidates) {
        if (takesSeveralTargets(gameData, card, controllerId, xValue, kicked)) {
            return hasLegalGroupTargetSet(gameData, card, spellEffects, controllerId, xValue, kicked);
        }
        return mayTakeNoTargets(gameData, card, spellEffects, controllerId, xValue, kicked)
                || oneTargetCandidates.get().stream().anyMatch(id -> !id.equals(card.getId()));
    }

    /**
     * Whether {@code card}, kicked, could be given every target it then takes (CR 601.2c): a kicker that adds targets
     * is offered only then. A permanent spell's kicker adds its abilities' targets, chosen as they trigger.
     */
    public boolean kickedTargetsExist(GameData gameData, Card card, UUID controllerId) {
        return !card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY)
                || hasLegalGroupTargetSet(gameData, card, card.getCastingCostsAndSpellEffects(), controllerId, 0, true);
    }

    /**
     * Asks for the targets of a spell its flow is casting. One that takes a single target is asked with
     * {@code castChoice}, the flow's own choice, from {@code oneTargetCandidates}; one that takes more is asked group by
     * group and completes {@code castChoice} with all of them, and so is one whose only target is optional, as a
     * choice that may be left empty (CR 601.2c).
     */
    public void begin(GameData gameData, UUID controllerId, PermanentChoiceContext castChoice, Card card,
                      List<CardEffect> spellEffects, int xValue, boolean kicked, List<UUID> oneTargetCandidates,
                      String prompt) {
        PermanentChoiceContext.FreeCastTargets progress = new PermanentChoiceContext.FreeCastTargets(castChoice, card,
                controllerId, spellEffects, xValue, kicked, List.of(), List.of());
        if (takesSeveralTargets(gameData, card, controllerId, xValue, kicked)) {
            askNext(gameData, progress);
            return;
        }
        List<TargetGroupBounds> bounds = bounds(gameData, progress);
        if (!bounds.isEmpty() && bounds.getFirst().max() == 1
                && bounds.stream().skip(1).allMatch(group -> group.max() == 0)
                && mayTakeNoTargets(gameData, card, spellEffects, controllerId, xValue, kicked)) {
            askGroup(gameData, progress, bounds.getFirst(), oneTargetCandidates);
            return;
        }
        playerInputService.beginPermanentChoice(gameData, controllerId, oneTargetCandidates, castChoice, prompt);
    }

    /**
     * Asks for the targets of {@code card}'s target groups after its first, whose targets {@code firstGroup} are chosen
     * already (a division's, announced with their amounts: Magma Opus), each judged with them, and completes
     * {@code castChoice} with every target, the first group's leading.
     */
    public void beginAfterFirstGroup(GameData gameData, UUID controllerId, PermanentChoiceContext castChoice,
                                     Card card, List<CardEffect> spellEffects, int xValue, boolean kicked,
                                     List<UUID> firstGroup) {
        askNext(gameData, new PermanentChoiceContext.FreeCastTargets(castChoice, card, controllerId, spellEffects,
                xValue, kicked, firstGroup, List.of(firstGroup.size())));
    }

    /**
     * Takes the target chosen, one of those offered, for the group being chosen one target at a time, and asks for
     * the next. The whole list is judged again as the cast is completed.
     */
    public void answerTarget(GameData gameData, UUID targetId, PermanentChoiceContext.FreeCastTargets progress) {
        askNext(gameData, progress.withTargets(List.of(targetId)));
    }

    /**
     * Rejects an answer to a group's choice that is too short, not legal as a whole or without a target for a player the
     * spell takes one for, before the choice is closed,
     * so the player answers again.
     */
    public void validateGroupAnswer(GameData gameData, MultiPermanentChoiceContext.FreeCastTargetGroup group,
                                    List<UUID> targetIds) {
        if (targetIds.size() < group.minTargets()) {
            throw new IllegalStateException("Too few targets selected");
        }
        boolean loneTarget = targetIds.size() <= 1 && group.progress().chosenTargets().isEmpty();
        // A target chosen alone was judged as it was offered.
        if (!loneTarget && !allows(gameData, group.progress().withTargets(targetIds))) {
            throw new IllegalStateException("Those targets can't be chosen together");
        }
        if (!loneTarget && !leavesLegalTargetSet(gameData, group, targetIds)) {
            throw new IllegalStateException("Those targets leave no legal target for the rest of the spell");
        }
        if (leavesOutPlayer(gameData, group.progress(), targetIds)) {
            throw new IllegalStateException("Must choose a target for each player who controls one");
        }
    }

    /**
     * Whether {@code targetIds}, each of them offered for {@code group}, can be chosen together and leave the rest of
     * the spell its targets. Their number isn't judged: more of the group's targets may follow.
     */
    public boolean canChooseTogether(GameData gameData, MultiPermanentChoiceContext.FreeCastTargetGroup group,
                                     List<UUID> targetIds) {
        return allows(gameData, group.progress().withTargets(targetIds))
                && leavesLegalTargetSet(gameData, group, targetIds);
    }

    private boolean leavesLegalTargetSet(GameData gameData, MultiPermanentChoiceContext.FreeCastTargetGroup group,
                                         List<UUID> targetIds) {
        PermanentChoiceContext.FreeCastTargets chosen = group.progress().withTargets(targetIds);
        return leavesLegalTargetSet(gameData, chosen.withGroupFinished(chosen.chosenInGroup()),
                bounds(gameData, chosen));
    }

    /**
     * Whether {@code targetIds}, chosen for the spell's last group, leave out a player the spell takes a target for
     * ("for each player, choose target permanent that player controls") though that player controls one it could take
     * (CR 601.2c).
     */
    private boolean leavesOutPlayer(GameData gameData, PermanentChoiceContext.FreeCastTargets progress,
                                    List<UUID> targetIds) {
        MultiTargetConstraint constraint = progress.card().getMultiTargetConstraint();
        List<TargetGroupBounds> bounds = bounds(gameData, progress);
        if (constraint == null || !constraint.requiresTargetForEachPlayer()
                || progress.groupSizes().size() + 1 < bounds.size()) {
            return false;
        }
        Set<UUID> targeted = new HashSet<>();
        progress.withTargets(targetIds).chosenTargets()
                .forEach(id -> targeted.add(targetLegalityService.controllerOfTarget(gameData, id)));
        return completableCandidates(gameData, progress, bounds).stream()
                .map(id -> targetLegalityService.controllerOfTarget(gameData, id))
                .anyMatch(controllerId -> !targeted.contains(controllerId));
    }

    /** Takes every target chosen for a group whose number may vary, and asks for the next group. */
    public void answerGroup(GameData gameData, MultiPermanentChoiceContext.FreeCastTargetGroup group,
                            List<UUID> targetIds) {
        PermanentChoiceContext.FreeCastTargets progress = group.progress().withTargets(targetIds);
        askNext(gameData, progress.withGroupFinished(progress.chosenInGroup()));
    }

    /**
     * Asks for the next target or group, finishing each group as it reaches its maximum or runs out of legal targets
     * past its minimum. Once every group is chosen, completes the cast's own target choice with them.
     */
    private void askNext(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        List<TargetGroupBounds> bounds = bounds(gameData, progress);
        while (progress.groupSizes().size() < bounds.size()) {
            TargetGroupBounds group = bounds.get(progress.groupSizes().size());
            int chosen = progress.chosenInGroup();
            if (chosen >= group.max()) {
                progress = progress.withGroupFinished(chosen);
                continue;
            }
            List<UUID> candidates = completableCandidates(gameData, progress, bounds);
            if (candidates.isEmpty()) {
                if (chosen < group.min()) {
                    // Every group could be given its least targets before the first was asked, so only a target
                    // leaving since then ends here: the cast's own choice finds its targets gone.
                    complete(gameData, progress.withGroupFinished(chosen));
                    return;
                }
                progress = progress.withGroupFinished(chosen);
                continue;
            }
            String prompt = "Choose a target for " + progress.card().getName() + ".";
            if (group.min() == group.max()) {
                playerInputService.beginPermanentChoice(gameData, progress.controllerId(), candidates,
                        progress,
                        prompt);
                return;
            }
            askGroup(gameData, progress, group, candidates);
            return;
        }
        complete(gameData, progress);
    }

    /** Asks for the targets of {@code group}, whose number may vary, among {@code candidates} in one choice. */
    private void askGroup(GameData gameData, PermanentChoiceContext.FreeCastTargets progress, TargetGroupBounds group,
                          List<UUID> candidates) {
        List<UUID> permanents = new ArrayList<>();
        List<UUID> players = new ArrayList<>();
        List<UUID> cards = new ArrayList<>();
        for (UUID candidate : candidates) {
            if (gameData.playerIds.contains(candidate)) {
                players.add(candidate);
            } else if (gameQueryService.findPermanentById(gameData, candidate) != null) {
                permanents.add(candidate);
            } else {
                cards.add(candidate);
            }
        }
        int chosen = progress.chosenInGroup();
        String range = group.min() == 0 ? "up to " + group.max() : group.min() + " to " + group.max();
        playerInputService.beginMultiPermanentOrPlayerChoice(gameData, progress.controllerId(), permanents,
                players, cards, Math.min(candidates.size(), group.max() - chosen),
                new MultiPermanentChoiceContext.FreeCastTargetGroup(progress, group.min() - chosen),
                "Choose " + range + (group.max() == 1 ? " target" : " targets") + " for "
                        + progress.card().getName() + ".");
    }

    private void complete(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        List<Integer> sizes = new ArrayList<>(progress.groupSizes());
        while (sizes.size() < progress.card().getTargetGroups().size()) {
            sizes.add(0);
        }
        permanentChoiceSpellHandlerService.completeFreeCastTargets(gameData,
                new PermanentChoiceContext.FreeCastTargets(progress.castChoice(), progress.card(),
                        progress.controllerId(), progress.spellEffects(), progress.xValue(), progress.kicked(),
                        progress.chosenTargets(), sizes));
    }

    /** Whether a full legal set of targets exists (CR 601.2c): every group given its least number of targets. */
    private boolean hasLegalGroupTargetSet(GameData gameData, Card card, List<CardEffect> spellEffects,
                                           UUID controllerId, int xValue, boolean kicked) {
        PermanentChoiceContext.FreeCastTargets progress = new PermanentChoiceContext.FreeCastTargets(null, card,
                controllerId, spellEffects, xValue, kicked, List.of(), List.of());
        return leavesLegalTargetSet(gameData, progress, bounds(gameData, progress));
    }

    private List<UUID> firstCandidates(GameData gameData, Card card, List<CardEffect> spellEffects,
                                       UUID controllerId, int xValue, boolean kicked) {
        PermanentChoiceContext.FreeCastTargets progress = new PermanentChoiceContext.FreeCastTargets(null, card,
                controllerId, spellEffects, xValue, kicked, List.of(), List.of());
        return completableCandidates(gameData, progress, bounds(gameData, progress));
    }

    /**
     * The {@link #candidates} that leave every target still required a legal choice: every target must be chosen
     * (CR 601.2c), so one that leaves none for a later target (Searing Blaze's player who controls no creature) isn't
     * offered.
     */
    private List<UUID> completableCandidates(GameData gameData, PermanentChoiceContext.FreeCastTargets progress,
                                             List<TargetGroupBounds> bounds) {
        return gameQueryService.withQueryScope(gameData, () -> candidates(gameData, progress).stream()
                .filter(id -> leavesLegalTargetSet(gameData, progress.withTargets(List.of(id)), bounds))
                .toList());
    }

    /** Whether the targets chosen so far can be completed: every group given its least number of legal targets. */
    private boolean leavesLegalTargetSet(GameData gameData, PermanentChoiceContext.FreeCastTargets progress,
                                         List<TargetGroupBounds> bounds) {
        return gameQueryService.withQueryScope(gameData,
                () -> leavesLegalTargetSet(gameData, progress, bounds, new HashSet<>()));
    }

    /** Tries each candidate for the next required target in turn, {@code tried} holding the choices already judged. */
    private boolean leavesLegalTargetSet(GameData gameData, PermanentChoiceContext.FreeCastTargets chosen,
                                         List<TargetGroupBounds> bounds, Set<ChosenTargets> tried) {
        PermanentChoiceContext.FreeCastTargets progress = chosen;
        while (progress.groupSizes().size() < bounds.size()
                && progress.chosenInGroup() >= bounds.get(progress.groupSizes().size()).min()) {
            progress = progress.withGroupFinished(progress.chosenInGroup());
        }
        int group = progress.groupSizes().size();
        if (group >= bounds.size()) {
            return true;
        }
        if (!tried.add(ChosenTargets.of(progress))) {
            return false;
        }
        List<UUID> candidates = candidates(gameData, progress);
        int missing = bounds.get(group).min() - progress.chosenInGroup();
        if (candidates.size() < missing) {
            return false;
        }
        boolean lastRequiredGroup = bounds.stream().skip(group + 1L).allMatch(later -> later.min() == 0);
        if (lastRequiredGroup && (missing == 1 || progress.card().getMultiTargetConstraint() == null)) {
            return true;
        }
        if (!progress.chosenTargets().isEmpty() && !laterGroupsHaveCandidates(gameData, progress, bounds)) {
            return false;
        }
        for (UUID candidate : candidates) {
            if (leavesLegalTargetSet(gameData, progress.withTargets(List.of(candidate)), bounds, tried)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether each group after the one being chosen has enough candidates beside the targets chosen so far, the groups
     * between left empty: refuses a hopeless choice without trying the groups between together. Asked once the first
     * target is chosen, as a restriction may judge every other target by it.
     */
    private boolean laterGroupsHaveCandidates(GameData gameData, PermanentChoiceContext.FreeCastTargets chosen,
                                              List<TargetGroupBounds> bounds) {
        PermanentChoiceContext.FreeCastTargets progress = chosen;
        while (progress.groupSizes().size() < bounds.size() - 1) {
            progress = progress.withGroupFinished(progress.chosenInGroup());
            int required = bounds.get(progress.groupSizes().size()).min();
            if (required > 0 && candidates(gameData, progress).size() < required) {
                return false;
            }
        }
        return true;
    }

    /**
     * The targets chosen so far as far as they decide which others may join them: the first, by which a restriction may
     * judge the rest, and each group's, in any order.
     */
    private record ChosenTargets(UUID first, List<Set<UUID>> groups) {

        private static ChosenTargets of(PermanentChoiceContext.FreeCastTargets progress) {
            List<UUID> targets = progress.chosenTargets();
            List<Set<UUID>> groups = new ArrayList<>();
            int from = 0;
            for (int size : progress.groupSizes()) {
                groups.add(Set.copyOf(targets.subList(from, from + size)));
                from += size;
            }
            groups.add(Set.copyOf(targets.subList(from, targets.size())));
            return new ChosenTargets(targets.isEmpty() ? null : targets.getFirst(), groups);
        }
    }

    /**
     * The objects and players that may be the next target of the group being chosen; never the card being cast, a
     * spell that can't target itself (CR 115.5) though it may still be in the graveyard it is cast from.
     */
    private List<UUID> candidates(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        List<UUID> pool = new ArrayList<>(gameData.orderedPlayerIds);
        gameData.forEachPermanent((ignored, permanent) -> pool.add(permanent.getId()));
        gameData.playerGraveyards.values().forEach(graveyard -> graveyard.stream()
                .filter(card -> !card.getId().equals(progress.card().getId()))
                .forEach(card -> pool.add(card.getId())));
        gameData.stack.stream().map(StackEntry::getTargetableId).forEach(pool::add);
        List<UUID> candidates = gameQueryService.withQueryScope(gameData, () -> pool.stream()
                .filter(candidate -> allows(gameData, progress.withTargets(List.of(candidate))))
                .toList());
        return gameQueryService.choosablePermanentIds(gameData, candidates);
    }

    /** Whether {@code progress}'s targets stay legal, the group being chosen holding those past its finished ones. */
    private boolean allows(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        List<Integer> sizes = new ArrayList<>(progress.groupSizes());
        sizes.add(progress.chosenInGroup());
        return targetLegalityService.allowsTargetsChosenSoFar(gameData, progress.card(), progress.chosenTargets(),
                sizes, progress.controllerId(), progress.xValue(), progress.kicked(), progress.spellEffects());
    }

    /** How many targets each group takes from the spell's caster: none for a target an opponent chooses (CR 601.2c). */
    private List<TargetGroupBounds> bounds(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        List<TargetGroupBounds> bounds = targetLegalityService.spellTargetGroupBounds(gameData, progress.card(),
                progress.controllerId(), progress.xValue(), progress.kicked());
        List<Integer> opponentsTargets = progress.card().getOpponentChosenSpellTargetIndices();
        if (opponentsTargets.isEmpty()) {
            return bounds;
        }
        List<TargetGroupBounds> castersBounds = new ArrayList<>();
        int position = 0;
        for (TargetGroupBounds group : bounds) {
            castersBounds.add(opponentsTargets.contains(position)
                    ? new TargetGroupBounds(group.groupIndex(), 0, 0) : group);
            position += group.max();
        }
        return castersBounds;
    }

    /**
     * The candidates for the first target of {@code card}, a prepared spell whose effects are {@code spellEffects}: its
     * first slot's for a spell that takes more than one target, else every legal target of its effects.
     */
    public List<UUID> firstSlotCandidates(GameData gameData, Card card, List<CardEffect> spellEffects,
                                          UUID controllerId) {
        return firstSlotCandidates(gameData, card, spellEffects, controllerId, 0);
    }

    /**
     * The candidates for the first target of {@code card}, as {@link #firstSlotCandidates(GameData, Card, List, UUID)}
     * gives them, a single target judged with the X its cast announced, which it announces before its targets
     * (CR 601.2b, 601.2c): Entrancing Melody's creature with mana value X.
     */
    public List<UUID> firstSlotCandidates(GameData gameData, Card card, List<CardEffect> spellEffects,
                                          UUID controllerId, int xValue) {
        if (card.getMaxTargets() > 1) {
            return nextSlotCandidates(gameData, card, controllerId, List.of());
        }
        return effectTargetCandidates(gameData, card, spellEffects, controllerId, xValue);
    }

    /**
     * Every object that is a legal target for the prepared spell's effects, ignoring per-slot target
     * filters — for a single target, or a target group declared without a filter (Fire's "any
     * target").
     */
    public List<UUID> effectTargetCandidates(GameData gameData, Card card, List<CardEffect> spellEffects,
                                             UUID controllerId) {
        return effectTargetCandidates(gameData, card, spellEffects, controllerId, 0);
    }

    /**
     * Every legal target of the prepared spell's effects, as
     * {@link #effectTargetCandidates(GameData, Card, List, UUID)} gives them, each judged with {@code xValue}, the X
     * its cast announced (CR 601.2b). A target only a teamwork cost paid would make legal is among them when its caster
     * could pay that cost, which the cast then asks for ({@link #needsTeamwork}).
     */
    public List<UUID> effectTargetCandidates(GameData gameData, Card card, List<CardEffect> spellEffects,
                                             UUID controllerId, int xValue) {
        Set<UUID> candidates = new LinkedHashSet<>(flatSingleTargetCandidates(gameData, card, controllerId));
        candidates.addAll(gameData.orderedPlayerIds);
        gameData.forEachPermanent((ignored, permanent) -> candidates.add(permanent.getId()));
        Set<TargetType> preparedTargetTypes = EffectResolution.computeAllowedTargets(
                spellEffects, List.of(), card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
        if (preparedTargetTypes.contains(TargetType.GRAVEYARD)) {
            gameData.playerGraveyards.values().forEach(graveyard ->
                    graveyard.forEach(graveyardCard -> candidates.add(graveyardCard.getId())));
        }

        return gameQueryService.withQueryScope(gameData, () -> {
            boolean teamwork = validTargetService.hasAvailableTeamworkPayment(gameData, card, controllerId);
            List<UUID> legal = new ArrayList<>();
            for (UUID candidate : candidates) {
                if (isLegalTarget(gameData, card, spellEffects, controllerId, xValue, candidate, false)
                        || teamwork
                        && isLegalTarget(gameData, card, spellEffects, controllerId, xValue, candidate, true)) {
                    legal.add(candidate);
                }
            }
            return legal;
        });
    }

    /**
     * Whether {@code targetId}, chosen for {@code card}, whose targeting effects are {@code spellEffects}, is legal
     * only if its teamwork cost is paid ("If this spell's additional cost was paid, instead ..."): paying it is
     * announced before the targets (CR 601.2b, 601.2c), though a cast made step by step is asked for the creatures
     * after them.
     */
    public boolean needsTeamwork(GameData gameData, Card card, List<CardEffect> spellEffects, UUID controllerId,
                                 int xValue, UUID targetId) {
        return targetId != null
                && !isLegalTarget(gameData, card, spellEffects, controllerId, xValue, targetId, false)
                && isLegalTarget(gameData, card, spellEffects, controllerId, xValue, targetId, true);
    }

    /** Whether {@code targetId} is a legal target of {@code card}'s effects, its teamwork cost paid or not. */
    private boolean isLegalTarget(GameData gameData, Card card, List<CardEffect> spellEffects, UUID controllerId,
                                  int xValue, UUID targetId, boolean teamworkCostPaid) {
        List<CardEffect> effects = EffectResolution.resolveEffects(spellEffects, null, null, null, teamworkCostPaid);
        Set<TargetType> targetTypes = EffectResolution.computeAllowedTargets(
                effects, List.of(), card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
        if (gameQueryService.findCardInGraveyardById(gameData, targetId) != null) {
            return targetTypes.contains(TargetType.GRAVEYARD) && targetLegalityService.checkEffectTargetInZone(
                    gameData, card, effects, targetId, Zone.GRAVEYARD, xValue, controllerId).isEmpty();
        }
        if (gameQueryService.findCardInExileById(gameData, targetId) != null) {
            return targetTypes.contains(TargetType.EXILE) && targetLegalityService.checkEffectTargetInZone(
                    gameData, card, effects, targetId, Zone.EXILE, xValue, controllerId).isEmpty();
        }
        return targetLegalityService.checkSpellTargeting(gameData, card, effects, targetId, null, controllerId, true,
                xValue, false, false, teamworkCostPaid).isEmpty();
    }

    /**
     * Legal candidates for the next target slot (position = {@code chosenTargets.size()}) of a
     * multi-target spell, reusing the normal cast path's per-slot validation. Permanent, player,
     * graveyard, and exile candidates are concatenated; already-chosen targets are excluded by the
     * underlying validator.
     */
    public List<UUID> nextSlotCandidates(GameData gameData, Card card, UUID controllerId, List<UUID> chosenTargets) {
        return nextSlotCandidates(gameData, card, controllerId, chosenTargets, null);
    }

    /**
     * Legal candidates for the next target slot of a prepared modal spell, evaluated against the
     * modes {@code modeEncoding} selects, as a normal cast of those modes would be.
     */
    public List<UUID> nextSlotCandidates(GameData gameData, Card card, UUID controllerId, List<UUID> chosenTargets,
                                         Integer modeEncoding) {
        ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                gameData, card, controllerId, chosenTargets, modeEncoding);
        List<UUID> candidates = new ArrayList<>();
        candidates.addAll(response.validPermanentIds());
        candidates.addAll(response.validPlayerIds());
        candidates.addAll(response.validGraveyardCardIds());
        candidates.addAll(response.validExiledCardIds());
        return candidates;
    }

    /**
     * Historical single-target candidate list (permanents matching the card's target filter, or all
     * creatures when unfiltered, that the spell could legally target, plus every player when the spell can target
     * players, plus the legal
     * graveyard cards when the spell targets a card in a graveyard — cipher copies of cards such as
     * Midnight Recovery would otherwise never find a target).
     */
    public List<UUID> flatSingleTargetCandidates(GameData gameData, Card card, UUID controllerId) {
        Set<TargetType> allowedTargets = EffectResolution.computeAllowedTargets(card);
        List<UUID> validTargets = new ArrayList<>();

        if (allowedTargets.contains(TargetType.PERMANENT)) {
            for (UUID pid : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
                if (battlefield == null) {
                    continue;
                }
                for (Permanent p : battlefield) {
                    boolean matches = card.getTargetFilter() instanceof PermanentPredicateTargetFilter filter
                            ? predicateEvaluationService.matchesPermanentPredicate(gameData, p, filter.predicate())
                            : gameQueryService.isCreature(gameData, p);
                    // Hexproof, shroud, protection and the other targeting rules, as for a player candidate
                    // (CR 702.11b, 702.16b).
                    if (matches && targetLegalityService.checkSpellTargeting(
                            gameData, card, p.getId(), null, controllerId).isEmpty()) {
                        validTargets.add(p.getId());
                    }
                }
            }
        }

        if (allowedTargets.contains(TargetType.PLAYER)) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (targetLegalityService.checkSpellTargeting(
                        gameData, card, playerId, null, controllerId).isEmpty()) {
                    validTargets.add(playerId);
                }
            }
        }

        if (!allowedTargets.contains(TargetType.PLAYER)
                && card.getTargetFilter() instanceof PlayerPredicateTargetFilter) {
            // A declared "target opponent / target player" group whose effects don't name a player target
            // themselves (Rousing Refrain's amount reads the targeted player's hand).
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (targetLegalityService.checkSpellTargeting(
                        gameData, card, playerId, null, controllerId).isEmpty()) {
                    validTargets.add(playerId);
                }
            }
        }

        if (allowedTargets.contains(TargetType.SPELL_ON_STACK)) {
            for (var stackEntry : gameData.stack) {
                UUID targetId = stackEntry.getTargetableId();
                if (targetLegalityService.checkSpellTargetOnStack(
                        gameData, targetId, TargetLegalityService.stackTargetFilter(card.getTargetFilter(),
                                card.getCastingCostsAndSpellEffects()), controllerId).isEmpty()) {
                    validTargets.add(targetId);
                }
            }
        }

        if (allowedTargets.contains(TargetType.GRAVEYARD)) {
            validTargets.addAll(validTargetService
                    .computeValidTargetsForSpell(gameData, card, controllerId, List.of())
                    .validGraveyardCardIds());
        }

        if (allowedTargets.contains(TargetType.EXILE)) {
            validTargets.addAll(validTargetService
                    .computeValidTargetsForSpell(gameData, card, controllerId, List.of())
                    .validExiledCardIds());
        }

        return validTargets;
    }
}
