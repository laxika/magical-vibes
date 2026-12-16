package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ManaCost {

    private static final Pattern MANA_SYMBOL = Pattern.compile("\\{([^}]+)}");

    /**
     * A hybrid mana symbol. {@code colors} are the colored ways to pay (one mana of any of them);
     * {@code genericAlternative} is the generic amount that may be paid instead for monocolored
     * hybrids like {2/W} (-1 when there is no generic option, e.g. the color-hybrid {W/B}).
     */
    private record HybridSymbol(Set<ManaColor> colors, int genericAlternative,
                                boolean phyrexianAlternative) {}

    private record ConvokePaymentState(int contributionIndex, int remainingGeneric,
                                       Map<ManaColor, Integer> remainingColored,
                                       List<HybridSymbol> remainingHybrids) {
        private ConvokePaymentState {
            remainingColored = Map.copyOf(remainingColored);
            remainingHybrids = List.copyOf(remainingHybrids);
        }
    }

    private final int genericCost;
    private final Map<ManaColor, Integer> coloredCosts;
    private final Map<ManaColor, Integer> phyrexianCosts;
    private final List<HybridSymbol> hybridCosts;
    private final int snowCost;
    private final int legendarySourceCost;
    private final int xSymbolCount;
    /** When true, this is a cumulative upkeep payment, which mana restricted to such costs may pay. */
    private final boolean cumulativeUpkeepPayment;
    /**
     * Set on a freshly parsed cost that is the value of an {X} ("unless its controller pays {X}"), so
     * mana that can be spent only on costs containing {X} may pay it. Not carried to derived costs.
     */
    private boolean paysAnnouncedX;

    public ManaCost(String manaCostString) {
        this(manaCostString, false);
    }

    public ManaCost(String manaCostString, boolean cumulativeUpkeepPayment) {
        int generic = 0;
        int snow = 0;
        int legendarySource = 0;
        int xCount = 0;
        Map<ManaColor, Integer> colored = new EnumMap<>(ManaColor.class);
        Map<ManaColor, Integer> phyrexian = new EnumMap<>(ManaColor.class);
        List<HybridSymbol> hybrid = new ArrayList<>();

        Matcher matcher = MANA_SYMBOL.matcher(manaCostString);
        while (matcher.find()) {
            String symbol = matcher.group(1);
            if (symbol.equals("X")) {
                xCount++;
            } else if (symbol.equals("S")) {
                snow++;
            } else if (symbol.equals("L")) {
                legendarySource++;
            } else if (symbol.endsWith("/P")) {
                // Phyrexian mana (e.g. R/P) — can be paid with its color or 2 life. Hybrid
                // Phyrexian symbols such as R/G/P can use either listed color or 2 life.
                String phyrexianPart = symbol.substring(0, symbol.length() - 2);
                if (phyrexianPart.contains("/")) {
                    Set<ManaColor> colors = EnumSet.noneOf(ManaColor.class);
                    int genericAlternative = -1;
                    for (String part : phyrexianPart.split("/")) {
                        ManaColor color = ManaColor.fromCode(part);
                        if (color != null) {
                            colors.add(color);
                        } else {
                            genericAlternative = Integer.parseInt(part);
                        }
                    }
                    hybrid.add(new HybridSymbol(colors, genericAlternative, true));
                } else {
                    ManaColor color = ManaColor.fromCode(phyrexianPart);
                    phyrexian.merge(color, 1, Integer::sum);
                }
            } else if (symbol.contains("/")) {
                // Hybrid mana, e.g. {W/B} (pay W or B) or {2/W} (pay 2 generic or W)
                Set<ManaColor> colors = EnumSet.noneOf(ManaColor.class);
                int genericAlt = -1;
                for (String part : symbol.split("/")) {
                    ManaColor color = ManaColor.fromCode(part);
                    if (color != null) {
                        colors.add(color);
                    } else {
                        genericAlt = Integer.parseInt(part);
                    }
                }
                hybrid.add(new HybridSymbol(colors, genericAlt, false));
            } else {
                ManaColor color = ManaColor.fromCode(symbol);
                if (color != null) {
                    colored.merge(color, 1, Integer::sum);
                } else if (symbol.equals("D")) {
                    // {D} is a land-drop cost, not a mana component.
                } else {
                    generic += Integer.parseInt(symbol);
                }
            }
        }

        this.genericCost = generic;
        this.coloredCosts = colored;
        this.phyrexianCosts = phyrexian;
        this.hybridCosts = hybrid;
        this.snowCost = snow;
        this.legendarySourceCost = legendarySource;
        this.xSymbolCount = xCount;
        this.cumulativeUpkeepPayment = cumulativeUpkeepPayment;
    }

    private ManaCost(int genericCost, Map<ManaColor, Integer> coloredCosts,
                     Map<ManaColor, Integer> phyrexianCosts, List<HybridSymbol> hybridCosts,
                     int snowCost, int legendarySourceCost, int xSymbolCount,
                     boolean cumulativeUpkeepPayment) {
        this.genericCost = genericCost;
        this.coloredCosts = enumMapOf(coloredCosts);
        this.phyrexianCosts = enumMapOf(phyrexianCosts);
        this.hybridCosts = List.copyOf(hybridCosts);
        this.snowCost = snowCost;
        this.legendarySourceCost = legendarySourceCost;
        this.xSymbolCount = xSymbolCount;
        this.cumulativeUpkeepPayment = cumulativeUpkeepPayment;
    }

    private static Map<ManaColor, Integer> enumMapOf(Map<ManaColor, Integer> amounts) {
        EnumMap<ManaColor, Integer> copy = new EnumMap<>(ManaColor.class);
        copy.putAll(amounts);
        return copy;
    }

    /** Returns this cost with every component of {@code increase} added to it. */
    public ManaCost increasedBy(ManaCost increase) {
        if (increase == null) {
            return this;
        }
        Map<ManaColor, Integer> combinedColored = new EnumMap<>(coloredCosts);
        increase.coloredCosts.forEach((color, count) -> combinedColored.merge(color, count, Integer::sum));
        Map<ManaColor, Integer> combinedPhyrexian = new EnumMap<>(phyrexianCosts);
        increase.phyrexianCosts.forEach((color, count) -> combinedPhyrexian.merge(color, count, Integer::sum));
        List<HybridSymbol> combinedHybrid = new ArrayList<>(hybridCosts);
        combinedHybrid.addAll(increase.hybridCosts);
        return new ManaCost(
                genericCost + increase.genericCost,
                combinedColored,
                combinedPhyrexian,
                combinedHybrid,
                snowCost + increase.snowCost,
                legendarySourceCost + increase.legendarySourceCost,
                xSymbolCount + increase.xSymbolCount,
                cumulativeUpkeepPayment);
    }

    /** Returns this cost with its generic component converted to colored mana of {@code color}. */
    public ManaCost withGenericCostsAsColor(ManaColor color) {
        if (color == null || genericCost == 0) {
            return this;
        }
        Map<ManaColor, Integer> colored = new EnumMap<>(coloredCosts);
        colored.merge(color, genericCost, Integer::sum);
        return new ManaCost(0, colored, phyrexianCosts, hybridCosts, snowCost,
                legendarySourceCost, xSymbolCount, cumulativeUpkeepPayment);
    }

    /**
     * Returns this cost after reducing it by the regular generic and colored components of
     * {@code reduction}. Matching colored components reduce the same colored requirements first;
     * unmatched colored components reduce generic mana, as does the generic component.
     */
    public ManaCost reducedBy(ManaCost reduction) {
        if (reduction == null) {
            return this;
        }
        Map<ManaColor, Integer> remainingColored = new EnumMap<>(coloredCosts);
        Map<ManaColor, Integer> remainingPhyrexian = new EnumMap<>(phyrexianCosts);
        List<HybridSymbol> remainingHybrid = new ArrayList<>(hybridCosts);
        int genericReduction = reduction.genericCost;
        for (HybridSymbol hybrid : reduction.hybridCosts) {
            if (!remainingHybrid.remove(hybrid)) {
                genericReduction += hybrid.genericAlternative() > 0 ? hybrid.genericAlternative() : 1;
            }
        }
        for (Map.Entry<ManaColor, Integer> entry : reduction.coloredCosts.entrySet()) {
            genericReduction += reduceColoredRequirement(
                    remainingColored, remainingPhyrexian, remainingHybrid, entry.getKey(), entry.getValue());
        }
        for (Map.Entry<ManaColor, Integer> entry : reduction.phyrexianCosts.entrySet()) {
            genericReduction += reduceColoredRequirement(
                    remainingColored, remainingPhyrexian, remainingHybrid, entry.getKey(), entry.getValue());
        }
        return new ManaCost(
                Math.max(0, genericCost - genericReduction),
                remainingColored, remainingPhyrexian, remainingHybrid, snowCost, legendarySourceCost, xSymbolCount,
                cumulativeUpkeepPayment);
    }

    /**
     * Returns this cost after reducing only matching colored components of {@code reduction}.
     * Unmatched colored reduction is discarded instead of reducing generic mana.
     */
    public ManaCost reducedByColoredOnly(ManaCost reduction) {
        if (reduction == null) {
            return this;
        }
        Map<ManaColor, Integer> remainingColored = new EnumMap<>(coloredCosts);
        Map<ManaColor, Integer> remainingPhyrexian = new EnumMap<>(phyrexianCosts);
        List<HybridSymbol> remainingHybrid = new ArrayList<>(hybridCosts);
        for (Map.Entry<ManaColor, Integer> entry : reduction.coloredCosts.entrySet()) {
            int remaining = reduceColoredComponent(remainingColored, entry.getKey(), entry.getValue());
            remaining = reduceColoredComponent(remainingPhyrexian, entry.getKey(), remaining);
            removeMatchingHybridSymbols(remainingHybrid, entry.getKey(), remaining);
        }
        for (Map.Entry<ManaColor, Integer> entry : reduction.phyrexianCosts.entrySet()) {
            int remaining = reduceColoredComponent(remainingColored, entry.getKey(), entry.getValue());
            remaining = reduceColoredComponent(remainingPhyrexian, entry.getKey(), remaining);
            removeMatchingHybridSymbols(remainingHybrid, entry.getKey(), remaining);
        }
        return new ManaCost(
                genericCost, remainingColored, remainingPhyrexian, remainingHybrid, snowCost,
                legendarySourceCost, xSymbolCount, cumulativeUpkeepPayment);
    }

    /**
     * Reduces one color's requirement across ordinary, Phyrexian, and hybrid symbols of that color
     * (CR 118.7c), returning the unmatched amount, which reduces generic mana instead.
     */
    private static int reduceColoredRequirement(Map<ManaColor, Integer> colored,
                                                Map<ManaColor, Integer> phyrexian,
                                                List<HybridSymbol> hybrids,
                                                ManaColor color, int reduction) {
        int remaining = reduceColoredComponent(colored, color, reduction);
        remaining = reduceColoredComponent(phyrexian, color, remaining);
        int hybridsBefore = hybrids.size();
        removeMatchingHybridSymbols(hybrids, color, remaining);
        return remaining - (hybridsBefore - hybrids.size());
    }

    private static int reduceColoredComponent(Map<ManaColor, Integer> components,
                                              ManaColor color, int reduction) {
        if (reduction <= 0) {
            return 0;
        }
        int matching = Math.min(components.getOrDefault(color, 0), reduction);
        if (matching > 0) {
            int remaining = components.get(color) - matching;
            if (remaining == 0) {
                components.remove(color);
            } else {
                components.put(color, remaining);
            }
        }
        return reduction - matching;
    }

    private static void removeMatchingHybridSymbols(List<HybridSymbol> hybrids,
                                                     ManaColor color, int reduction) {
        if (reduction <= 0) {
            return;
        }
        for (int i = hybrids.size() - 1; i >= 0 && reduction > 0; i--) {
            if (hybrids.get(i).colors().contains(color)) {
                hybrids.remove(i);
                reduction--;
            }
        }
    }

    /** Whether this cost can be paid after applying a mana-cost reduction. */
    public boolean canPayAfterReduction(ManaPool pool, ManaCost reduction) {
        return canPayAfterReduction(pool, reduction, 0);
    }

    /**
     * Checks this cost after applying a mana-cost reduction and then adding {@code additionalGeneric}
     * generic mana (a cost increase such as Sphere of Resistance's {1}, applied to the reduced total).
     */
    public boolean canPayAfterReduction(ManaPool pool, ManaCost reduction, int additionalGeneric) {
        return reducedBy(reduction).canPay(pool, additionalGeneric);
    }

    /** Pays this cost after applying a mana-cost reduction. */
    public void payAfterReduction(ManaPool pool, ManaCost reduction) {
        payAfterReduction(pool, reduction, 0);
    }

    /**
     * Pays this cost after applying a mana-cost reduction and then adding {@code additionalGeneric}
     * generic mana.
     */
    public void payAfterReduction(ManaPool pool, ManaCost reduction, int additionalGeneric) {
        reducedBy(reduction).pay(pool, additionalGeneric);
    }

    public boolean hasX() {
        return xSymbolCount > 0;
    }

    /** Whether this cost contains at least one ordinary hybrid mana symbol. */
    public boolean hasHybridMana() {
        return hybridCosts.stream().anyMatch(hybrid -> !hybrid.phyrexianAlternative());
    }

    /**
     * Whether this cost contains any hybrid mana symbol, including hybrid Phyrexian symbols such as
     * {G/U/P}, which are hybrid symbols as well as Phyrexian ones (CR 107.4f).
     */
    public boolean hasAnyHybridMana() {
        return !hybridCosts.isEmpty();
    }

    /**
     * Number of mana symbols in this cost that include the given color (chroma counting). A colored
     * symbol like {W}, a Phyrexian symbol {W/P}, and a hybrid symbol containing white ({W/U}, {2/W})
     * each count as one white mana symbol; generic and {X} symbols never count.
     */
    public int countColorSymbols(ManaColor color) {
        int count = coloredCosts.getOrDefault(color, 0);
        count += phyrexianCosts.getOrDefault(color, 0);
        for (HybridSymbol hybrid : hybridCosts) {
            if (hybrid.colors().contains(color)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Number of mana symbols that contain at least one of the given colors. A hybrid symbol counts
     * once for the combined color set even when it contains two colors from that set.
     */
    public int countSymbolsOfAnyColor(Set<ManaColor> colors) {
        int count = coloredCosts.entrySet().stream()
                .filter(entry -> colors.contains(entry.getKey()))
                .mapToInt(Map.Entry::getValue)
                .sum();
        count += phyrexianCosts.entrySet().stream()
                .filter(entry -> colors.contains(entry.getKey()))
                .mapToInt(Map.Entry::getValue)
                .sum();
        count += (int) hybridCosts.stream()
                .filter(hybrid -> hybrid.colors().stream().anyMatch(colors::contains))
                .count();
        return count;
    }

    /**
     * One way to produce mana for a single mana symbol when an effect adds mana equal to a cost:
     * {@code amount} mana of {@code color}.
     */
    public record ManaProductionOption(ManaColor color, int amount) {
    }

    /**
     * Returns the mana choices represented by this cost when an effect adds mana equal to it.
     * Each choice is the set of options for one mana symbol; a choice with a single option is
     * forced. Generic and snow symbols produce colorless mana, X symbols produce no mana, colored
     * hybrid symbols offer one mana of each color, and a monocolored hybrid symbol such as {2/W}
     * offers one mana of its color or the generic half's colorless amount (CR 106.8).
     */
    public List<List<ManaProductionOption>> getManaProductionChoices() {
        List<List<ManaProductionOption>> choices = new ArrayList<>();
        for (int i = 0; i < genericCost + snowCost; i++) {
            choices.add(List.of(new ManaProductionOption(ManaColor.COLORLESS, 1)));
        }
        for (Map.Entry<ManaColor, Integer> entry : coloredCosts.entrySet()) {
            for (int i = 0; i < entry.getValue(); i++) {
                choices.add(List.of(new ManaProductionOption(entry.getKey(), 1)));
            }
        }
        for (Map.Entry<ManaColor, Integer> entry : phyrexianCosts.entrySet()) {
            for (int i = 0; i < entry.getValue(); i++) {
                choices.add(List.of(new ManaProductionOption(entry.getKey(), 1)));
            }
        }
        for (HybridSymbol hybrid : hybridCosts) {
            if (hybrid.colors().isEmpty()) {
                choices.add(List.of(new ManaProductionOption(ManaColor.COLORLESS, 1)));
                continue;
            }
            List<ManaProductionOption> options = new ArrayList<>();
            for (ManaColor color : hybrid.colors()) {
                options.add(new ManaProductionOption(color, 1));
            }
            if (hybrid.genericAlternative() > 0) {
                options.add(new ManaProductionOption(ManaColor.COLORLESS, hybrid.genericAlternative()));
            }
            choices.add(List.copyOf(options));
        }
        return List.copyOf(choices);
    }

    /**
     * Marks this freshly parsed cost as the resolved value of an {X} in an effect's cost, so mana
     * that can be spent only on costs containing {X} (Rosheen Meanderer) can pay it. Returns this cost.
     */
    public ManaCost asAnnouncedXCost() {
        this.paysAnnouncedX = true;
        return this;
    }

    /**
     * Number of {X} symbols in the cost. For {X}{X}{X}{W} this is 3, meaning the chosen X value
     * is multiplied by 3 to determine the actual generic mana that must be paid.
     */
    public int getXSymbolCount() {
        return xSymbolCount;
    }

    /**
     * Multiplier applied to the {@code xValue} argument in canPay/pay. Callers for non-X spells
     * pass the additional generic cost modifier (e.g. Thalia +1, Wizard -1) via {@code xValue};
     * that value must be added directly, not zeroed out. For X spells, {@code xValue} is the
     * chosen X value and gets multiplied by the number of {X} symbols (CR 107.3b).
     */
    private int effectiveXMultiplier() {
        return Math.max(1, xSymbolCount);
    }

    /**
     * Returns an unmodifiable view of the colored mana requirements.
     * Used by AI mana management to determine which colors are needed.
     */
    public Map<ManaColor, Integer> getColoredCosts() {
        return Collections.unmodifiableMap(coloredCosts);
    }

    /** The generic (colorless-symbol) portion of the cost, e.g. 5 for "{5}" or "{5}{W}". */
    public int getGenericCost() {
        return genericCost;
    }

    public int getManaValue() {
        int total = genericCost + snowCost + legendarySourceCost;
        for (int count : coloredCosts.values()) {
            total += count;
        }
        for (int count : phyrexianCosts.values()) {
            total += count;
        }
        for (HybridSymbol hybrid : hybridCosts) {
            // CR 202.3f: a monocolored hybrid {2/W} has mana value 2; a color hybrid {W/B} has 1.
            total += hybrid.genericAlternative() >= 0 ? hybrid.genericAlternative() : 1;
        }
        return total;
    }

    /** Returns this cost in the engine's brace-delimited mana-symbol format. */
    public String toManaCostString() {
        StringBuilder result = new StringBuilder();
        if (genericCost > 0) {
            appendSymbol(result, Integer.toString(genericCost));
        }
        for (ManaColor color : ManaColor.values()) {
            appendRepeatedSymbols(result, color.getCode(), coloredCosts.getOrDefault(color, 0));
            appendRepeatedSymbols(result, color.getCode() + "/P", phyrexianCosts.getOrDefault(color, 0));
        }
        for (HybridSymbol hybrid : hybridCosts) {
            List<String> parts = new ArrayList<>();
            if (hybrid.genericAlternative() >= 0) {
                parts.add(Integer.toString(hybrid.genericAlternative()));
            }
            hybrid.colors().stream().map(ManaColor::getCode).forEach(parts::add);
            if (hybrid.phyrexianAlternative()) {
                parts.add("P");
            }
            appendSymbol(result, String.join("/", parts));
        }
        appendRepeatedSymbols(result, "S", snowCost);
        appendRepeatedSymbols(result, "X", xSymbolCount);
        if (result.isEmpty()) {
            return "{0}";
        }
        return result.toString();
    }

    private static void appendRepeatedSymbols(StringBuilder result, String symbol, int count) {
        for (int i = 0; i < count; i++) {
            appendSymbol(result, symbol);
        }
    }

    private static void appendSymbol(StringBuilder result, String symbol) {
        result.append('{').append(symbol).append('}');
    }

    public boolean hasPhyrexianMana() {
        return !phyrexianCosts.isEmpty()
                || hybridCosts.stream().anyMatch(HybridSymbol::phyrexianAlternative);
    }

    /**
     * Returns this cost with ordinary black mana symbols and black/color hybrid symbols represented
     * as Phyrexian mana symbols. This is used by static effects that allow their controller to pay
     * two life instead of paying black mana.
     */
    public ManaCost withBlackManaAsPhyrexian() {
        int blackCost = coloredCosts.getOrDefault(ManaColor.BLACK, 0);
        if (blackCost == 0 && hybridCosts.stream().noneMatch(h -> h.colors().contains(ManaColor.BLACK))) {
            return this;
        }

        Map<ManaColor, Integer> remainingColored = new EnumMap<>(coloredCosts);
        remainingColored.remove(ManaColor.BLACK);
        Map<ManaColor, Integer> additionalPhyrexian = new EnumMap<>(phyrexianCosts);
        if (blackCost > 0) {
            additionalPhyrexian.merge(ManaColor.BLACK, blackCost, Integer::sum);
        }
        List<HybridSymbol> remainingHybrids = hybridCosts.stream()
                .map(hybrid -> hybrid.colors().contains(ManaColor.BLACK) && !hybrid.phyrexianAlternative()
                        ? new HybridSymbol(hybrid.colors(), hybrid.genericAlternative(), true)
                        : hybrid)
                .toList();
        return new ManaCost(genericCost, remainingColored, additionalPhyrexian, remainingHybrids,
                snowCost, legendarySourceCost, xSymbolCount, cumulativeUpkeepPayment);
    }

    /**
     * Removes {@code count} Phyrexian symbols, in the order {@link #payPhyrexianMana(ManaPool, Integer)}
     * assigns life payments, for symbols the player has already chosen to pay with life (CR 601.2b).
     * Cost reductions applied afterwards can then only reduce the mana-paid part of the cost.
     */
    public ManaCost withoutPhyrexianSymbols(int count) {
        if (count <= 0) {
            return this;
        }
        int remaining = count;
        Map<ManaColor, Integer> remainingPhyrexian = new EnumMap<>(ManaColor.class);
        for (Map.Entry<ManaColor, Integer> entry : phyrexianCosts.entrySet()) {
            int removed = Math.min(remaining, entry.getValue());
            remaining -= removed;
            if (entry.getValue() > removed) {
                remainingPhyrexian.put(entry.getKey(), entry.getValue() - removed);
            }
        }
        List<HybridSymbol> remainingHybrid = new ArrayList<>();
        for (HybridSymbol hybrid : hybridCosts) {
            if (hybrid.phyrexianAlternative() && remaining > 0) {
                remaining--;
            } else {
                remainingHybrid.add(hybrid);
            }
        }
        return new ManaCost(genericCost, coloredCosts, remainingPhyrexian, remainingHybrid,
                snowCost, legendarySourceCost, xSymbolCount, cumulativeUpkeepPayment);
    }

    public int getPhyrexianManaCount() {
        return phyrexianCosts.values().stream().mapToInt(Integer::intValue).sum()
                + (int) hybridCosts.stream().filter(HybridSymbol::phyrexianAlternative).count();
    }

    /**
     * Whether this cost, with X paid as {@code xValue} and {@code additionalGenericCost} more generic mana (a
     * negative amount reduces it), can be paid from {@code pool} for the payment {@code context} describes.
     * Phyrexian symbols are left out: paying life is always an option for them, and they are settled first by
     * {@link #payPhyrexianMana} or {@link #payPhyrexianManaAuto}.
     */
    public boolean canPay(ManaPool pool, ManaSpendContext context, int xValue, int additionalGenericCost) {
        return payable(pool, context, xDemand(xValue) + additionalGenericCost);
    }

    /**
     * Pays this cost as {@link #canPay(ManaPool, ManaSpendContext, int, int)} checks it, spending the assignment
     * the payment solver picks, and returns the units spent.
     *
     * @throws IllegalStateException if the cost can't be paid
     */
    public ManaPayment pay(ManaPool pool, ManaSpendContext context, int xValue, int additionalGenericCost) {
        return spend(pool, context, xDemand(xValue) + additionalGenericCost);
    }

    /** {@code xValue} as the generic amount the X-or-modifier overloads add: once per {X} symbol, or once without. */
    private int asGeneric(int xValue) {
        return xValue * effectiveXMultiplier();
    }

    /** The generic mana X costs: {@code xValue} once per {X} symbol, nothing when this cost has no {X}. */
    private int xDemand(int xValue) {
        return hasX() ? xValue * effectiveXMultiplier() : 0;
    }

    private static ManaSpendContext legacyContext(boolean artifactContext, boolean myrContext,
                                                  boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                                  boolean instantSorceryOnlyColorlessContext,
                                                  Set<CardSubtype> subtypeCreatureContext,
                                                  Set<CardSubtype> subtypeSpellOrAbilityContext,
                                                  boolean creatureSpellOnlyContext,
                                                  boolean artifactAbilityOnlyContext,
                                                  boolean legendarySpellOnlyContext,
                                                  boolean manaValueAtLeastFourContext,
                                                  Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                                  Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext,
                                                  boolean powerstoneContext,
                                                  Set<CardSubtype> subtypeSpellOnlyContext,
                                                  boolean colorlessSpellOrPermanentAbilityContext) {
        return ManaSpendContext.NONE
                .acceptingIf(artifactContext, ManaSpendContext.Bucket.ARTIFACT)
                .acceptingIf(myrContext, ManaSpendContext.Bucket.MYR)
                .acceptingIf(restrictedRedContext, ManaSpendContext.Bucket.RESTRICTED_RED)
                .acceptingIf(instantSorceryOnlyColorlessContext, ManaSpendContext.Bucket.INSTANT_SORCERY)
                .acceptingIf(creatureSpellOnlyContext, ManaSpendContext.Bucket.CREATURE_SPELL)
                .acceptingIf(artifactAbilityOnlyContext, ManaSpendContext.Bucket.ARTIFACT_ABILITY)
                .acceptingIf(manaValueAtLeastFourContext, ManaSpendContext.Bucket.MANA_VALUE_AT_LEAST_FOUR)
                .acceptingIf(powerstoneContext, ManaSpendContext.Bucket.POWERSTONE)
                .acceptingIf(colorlessSpellOrPermanentAbilityContext,
                        ManaSpendContext.Bucket.COLORLESS_SPELL_OR_PERMANENT_ABILITY)
                .acceptingRestrictions(legacyRestrictions(legendarySpellOnlyContext, subtypeCreatureContext,
                        kickedOnlyGreenContext, instantSorceryOnlyColorlessContext))
                .withSubtypes(subtypeSpellOrAbilityContext, subtypeSpellOnlyContext,
                        subtypeCreatureSourceSpellOrAbilityContext, subtypeOrPlaneswalkerSpellContext);
    }

    /** The mana-unit restrictions a payment described by the legacy flags accepts. */
    private static Set<ManaRestriction> legacyRestrictions(boolean legendarySpell, Set<CardSubtype> subtypeCreature,
                                                           boolean kickedSpell, boolean instantOrSorcerySpell) {
        Set<ManaRestriction> restrictions = new HashSet<>();
        if (kickedSpell) {
            restrictions.add(new ManaRestriction.KickedCosts());
        }
        if (kickedSpell || instantOrSorcerySpell) {
            restrictions.add(new ManaRestriction.KickedOrInstantSorceryCosts());
        }
        if (legendarySpell) {
            restrictions.add(new ManaRestriction.LegendarySpells());
        }
        if (subtypeCreature != null) {
            subtypeCreature.forEach(subtype -> restrictions.add(new ManaRestriction.SubtypeCreatureSpells(subtype)));
        }
        return restrictions;
    }

    public boolean canPay(ManaPool pool) {
        return canPay(pool, 0);
    }

    public boolean canPay(ManaPool pool, int xValue) {
        return payable(pool, ManaSpendContext.NONE, asGeneric(xValue));
    }

    public void pay(ManaPool pool) {
        pay(pool, 0);
    }

    public void pay(ManaPool pool, int xValue) {
        spend(pool, ManaSpendContext.NONE, asGeneric(xValue));
    }

    /** Checks payment with a chosen X value and an independent generic-cost modifier. */
    public boolean canPayWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost) {
        return payable(pool, ManaSpendContext.NONE, xDemand(xValue) + additionalGenericCost);
    }

    /** Pays with a chosen X value and an independent generic-cost modifier. */
    public void payWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost) {
        spend(pool, ManaSpendContext.NONE, xDemand(xValue) + additionalGenericCost);
    }

    /**
     * Checks a cost paid while a spell or ability resolves (Mana Leak's {3}, an echo cost). That payment
     * isn't casting a spell, so mana that only can't be spent to cast spells or nonartifact spells is
     * usable too (Thran Turbine, Powerstone).
     */
    public boolean canPayResolutionCost(ManaPool pool) {
        return canPayResolutionCost(pool, RESOLUTION_COST);
    }

    /** {@link #canPayResolutionCost(ManaPool)} for the payment {@code context} describes. */
    public boolean canPayResolutionCost(ManaPool pool, ManaSpendContext context) {
        ManaPool paymentPool = copyManaPool(pool);
        paymentPool.promoteSpecialActionMana(ManaSpendContext.Purpose.RESOLUTION_COST);
        return payable(paymentPool, context, 0);
    }

    /**
     * Pays a resolution-time cost from {@code pool}, only moving the mana; see {@link #canPayResolutionCost(ManaPool)}.
     * A player's payment from their own pool goes through the engine's {@code ResolutionCostPaymentService}
     * ({@code payManaFromPool}), which also raises the tax-paid event; call this directly only on a copied or virtual
     * pool, to see what is affordable.
     */
    public void payResolutionCost(ManaPool pool) {
        payResolutionCost(pool, RESOLUTION_COST, 0);
    }

    /**
     * The largest X a resolution-time "pay {X}" cost can be paid with (Vigil for the Lost); see
     * {@link #canPayResolutionCost(ManaPool)} for which restricted mana counts.
     */
    public int calculateMaxXForResolutionCost(ManaPool pool) {
        ManaPool paymentPool = copyManaPool(pool);
        paymentPool.promoteSpecialActionMana(ManaSpendContext.Purpose.RESOLUTION_COST);
        return calculateMaxX(paymentPool);
    }

    /** Pays a resolution-time cost with the given X; see {@link #canPayResolutionCost(ManaPool)}. */
    public void payResolutionCost(ManaPool pool, int xValue) {
        payResolutionCost(pool, RESOLUTION_COST, xValue);
    }

    /**
     * Pays a resolution-time cost with the given X for the payment {@code context} describes; see
     * {@link #canPayResolutionCost(ManaPool)}.
     *
     * @return the mana units spent
     */
    public ManaPayment payResolutionCost(ManaPool pool, ManaSpendContext context, int xValue) {
        ManaPool.SpecialActionManaState state = pool.promoteSpecialActionMana(ManaSpendContext.Purpose.RESOLUTION_COST);
        try {
            return spend(pool, context, asGeneric(xValue));
        } finally {
            pool.restorePromotedSpecialActionMana(state);
        }
    }

    private static final ManaSpendContext RESOLUTION_COST =
            ManaSpendContext.of(ManaSpendContext.Purpose.RESOLUTION_COST);

    /**
     * Checks a special action's cost (CR 116.2), such as a Room's unlock cost or Leonin Arbiter's
     * search tax. A special action isn't a spell, so mana that only can't be spent to cast spells or
     * nonartifact spells is usable too (Hydraulic Helper, Powerstone, Thran Turbine).
     */
    public boolean canPayForSpecialAction(ManaPool pool) {
        ManaPool paymentPool = copyManaPool(pool);
        paymentPool.promoteSpecialActionMana();
        return canPay(paymentPool);
    }

    /** Pays a special action's cost; see {@link #canPayForSpecialAction(ManaPool)}. */
    public void payForSpecialAction(ManaPool pool) {
        ManaPool.SpecialActionManaState state = pool.promoteSpecialActionMana();
        try {
            pay(pool);
        } finally {
            pool.restorePromotedSpecialActionMana(state);
        }
    }

    /** Foretelling is a special action, so this also accepts {@link #canPayForSpecialAction} mana. */
    public boolean canPayForForetell(ManaPool pool) {
        ManaPool paymentPool = pool.copyForForetellPayment();
        paymentPool.promoteSpecialActionMana();
        return payable(paymentPool, ManaSpendContext.of(ManaSpendContext.Purpose.SPECIAL_ACTION)
                .accepting(ManaSpendContext.Bucket.INSTANT_SORCERY), 0);
    }

    public void payForForetell(ManaPool pool) {
        ManaPool.ForetellPaymentState state = pool.beginForetellPayment();
        ManaPool.SpecialActionManaState specialActionState = pool.promoteSpecialActionMana();
        try {
            spend(pool, ManaSpendContext.of(ManaSpendContext.Purpose.SPECIAL_ACTION)
                    .accepting(ManaSpendContext.Bucket.INSTANT_SORCERY), 0);
        } finally {
            pool.restorePromotedSpecialActionMana(specialActionState);
            pool.endForetellPayment(state);
        }
    }

    /** Checks payment for a spell cast from a graveyard, including graveyard-only mana. */
    public boolean canPayFromGraveyard(ManaPool pool, int xValue, int additionalGenericCost) {
        ManaPool paymentPool = copyManaPool(pool);
        paymentPool.promoteNonHandSpellOnlyMana();
        paymentPool.promoteGraveyardOnlyMana();
        return canPayWithAdditionalGenericCost(paymentPool, xValue, additionalGenericCost);
    }

    public boolean canPayFromGraveyard(ManaPool pool, int additionalGenericCost) {
        return canPayFromGraveyard(pool, 0, additionalGenericCost);
    }

    /** Pays a spell cast from a graveyard, allowing graveyard-only mana for its cost. */
    public void payFromGraveyard(ManaPool pool, int xValue, int additionalGenericCost) {
        ManaPool.NonHandSpellOnlyManaState nonHandState = pool.promoteNonHandSpellOnlyMana();
        ManaPool.GraveyardOnlyManaState state = pool.promoteGraveyardOnlyMana();
        try {
            payWithAdditionalGenericCost(pool, xValue, additionalGenericCost);
        } finally {
            pool.restorePromotedGraveyardOnlyMana(state);
            pool.restorePromotedNonHandSpellOnlyMana(nonHandState);
        }
    }

    public void payFromGraveyard(ManaPool pool, int additionalGenericCost) {
        payFromGraveyard(pool, 0, additionalGenericCost);
    }

    /** Checks a disturb-style graveyard cast using graveyard-only mana. */
    public boolean canPayForDisturbFromGraveyard(ManaPool pool, int xValue, int additionalGenericCost) {
        ManaPool paymentPool = pool.copyForDisturbPayment();
        paymentPool.promoteNonHandSpellOnlyMana();
        paymentPool.promoteGraveyardOnlyMana();
        return payable(paymentPool, ManaSpendContext.NONE.accepting(ManaSpendContext.Bucket.INSTANT_SORCERY),
                asGeneric(xValue) + additionalGenericCost);
    }

    public void payForDisturb(ManaPool pool, int xValue, int additionalGenericCost) {
        ManaPool.DisturbPaymentState state = pool.beginDisturbPayment();
        try {
            spend(pool, ManaSpendContext.NONE.accepting(ManaSpendContext.Bucket.INSTANT_SORCERY),
                    asGeneric(xValue) + additionalGenericCost);
        } finally {
            pool.endDisturbPayment(state);
        }
    }

    /** Pays a disturb-style graveyard cast using graveyard-only mana. */
    public void payForDisturbFromGraveyard(ManaPool pool, int xValue, int additionalGenericCost) {
        ManaPool.NonHandSpellOnlyManaState nonHandState = pool.promoteNonHandSpellOnlyMana();
        ManaPool.GraveyardOnlyManaState state = pool.promoteGraveyardOnlyMana();
        try {
            payForDisturb(pool, xValue, additionalGenericCost);
        } finally {
            pool.restorePromotedGraveyardOnlyMana(state);
            pool.restorePromotedNonHandSpellOnlyMana(nonHandState);
        }
    }

    /** Whether the pool, flashback-only mana included, can pay this cost of a spell cast with flashback. */
    public boolean canPayFlashback(ManaPool pool, int xValue) {
        return payable(pool, ManaSpendContext.NONE.accepting(ManaSpendContext.Bucket.FLASHBACK), asGeneric(xValue));
    }

    /** Checks a flashback-style graveyard cast using both restricted graveyard mana buckets. */
    public boolean canPayFlashbackFromGraveyard(ManaPool pool, int xValue) {
        ManaPool paymentPool = copyManaPool(pool);
        paymentPool.promoteNonHandSpellOnlyMana();
        paymentPool.promoteGraveyardOnlyMana();
        return canPayFlashback(paymentPool, xValue);
    }

    /** Pays this cost of a spell cast with flashback, flashback-only mana before regular mana. */
    public void payFlashback(ManaPool pool, int xValue) {
        spend(pool, ManaSpendContext.NONE.accepting(ManaSpendContext.Bucket.FLASHBACK), asGeneric(xValue));
    }

    /** Pays a flashback-style graveyard cast using both restricted graveyard mana buckets. */
    public void payFlashbackFromGraveyard(ManaPool pool, int xValue) {
        ManaPool.NonHandSpellOnlyManaState nonHandState = pool.promoteNonHandSpellOnlyMana();
        ManaPool.GraveyardOnlyManaState state = pool.promoteGraveyardOnlyMana();
        try {
            payFlashback(pool, xValue);
        } finally {
            pool.restorePromotedGraveyardOnlyMana(state);
            pool.restorePromotedNonHandSpellOnlyMana(nonHandState);
        }
    }

    public boolean canPayCreatureOnly(ManaPool pool) {
        return canPayCreatureOnly(pool, 0);
    }

    /** Whether mana produced by creatures alone can pay this cost (Myr Superion). */
    public boolean canPayCreatureOnly(ManaPool pool, int additionalGenericCost) {
        return feasible(pool, new Request(ManaSpendContext.NONE, additionalGenericCost, null, Map.of(),
                PlainSource.CREATURE));
    }

    /**
     * Pays this cost using only mana produced by creatures (Myr Superion). Mana that creatures didn't produce
     * stays in the pool untouched.
     */
    public void payCreatureOnly(ManaPool pool, int additionalGenericCost) {
        execute(pool, new Request(ManaSpendContext.NONE, additionalGenericCost, null, Map.of(),
                PlainSource.CREATURE));
    }

    public boolean canPayBasicLandOnly(ManaPool pool) {
        return canPayBasicLandOnly(pool, 0, 0);
    }

    /** Whether mana produced by basic lands alone can pay this cost. */
    public boolean canPayBasicLandOnly(ManaPool pool, int xValue, int additionalGenericCost) {
        return feasible(pool, new Request(ManaSpendContext.NONE, xDemand(xValue) + additionalGenericCost, null,
                Map.of(), PlainSource.BASIC_LAND));
    }

    /** Pays this cost using only mana produced by basic lands. */
    public void payBasicLandOnly(ManaPool pool, int xValue, int additionalGenericCost) {
        execute(pool, new Request(ManaSpendContext.NONE, xDemand(xValue) + additionalGenericCost, null,
                Map.of(), PlainSource.BASIC_LAND));
    }

    public boolean canPay(ManaPool pool, int xValue, ManaColor xColorRestriction, int additionalGenericCost) {
        return canPay(pool, xValue, EnumSet.of(xColorRestriction), additionalGenericCost);
    }

    /**
     * Like {@link #canPay(ManaPool, int, ManaColor, int)} but X may be paid with any mix of the
     * allowed colors (Soul Burn: black and/or red).
     */
    public boolean canPay(ManaPool pool, int xValue, Set<ManaColor> xColorRestrictions, int additionalGenericCost) {
        return canPay(pool, ManaSpendContext.NONE, xValue, xColorRestrictions, additionalGenericCost);
    }

    /**
     * Whether this cost can be paid for the payment {@code context} describes when X, paid as {@code xValue},
     * may be paid only with mana of {@code xColorRestrictions}.
     */
    public boolean canPay(ManaPool pool, ManaSpendContext context, int xValue, Set<ManaColor> xColorRestrictions,
                          int additionalGenericCost) {
        return feasible(pool, new Request(context, additionalGenericCost,
                new XPayment(xValue * xSymbolCount, xColorRestrictions, false), Map.of(), PlainSource.ALL));
    }

    /**
     * Pays an X cost where each point of X must come from {@code xColorRestriction}.
     *
     * @return per-color counts of mana removed specifically for X (not for the rest of the cost)
     */
    public EnumMap<ManaColor, Integer> pay(ManaPool pool, int xValue, ManaColor xColorRestriction,
                                           int additionalGenericCost) {
        return pay(pool, xValue, EnumSet.of(xColorRestriction), additionalGenericCost);
    }

    /**
     * Pays an X cost where each point of X must come from one of {@code xColorRestrictions}. Among mana that
     * could pay X, earlier colors in {@link ManaColor} order go to X first, which for Soul Burn (BLACK before
     * RED) maximizes black spent on X, and thus life gained.
     *
     * @return per-color counts of mana removed specifically for X (not for the rest of the cost)
     */
    public EnumMap<ManaColor, Integer> pay(ManaPool pool, int xValue, Set<ManaColor> xColorRestrictions,
                                           int additionalGenericCost) {
        return pay(pool, xValue, xColorRestrictions, additionalGenericCost, false);
    }

    /**
     * As {@link #pay(ManaPool, int, Set, int)}, and when {@code xEachColorAtMostOnce} is set no
     * restricted color may be spent on X more than once.
     *
     * @return per-color counts of mana removed specifically for X, by the color the mana actually is (CR
     *         609.4b: mana spent as though it were another color stays its own color)
     */
    public EnumMap<ManaColor, Integer> pay(ManaPool pool, int xValue, Set<ManaColor> xColorRestrictions,
                                           int additionalGenericCost, boolean xEachColorAtMostOnce) {
        return pay(pool, ManaSpendContext.NONE, xValue, xColorRestrictions, additionalGenericCost,
                xEachColorAtMostOnce);
    }

    /**
     * Pays this cost as {@link #canPay(ManaPool, ManaSpendContext, int, Set, int)} checks it; when
     * {@code xEachColorAtMostOnce} is set no restricted color may be spent on X more than once.
     *
     * @return per-color counts of mana removed specifically for X, by the color the mana actually is (CR
     *         609.4b: mana spent as though it were another color stays its own color)
     */
    public EnumMap<ManaColor, Integer> pay(ManaPool pool, ManaSpendContext context, int xValue,
                                           Set<ManaColor> xColorRestrictions, int additionalGenericCost,
                                           boolean xEachColorAtMostOnce) {
        return execute(pool, new Request(context, additionalGenericCost,
                new XPayment(xValue * xSymbolCount, xColorRestrictions, xEachColorAtMostOnce), Map.of(),
                PlainSource.ALL)).spentOnX();
    }

    /**
     * Calculates the maximum X value that can be paid with the given mana pool (unrestricted X).
     * Returns 0 if the base cost (colored + generic) cannot be paid.
     */
    public int calculateMaxX(ManaPool pool) {
        return calculateMaxX(pool, 0);
    }

    /**
     * Calculates the maximum X value that can be paid with the given mana pool and an independent
     * generic-cost modifier.
     */
    public int calculateMaxX(ManaPool pool, int additionalGenericCost) {
        if (xSymbolCount <= 0) {
            return 0;
        }
        return largestPayable(pool, additionalGenericCost,
                candidate -> canPayWithAdditionalGenericCost(pool, candidate, additionalGenericCost));
    }

    /**
     * Calculates the maximum X value that can be paid with the given mana pool
     * when X must be paid with a specific color (e.g., Consume Spirit requires {B} for X).
     * Returns 0 if the base cost cannot be paid.
     */
    public int calculateMaxX(ManaPool pool, ManaColor xColorRestriction, int additionalGenericCost) {
        return calculateMaxX(pool, EnumSet.of(xColorRestriction), additionalGenericCost);
    }

    /** Max X when X must be paid with any mix of the allowed colors. */
    public int calculateMaxX(ManaPool pool, Set<ManaColor> xColorRestrictions, int additionalGenericCost) {
        if (xSymbolCount <= 0) {
            return 0;
        }
        return largestPayable(pool, additionalGenericCost,
                candidate -> canPay(pool, candidate, xColorRestrictions, additionalGenericCost));
    }

    /** The largest X (from 0) {@code payable} accepts, by binary search: more X never becomes payable again. */
    private int largestPayable(ManaPool pool, int additionalGenericCost, IntPredicate payable) {
        int low = 0;
        int high = Math.max(0, pool.getTotalAllMana() - Math.min(0, additionalGenericCost));
        while (low < high) {
            int candidate = low + (high - low + 1) / 2;
            if (payable.test(candidate)) {
                low = candidate;
            } else {
                high = candidate - 1;
            }
        }
        return low;
    }

    /**
     * Pays Phyrexian mana costs with player choice.
     * If requestedLifeCount is null, auto-pays (prefers mana, falls back to life).
     * If requestedLifeCount is specified, pays exactly that many symbols with life (2 each)
     * and the rest with colored mana.
     *
     * @return the total life that must be paid
     */
    public int payPhyrexianMana(ManaPool pool, Integer requestedLifeCount) {
        boolean autoMode = requestedLifeCount == null;
        int lifeSymbolsRemaining = autoMode ? 0
                : Math.max(0, Math.min(requestedLifeCount, getPhyrexianManaCount()));
        int lifeCost = 0;
        for (Set<ManaColor> symbol : phyrexianSymbols()) {
            if (lifeSymbolsRemaining > 0) {
                lifeCost += 2;
                lifeSymbolsRemaining--;
                continue;
            }
            ManaCost manaPart = singleSymbol(symbol);
            if (manaPart.canPay(pool)) {
                manaPart.pay(pool);
            } else if (autoMode) {
                lifeCost += 2;
            } else {
                throw new IllegalStateException("Not enough mana to pay Phyrexian mana");
            }
        }
        return lifeCost;
    }

    /**
     * Auto-pays Phyrexian symbols, choosing per symbol: colored mana from the pool when the rest
     * of this cost (colored + hybrid + generic + X) stays payable afterwards, otherwise 2 life.
     * {@link #canPay} treats Phyrexian symbols as always satisfiable (paying life is always an
     * option), so auto-payment must never spend mana that the approved payment plan needs
     * elsewhere.
     *
     * @param xValue same semantics as the second argument of {@link #canPay(ManaPool, int)}
     * @return the total life that must be paid
     */
    public int payPhyrexianManaAuto(ManaPool pool, int xValue) {
        EnumMap<ManaColor, Integer> reserved = new EnumMap<>(ManaColor.class);
        int lifeCost = 0;
        for (Set<ManaColor> symbol : phyrexianSymbols()) {
            ManaColor chosen = null;
            for (ManaColor color : symbol) {
                reserved.merge(color, 1, Integer::sum);
                if (feasible(pool, new Request(ManaSpendContext.NONE, asGeneric(xValue), null, reserved,
                        PlainSource.ALL))) {
                    chosen = color;
                    break;
                }
                reserved.merge(color, -1, Integer::sum);
            }
            if (chosen == null) {
                lifeCost += 2;
            }
        }
        if (reserved.values().stream().anyMatch(amount -> amount > 0)) {
            new ManaCost(0, reserved, Map.of(), List.of(), 0, 0, 0, false).pay(pool);
        }
        return lifeCost;
    }

    /** The colors that pay each Phyrexian symbol, in the order life payments are assigned to them. */
    private List<Set<ManaColor>> phyrexianSymbols() {
        List<Set<ManaColor>> symbols = new ArrayList<>();
        phyrexianCosts.forEach((color, count) -> {
            for (int i = 0; i < count; i++) {
                symbols.add(EnumSet.of(color));
            }
        });
        for (HybridSymbol hybrid : hybridCosts) {
            if (hybrid.phyrexianAlternative()) {
                symbols.add(hybrid.colors());
            }
        }
        return symbols;
    }

    /** A cost of one symbol payable with one mana of any of {@code colors}. */
    private static ManaCost singleSymbol(Set<ManaColor> colors) {
        if (colors.size() == 1) {
            return new ManaCost(0, Map.of(colors.iterator().next(), 1), Map.of(), List.of(), 0, 0, 0, false);
        }
        return new ManaCost(0, Map.of(), Map.of(), List.of(new HybridSymbol(colors, -1, false)), 0, 0, 0, false);
    }

    /**
     * Whether the pool has enough total mana to pay the cost, including the chosen X and an
     * additional generic cost modifier (positive taxes, negative reductions).
     */
    public boolean canPayAsGeneric(ManaPool pool, int xValue, int additionalGenericCost) {
        return pool.getTotal() >= getManaValue() + xValue * effectiveXMultiplier() + additionalGenericCost;
    }

    /**
     * Whether the pool can pay this cost and {@code additionalGenericCost} with mana spent as {@code spending} lets it:
     * mana of any type pays every symbol, {C} included (CR 118.14); mana spent as though it were mana of any color pays
     * the colored symbols but leaves a {C} symbol to colorless mana (CR 107.4c); otherwise the mana is spent as it is.
     * The castability readers ask this, so they show what the payment then accepts.
     */
    public boolean canPayWithSpending(ManaPool pool, int additionalGenericCost, AnyManaSpending spending) {
        if (spending == AnyManaSpending.ANY_TYPE
                || spending == AnyManaSpending.AS_THOUGH_ANY_COLOR && !hasColorlessCost()) {
            return canPayAsGeneric(pool, 0, additionalGenericCost);
        }
        return payable(pool, ManaSpendContext.NONE.withSpending(spending), asGeneric(additionalGenericCost));
    }

    /**
     * Pays the full mana value using any mana from the pool, ignoring color requirements
     * (mana of any type can be spent to cast the spell).
     */
    public void payAsGeneric(ManaPool pool) {
        payAsGeneric(pool, 0, 0);
    }

    /**
     * {@link #payAsGeneric(ManaPool)} including the chosen X (times the {X} multiplier) and an
     * additional generic cost modifier (positive taxes, negative reductions).
     */
    public void payAsGeneric(ManaPool pool, int xValue, int additionalGenericCost) {
        ManaCost allGeneric = new ManaCost(getManaValue(), Map.of(), Map.of(), List.of(), 0, 0, 0, false);
        allGeneric.execute(pool, new Request(ManaSpendContext.NONE,
                xValue * effectiveXMultiplier() + additionalGenericCost, null, Map.of(), PlainSource.PLAIN_ONLY),
                coloredCosts.keySet());
    }

    private boolean hasColorlessCost() {
        return coloredCosts.containsKey(ManaColor.COLORLESS);
    }

    private static ManaPool copyManaPool(ManaPool pool) {
        return pool instanceof VirtualManaPool virtual
                ? new VirtualManaPool(virtual)
                : new ManaPool(pool);
    }

    private boolean payable(ManaPool pool, ManaSpendContext context, int extraGeneric) {
        return feasible(pool, new Request(context, extraGeneric, null, Map.of(), PlainSource.ALL));
    }

    private ManaPayment spend(ManaPool pool, ManaSpendContext context, int extraGeneric) {
        return execute(pool, new Request(context, extraGeneric, null, Map.of(), PlainSource.ALL)).payment();
    }

    /** Which unrestricted mana of the pool a payment may spend. */
    private enum PlainSource {
        /** Every unit, plus the restricted mana the payment accepts. */
        ALL,
        /** Every unit and no restricted mana. */
        PLAIN_ONLY,
        /** Only units produced by creatures, read through the pool's creature-mana totals. */
        CREATURE,
        /** Only units produced by basic lands. */
        BASIC_LAND
    }

    /**
     * An X paid only with mana of some colors.
     *
     * @param amount         how much mana X costs in all
     * @param colors         the colors that may pay it
     * @param eachColorOnce  whether each color pays at most one of it
     */
    private record XPayment(int amount, Set<ManaColor> colors, boolean eachColorOnce) {
    }

    /**
     * One payment to check or make.
     *
     * @param context      what the payment is for
     * @param extraGeneric generic mana owed on top of the cost (X when it isn't color-restricted, taxes,
     *                     reductions when negative)
     * @param x            a color-restricted X, or {@code null}
     * @param extraPips    colored symbols owed on top of the cost (Phyrexian symbols paid with mana)
     * @param plainSource  which unrestricted mana may pay
     */
    private record Request(ManaSpendContext context, int extraGeneric, XPayment x,
                           Map<ManaColor, Integer> extraPips, PlainSource plainSource) {
    }

    /**
     * What a payment spent.
     *
     * @param payment  the units spent
     * @param spentOnX mana spent on a color-restricted X, by color
     */
    private record Outcome(ManaPayment payment, EnumMap<ManaColor, Integer> spentOnX) {
    }

    /** The mana a payment may use, with the caps on the pool's unrestricted mana. */
    private record Supplies(List<ManaPaymentSolver.Supply> list, int hubCap, int[] colorCaps,
                            ManaPaymentSolver.Permissions permissions) {
    }

    private boolean feasible(ManaPool pool, Request request) {
        Supplies supplies = supplies(pool, request);
        for (ManaPaymentSolver.Demand demand : demands(request)) {
            if (ManaPaymentSolver.feasible(supplies.list(), supplies.hubCap(), supplies.colorCaps(), demand,
                    supplies.permissions())) {
                return true;
            }
        }
        return false;
    }

    private Outcome execute(ManaPool pool, Request request) {
        return execute(pool, request, coloredCosts.keySet());
    }

    /**
     * Pays {@code request}: finds the cheapest assignment for the first way of paying the monocolored hybrid
     * symbols that works, then spends it. Mana paying hybrid symbols and generic mana is picked last among what
     * is left, the way a player would: hybrid symbols with the color they have most of, generic mana with
     * colorless mana first and then the color they have most of, ties going to a color in
     * {@code preferredGenericColors} so the other colors stay available.
     */
    private Outcome execute(ManaPool pool, Request request, Set<ManaColor> preferredGenericColors) {
        Supplies supplies = supplies(pool, request);
        for (ManaPaymentSolver.Demand demand : demands(request)) {
            if (!ManaPaymentSolver.feasible(supplies.list(), supplies.hubCap(), supplies.colorCaps(), demand,
                    supplies.permissions())) {
                continue;
            }
            ManaPaymentSolver.Plan plan = ManaPaymentSolver.solve(supplies.list(), supplies.hubCap(),
                    supplies.colorCaps(), demand, supplies.permissions());
            if (plan == null) {
                continue;
            }
            EnumMap<ManaColor, Integer> spentOnX = new EnumMap<>(ManaColor.class);
            Runnable spending = () -> spendPlan(pool, supplies, demand, plan, spentOnX, preferredGenericColors);
            ManaPayment payment = pool.recordSpending(snowCost > 0
                    ? () -> pool.keepingForLater(ManaSourceTrait.SNOW, spending)
                    : spending);
            return new Outcome(payment, spentOnX);
        }
        throw new IllegalStateException("Not enough mana to pay " + toManaCostString());
    }

    private void spendPlan(ManaPool pool, Supplies supplies, ManaPaymentSolver.Demand demand,
                           ManaPaymentSolver.Plan plan, EnumMap<ManaColor, Integer> spentOnX,
                           Set<ManaColor> preferredGenericColors) {
        List<ManaPaymentSolver.Supply> list = supplies.list();
        int[] left = new int[list.size()];
        int hubLeft = supplies.hubCap();
        int[] colorLeft = supplies.colorCaps().clone();
        int[] hybridOwed = new int[demand.hybrids().size()];
        int genericOwed = 0;
        for (int s = 0; s < list.size(); s++) {
            ManaPaymentSolver.Supply supply = list.get(s);
            int[] used = plan.used()[s];
            for (ManaColor color : ManaColor.values()) {
                int onX = used[ManaPaymentSolver.X_FIRST + color.ordinal()];
                if (onX > 0) {
                    spentOnX.merge(supply.color(), onX, Integer::sum);
                }
            }
            if (!supply.plain()) {
                int total = plan.total(s);
                if (total > 0) {
                    supply.spend().accept(total);
                }
                continue;
            }
            int fixed = 0;
            for (int slot = 0; slot < ManaPaymentSolver.HYBRID_FIRST; slot++) {
                if (slot != ManaPaymentSolver.GENERIC) {
                    fixed += used[slot];
                }
            }
            for (int i = 0; i < fixed; i++) {
                pool.removeMatching(supply.color(), supply.units());
            }
            left[s] = supply.amount() - fixed;
            hubLeft -= fixed;
            colorLeft[supply.color().ordinal()] -= fixed;
            for (int h = 0; h < hybridOwed.length; h++) {
                hybridOwed[h] += used[ManaPaymentSolver.HYBRID_FIRST + h];
            }
            genericOwed += used[ManaPaymentSolver.GENERIC];
        }
        PlainLeft remaining = new PlainLeft(list, left, hubLeft, colorLeft);
        payHybridsFromPlain(pool, supplies.permissions(), demand, hybridOwed, genericOwed, remaining);
        payGenericFromPlain(pool, supplies.permissions(), genericOwed, remaining, preferredGenericColors);
    }

    /** The unrestricted mana still unspent while a plan's hybrid and generic shares are picked. */
    private static final class PlainLeft {
        private final List<ManaPaymentSolver.Supply> supplies;
        private final int[] left;
        private int hubLeft;
        private final int[] colorLeft;

        PlainLeft(List<ManaPaymentSolver.Supply> supplies, int[] left, int hubLeft, int[] colorLeft) {
            this.supplies = supplies;
            this.left = left;
            this.hubLeft = hubLeft;
            this.colorLeft = colorLeft;
        }

        /** How much more of {@code color} may be spent. */
        int available(ManaColor color) {
            int raw = 0;
            for (int s = 0; s < supplies.size(); s++) {
                if (supplies.get(s).plain() && supplies.get(s).color() == color) {
                    raw += left[s];
                }
            }
            return Math.max(0, Math.min(raw, Math.min(colorLeft[color.ordinal()], hubLeft)));
        }

        /** The plain supply of {@code color} to spend next: the lowest rank that has mana left. */
        int supplyOf(ManaColor color) {
            int best = -1;
            for (int s = 0; s < supplies.size(); s++) {
                ManaPaymentSolver.Supply supply = supplies.get(s);
                if (supply.plain() && supply.color() == color && left[s] > 0
                        && (best < 0 || supply.rank() < supplies.get(best).rank())) {
                    best = s;
                }
            }
            return best;
        }

        void take(int supply) {
            left[supply]--;
            hubLeft--;
            colorLeft[supplies.get(supply).color().ordinal()]--;
        }

        void untake(int supply) {
            left[supply]++;
            hubLeft++;
            colorLeft[supplies.get(supply).color().ordinal()]++;
        }

        /** The unspent plain mana as supplies, for checking that what is still owed stays payable. */
        List<ManaPaymentSolver.Supply> asSupplies() {
            List<ManaPaymentSolver.Supply> remaining = new ArrayList<>();
            for (int s = 0; s < supplies.size(); s++) {
                ManaPaymentSolver.Supply supply = supplies.get(s);
                if (supply.plain() && left[s] > 0) {
                    remaining.add(new ManaPaymentSolver.Supply(supply.color(), left[s], true, supply.snow(),
                            supply.legendary(), supply.scope(), supply.rank(), supply.units(), null));
                }
            }
            return remaining;
        }
    }

    /**
     * Picks the unrestricted mana for the hybrid symbols the plan pays with it: the most constrained symbols
     * first, each with the color the player has the most of that keeps the rest of the payment possible.
     */
    private static void payHybridsFromPlain(ManaPool pool, ManaPaymentSolver.Permissions permissions,
                                            ManaPaymentSolver.Demand demand, int[] hybridOwed, int genericOwed,
                                            PlainLeft remaining) {
        List<Integer> order = new ArrayList<>();
        for (int h = 0; h < hybridOwed.length; h++) {
            order.add(h);
        }
        order.sort(Comparator.comparingInt(h -> payableColorCount(demand.hybrids().get(h).colors(), remaining)));
        for (int h : order) {
            while (hybridOwed[h] > 0) {
                hybridOwed[h]--;
                int chosen = -1;
                for (int candidate : hybridCandidates(demand.hybrids().get(h).colors(), permissions, remaining)) {
                    remaining.take(candidate);
                    if (restStaysPayable(demand, hybridOwed, genericOwed, remaining, permissions)) {
                        chosen = candidate;
                        break;
                    }
                    remaining.untake(candidate);
                }
                if (chosen < 0) {
                    throw new IllegalStateException("No mana left to pay a hybrid symbol");
                }
                ManaPaymentSolver.Supply supply = remaining.supplies.get(chosen);
                pool.removeMatching(supply.color(), supply.units());
            }
        }
    }

    private static int payableColorCount(Set<ManaColor> colors, PlainLeft remaining) {
        int count = 0;
        for (ManaColor color : colors) {
            if (remaining.available(color) > 0) {
                count++;
            }
        }
        return count;
    }

    /**
     * The plain supplies that can pay a hybrid symbol of {@code colors}: mana whose rider fires first and mana
     * whose riders can't fire last, then mana of one of the symbol's own colors before mana paying under a
     * spending permission, then the color with the most mana left, then the earlier color, then the supply spent
     * first.
     */
    private static List<Integer> hybridCandidates(Set<ManaColor> colors, ManaPaymentSolver.Permissions permissions,
                                                  PlainLeft remaining) {
        List<ManaPaymentSolver.Supply> supplies = remaining.supplies;
        List<Integer> candidates = new ArrayList<>();
        for (int s = 0; s < supplies.size(); s++) {
            ManaPaymentSolver.Supply supply = supplies.get(s);
            if (supply.plain() && remaining.left[s] > 0 && remaining.available(supply.color()) > 0
                    && colors.stream().anyMatch(target -> permissions.canPayAs(supply.color(), supply.snow(), target))) {
                candidates.add(s);
            }
        }
        candidates.sort(Comparator.comparingInt((Integer s) -> riderTier(supplies.get(s)))
                .thenComparing((Integer s) -> !colors.contains(supplies.get(s).color()))
                .thenComparing(Comparator.comparingInt((Integer s) -> remaining.available(supplies.get(s).color()))
                        .reversed())
                .thenComparingInt(s -> supplies.get(s).color().ordinal())
                .thenComparingInt(s -> supplies.get(s).rank()));
        return candidates;
    }

    private static boolean restStaysPayable(ManaPaymentSolver.Demand demand, int[] hybridOwed, int genericOwed,
                                            PlainLeft remaining, ManaPaymentSolver.Permissions permissions) {
        List<ManaPaymentSolver.HybridGroup> hybrids = new ArrayList<>();
        for (int h = 0; h < hybridOwed.length; h++) {
            if (hybridOwed[h] > 0) {
                hybrids.add(new ManaPaymentSolver.HybridGroup(demand.hybrids().get(h).colors(), hybridOwed[h]));
            }
        }
        ManaPaymentSolver.Demand rest = new ManaPaymentSolver.Demand(new int[ManaColor.values().length], hybrids,
                genericOwed, 0, Set.of(), false, 0, 0);
        return ManaPaymentSolver.feasible(remaining.asSupplies(), remaining.hubLeft, remaining.colorLeft, rest,
                permissions);
    }

    /**
     * Picks the unrestricted mana for the generic mana the plan pays with it: mana whose rider fires first and mana
     * whose riders can't fire last, then mana that pays generic costs as colorless (it can pay nothing else), then
     * repeatedly the color with the most mana left, ties going to a color in {@code preferredColors} and then to
     * the earlier color.
     */
    private static void payGenericFromPlain(ManaPool pool, ManaPaymentSolver.Permissions permissions,
                                            int genericOwed, PlainLeft remaining,
                                            Set<ManaColor> preferredColors) {
        for (int i = 0; i < genericOwed; i++) {
            ManaColor best = null;
            int bestTier = 0;
            boolean bestAsColorless = false;
            int bestAmount = 0;
            for (ManaColor color : ManaColor.values()) {
                int amount = remaining.available(color);
                if (amount <= 0) {
                    continue;
                }
                int tier = riderTier(remaining.supplies.get(remaining.supplyOf(color)));
                boolean asColorless = permissions.paysGenericAsColorless(color);
                if (best == null
                        || tier < bestTier
                        || tier == bestTier && (asColorless && !bestAsColorless
                        || asColorless == bestAsColorless && (amount > bestAmount
                        || amount == bestAmount && !preferredColors.contains(best)
                        && preferredColors.contains(color)))) {
                    best = color;
                    bestTier = tier;
                    bestAsColorless = asColorless;
                    bestAmount = amount;
                }
            }
            if (best == null) {
                throw new IllegalStateException("No mana left to pay generic mana");
            }
            int supply = remaining.supplyOf(best);
            remaining.take(supply);
            ManaPaymentSolver.Supply chosen = remaining.supplies.get(supply);
            pool.removeMatching(chosen.color(), chosen.units());
        }
    }

    /**
     * Every way of paying the monocolored hybrid symbols ({2/W}) to try, most paid with their color first, as
     * the symbols to pay. Color hybrids ({W/U}) are left to the solver; Phyrexian symbols are settled
     * beforehand.
     */
    private List<ManaPaymentSolver.Demand> demands(Request request) {
        int[] pips = new int[ManaColor.values().length];
        coloredCosts.forEach((color, count) -> pips[color.ordinal()] += count);
        request.extraPips().forEach((color, count) -> pips[color.ordinal()] += count);
        Map<Set<ManaColor>, Integer> colorHybrids = new LinkedHashMap<>();
        Map<HybridSymbol, Integer> monoHybrids = new LinkedHashMap<>();
        for (HybridSymbol hybrid : hybridCosts) {
            if (hybrid.phyrexianAlternative()) {
                continue;
            }
            if (hybrid.genericAlternative() < 0) {
                colorHybrids.merge(hybrid.colors(), 1, Integer::sum);
            } else {
                monoHybrids.merge(hybrid, 1, Integer::sum);
            }
        }
        int baseGeneric = genericCost + request.extraGeneric();
        XPayment x = request.x();
        if (monoHybrids.isEmpty()) {
            return List.of(demand(pips, colorHybrids, baseGeneric, x));
        }
        List<HybridSymbol> kinds = new ArrayList<>(monoHybrids.keySet());
        List<int[]> splits = new ArrayList<>();
        enumerateSplits(kinds, monoHybrids, 0, new int[kinds.size()], splits);
        splits.sort(Comparator.comparingInt((int[] split) -> -Arrays.stream(split).sum()));
        List<ManaPaymentSolver.Demand> demands = new ArrayList<>(splits.size());
        for (int[] split : splits) {
            int[] splitPips = pips.clone();
            Map<Set<ManaColor>, Integer> splitHybrids = new LinkedHashMap<>(colorHybrids);
            int generic = baseGeneric;
            for (int k = 0; k < kinds.size(); k++) {
                HybridSymbol kind = kinds.get(k);
                int byColor = split[k];
                if (kind.colors().size() == 1) {
                    splitPips[kind.colors().iterator().next().ordinal()] += byColor;
                } else if (byColor > 0) {
                    splitHybrids.merge(kind.colors(), byColor, Integer::sum);
                }
                generic += (monoHybrids.get(kind) - byColor) * kind.genericAlternative();
            }
            demands.add(demand(splitPips, splitHybrids, generic, x));
        }
        return demands;
    }

    private static void enumerateSplits(List<HybridSymbol> kinds, Map<HybridSymbol, Integer> counts, int index,
                                        int[] current, List<int[]> splits) {
        if (index == kinds.size()) {
            splits.add(current.clone());
            return;
        }
        for (int byColor = counts.get(kinds.get(index)); byColor >= 0; byColor--) {
            current[index] = byColor;
            enumerateSplits(kinds, counts, index + 1, current, splits);
        }
    }

    private ManaPaymentSolver.Demand demand(int[] pips, Map<Set<ManaColor>, Integer> colorHybrids, int generic,
                                            XPayment x) {
        List<ManaPaymentSolver.HybridGroup> hybrids = new ArrayList<>(colorHybrids.size());
        colorHybrids.forEach((colors, count) -> hybrids.add(new ManaPaymentSolver.HybridGroup(colors, count)));
        return new ManaPaymentSolver.Demand(pips, hybrids, Math.max(0, generic),
                x == null ? 0 : x.amount(), x == null ? Set.of() : x.colors(),
                x != null && x.eachColorOnce(), snowCost, legendarySourceCost);
    }

    /**
     * The mana {@code request} may spend: the pool's unrestricted units grouped into a few kinds (by color, by the
     * riders they carry, and by snow or legendary source only when the cost or a permission tells those apart),
     * and the restricted mana the payment accepts, each with a spend rank: mana whose rider fires for this payment
     * first and mana whose riders can't fire last (see {@link ManaPool#setFiringRiders}), then restricted mana
     * before unrestricted mana, narrower restrictions first, and mana a later {S} or legendary-source symbol
     * needs last.
     */
    private Supplies supplies(ManaPool pool, Request request) {
        ManaSpendContext context = request.context().withCost(costShape());
        boolean splitSnow = snowCost > 0 || pool.isSnowManaSpendableAsAnyColor();
        boolean splitLegendary = legendarySourceCost > 0;
        PlainSource source = request.plainSource();
        Predicate<ManaUnit> sourceFilter = switch (source) {
            case CREATURE -> unit -> unit.has(ManaSourceTrait.CREATURE);
            case BASIC_LAND -> unit -> unit.has(ManaSourceTrait.BASIC_LAND);
            default -> null;
        };
        Set<ManaRider> firing = pool.getFiringRiders();
        int[][][][] counts = new int[ManaColor.values().length][RIDER_TIERS][2][2];
        List<ManaPaymentSolver.Supply> restrictedUnits = new ArrayList<>();
        for (Map.Entry<ManaUnit, Integer> entry : pool.getUnits().entrySet()) {
            ManaUnit unit = entry.getKey();
            if (!unit.isUnrestricted()) {
                if (source == PlainSource.ALL && pool.accepts(context, unit.restriction())) {
                    addRestrictedUnit(pool, unit, entry.getValue(), firing, restrictedUnits);
                }
                continue;
            }
            if (sourceFilter != null && !sourceFilter.test(unit)) {
                continue;
            }
            int snow = splitSnow && unit.has(ManaSourceTrait.SNOW) ? 1 : 0;
            int legendary = splitLegendary && unit.has(ManaSourceTrait.LEGENDARY) ? 1 : 0;
            counts[unit.color().ordinal()][ManaUnitStore.riderTier(unit, firing)][snow][legendary] += entry.getValue();
        }
        List<ManaPaymentSolver.Supply> list = new ArrayList<>();
        int[] colorCaps = new int[ManaColor.values().length];
        int rawTotal = 0;
        for (ManaColor color : ManaColor.values()) {
            int raw = 0;
            for (int tier = 0; tier < RIDER_TIERS; tier++) {
                for (int snow = 0; snow < 2; snow++) {
                    for (int legendary = 0; legendary < 2; legendary++) {
                        int amount = counts[color.ordinal()][tier][snow][legendary];
                        if (amount <= 0) {
                            continue;
                        }
                        raw += amount;
                        boolean isSnow = snow == 1;
                        boolean isLegendary = legendary == 1;
                        int rank = tier * RIDER_TIER_RANK + PLAIN_RANK + (isSnow && snowCost > 0 ? 1 : 0)
                                + (isLegendary && legendarySourceCost > 0 ? 1 : 0);
                        list.add(new ManaPaymentSolver.Supply(color, amount, true, isSnow, isLegendary,
                                ManaPaymentSolver.Scope.ANY, rank, plainUnits(color, tier, firing, splitSnow, isSnow,
                                splitLegendary, isLegendary, sourceFilter), null));
                    }
                }
            }
            colorCaps[color.ordinal()] = Math.max(0, switch (source) {
                case CREATURE -> Math.min(raw, pool.getCreatureMana(color));
                case BASIC_LAND -> raw;
                default -> Math.min(raw, pool.get(color));
            });
            rawTotal += raw;
        }
        int hubCap = Math.max(0, switch (source) {
            case CREATURE -> Math.min(rawTotal, pool.getCreatureManaTotal());
            case BASIC_LAND -> rawTotal;
            default -> Math.min(rawTotal, pool.getTotal());
        });
        list.addAll(restrictedUnits);
        if (source == PlainSource.ALL) {
            addRestrictedSupplies(pool, context, list);
        }
        return new Supplies(list, hubCap, colorCaps, permissions(pool, context));
    }

    /**
     * The shape of this cost for mana restricted to costs of a shape: whether it contains {X} or is the value of an
     * announced {X} ({@link #asAnnouncedXCost}), and whether it is a cumulative upkeep payment.
     */
    private ManaSpendContext.CostShape costShape() {
        return new ManaSpendContext.CostShape(hasX() || paysAnnouncedX, cumulativeUpkeepPayment);
    }

    /** Spend rank of unrestricted mana: after every restricted mana the payment accepts. */
    private static final int PLAIN_RANK = 40;

    /**
     * Spend rank of a restricted mana unit: narrower restrictions first, so mana that pays more kinds of costs stays
     * in the pool. Every rank is below {@link #PLAIN_RANK}.
     */
    private static int restrictionRank(ManaRestriction restriction) {
        return switch (restriction) {
            case ManaRestriction.ColoredCosts ignored -> 0;
            case ManaRestriction.CumulativeUpkeepCosts ignored -> 2;
            case ManaRestriction.SubtypeCreatureSpells ignored -> 4;
            case ManaRestriction.CommanderSpells ignored -> 5;
            case ManaRestriction.LegendarySpells ignored -> 12;
            case ManaRestriction.XSpellCosts ignored -> 12;
            case ManaRestriction.PowerUpAbilities ignored -> 13;
            case ManaRestriction.LandAbilities ignored -> 14;
            case ManaRestriction.KickedCosts ignored -> 26;
            case ManaRestriction.KickedOrInstantSorceryCosts ignored -> 27;
            case ManaRestriction.XCosts ignored -> 28;
            case ManaRestriction.Abilities ignored -> 30;
            case ManaRestriction.SpellsProhibited ignored -> 33;
            case ManaRestriction.Spells ignored -> 36;
            default -> 12;
        };
    }

    /** How many rider tiers {@link ManaUnitStore#riderTier} tells apart. */
    private static final int RIDER_TIERS = 3;

    /**
     * The rank one rider tier adds: more than any other rank, so mana whose rider fires is spent before any mana
     * without one, and mana whose riders can't fire after all other mana.
     */
    private static final int RIDER_TIER_RANK = 100;

    /** The rider tier of a supply's mana, as {@link ManaUnitStore#riderTier} gives it. */
    private static int riderTier(ManaPaymentSolver.Supply supply) {
        return supply.rank() / RIDER_TIER_RANK;
    }

    /** Rider tier of restricted mana still kept in pool buckets, which carries no riders. */
    private static final int BUCKET_RIDER_TIER = 1;

    /** Adds one kind of restricted mana unit the payment accepts, spent exactly as that unit. */
    private static void addRestrictedUnit(ManaPool pool, ManaUnit unit, int amount, Set<ManaRider> firing,
                                          List<ManaPaymentSolver.Supply> list) {
        int rank = ManaUnitStore.riderTier(unit, firing) * RIDER_TIER_RANK + restrictionRank(unit.restriction());
        ManaPaymentSolver.Scope scope = unit.restriction() instanceof ManaRestriction.UnitRestriction restricted
                && restricted.coloredSymbolsOnly()
                ? ManaPaymentSolver.Scope.COLORED_SYMBOLS : ManaPaymentSolver.Scope.ANY;
        list.add(new ManaPaymentSolver.Supply(unit.color(), amount, false, unit.has(ManaSourceTrait.SNOW),
                unit.has(ManaSourceTrait.LEGENDARY), scope, rank, null, n -> pool.spend(unit, n)));
    }

    private static Predicate<ManaUnit> plainUnits(ManaColor color, int riderTier, Set<ManaRider> firing,
                                                  boolean splitSnow, boolean snow,
                                                  boolean splitLegendary, boolean legendary,
                                                  Predicate<ManaUnit> sourceFilter) {
        return unit -> unit.color() == color
                && ManaUnitStore.riderTier(unit, firing) == riderTier
                && (!splitSnow || unit.has(ManaSourceTrait.SNOW) == snow)
                && (!splitLegendary || unit.has(ManaSourceTrait.LEGENDARY) == legendary)
                && (sourceFilter == null || sourceFilter.test(unit));
    }

    /** The spending permissions the pool grants for this payment, plus the context's own (CR 609.4b). */
    private static ManaPaymentSolver.Permissions permissions(ManaPool pool, ManaSpendContext context) {
        return new ManaPaymentSolver.Permissions(
                pool.isWhiteSpendableAsRed(),
                pool.isWhiteSpendableAsAnyColor(),
                pool.isWhiteSpendableAsAnyColorWithoutRestriction(),
                pool.isAllManaSpendableAsAnyColor() || pool.isAllManaSpendableAsAnyColorForActivatedAbilities()
                        || context.spending() == AnyManaSpending.AS_THOUGH_ANY_COLOR,
                pool.isSnowManaSpendableAsAnyColor(),
                pool.isBlueSpendableAsAnyColorForActivatedAbilities(),
                context.spending() == AnyManaSpending.ANY_TYPE);
    }

    /** Reads one color of a restricted bucket. */
    @FunctionalInterface
    private interface BucketAmount {
        int of(ManaColor color);
    }

    /** Spends some of one color of a restricted bucket. */
    @FunctionalInterface
    private interface BucketSpend {
        void spend(ManaColor color, int amount);
    }

    private static void addPerColor(List<ManaPaymentSolver.Supply> list, int rank, ManaPaymentSolver.Scope scope,
                                    BucketAmount amount, BucketSpend spend) {
        for (ManaColor color : ManaColor.values()) {
            addOne(list, color, rank, scope, amount.of(color), n -> spend.spend(color, n));
        }
    }

    private static void addOne(List<ManaPaymentSolver.Supply> list, ManaColor color, int rank,
                               ManaPaymentSolver.Scope scope, int amount, IntConsumer spend) {
        if (amount > 0) {
            list.add(new ManaPaymentSolver.Supply(color, amount, false, false, false, scope,
                    BUCKET_RIDER_TIER * RIDER_TIER_RANK + rank, null, spend));
        }
    }

    /** Adds the restricted mana the payment may spend, narrowest restriction first. */
    private void addRestrictedSupplies(ManaPool pool, ManaSpendContext context,
                                       List<ManaPaymentSolver.Supply> list) {
        ManaPaymentSolver.Scope any = ManaPaymentSolver.Scope.ANY;
        if (context.accepts(ManaSpendContext.Bucket.FLASHBACK)) {
            addPerColor(list, 1, any, pool::getFlashbackOnlyMana, pool::removeFlashbackOnlyMana);
        }
        Set<CardSubtype> spellOnly = context.subtypeSpellOnly();
        if (!spellOnly.isEmpty()) {
            addPerColor(list, 5, any, color -> pool.getSubtypeSpellOnlyManaForColor(spellOnly, color),
                    (color, n) -> pool.removeSubtypeSpellOnlyMana(spellOnly, color, n));
        }
        Set<CardSubtype> spellOrAbility = context.subtypeSpellOrAbility();
        if (!spellOrAbility.isEmpty()) {
            addPerColor(list, 6, any, color -> pool.getSubtypeSpellOrAbilityManaForColor(spellOrAbility, color),
                    (color, n) -> pool.removeSubtypeSpellOrAbilityMana(spellOrAbility, color, n));
        }
        Set<CardSubtype> creatureSource = context.subtypeCreatureSourceSpellOrAbility();
        if (!creatureSource.isEmpty()) {
            addPerColor(list, 7, any,
                    color -> pool.getSubtypeCreatureSourceSpellOrAbilityManaForColor(creatureSource, color),
                    (color, n) -> pool.removeSubtypeCreatureSourceSpellOrAbilityMana(creatureSource, color, n));
        }
        Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> orPlaneswalker = context.subtypeOrPlaneswalkerSpell();
        if (!orPlaneswalker.isEmpty()) {
            addPerColor(list, 8, any, color -> pool.getSubtypeOrPlaneswalkerSpellManaForColor(orPlaneswalker, color),
                    (color, n) -> pool.removeSubtypeOrPlaneswalkerSpellMana(orPlaneswalker, color, n));
        }
        boolean creatureSpell = context.accepts(ManaSpendContext.Bucket.CREATURE_SPELL);
        boolean manaValueAtLeastFour = context.accepts(ManaSpendContext.Bucket.MANA_VALUE_AT_LEAST_FOUR);
        if (creatureSpell && (manaValueAtLeastFour || hasX())) {
            addPerColor(list, 9, any, pool::getCreatureSpellManaValueAtLeastFourOrXOnlyMana,
                    pool::removeCreatureSpellManaValueAtLeastFourOrXOnlyMana);
        }
        if (creatureSpell) {
            addPerColor(list, 10, any, pool::getCreatureSpellOnlyMana, pool::removeCreatureSpellOnlyMana);
        }
        if (manaValueAtLeastFour) {
            addPerColor(list, 11, any, pool::getManaValueAtLeastFourOnlyMana,
                    pool::removeManaValueAtLeastFourOnlyMana);
        }
        if (context.accepts(ManaSpendContext.Bucket.MYR)) {
            addOne(list, ManaColor.COLORLESS, 14, any, pool.getMyrOnlyColorless(), pool::removeMyrOnlyColorless);
        }
        boolean artifactAbility = context.accepts(ManaSpendContext.Bucket.ARTIFACT_ABILITY);
        if (artifactAbility) {
            addOne(list, ManaColor.COLORLESS, 15, any, pool.getArtifactAbilityOnlyColorless(),
                    pool::removeArtifactAbilityOnlyColorless);
            addPerColor(list, 16, any, pool::getArtifactAbilityOnlyMana, pool::removeArtifactAbilityOnlyMana);
        }
        if (context.accepts(ManaSpendContext.Bucket.POWERSTONE)) {
            addOne(list, ManaColor.COLORLESS, 17, any, pool.getPowerstoneOnlyColorless(),
                    pool::removePowerstoneOnlyColorless);
        }
        if (context.accepts(ManaSpendContext.Bucket.ARTIFACT)) {
            if (!artifactAbility) {
                addPerColor(list, 18, any, pool::getArtifactSpellOnlyMana, pool::removeArtifactSpellOnlyMana);
                addOne(list, ManaColor.COLORLESS, 19, any, pool.getArtifactSpellOnlyColorless(),
                        pool::removeArtifactSpellOnlyColorless);
            }
            addPerColor(list, 20, any, pool::getArtifactOnlyMana, pool::removeArtifactOnlyMana);
            addOne(list, ManaColor.COLORLESS, 21, any, pool.getArtifactOnlyColorless(),
                    pool::removeArtifactOnlyColorless);
            addPerColor(list, 22, any, pool::getArtifactSpellOrAbilityOnlyMana,
                    pool::removeArtifactSpellOrAbilityOnlyMana);
        }
        if (context.accepts(ManaSpendContext.Bucket.INSTANT_SORCERY)) {
            addOne(list, ManaColor.COLORLESS, 23, any, pool.getInstantSorceryOnlyColorless(),
                    pool::removeInstantSorceryOnlyColorless);
            addPerColor(list, 24, any, pool::getInstantSorceryOnlyColored, pool::removeInstantSorceryOnlyColored);
        }
        if (context.accepts(ManaSpendContext.Bucket.RESTRICTED_RED)) {
            addOne(list, ManaColor.RED, 25, any, pool.getRestrictedRed(), pool::removeRestrictedRed);
        }
        if (context.accepts(ManaSpendContext.Bucket.COLORLESS_SPELL_OR_PERMANENT_ABILITY) || hasColorlessCost()) {
            addOne(list, ManaColor.COLORLESS, 28, any, pool.getColorlessSpellOrPermanentAbilityMana(),
                    pool::removeColorlessSpellOrPermanentAbilityMana);
        }
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext) {
        return payable(pool, legacyContext(artifactContext, false, false, false, false, null, null, false, false,
                false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, false, false, false, null, null, false,
                false, false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, false, false, null,
                null, false, false, false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                false, null, null, false, false, false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, null, null, false, false, false, false, null, null, false, null,
                false), asGeneric(xValue));
    }

    public boolean canPayWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                                   boolean artifactContext, boolean myrContext,
                                                   boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                                   boolean instantSorceryOnlyColorlessContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, null, null, false, false, false, false, null, null, false, null,
                false), asGeneric(xValue) + additionalGenericCost);
    }

    public boolean canPayWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                                   boolean artifactContext, boolean myrContext,
                                                   boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                                   boolean instantSorceryOnlyColorlessContext,
                                                   boolean powerstoneContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, null, null, false, false, false, false, null, null,
                powerstoneContext, null, false), asGeneric(xValue) + additionalGenericCost);
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, null, false, false, false, false, null,
                null, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext, false,
                false, false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, false, false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, false, false, null, null, false, null, false),
                asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext, false, null, null,
                false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext, false,
                subtypeOrPlaneswalkerSpellContext, null, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          boolean manaValueAtLeastFourContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, null, null, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          boolean manaValueAtLeastFourContext,
                          Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext, null, false, null, false),
                asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          boolean manaValueAtLeastFourContext,
                          Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                          boolean powerstoneContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext, null, powerstoneContext, null,
                false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          boolean manaValueAtLeastFourContext,
                          Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                          boolean powerstoneContext, Set<CardSubtype> subtypeSpellOnlyContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext, null, powerstoneContext,
                subtypeSpellOnlyContext, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          boolean manaValueAtLeastFourContext,
                          Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                          Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext, boolean powerstoneContext,
                          Set<CardSubtype> subtypeSpellOnlyContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, subtypeSpellOnlyContext, false),
                asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          boolean manaValueAtLeastFourContext,
                          Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                          Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, false, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          boolean manaValueAtLeastFourContext,
                          Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                          Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext, boolean powerstoneContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, null, false), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          boolean manaValueAtLeastFourContext,
                          Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                          Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext, boolean powerstoneContext,
                          boolean colorlessSpellOrPermanentAbilityContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, null,
                colorlessSpellOrPermanentAbilityContext), asGeneric(xValue));
    }

    public boolean canPay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                          boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                          boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                          Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                          boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                          boolean manaValueAtLeastFourContext,
                          Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                          Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext, boolean powerstoneContext,
                          Set<CardSubtype> subtypeSpellOnlyContext,
                          boolean colorlessSpellOrPermanentAbilityContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, subtypeSpellOnlyContext,
                colorlessSpellOrPermanentAbilityContext), asGeneric(xValue));
    }

    public boolean canPayWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                                   boolean artifactContext, boolean myrContext,
                                                   boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                                   boolean instantSorceryOnlyColorlessContext,
                                                   Set<CardSubtype> subtypeCreatureContext,
                                                   Set<CardSubtype> subtypeSpellOrAbilityContext,
                                                   boolean creatureSpellOnlyContext,
                                                   boolean artifactAbilityOnlyContext,
                                                   boolean legendarySpellOnlyContext,
                                                   boolean manaValueAtLeastFourContext,
                                                   Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext, null, false, null, false),
                asGeneric(xValue) + additionalGenericCost);
    }

    public boolean canPayWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                                   boolean artifactContext, boolean myrContext,
                                                   boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                                   boolean instantSorceryOnlyColorlessContext,
                                                   Set<CardSubtype> subtypeCreatureContext,
                                                   Set<CardSubtype> subtypeSpellOrAbilityContext,
                                                   boolean creatureSpellOnlyContext,
                                                   boolean artifactAbilityOnlyContext,
                                                   boolean legendarySpellOnlyContext,
                                                   boolean manaValueAtLeastFourContext,
                                                   Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                                   Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, false, null, false),
                asGeneric(xValue) + additionalGenericCost);
    }

    public boolean canPayWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                                   boolean artifactContext, boolean myrContext,
                                                   boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                                   boolean instantSorceryOnlyColorlessContext,
                                                   Set<CardSubtype> subtypeCreatureContext,
                                                   Set<CardSubtype> subtypeSpellOrAbilityContext,
                                                   boolean creatureSpellOnlyContext,
                                                   boolean artifactAbilityOnlyContext,
                                                   boolean legendarySpellOnlyContext,
                                                   boolean manaValueAtLeastFourContext,
                                                   Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                                   boolean powerstoneContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext, null, powerstoneContext, null,
                false), asGeneric(xValue) + additionalGenericCost);
    }

    public boolean canPayWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                                   boolean artifactContext, boolean myrContext,
                                                   boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                                   boolean instantSorceryOnlyColorlessContext,
                                                   Set<CardSubtype> subtypeCreatureContext,
                                                   Set<CardSubtype> subtypeSpellOrAbilityContext,
                                                   boolean creatureSpellOnlyContext,
                                                   boolean artifactAbilityOnlyContext,
                                                   boolean legendarySpellOnlyContext,
                                                   boolean manaValueAtLeastFourContext,
                                                   Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                                   Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext,
                                                   boolean powerstoneContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, null, false),
                asGeneric(xValue) + additionalGenericCost);
    }

    public boolean canPayWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                                   boolean artifactContext, boolean myrContext,
                                                   boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                                   boolean instantSorceryOnlyColorlessContext,
                                                   Set<CardSubtype> subtypeCreatureContext,
                                                   Set<CardSubtype> subtypeSpellOrAbilityContext,
                                                   boolean creatureSpellOnlyContext,
                                                   boolean artifactAbilityOnlyContext,
                                                   boolean legendarySpellOnlyContext,
                                                   boolean manaValueAtLeastFourContext,
                                                   Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                                   Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext,
                                                   boolean powerstoneContext,
                                                   Set<CardSubtype> subtypeSpellOnlyContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, subtypeSpellOnlyContext, false),
                asGeneric(xValue) + additionalGenericCost);
    }

    public boolean canPayWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                                   boolean artifactContext, boolean myrContext,
                                                   boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                                   boolean instantSorceryOnlyColorlessContext,
                                                   Set<CardSubtype> subtypeCreatureContext,
                                                   Set<CardSubtype> subtypeSpellOrAbilityContext,
                                                   boolean creatureSpellOnlyContext,
                                                   boolean artifactAbilityOnlyContext,
                                                   boolean legendarySpellOnlyContext,
                                                   boolean manaValueAtLeastFourContext,
                                                   Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                                   Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext,
                                                   boolean powerstoneContext,
                                                   Set<CardSubtype> subtypeSpellOnlyContext,
                                                   boolean colorlessSpellOrPermanentAbilityContext) {
        return payable(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, subtypeSpellOnlyContext,
                colorlessSpellOrPermanentAbilityContext), asGeneric(xValue) + additionalGenericCost);
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext) {
        spend(pool, legacyContext(artifactContext, false, false, false, false, null, null, false, false, false,
                false, null, null, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext) {
        spend(pool, legacyContext(artifactContext, myrContext, false, false, false, null, null, false, false, false,
                false, null, null, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, false, false, null, null, false,
                false, false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext, false,
                null, null, false, false, false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, null, null, false, false, false, false, null, null, false, null,
                false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, boolean powerstoneContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, null, null, false, false, false, false, null, null,
                powerstoneContext, null, false), asGeneric(xValue));
    }

    public void payWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                             boolean artifactContext, boolean myrContext,
                                             boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                             boolean instantSorceryOnlyColorlessContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, null, null, false, false, false, false, null, null, false, null,
                false), asGeneric(xValue) + additionalGenericCost);
    }

    public void payWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                             boolean artifactContext, boolean myrContext,
                                             boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                             boolean instantSorceryOnlyColorlessContext, boolean powerstoneContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, null, null, false, false, false, false, null, null,
                powerstoneContext, null, false), asGeneric(xValue) + additionalGenericCost);
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, null, false, false, false, false, null,
                null, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext, false,
                false, false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, false, false, false, null, null, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                    boolean artifactAbilityOnlyContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, false, false, null, null, false, null, false),
                asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                    boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext, false, null, null,
                false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                    boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                    Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext, false,
                subtypeOrPlaneswalkerSpellContext, null, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                    boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                    boolean manaValueAtLeastFourContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, null, null, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                    boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                    boolean manaValueAtLeastFourContext,
                    Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext, null, false, null, false),
                asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                    boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                    boolean manaValueAtLeastFourContext,
                    Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                    boolean powerstoneContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext, null, powerstoneContext, null,
                false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                    boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                    boolean manaValueAtLeastFourContext,
                    Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                    Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, false, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                    boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                    boolean manaValueAtLeastFourContext,
                    Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                    Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext, boolean powerstoneContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, null, false), asGeneric(xValue));
    }

    public void pay(ManaPool pool, int xValue, boolean artifactContext, boolean myrContext,
                    boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                    boolean instantSorceryOnlyColorlessContext, Set<CardSubtype> subtypeCreatureContext,
                    Set<CardSubtype> subtypeSpellOrAbilityContext, boolean creatureSpellOnlyContext,
                    boolean artifactAbilityOnlyContext, boolean legendarySpellOnlyContext,
                    boolean manaValueAtLeastFourContext,
                    Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                    Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext, boolean powerstoneContext,
                    boolean colorlessSpellOrPermanentAbilityContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, null,
                colorlessSpellOrPermanentAbilityContext), asGeneric(xValue));
    }

    public void payWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                             boolean artifactContext, boolean myrContext,
                                             boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                             boolean instantSorceryOnlyColorlessContext,
                                             Set<CardSubtype> subtypeCreatureContext,
                                             Set<CardSubtype> subtypeSpellOrAbilityContext,
                                             boolean creatureSpellOnlyContext, boolean artifactAbilityOnlyContext,
                                             boolean legendarySpellOnlyContext, boolean manaValueAtLeastFourContext,
                                             Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext, null, false, null, false),
                asGeneric(xValue) + additionalGenericCost);
    }

    public void payWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                             boolean artifactContext, boolean myrContext,
                                             boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                             boolean instantSorceryOnlyColorlessContext,
                                             Set<CardSubtype> subtypeCreatureContext,
                                             Set<CardSubtype> subtypeSpellOrAbilityContext,
                                             boolean creatureSpellOnlyContext, boolean artifactAbilityOnlyContext,
                                             boolean legendarySpellOnlyContext, boolean manaValueAtLeastFourContext,
                                             Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                             Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, false, null, false),
                asGeneric(xValue) + additionalGenericCost);
    }

    public void payWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                             boolean artifactContext, boolean myrContext,
                                             boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                             boolean instantSorceryOnlyColorlessContext,
                                             Set<CardSubtype> subtypeCreatureContext,
                                             Set<CardSubtype> subtypeSpellOrAbilityContext,
                                             boolean creatureSpellOnlyContext, boolean artifactAbilityOnlyContext,
                                             boolean legendarySpellOnlyContext, boolean manaValueAtLeastFourContext,
                                             Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                             boolean powerstoneContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext, null, powerstoneContext, null,
                false), asGeneric(xValue) + additionalGenericCost);
    }

    public void payWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                             boolean artifactContext, boolean myrContext,
                                             boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                             boolean instantSorceryOnlyColorlessContext,
                                             Set<CardSubtype> subtypeCreatureContext,
                                             Set<CardSubtype> subtypeSpellOrAbilityContext,
                                             boolean creatureSpellOnlyContext, boolean artifactAbilityOnlyContext,
                                             boolean legendarySpellOnlyContext, boolean manaValueAtLeastFourContext,
                                             Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                             Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext,
                                             boolean powerstoneContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, null, false),
                asGeneric(xValue) + additionalGenericCost);
    }

    public void payWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                             boolean artifactContext, boolean myrContext,
                                             boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                             boolean instantSorceryOnlyColorlessContext,
                                             Set<CardSubtype> subtypeCreatureContext,
                                             Set<CardSubtype> subtypeSpellOrAbilityContext,
                                             boolean creatureSpellOnlyContext, boolean artifactAbilityOnlyContext,
                                             boolean legendarySpellOnlyContext, boolean manaValueAtLeastFourContext,
                                             Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                             Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext,
                                             boolean powerstoneContext, Set<CardSubtype> subtypeSpellOnlyContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, subtypeSpellOnlyContext, false),
                asGeneric(xValue) + additionalGenericCost);
    }

    public void payWithAdditionalGenericCost(ManaPool pool, int xValue, int additionalGenericCost,
                                             boolean artifactContext, boolean myrContext,
                                             boolean restrictedRedContext, boolean kickedOnlyGreenContext,
                                             boolean instantSorceryOnlyColorlessContext,
                                             Set<CardSubtype> subtypeCreatureContext,
                                             Set<CardSubtype> subtypeSpellOrAbilityContext,
                                             boolean creatureSpellOnlyContext, boolean artifactAbilityOnlyContext,
                                             boolean legendarySpellOnlyContext, boolean manaValueAtLeastFourContext,
                                             Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext,
                                             Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext,
                                             boolean powerstoneContext, Set<CardSubtype> subtypeSpellOnlyContext,
                                             boolean colorlessSpellOrPermanentAbilityContext) {
        spend(pool, legacyContext(artifactContext, myrContext, restrictedRedContext, kickedOnlyGreenContext,
                instantSorceryOnlyColorlessContext, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnlyContext, artifactAbilityOnlyContext, legendarySpellOnlyContext,
                manaValueAtLeastFourContext, subtypeOrPlaneswalkerSpellContext,
                subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext, subtypeSpellOnlyContext,
                colorlessSpellOrPermanentAbilityContext), asGeneric(xValue) + additionalGenericCost);
    }

    /**
     * Check if the cost can be paid with convoke contributions.
     * Each convoke contribution pays for one mana: colored if it matches an unpaid colored or
     * hybrid cost, otherwise reduces generic cost. Null entries represent colorless creatures
     * (generic only).
     */
    public boolean canPayWithConvoke(ManaPool pool, int additionalGenericCost, List<ManaColor> convokeContributions) {
        if (canTreatConvokeAsRegularMana(pool)
                && hybridCosts.stream().allMatch(hybrid -> hybrid.genericAlternative() < 0)) {
            ManaPool augmentedPool = pool instanceof VirtualManaPool virtualPool
                    ? new VirtualManaPool(virtualPool)
                    : new ManaPool(pool);
            int genericOnlyContributions = 0;
            for (ManaColor contribution : convokeContributions != null
                    ? convokeContributions : List.<ManaColor>of()) {
                if (contribution == null || contribution == ManaColor.COLORLESS) {
                    genericOnlyContributions++;
                } else {
                    augmentedPool.add(contribution);
                }
            }
            return remainingConvokeCost(additionalGenericCost, genericOnlyContributions)
                    .canPay(augmentedPool);
        }
        return findConvokePaymentPlan(pool, additionalGenericCost, convokeContributions) != null;
    }

    /**
     * Pay the cost using convoke contributions and the mana pool.
     * Each convoke contribution pays for one mana: colored if it matches an unpaid colored or
     * hybrid cost, otherwise reduces generic cost.
     */
    public void payWithConvoke(ManaPool pool, int additionalGenericCost, List<ManaColor> convokeContributions) {
        ManaCost remainingCost = findConvokePaymentPlan(pool, additionalGenericCost, convokeContributions);
        if (remainingCost == null) {
            throw new IllegalStateException("Mana cost cannot be paid with convoke");
        }
        remainingCost.payWithAdditionalGenericCost(pool, 0, 0);
    }

    private ManaCost findConvokePaymentPlan(ManaPool pool, int additionalGenericCost,
                                             List<ManaColor> convokeContributions) {
        Map<ManaColor, Integer> remainingColored = new EnumMap<>(coloredCosts);
        List<HybridSymbol> remainingHybrids = new ArrayList<>(hybridCosts);
        int remainingGeneric = Math.max(0, genericCost + additionalGenericCost);
        List<ManaColor> contributions = convokeContributions != null
                ? convokeContributions : List.of();
        Set<ConvokePaymentState> failedStates = new HashSet<>();
        return findConvokePaymentPlan(pool, contributions, 0, remainingGeneric,
                remainingColored, remainingHybrids, failedStates);
    }

    private ManaCost remainingConvokeCost(int additionalGenericCost, int genericOnlyContributions) {
        EnumMap<ManaColor, Integer> noPhyrexianCosts = new EnumMap<>(ManaColor.class);
        return new ManaCost(
                Math.max(0, genericCost + additionalGenericCost - genericOnlyContributions), coloredCosts,
                noPhyrexianCosts, hybridCosts, 0, legendarySourceCost, 0, cumulativeUpkeepPayment);
    }

    private static boolean canTreatConvokeAsRegularMana(ManaPool pool) {
        return pool != null
                && (pool.getClass() == ManaPool.class || pool instanceof VirtualManaPool)
                && pool.getTotalAllMana() == pool.getTotal()
                && !pool.isWhiteSpendableAsRed()
                && !pool.isWhiteSpendableAsAnyColor()
                && !pool.isWhiteSpendableAsAnyColorWithoutRestriction()
                && !pool.isAllManaSpendableAsAnyColor()
                && !pool.isAllManaSpendableAsAnyColorForActivatedAbilities()
                && !pool.isBlueSpendableAsAnyColorForActivatedAbilities();
    }

    private ManaCost findConvokePaymentPlan(ManaPool pool, List<ManaColor> contributions, int index,
                                             int remainingGeneric,
                                             Map<ManaColor, Integer> remainingColored,
                                             List<HybridSymbol> remainingHybrids,
                                             Set<ConvokePaymentState> failedStates) {
        List<HybridSymbol> canonicalHybrids = canonicalHybridCosts(remainingHybrids);
        if (index == contributions.size()) {
            EnumMap<ManaColor, Integer> noPhyrexianCosts = new EnumMap<>(ManaColor.class);
            ManaCost remainingCost = new ManaCost(
                    remainingGeneric, remainingColored, noPhyrexianCosts, canonicalHybrids, 0,
                    legendarySourceCost, 0, cumulativeUpkeepPayment);
            if (remainingCost.canPay(pool)) {
                return remainingCost;
            }
            failedStates.add(new ConvokePaymentState(
                    index, remainingGeneric, remainingColored, canonicalHybrids));
            return null;
        }
        ConvokePaymentState state = new ConvokePaymentState(
                index, remainingGeneric, remainingColored, canonicalHybrids);
        if (failedStates.contains(state)) {
            return null;
        }

        ManaColor contribution = contributions.get(index);
        ManaCost plan;
        if (contribution != null && contribution != ManaColor.COLORLESS) {
            int coloredRemaining = remainingColored.getOrDefault(contribution, 0);
            if (coloredRemaining > 0) {
                Map<ManaColor, Integer> nextColored = new EnumMap<>(remainingColored);
                nextColored.put(contribution, coloredRemaining - 1);
                plan = findConvokePaymentPlan(pool, contributions, index + 1,
                        remainingGeneric, nextColored, canonicalHybrids, failedStates);
                if (plan != null) {
                    return plan;
                }
            }

            for (int i = 0; i < canonicalHybrids.size(); i++) {
                HybridSymbol hybrid = canonicalHybrids.get(i);
                if (!hybrid.colors().contains(contribution)) {
                    continue;
                }
                List<HybridSymbol> nextHybrids = new ArrayList<>(canonicalHybrids);
                nextHybrids.remove(i);
                plan = findConvokePaymentPlan(pool, contributions, index + 1,
                        remainingGeneric, remainingColored, nextHybrids, failedStates);
                if (plan != null) {
                    return plan;
                }
            }
        }

        if (remainingGeneric > 0) {
            plan = findConvokePaymentPlan(pool, contributions, index + 1,
                    remainingGeneric - 1, remainingColored, canonicalHybrids, failedStates);
            if (plan != null) {
                return plan;
            }
        }

        for (int i = 0; i < canonicalHybrids.size(); i++) {
            HybridSymbol hybrid = canonicalHybrids.get(i);
            if (hybrid.genericAlternative() <= 0) {
                continue;
            }
            List<HybridSymbol> nextHybrids = new ArrayList<>(canonicalHybrids);
            nextHybrids.set(i, new HybridSymbol(
                    hybrid.colors(), hybrid.genericAlternative() - 1, hybrid.phyrexianAlternative()));
            plan = findConvokePaymentPlan(pool, contributions, index + 1,
                    remainingGeneric, remainingColored, nextHybrids, failedStates);
            if (plan != null) {
                return plan;
            }
        }

        failedStates.add(state);
        return null;
    }

    private static List<HybridSymbol> canonicalHybridCosts(List<HybridSymbol> hybrids) {
        List<HybridSymbol> canonical = new ArrayList<>(hybrids);
        canonical.sort(Comparator.comparingInt(ManaCost::hybridColorMask)
                .thenComparingInt(HybridSymbol::genericAlternative));
        return canonical;
    }

    private static int hybridColorMask(HybridSymbol hybrid) {
        int mask = 0;
        for (ManaColor color : hybrid.colors()) {
            mask |= 1 << color.ordinal();
        }
        return mask;
    }
}
