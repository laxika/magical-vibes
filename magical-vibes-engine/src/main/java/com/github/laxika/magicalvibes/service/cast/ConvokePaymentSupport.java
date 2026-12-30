package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Chooses convoke contributions considering available mana and each creature's colors. */
public final class ConvokePaymentSupport {

    private ConvokePaymentSupport() {
    }

    /**
     * Returns one contribution per creature, or null when no assignment pays the cost for the payment {@code context}
     * describes.
     */
    public static List<ManaColor> choose(ManaCost cost, ManaPool pool, ManaSpendContext context,
                                        int additionalGenericCost, List<Set<ManaColor>> creatureColors) {
        return choose(cost, pool, context, additionalGenericCost, creatureColors, false);
    }

    /**
     * As {@link #choose(ManaCost, ManaPool, ManaSpendContext, int, List)} for permanents that could be tapped, not ones
     * that are: those the cost has no mana for are left untapped (CR 702.51a, 702.126a), and their contributions
     * pay nothing.
     */
    public static List<ManaColor> chooseOfAny(ManaCost cost, ManaPool pool, ManaSpendContext context,
                                              int additionalGenericCost, List<Set<ManaColor>> permanentColors) {
        return choose(cost, pool, context, additionalGenericCost, permanentColors, true);
    }

    private static List<ManaColor> choose(ManaCost cost, ManaPool pool, ManaSpendContext context,
                                          int additionalGenericCost, List<Set<ManaColor>> creatureColors,
                                          boolean mayLeaveOut) {
        // Every color of each creature at once, more than it pays: the ones the cost has no mana for are left out.
        List<ManaColor> optimistic = new ArrayList<>();
        for (Set<ManaColor> colors : creatureColors) {
            if (colors.isEmpty()) optimistic.add(null);
            else optimistic.addAll(colors);
        }
        if (!canPay(cost, pool, context, additionalGenericCost, optimistic, true)) return null;
        return choose(cost, pool, context, additionalGenericCost, creatureColors, 0,
                new ArrayList<>(), new EnumMap<>(ManaColor.class), new HashSet<>(), mayLeaveOut);
    }

    private static boolean canPay(ManaCost cost, ManaPool pool, ManaSpendContext context, int additionalGenericCost,
                                  List<ManaColor> contributions, boolean mayLeaveOut) {
        return mayLeaveOut ? cost.canPayWithConvokeOfAny(pool, context, additionalGenericCost, contributions)
                : cost.canPayWithConvoke(pool, context, additionalGenericCost, contributions);
    }

    private static List<ManaColor> choose(ManaCost cost, ManaPool pool, ManaSpendContext context,
                                          int additionalGenericCost, List<Set<ManaColor>> colors, int index,
                                          List<ManaColor> contributions, Map<ManaColor, Integer> counts,
                                          Set<String> failed, boolean mayLeaveOut) {
        if (canPay(cost, pool, context, additionalGenericCost, contributions, mayLeaveOut)) {
            return withRest(cost, pool, colors, contributions, counts);
        }
        if (index == colors.size()) {
            return null;
        }
        String state = index + ":" + counts;
        if (failed.contains(state)) return null;
        List<ManaColor> options = new ArrayList<>(colors.get(index));
        options.sort(shortestFirst(cost, pool, counts));
        options.add(null);
        for (ManaColor color : options) {
            contributions.add(color);
            if (color != null) counts.merge(color, 1, Integer::sum);
            List<ManaColor> chosen = choose(cost, pool, context, additionalGenericCost, colors, index + 1,
                    contributions, counts, failed, mayLeaveOut);
            contributions.removeLast();
            if (color != null) {
                counts.compute(color, (ignored, count) -> count == 1 ? null : count - 1);
            }
            if (chosen != null) return chosen;
        }
        failed.add(state);
        return null;
    }

    /**
     * {@code contributions}, which pay the cost beside {@code pool}, with one for each creature after them: a color of
     * its own the cost still has colored mana for, else generic mana. The pool may count mana the player never makes,
     * so a creature that could pay colored mana isn't held to generic mana (CR 702.51a).
     */
    private static List<ManaColor> withRest(ManaCost cost, ManaPool pool, List<Set<ManaColor>> colors,
                                            List<ManaColor> contributions, Map<ManaColor, Integer> counts) {
        List<ManaColor> chosen = new ArrayList<>(contributions);
        Map<ManaColor, Integer> paid = new EnumMap<>(ManaColor.class);
        paid.putAll(counts);
        while (chosen.size() < colors.size()) {
            ManaColor next = colors.get(chosen.size()).stream()
                    .filter(color -> paid.getOrDefault(color, 0) < cost.getColoredSymbolsPayableWith(color))
                    .min(shortestFirst(cost, pool, paid)).orElse(null);
            chosen.add(next);
            if (next != null) paid.merge(next, 1, Integer::sum);
        }
        return chosen;
    }

    /** Orders colors by how much of the cost's mana of each {@code pool} and {@code counts} leave unpaid, most first. */
    private static Comparator<ManaColor> shortestFirst(ManaCost cost, ManaPool pool, Map<ManaColor, Integer> counts) {
        return Comparator.comparingInt(color -> pool.get(color) + counts.getOrDefault(color, 0)
                - cost.getColoredCosts().getOrDefault(color, 0));
    }
}
