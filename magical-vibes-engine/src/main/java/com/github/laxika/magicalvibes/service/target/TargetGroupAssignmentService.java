package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Assigns targets that fit several optional target groups to the group each is a target of. */
@Service
@RequiredArgsConstructor
public class TargetGroupAssignmentService {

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

    public record Assignment(List<UUID> orderedTargetIds, List<Integer> groupSizes) {
        public Assignment {
            orderedTargetIds = List.copyOf(orderedTargetIds);
            groupSizes = List.copyOf(groupSizes);
        }
    }
}
