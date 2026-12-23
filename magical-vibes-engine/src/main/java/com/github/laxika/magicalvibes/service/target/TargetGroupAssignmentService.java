package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Assigns overlapping target cards to distinct declared color groups. */
@Service
@RequiredArgsConstructor
public class TargetGroupAssignmentService {

    private static final List<CardColor> COLORS = List.of(
            CardColor.WHITE, CardColor.BLUE, CardColor.BLACK, CardColor.RED, CardColor.GREEN);

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    /**
     * Assigns each occurrence to an optional permanent target group with room left. A target that fits
     * several groups goes to the group with the smallest capacity first (ties keep declaration order),
     * so a creature an opponent controls chosen for "up to two target creatures" and "up to one target
     * creature an opponent controls" lands in the narrower group instead of filling the first one.
     */
    public Optional<Assignment> assignOptionalPermanentGroups(GameData gameData, Card card,
            UUID controllerId, List<UUID> targetIds) {
        List<TargetGroup> groups = card.getTargetGroups();
        List<List<Integer>> groupToTargets = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            groupToTargets.add(new ArrayList<>());
        }
        List<Integer> groupOrder = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            groupOrder.add(i);
        }
        groupOrder.sort(java.util.Comparator.comparingInt(index -> groups.get(index).getMaxTargets()));
        FilterContext context = FilterContext.of(gameData).withSourceControllerId(controllerId)
                .withSourceCardId(card.getId());
        if (!assignPermanentTarget(gameData, targetIds, groups, groupOrder, context, groupToTargets, 0)) {
            return Optional.empty();
        }
        List<UUID> ordered = new ArrayList<>();
        List<Integer> sizes = new ArrayList<>();
        for (List<Integer> positions : groupToTargets) {
            sizes.add(positions.size());
            positions.stream().sorted().forEach(position -> ordered.add(targetIds.get(position)));
        }
        return Optional.of(new Assignment(ordered, sizes));
    }

    /**
     * Assigns each targeted graveyard card to a distinct optional graveyard target group whose
     * filter it satisfies, so a lone sorcery chosen for a "up to one instant and/or up to one
     * sorcery" spell lands in the sorcery group rather than the first group. When the targets can be assigned in
     * several ways the caster chooses (CR 601.2c): the result then names the first target whose group is open and the
     * groups it may be chosen for, each leaving the later targets a group.
     *
     * @param chosenGroups the groups, by index, the caster chose for the first of {@code targetIds}
     * @return empty when the targets can't all be assigned
     */
    public Optional<GraveyardGroups> assignOptionalGraveyardGroups(GameData gameData, Card card,
            List<UUID> targetIds, int xValue, List<Integer> chosenGroups) {
        List<Integer> chosen = new ArrayList<>(chosenGroups);
        while (true) {
            Map<List<Integer>, Assignment> assignments = new LinkedHashMap<>();
            collectGraveyardAssignments(gameData, card, xValue, targetIds, chosen, new ArrayList<>(), assignments);
            if (assignments.isEmpty()) {
                return Optional.empty();
            }
            if (new HashSet<>(assignments.values()).size() == 1) {
                return Optional.of(new GraveyardGroups(assignments.values().iterator().next(), null, List.of(), chosen));
            }
            int position = chosen.size();
            List<Integer> options = assignments.keySet().stream().map(groups -> groups.get(position)).distinct()
                    .sorted().toList();
            if (options.size() > 1) {
                return Optional.of(new GraveyardGroups(null, targetIds.get(position), options, chosen));
            }
            chosen.add(options.getFirst());
        }
    }

    /**
     * Adds each way to give every target a group of its own, the first ones as {@code chosen} says, to
     * {@code assignments}, keyed by the group of each target ({@code groupOfTarget} so far).
     */
    private void collectGraveyardAssignments(GameData gameData, Card card, int xValue, List<UUID> targets,
            List<Integer> chosen, List<Integer> groupOfTarget, Map<List<Integer>, Assignment> assignments) {
        List<TargetGroup> groups = card.getTargetGroups();
        int targetIndex = groupOfTarget.size();
        if (targetIndex == targets.size()) {
            List<UUID> ordered = new ArrayList<>();
            List<Integer> sizes = new ArrayList<>();
            for (int groupIndex = 0; groupIndex < groups.size(); groupIndex++) {
                int position = groupOfTarget.indexOf(groupIndex);
                sizes.add(position < 0 ? 0 : 1);
                if (position >= 0) ordered.add(targets.get(position));
            }
            assignments.put(List.copyOf(groupOfTarget), new Assignment(ordered, sizes));
            return;
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targets.get(targetIndex));
        UUID ownerId = graveyardCard == null ? null : gameQueryService.findGraveyardOwnerById(gameData, graveyardCard.getId());
        if (graveyardCard == null || ownerId == null) return;
        for (int groupIndex = 0; groupIndex < groups.size(); groupIndex++) {
            if (groupOfTarget.contains(groupIndex)
                    || targetIndex < chosen.size() && chosen.get(targetIndex) != groupIndex) continue;
            if (!(groups.get(groupIndex).getFilter() instanceof GraveyardCardPredicateTargetFilter filter)
                    || filter.predicate() != null && !predicateEvaluationService.matchesCardPredicate(
                    graveyardCard, filter.predicate(), card.getId(), gameData, ownerId, null, null, xValue)) continue;
            groupOfTarget.add(groupIndex);
            collectGraveyardAssignments(gameData, card, xValue, targets, chosen, groupOfTarget, assignments);
            groupOfTarget.removeLast();
        }
    }

    /**
     * Pairs each announced target of an ability whose target slots are all optional ("up to one target
     * artifact, up to one target creature, and up to one target land") with the distinct slot it fills,
     * so each target is rechecked on resolution against the instance of "target" it was chosen for
     * (CR 608.2b). A target keeps its own list position's slot when that slot accepts it, and otherwise
     * moves to another free slot that does: omitting an earlier slot shifts later targets forward, and
     * a list need not follow slot order. The same permanent may fill several slots (CR 601.2c). A
     * target that isn't a battlefield permanent keeps its own position's slot.
     *
     * @return the slot index for each target position, or empty when the targets can't all be placed
     */
    public Optional<List<Integer>> assignOptionalSlots(GameData gameData, List<TargetFilter> slots,
            List<UUID> targetIds, FilterContext context) {
        if (targetIds.size() > slots.size()) return Optional.empty();
        int[] slotForTarget = new int[targetIds.size()];
        boolean[] usedSlots = new boolean[slots.size()];
        if (!assignOptionalSlot(gameData, slots, targetIds, context, slotForTarget, usedSlots, 0)) {
            return Optional.empty();
        }
        return Optional.of(Arrays.stream(slotForTarget).boxed().toList());
    }

    private boolean assignOptionalSlot(GameData gameData, List<TargetFilter> slots, List<UUID> targets,
            FilterContext context, int[] slotForTarget, boolean[] usedSlots, int targetIndex) {
        if (targetIndex == targets.size()) return true;
        Permanent permanent = gameQueryService.findPermanentById(gameData, targets.get(targetIndex));
        List<Integer> candidates = new ArrayList<>();
        candidates.add(targetIndex);
        if (permanent != null) {
            for (int slot = 0; slot < slots.size(); slot++) {
                if (slot != targetIndex) candidates.add(slot);
            }
        }
        for (int slot : candidates) {
            if (slot >= slots.size() || usedSlots[slot]) continue;
            if (permanent != null && slots.get(slot) != null
                    && predicateEvaluationService.checkTargetFilter(slots.get(slot), permanent, context).isPresent()) {
                continue;
            }
            usedSlots[slot] = true;
            slotForTarget[targetIndex] = slot;
            if (assignOptionalSlot(gameData, slots, targets, context, slotForTarget, usedSlots, targetIndex + 1)) {
                return true;
            }
            usedSlots[slot] = false;
        }
        return false;
    }

    /** Whether a target group's filter selects battlefield permanents (including "you control" wording). */
    public static boolean isPermanentGroupFilter(TargetFilter filter) {
        return filter instanceof PermanentPredicateTargetFilter
                || filter instanceof ControlledPermanentPredicateTargetFilter;
    }

    private boolean assignPermanentTarget(GameData gameData, List<UUID> targets, List<TargetGroup> groups,
            List<Integer> groupOrder, FilterContext context, List<List<Integer>> groupToTargets,
            int targetIndex) {
        if (targetIndex == targets.size()) return true;
        Permanent permanent = gameQueryService.findPermanentById(gameData, targets.get(targetIndex));
        if (permanent == null) return false;
        for (int groupIndex : groupOrder) {
            List<Integer> assigned = groupToTargets.get(groupIndex);
            if (assigned.size() >= groups.get(groupIndex).getMaxTargets()) continue;
            if (!isPermanentGroupFilter(groups.get(groupIndex).getFilter())
                    || predicateEvaluationService.checkTargetFilter(
                            groups.get(groupIndex).getFilter(), permanent, context).isPresent()) continue;
            assigned.add(targetIndex);
            if (assignPermanentTarget(gameData, targets, groups, groupOrder, context, groupToTargets,
                    targetIndex + 1)) return true;
            assigned.remove(assigned.size() - 1);
        }
        return false;
    }

    public Optional<Assignment> assignDistinctColors(GameData gameData, List<UUID> targetIds) {
        if (targetIds == null || targetIds.size() > COLORS.size()
                || targetIds.stream().distinct().count() != targetIds.size()) {
            return Optional.empty();
        }

        List<Set<CardColor>> targetColors = new ArrayList<>(targetIds.size());
        for (UUID targetId : targetIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, targetId);
            if (card == null) {
                return Optional.empty();
            }
            targetColors.add(gameQueryService.getEffectiveCardColors(gameData, card));
        }

        int[] colorToTarget = new int[COLORS.size()];
        Arrays.fill(colorToTarget, -1);
        for (int targetIndex = 0; targetIndex < targetColors.size(); targetIndex++) {
            boolean[] seenColors = new boolean[COLORS.size()];
            if (!assignTarget(targetIndex, targetColors, colorToTarget, seenColors)) {
                return Optional.empty();
            }
        }

        List<UUID> orderedTargetIds = new ArrayList<>(targetIds.size());
        List<Integer> groupSizes = new ArrayList<>(COLORS.size());
        for (int colorIndex = 0; colorIndex < COLORS.size(); colorIndex++) {
            int targetIndex = colorToTarget[colorIndex];
            if (targetIndex >= 0) {
                orderedTargetIds.add(targetIds.get(targetIndex));
                groupSizes.add(1);
            } else {
                groupSizes.add(0);
            }
        }
        return Optional.of(new Assignment(orderedTargetIds, groupSizes));
    }

    private boolean assignTarget(int targetIndex, List<Set<CardColor>> targetColors,
                                 int[] colorToTarget, boolean[] seenColors) {
        for (int colorIndex = 0; colorIndex < COLORS.size(); colorIndex++) {
            if (seenColors[colorIndex] || !targetColors.get(targetIndex).contains(COLORS.get(colorIndex))) {
                continue;
            }
            seenColors[colorIndex] = true;
            int previousTarget = colorToTarget[colorIndex];
            if (previousTarget < 0
                    || assignTarget(previousTarget, targetColors, colorToTarget, seenColors)) {
                colorToTarget[colorIndex] = targetIndex;
                return true;
            }
        }
        return false;
    }

    public record Assignment(List<UUID> orderedTargetIds, List<Integer> groupSizes) {
        public Assignment {
            orderedTargetIds = List.copyOf(orderedTargetIds);
            groupSizes = List.copyOf(groupSizes);
        }
    }

    /**
     * How the targets of a spell with several "up to one target [quality] card" groups are assigned to them: the only
     * way, {@code assignment}; or, when it is {@code null}, a question for the caster, {@code options} being the groups
     * {@code askedTargetId} may be chosen for and {@code chosenGroups} those of the targets before it.
     */
    public record GraveyardGroups(Assignment assignment, UUID askedTargetId, List<Integer> options,
                                  List<Integer> chosenGroups) {
        public GraveyardGroups {
            options = List.copyOf(options);
            chosenGroups = List.copyOf(chosenGroups);
        }
    }
}
